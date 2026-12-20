#!/usr/bin/env python3
"""WCBul OpenStreetMap Overpass data collector (Full Provincial Boundaries).

Collects ALL public toilets (`amenity=toilets`, `toilets=yes`) plus malls,
fuel stations, bus/ferry/railway stations, hospitals, town halls, libraries,
universities, and community centres across Turkey's 10 largest cities using
full OSM `admin_level=4` provincial boundaries, and optionally includes the
remaining 6 major cities for extended coverage.

Usage:
    python3 scripts/fetch_wc.py
    python3 scripts/fetch_wc.py --top10-only
    python3 scripts/fetch_wc.py --merge-existing
"""

from __future__ import annotations

import argparse
import gzip
import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

USER_AGENT = "WCBulDataCollector/1.0"

OVERPASS_ENDPOINTS: List[str] = [
    "https://overpass.openstreetmap.fr/api/interpreter",
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
]

# Turkey's 10 largest provinces by population (OSM admin_level=4 names)
TOP_10_CITIES: List[str] = [
    "İstanbul",
    "Ankara",
    "İzmir",
    "Bursa",
    "Antalya",
    "Konya",
    "Adana",
    "Şanlıurfa",
    "Gaziantep",
    "Kocaeli",
]

EXTRA_CITIES: List[str] = [
    "Mersin",
    "Diyarbakır",
    "Hatay",
    "Manisa",
    "Kayseri",
    "Samsun",
]

REMAINING_71_PROVINCES: List[str] = [
    "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ardahan", "Artvin",
    "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik", "Bingöl",
    "Bitlis", "Bolu", "Burdur", "Çanakkale", "Çankırı", "Çorum", "Denizli",
    "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
    "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Iğdır", "Isparta", "Kahramanmaraş",
    "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kırıkkale", "Kırklareli",
    "Kırşehir", "Kilis", "Kütahya", "Malatya", "Manisa", "Mardin", "Mersin",
    "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye", "Rize", "Sakarya",
    "Samsun", "Siirt", "Sinop", "Sivas", "Şırnak", "Tekirdağ", "Tokat", "Trabzon",
    "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak",
]

ALL_81_PROVINCES: List[str] = TOP_10_CITIES + REMAINING_71_PROVINCES

# Fallback OSM name variants in case a province returns 0 elements under its primary label
PROVINCE_NAME_ALIASES: Dict[str, List[str]] = {
    "Hakkari": ["Hakkâri", "Hakkari ili"],
    "Elazığ": ["Elâzığ"],
    "Ağrı": ["Ağrı ili"],
    "Mersin": ["İçel"],
    "Şanlıurfa": ["Urfa"],
    "Kahramanmaraş": ["Maraş"],
    "Afyonkarahisar": ["Afyon"],
}

CITY_DELAY_SECONDS = 4.0
MAX_RETRIES_PER_CITY = 3
RETRY_BACKOFF_SECONDS = [5.0, 12.0, 25.0]
RETRYABLE_HTTP_CODES = {429, 502, 503, 504}
REQUEST_TIMEOUT_SECONDS = 90

DEFAULT_OUTPUT_PATH = Path("app/src/main/assets/data/wcbul_data.json")


def build_area_query(city_name: str) -> str:
    safe_name = city_name.replace('"', '\\"')
    return (
        "[out:json][timeout:90];"
        f'area["name"="{safe_name}"]["admin_level"="4"]["boundary"="administrative"]->.city;'
        "("
        'nwr["amenity"="toilets"](area.city);'
        'nwr["toilets"="yes"](area.city);'
        'nwr["shop"~"mall|department_store"](area.city);'
        'nwr["amenity"~"fuel|bus_station|ferry_terminal|townhall|hospital|restaurant|cafe|fast_food|library|community_centre|university"](area.city);'
        'nwr["railway"="station"](area.city);'
        'nwr["tourism"~"hotel|museum|attraction"](area.city);'
        ");"
        "out center tags;"
    )


def detect_category(tags: Dict[str, str]) -> str:
    amenity = tags.get("amenity", "").lower()
    shop = tags.get("shop", "").lower()
    railway = tags.get("railway", "").lower()
    tourism = tags.get("tourism", "").lower()
    toilets = tags.get("toilets", "").lower()

    if amenity == "toilets":
        return "PUBLIC_WC"
    if shop in ("mall", "department_store"):
        return "MALL"
    if amenity == "fuel":
        return "FUEL_STATION"
    if railway == "station" or amenity in ("bus_station", "ferry_terminal"):
        return "TRANSIT"
    if amenity in ("townhall", "hospital", "library", "community_centre", "university") or tourism in ("museum", "attraction"):
        return "PUBLIC_BUILDING"
    if tourism == "hotel":
        return "HOTEL"
    if amenity in ("cafe", "restaurant", "fast_food"):
        return "CAFE_RESTAURANT"
    if toilets == "yes":
        if tags.get("leisure", "").lower() == "park":
            return "PARK"
        return "PUBLIC_WC"
    return "PUBLIC_WC"


def category_default_name(category: str) -> str:
    return {
        "PUBLIC_WC": "Halka Açık WC",
        "MALL": "AVM",
        "FUEL_STATION": "Petrol İstasyonu",
        "TRANSIT": "Ulaşım / İstasyon",
        "PUBLIC_BUILDING": "Kamu Binası",
        "CAFE_RESTAURANT": "Kafe / Restoran (WC)",
        "HOTEL": "Otel / Konaklama (WC)",
        "PARK": "Park / Mesire (WC)",
    }.get(category, "Halka Açık WC")


def normalize_fee(tags: Dict[str, str], category: str) -> str:
    fee_raw = tags.get("fee", "").strip().lower()
    if fee_raw in ("no", "free"):
        return "no"
    if fee_raw in ("yes", "customers") or tags.get("charge"):
        return "yes"
    if category in ("MALL", "PUBLIC_BUILDING"):
        return "no"
    return "unknown"


def normalize_wheelchair(tags: Dict[str, str]) -> str:
    wc = tags.get("wheelchair", "").strip().lower()
    if wc in ("yes", "designated"):
        return "yes"
    if wc == "limited":
        return "limited"
    if wc == "no":
        return "no"
    return "unknown"


def classify_access(tags: Dict[str, str], category: str, fee: str) -> Tuple[bool, str]:
    """Classify whether a restroom is open to the general public and its access_type."""
    access_raw = tags.get("access", "").strip().lower()
    if not access_raw:
        access_raw = tags.get("toilets:access", "").strip().lower()

    if access_raw in ("yes", "public", "permissive"):
        if fee == "yes":
            return True, "paid"
        return True, "public"
    if access_raw == "customers":
        return False, "customers"
    if access_raw in ("private", "no", "staff", "residents", "students", "members"):
        return False, "private"

    # Infer default from category when access tag is omitted
    if category in ("CAFE_RESTAURANT", "HOTEL"):
        return False, "customers"
    if category in ("PUBLIC_WC", "MALL", "TRANSIT", "PUBLIC_BUILDING", "PARK", "FUEL_STATION"):
        if fee == "yes":
            return True, "paid"
        return True, "public"
    return True, "unknown"


def normalize_changing_table(tags: Dict[str, str]) -> bool:
    ct = tags.get("changing_table", "").strip().lower()
    dp = tags.get("diaper", "").strip().lower()
    return ct in ("yes", "limited") or dp in ("yes", "1")


def parse_element(element: Dict[str, Any], city: str) -> Optional[Dict[str, Any]]:
    elem_type = element.get("type")
    elem_id = element.get("id")
    if not elem_type or elem_id is None:
        return None

    if elem_type == "node":
        lat = element.get("lat")
        lon = element.get("lon")
    else:
        center = element.get("center") or {}
        lat = center.get("lat")
        lon = center.get("lon")

    if lat is None or lon is None:
        return None

    tags: Dict[str, str] = element.get("tags") or {}
    category = detect_category(tags)
    fee = normalize_fee(tags, category)
    is_public, access_type = classify_access(tags, category, fee)
    name = (
        tags.get("name:tr")
        or tags.get("name")
        or tags.get("brand")
        or tags.get("operator")
        or category_default_name(category)
    ).strip()

    return {
        "id": f"{elem_type}_{elem_id}",
        "city": city,
        "province": city,
        "name": name,
        "category": category,
        "lat": round(float(lat), 6),
        "lon": round(float(lon), 6),
        "isPublic": is_public,
        "access_type": access_type,
        "fee": fee,
        "wheelchair": normalize_wheelchair(tags),
        "changing_table": normalize_changing_table(tags),
        "opening_hours": (tags.get("opening_hours") or "").strip(),
    }


def fetch_city_area(city: str) -> List[Dict[str, Any]]:
    query = build_area_query(city)
    payload = urllib.parse.urlencode({"data": query}).encode("utf-8")

    last_error = "Bilinmeyen hata"
    mirror_count = len(OVERPASS_ENDPOINTS)

    for attempt in range(MAX_RETRIES_PER_CITY):
        endpoint = OVERPASS_ENDPOINTS[attempt % mirror_count]
        host = urllib.parse.urlparse(endpoint).netloc
        req = urllib.request.Request(
            url=endpoint,
            data=payload,
            headers={
                "User-Agent": USER_AGENT,
                "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
                "Accept": "application/json",
            },
            method="POST",
        )
        try:
            print(f"  [{city}] Deneme {attempt + 1}/{MAX_RETRIES_PER_CITY} -> {host} ...")
            with urllib.request.urlopen(req, timeout=REQUEST_TIMEOUT_SECONDS) as resp:
                raw_body = resp.read().decode("utf-8")
                if raw_body.lstrip().startswith("<"):
                    raise ValueError(f"Sunucu XML hata sayfası döndürdü ({host})")
                data = json.loads(raw_body)
                elements = data.get("elements") or []
                print(f"  [{city}] OK ({len(elements)} ham kayıt) <- {host}")
                return elements
        except urllib.error.HTTPError as err:
            last_error = f"HTTP {err.code} ({err.reason})"
            if err.code in RETRYABLE_HTTP_CODES and attempt < MAX_RETRIES_PER_CITY - 1:
                wait_sec = RETRY_BACKOFF_SECONDS[min(attempt, len(RETRY_BACKOFF_SECONDS) - 1)]
                print(f"  [{city}] {last_error}. {wait_sec:.0f}s bekleniyor...")
                time.sleep(wait_sec)
                continue
        except (urllib.error.URLError, TimeoutError, ValueError, json.JSONDecodeError) as err:
            last_error = f"Ağ/Timeout/Format hatası: {err}"
            if attempt < MAX_RETRIES_PER_CITY - 1:
                wait_sec = RETRY_BACKOFF_SECONDS[min(attempt, len(RETRY_BACKOFF_SECONDS) - 1)]
                print(f"  [{city}] {last_error}. {wait_sec:.0f}s bekleniyor...")
                time.sleep(wait_sec)
                continue

    print(f"  [{city}] ATLANDI -> {last_error}", file=sys.stderr)
    return []


def write_output_atomic(output_path: Path, deduped: Dict[str, Dict[str, Any]], use_gzip: bool = False) -> float:
    output_path.parent.mkdir(parents=True, exist_ok=True)
    records = list(deduped.values())
    payload = json.dumps(records, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    if use_gzip:
        tmp_path = output_path.with_name(output_path.name + ".tmp")
        with gzip.open(tmp_path, "wb", compresslevel=9) as fh:
            fh.write(payload)
        tmp_path.replace(output_path)
    else:
        tmp_path = output_path.with_suffix(".json.tmp")
        with tmp_path.open("wb") as fh:
            fh.write(payload)
        tmp_path.replace(output_path)
    return output_path.stat().st_size / 1024.0


def load_existing_records(path: Path) -> Dict[str, Dict[str, Any]]:
    deduped: Dict[str, Dict[str, Any]] = {}
    if not path.exists():
        return deduped
    try:
        if path.suffix == ".gz":
            with gzip.open(path, "rt", encoding="utf-8") as fh:
                existing = json.load(fh)
        else:
            existing = json.loads(path.read_text(encoding="utf-8"))
        if isinstance(existing, list):
            for item in existing:
                if isinstance(item, dict) and item.get("id"):
                    deduped[item["id"]] = item
    except Exception as err:
        print(f"Mevcut dosya okunamadı ({path}), sıfırdan başlanıyor: {err}\n", flush=True)
    return deduped


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Fetch ALL public & non-public toilets & POI data across Turkey's 81 provinces."
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=DEFAULT_OUTPUT_PATH,
        help=f"Output JSON/JSON.GZ path (default: {DEFAULT_OUTPUT_PATH})",
    )
    parser.add_argument(
        "--gzip",
        action="store_true",
        help="Write GZIP-compressed JSON (.json.gz) for compact APK/AAB bundling.",
    )
    parser.add_argument(
        "--delay",
        type=float,
        default=CITY_DELAY_SECONDS,
        help="Delay in seconds between cities (minimum 1.0s).",
    )
    parser.add_argument(
        "--top10-only",
        action="store_true",
        help="Fetch only Turkey's 10 largest provinces.",
    )
    parser.add_argument(
        "--remaining71",
        action="store_true",
        help="Fetch the remaining 71 provinces (combine with --merge-existing).",
    )
    parser.add_argument(
        "--all-turkey",
        action="store_true",
        help="Fetch ALL 81 provinces of Turkey.",
    )
    parser.add_argument(
        "--merge-existing",
        action="store_true",
        help="Merge with existing records already in output file.",
    )
    args = parser.parse_args()

    if args.all_turkey:
        cities = ALL_81_PROVINCES
    elif args.remaining71:
        cities = REMAINING_71_PROVINCES
    elif args.top10_only:
        cities = TOP_10_CITIES
    else:
        cities = TOP_10_CITIES + EXTRA_CITIES

    delay_seconds = max(1.0, args.delay)
    use_gzip = args.gzip or args.output.suffix == ".gz"
    output_path: Path = args.output
    if use_gzip and output_path.suffix != ".gz":
        output_path = output_path.with_name(output_path.name + ".gz")

    deduped: Dict[str, Dict[str, Any]] = {}
    if args.merge_existing:
        deduped = load_existing_records(output_path)
        if not deduped and DEFAULT_OUTPUT_PATH.exists() and output_path != DEFAULT_OUTPUT_PATH:
            deduped = load_existing_records(DEFAULT_OUTPUT_PATH)
        if deduped:
            print(f"Mevcut dosyadan {len(deduped)} kayıt yüklendi.\n", flush=True)

    print(f"WCBul Tüm Türkiye (Açık + Kapalı/Müşteriye Özel) Veri Toplama ({len(cities)} il)...", flush=True)
    print(f"Çıktı: {output_path} | GZIP: {use_gzip} | Bekleme: {delay_seconds:.1f}s\n", flush=True)

    zero_cities: List[str] = []
    for idx, city in enumerate(cities):
        elements = fetch_city_area(city)
        if not elements and city in PROVINCE_NAME_ALIASES:
            for alias in PROVINCE_NAME_ALIASES[city]:
                print(f"  [{city}] Alternatif OSM adı deneniyor: '{alias}'...", flush=True)
                elements = fetch_city_area(alias)
                if elements:
                    break
        if not elements:
            zero_cities.append(city)

        added = 0
        for element in elements:
            record = parse_element(element, city)
            if record is None:
                continue
            osm_id = record["id"]
            if osm_id not in deduped:
                deduped[osm_id] = record
                added += 1
            else:
                # Refresh existing record with newer access/public/changing_table fields
                old = deduped[osm_id]
                if "isPublic" not in old or (not old.get("opening_hours") and record.get("opening_hours")):
                    deduped[osm_id] = record
        print(f"  [{idx + 1}/{len(cities)} {city}] +{added} yeni benzersiz kayıt (toplam: {len(deduped)})\n", flush=True)

        if (idx + 1) % 5 == 0:
            kb = write_output_atomic(output_path, deduped, use_gzip=use_gzip)
            print(f"  >> Ara kayıt yapıldı: {len(deduped)} kayıt ({kb:.1f} KB)\n", flush=True)

        if idx < len(cities) - 1:
            time.sleep(delay_seconds)

    size_kb = write_output_atomic(output_path, deduped, use_gzip=use_gzip)
    public_cnt = sum(1 for r in deduped.values() if r.get("isPublic", True))
    private_cnt = len(deduped) - public_cnt
    print(
        f"Tamamlandı! {len(deduped)} nokta ({public_cnt} açık, {private_cnt} kapalı/müşteriye özel) "
        f"-> {output_path} ({size_kb:.1f} KB)",
        flush=True,
    )
    if zero_cities:
        print(f"UYARI - 0 kayıt dönen iller ({len(zero_cities)}): {', '.join(zero_cities)}", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
