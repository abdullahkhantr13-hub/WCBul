package com.example.data.model

import androidx.annotation.Keep
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Keep
enum class FeeStatus {
    FREE,
    PAID,
    UNKNOWN
}

@Keep
enum class WheelchairStatus {
    YES,
    LIMITED,
    NO,
    UNKNOWN
}

enum class DistanceUnit {
    METRIC,
    IMPERIAL
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Keep
enum class AccessScope(val labelTr: String) {
    ALL("Tümü"),
    PUBLIC_ONLY("Halka Açık"),
    PRIVATE_OR_CUSTOMERS("Halka Kapalı / Müşteriye Özel")
}

@Keep
enum class ToiletCategory(
    val labelTr: String,
    val osmPrimaryTag: Pair<String, String>
) {
    PUBLIC_WC("Halka Açık WC", "amenity" to "toilets"),
    MALL("AVM", "shop" to "mall"),
    FUEL_STATION("Petrol İstasyonu", "amenity" to "fuel"),
    PUBLIC_BUILDING("Kamu Binası", "amenity" to "public_building"),
    TRANSIT("Ulaşım / İstasyon", "railway" to "station"),
    CAFE_RESTAURANT("Kafe / Restoran", "amenity" to "cafe"),
    HOTEL("Otel / Konaklama", "tourism" to "hotel"),
    PARK("Park / Mesire", "leisure" to "park"),
    USER_ADDED("Topluluk Ekledi", "amenity" to "toilets")
}

enum class SubmissionStatus(val labelTr: String) {
    PENDING("Onay Bekliyor"),
    APPROVED("Onaylandı"),
    REJECTED("Reddedildi"),
    SENT_TO_OSM("OSM'e Gönderildi")
}

@Keep
data class ToiletPlace(
    val osmId: String,
    val osmType: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val feeStatus: FeeStatus,
    val chargeText: String?,
    val wheelchair: WheelchairStatus,
    val changingTable: Boolean,
    val isUnisex: Boolean,
    val isOpen247: Boolean,
    val openingHours: String?,
    val hasBidet: Boolean,
    val hasDrinkingWater: Boolean,
    val access: String?,
    val isPublic: Boolean = true,
    val accessType: String = "unknown",
    val province: String? = null,
    val operatorName: String?,
    val level: String?,
    val indoor: Boolean,
    val description: String?,
    val category: ToiletCategory = ToiletCategory.PUBLIC_WC,
    val photoUri: String? = null,
    val isSaved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val distanceMeters: Double = 0.0,
    val averageRating: Double? = null,
    val reviewCount: Int = 0
) {
    val osmUrl: String
        get() = if (osmType == "user") {
            "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=18/$latitude/$longitude"
        } else {
            "https://www.openstreetmap.org/$osmType/${osmId.substringAfter("_")}"
        }

    val osmNoteUrl: String
        get() = "https://www.openstreetmap.org/note/new#map=18/$latitude/$longitude&layers=N"

    val walkingMinutes: Int
        get() = (distanceMeters / 80.0).roundToInt().coerceAtLeast(1)

    val formattedCoords: String
        get() = String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude)
}

data class UserSubmission(
    val id: Long = 0L,
    val name: String,
    val category: ToiletCategory,
    val latitude: Double,
    val longitude: Double,
    val photoUri: String?,
    val feeStatus: FeeStatus,
    val chargeText: String?,
    val wheelchair: WheelchairStatus,
    val changingTable: Boolean,
    val isOpen247: Boolean,
    val hasBidet: Boolean,
    val notes: String,
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val osmChangesetId: String? = null,
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
) {
    val osmEditUrl: String
        get() = "https://www.openstreetmap.org/edit?editor=id#map=19/$latitude/$longitude"

    val osmNoteUrl: String
        get() = "https://www.openstreetmap.org/note/new#map=18/$latitude/$longitude&layers=N"
}

data class ToiletReview(
    val id: Long = 0L,
    val osmId: String,
    val authorName: String,
    val rating: Int,
    val cleanlinessRating: Int,
    val comment: String,
    val tags: List<String>,
    val createdAt: Long
)

data class ReviewSummary(
    val osmId: String,
    val averageRating: Double,
    val reviewCount: Int
)

enum class SortOption {
    NEAREST,
    TOP_RATED
}

val ReviewQuickTags = listOf(
    "Temiz",
    "Sabun Var",
    "Kağıt Var",
    "Sıra Yok",
    "Işıklandırma İyi",
    "Engelli Uygun",
    "Koku Var",
    "Bakımsız"
)

data class PlaceSuggestion(
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

data class CityPreset(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

data class BulkRegion(
    val name: String,
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double
)

data class BulkSyncProgress(
    val isRunning: Boolean = false,
    val currentRegion: String = "",
    val completedRegions: Int = 0,
    val totalRegions: Int = BulkImportRegions.size,
    val fetchedThisSession: Int = 0,
    val totalStoredCount: Int = 0,
    val targetCount: Int = 12500,
    val lastMessage: String? = null
)

data class BundledImportProgress(
    val isRunning: Boolean = false,
    val importedCount: Int = 0,
    val statusMessage: String? = null
)

data class OfflineExportState(
    val isRunning: Boolean = false,
    val savedCount: Int = 0,
    val fileSizeKb: Long = 0L,
    val lastSavedAt: Long? = null,
    val statusMessage: String? = null
)

val Remaining71Provinces: List<String> = listOf(
    "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ardahan", "Artvin",
    "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik", "Bingöl",
    "Bitlis", "Bolu", "Burdur", "Çanakkale", "Çankırı", "Çorum", "Denizli",
    "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
    "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Iğdır", "Isparta", "Kahramanmaraş",
    "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kırıkkale", "Kırklareli",
    "Kırşehir", "Kilis", "Kütahya", "Malatya", "Manisa", "Mardin", "Mersin",
    "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye", "Rize", "Sakarya",
    "Samsun", "Siirt", "Sinop", "Sivas", "Şırnak", "Tekirdağ", "Tokat", "Trabzon",
    "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak"
)

val BulkImportRegions = listOf(
    BulkRegion("İstanbul", 40.80, 28.55, 41.25, 29.45),
    BulkRegion("Ankara", 39.75, 32.55, 40.10, 33.10),
    BulkRegion("İzmir", 38.25, 26.85, 38.62, 27.38),
    BulkRegion("Bursa", 40.10, 28.82, 40.32, 29.28),
    BulkRegion("Antalya", 36.76, 30.50, 37.02, 30.92),
    BulkRegion("Adana", 36.90, 35.15, 37.12, 35.50),
    BulkRegion("Konya", 37.75, 32.35, 38.05, 32.68),
    BulkRegion("Şanlıurfa", 37.08, 38.68, 37.28, 38.92),
    BulkRegion("Gaziantep", 36.98, 37.25, 37.18, 37.52),
    BulkRegion("Kocaeli", 40.70, 29.32, 40.86, 30.10),
    BulkRegion("Mersin", 36.72, 34.45, 36.90, 34.80),
    BulkRegion("Diyarbakır", 37.84, 40.10, 38.02, 40.35),
    BulkRegion("Hatay", 36.12, 36.05, 36.70, 36.32),
    BulkRegion("Manisa", 38.56, 27.34, 38.68, 27.52),
    BulkRegion("Kayseri", 38.66, 35.34, 38.82, 35.62),
    BulkRegion("Samsun", 41.20, 36.22, 41.38, 36.48)
)

val WorldwideCityPresets = listOf(
    CityPreset("İstanbul (Taksim)", "Türkiye", 41.0369, 28.9850),
    CityPreset("İstanbul (Kadıköy)", "Türkiye", 40.9903, 29.0292),
    CityPreset("Ankara (Kızılay)", "Türkiye", 39.9208, 32.8541),
    CityPreset("İzmir (Konak)", "Türkiye", 38.4189, 27.1287),
    CityPreset("Antalya (Kaleiçi)", "Türkiye", 36.8841, 30.7056),
    CityPreset("Bursa (Osmangazi)", "Türkiye", 40.1885, 29.0610),
    CityPreset("Londra", "Birleşik Krallık", 51.5074, -0.1278),
    CityPreset("Paris", "Fransa", 48.8566, 2.3522),
    CityPreset("Berlin", "Almanya", 52.5200, 13.4050),
    CityPreset("Roma", "İtalya", 41.9028, 12.4964),
    CityPreset("Tokyo", "Japonya", 35.6762, 139.6503),
    CityPreset("Amsterdam", "Hollanda", 52.3676, 4.9041),
    CityPreset("New York", "ABD", 40.7580, -73.9855)
)

data class FilterOptions(
    val freeOnly: Boolean = false,
    val accessibleOnly: Boolean = false,
    val babyChangeOnly: Boolean = false,
    val open247Only: Boolean = false,
    val bidetOnly: Boolean = false,
    val unisexOnly: Boolean = false,
    val categoryFilter: ToiletCategory? = null,
    val accessScope: AccessScope = AccessScope.ALL,
    val radiusMeters: Int = 1500
) {
    val activeChipCount: Int
        get() = listOf(
            freeOnly,
            accessibleOnly,
            babyChangeOnly,
            open247Only,
            bidetOnly,
            unisexOnly,
            categoryFilter != null,
            accessScope != AccessScope.ALL
        ).count { it }
}

fun calculateDistanceMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val earthRadiusMeters = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusMeters * c
}

fun formatDistance(meters: Double, unit: DistanceUnit): String {
    return when (unit) {
        DistanceUnit.METRIC -> {
            if (meters < 1000) {
                "${meters.roundToInt()} m"
            } else {
                String.format(java.util.Locale.getDefault(), "%.1f km", meters / 1000.0)
            }
        }
        DistanceUnit.IMPERIAL -> {
            val feet = meters * 3.28084
            if (feet < 1000) {
                "${feet.roundToInt()} ft"
            } else {
                val miles = meters / 1609.344
                String.format(java.util.Locale.getDefault(), "%.1f mi", miles)
            }
        }
    }
}

fun matchesFilters(place: ToiletPlace, filters: FilterOptions): Boolean {
    when (filters.accessScope) {
        AccessScope.PUBLIC_ONLY -> if (!place.isPublic) return false
        AccessScope.PRIVATE_OR_CUSTOMERS -> if (place.isPublic) return false
        AccessScope.ALL -> Unit
    }
    if (filters.categoryFilter != null && place.category != filters.categoryFilter) return false
    if (filters.freeOnly && place.feeStatus != FeeStatus.FREE) return false
    if (filters.accessibleOnly && place.wheelchair != WheelchairStatus.YES) return false
    if (filters.babyChangeOnly && !place.changingTable) return false
    if (filters.open247Only && !place.isOpen247) return false
    if (filters.bidetOnly && !place.hasBidet) return false
    if (filters.unisexOnly && !place.isUnisex) return false
    return true
}
