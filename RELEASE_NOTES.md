# WCBul v552.0 — Release Notes / Sürüm Notları

**Version:** `552.0` (`versionCode 552`)  
**Application ID:** `com.aistudio.wcbul.krtpmx`  
**SDK Targets:** `compileSdk 37` / `targetSdk 37` / `minSdk 24`  
**Platform:** Android (Kotlin / Jetpack Compose + Room v5 SQLite)

---

## Türkçe (Google Play Console — `tr-TR`)

**552.0 Kapalı Test Sürümü Yenilikleri**
- **81 İl, 76.280+ Çevrimdışı Nokta:** Türkiye'nin tamamındaki halka açık, müşteriye özel ve ücretli tuvaletler tek paketle (`wcbul_data.json.gz`, ~1,86 MB) internet olmadan kullanılabilir.
- **Sadeleştirilmiş Çevrimdışı Veriler Paneli:** Tek bir **Çevrimdışı Veriler** kartı, ilerleme çubuğu, tek dokunuşla güncelleme/durdurma, güvenli **Varsayılana Sıfırla** akışı ve varsayılan kapalı **Gelişmiş Veri Araçları** bölümü eklendi.
- **Erişim Türüne Göre Filtreleme & Harita Performansı:** Tümü / Halka Açık / Halka Kapalı-Müşteriye Özel filtre çipleri, pin renk ayrımı, kümeleme ve Room v5 (`MIGRATION_4_5`) altyapısı.
- **Koyu Tema & Release Koruması:** Yüksek kontrastlı butonlar, net işlem durumu mesajları ve R8/ProGuard (`isMinifyEnabled = true`) koruması aktif edildi.

---

## English (Google Play Console — `en-US`)

**What's New in 552.0 (Closed Testing)**
- **81 Provinces, 76,280+ Offline Locations:** Pre-bundled Turkey-wide public, customer-only, and paid restroom dataset (`wcbul_data.json.gz`, ~1.86 MB) ready offline on first launch.
- **Simplified Offline Data Panel:** Consolidates offline status into a single **Offline Data** card with inline progress/cancel controls, safe **Reset to Default**, and a collapsible **Advanced Data Tools** accordion.
- **Access Filtering & Smooth Map:** Public / Private / Customer-Only filter chips, distinct marker styling, clustering, and Room v5 (`MIGRATION_4_5`) performance upgrades.
- **Dark Theme & R8 Hardening:** Improved disabled-button contrast, clearer active-sync status messages, and release minification (`isMinifyEnabled = true`) with `@Keep` / ProGuard rules.

---

## Google Play Closed Testing Checklist
- `applicationId`: `com.aistudio.wcbul.krtpmx`
- `versionCode`: `552` / `versionName`: `552.0`
- `targetSdk` / `compileSdk`: `37` (exceeds API 36 / Android 16 requirement)
- Bundled offline dataset: `app/src/main/assets/data/wcbul_data.json.gz` (**1,945,283 bytes / ~1.86 MB**; DEFLATE-packed inside `.aab` as `base/assets/data/wcbul_data.json` at **2,042,425 bytes / ~1.95 MB**)
- Build signed AAB locally on MacBook:
  ```bash
  read -s -p "Store sifresi: " STORE_PASSWORD && echo && read -s -p "Key sifresi: " KEY_PASSWORD && echo && KEYSTORE_PATH="$HOME/keys/my-upload-key.jks" STORE_PASSWORD="$STORE_PASSWORD" KEY_ALIAS="upload" KEY_PASSWORD="$KEY_PASSWORD" ./gradlew bundleRelease && unset STORE_PASSWORD KEY_PASSWORD
  ```
