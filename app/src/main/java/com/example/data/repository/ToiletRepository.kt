package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.room.withTransaction
import com.example.data.local.ToiletDao
import com.example.data.local.ToiletEntity
import com.example.data.local.ToiletReviewDao
import com.example.data.local.ToiletReviewEntity
import com.example.data.local.UserSubmissionDao
import com.example.data.local.UserSubmissionEntity
import com.example.data.local.WcBulDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AccessScope
import com.example.data.model.BulkImportRegions
import com.example.data.model.BulkSyncProgress
import com.example.data.model.BundledImportProgress
import com.example.data.model.FeeStatus
import com.example.data.model.OfflineExportState
import com.example.data.model.PlaceSuggestion
import com.example.data.model.Remaining71Provinces
import com.example.data.model.ReviewSummary
import com.example.data.model.SubmissionStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.data.model.ToiletReview
import com.example.data.model.UserSubmission
import com.example.data.model.WheelchairStatus
import com.example.data.model.WorldwideCityPresets
import com.example.data.model.calculateDistanceMeters
import com.example.data.remote.NominatimApiService
import com.example.data.remote.OsmNetworkClient
import com.example.data.remote.OverpassApiService
import com.example.data.remote.OverpassElement
import com.example.data.remote.OverpassQueryException
import com.example.data.remote.OverpassResponse
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.BufferedInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.zip.GZIPInputStream
import javax.net.ssl.SSLException
import kotlin.math.cos

data class ToiletFetchResult(
    val places: List<ToiletPlace>,
    val isFromOfflineCache: Boolean
)

class ToiletRepository(
    private val toiletDao: ToiletDao,
    private val reviewDao: ToiletReviewDao,
    private val submissionDao: UserSubmissionDao,
    private val appContext: Context,
    private val overpassApi: OverpassApiService = OsmNetworkClient.overpassApi,
    private val nominatimApi: NominatimApiService = OsmNetworkClient.nominatimApi,
    private val database: WcBulDatabase? = null
) {
    val savedToilets: Flow<List<ToiletPlace>> = toiletDao.observeSavedToilets()
        .map { list -> list.map { it.toDomain() } }

    val cachedCount: Flow<Int> = toiletDao.observeCachedCount()

    val provinceCount: Flow<Int> = toiletDao.observeProvinceCount()

    val reviewSummaries: Flow<Map<String, ReviewSummary>> = reviewDao.observeAllSummaries()
        .map { rows -> rows.associate { it.osmId to it.toDomain() } }

    val allSubmissions: Flow<List<UserSubmission>> = submissionDao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    val pendingSubmissionCount: Flow<Int> = submissionDao.observePendingCount()

    fun observeReviewsForToilet(osmId: String): Flow<List<ToiletReview>> {
        return reviewDao.observeReviewsForToilet(osmId)
            .map { entities -> entities.map { it.toDomain() } }
    }

    suspend fun saveReview(
        osmId: String,
        authorName: String,
        rating: Int,
        cleanlinessRating: Int,
        comment: String,
        tags: List<String>,
        editingReviewId: Long? = null
    ) {
        val cleanAuthor = authorName.trim().ifEmpty { "Anonim" }.take(40)
        val safeRating = rating.coerceIn(1, 5)
        val safeCleanliness = cleanlinessRating.coerceIn(1, 5)
        val cleanComment = comment.trim().take(500)
        val joinedTags = tags.joinToString(",")

        if (editingReviewId != null && editingReviewId > 0L) {
            reviewDao.updateReview(
                id = editingReviewId,
                authorName = cleanAuthor,
                rating = safeRating,
                cleanlinessRating = safeCleanliness,
                comment = cleanComment,
                tags = joinedTags
            )
        } else {
            reviewDao.insertReview(
                ToiletReviewEntity(
                    osmId = osmId,
                    authorName = cleanAuthor,
                    rating = safeRating,
                    cleanlinessRating = safeCleanliness,
                    comment = cleanComment,
                    tags = joinedTags,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteReview(reviewId: Long) {
        reviewDao.deleteReviewById(reviewId)
    }

    suspend fun persistPickedPhoto(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, "toilet_photos").apply { mkdirs() }
            val dest = File(dir, "wc_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            sourceUri.toString()
        }
    }

    suspend fun submitNewToilet(
        name: String,
        category: ToiletCategory,
        latitude: Double,
        longitude: Double,
        photoUri: String?,
        feeStatus: FeeStatus,
        chargeText: String?,
        wheelchair: WheelchairStatus,
        changingTable: Boolean,
        isOpen247: Boolean,
        hasBidet: Boolean,
        notes: String
    ): Long {
        return submissionDao.insert(
            UserSubmissionEntity(
                name = name.trim(),
                category = category.name,
                latitude = latitude,
                longitude = longitude,
                photoUri = photoUri,
                feeStatus = feeStatus.name,
                chargeText = chargeText?.trim()?.takeIf { it.isNotBlank() },
                wheelchair = wheelchair.name,
                changingTable = changingTable,
                isOpen247 = isOpen247,
                hasBidet = hasBidet,
                notes = notes.trim(),
                status = SubmissionStatus.PENDING.name,
                osmChangesetId = null,
                submittedAt = System.currentTimeMillis(),
                reviewedAt = null
            )
        )
    }

    suspend fun approveSubmission(submission: UserSubmission) {
        val now = System.currentTimeMillis()
        submissionDao.updateStatus(submission.id, SubmissionStatus.APPROVED.name, now)
        val approvedPlace = ToiletPlace(
            osmId = "user_${submission.id}",
            osmType = "user",
            name = submission.name,
            latitude = submission.latitude,
            longitude = submission.longitude,
            feeStatus = submission.feeStatus,
            chargeText = submission.chargeText,
            wheelchair = submission.wheelchair,
            changingTable = submission.changingTable,
            isUnisex = false,
            isOpen247 = submission.isOpen247,
            openingHours = if (submission.isOpen247) "24/7" else null,
            hasBidet = submission.hasBidet,
            hasDrinkingWater = false,
            access = "public",
            operatorName = "WCBul Topluluk",
            level = null,
            indoor = submission.category == ToiletCategory.MALL ||
                submission.category == ToiletCategory.PUBLIC_BUILDING,
            description = submission.notes.takeIf { it.isNotBlank() },
            category = submission.category,
            photoUri = submission.photoUri,
            isSaved = false,
            updatedAt = now
        )
        toiletDao.upsert(approvedPlace.toEntity())
    }

    suspend fun rejectSubmission(submissionId: Long) {
        submissionDao.updateStatus(
            submissionId,
            SubmissionStatus.REJECTED.name,
            System.currentTimeMillis()
        )
    }

    suspend fun deleteSubmission(submissionId: Long) {
        submissionDao.deleteById(submissionId)
    }

    suspend fun sendSubmissionToOsm(
        submission: UserSubmission,
        bearerToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val result = OsmNetworkClient.uploadNodeToOsm(submission, bearerToken)
        result.onSuccess { changesetInfo ->
            submissionDao.markSentToOsm(
                id = submission.id,
                status = SubmissionStatus.SENT_TO_OSM.name,
                changesetId = changesetInfo,
                reviewedAt = System.currentTimeMillis()
            )
            // Ensure approved record is also visible on map
            approveSubmissionKeepSent(submission)
        }
        result
    }

    private suspend fun approveSubmissionKeepSent(submission: UserSubmission) {
        val now = System.currentTimeMillis()
        toiletDao.upsert(
            ToiletPlace(
                osmId = "user_${submission.id}",
                osmType = "user",
                name = submission.name,
                latitude = submission.latitude,
                longitude = submission.longitude,
                feeStatus = submission.feeStatus,
                chargeText = submission.chargeText,
                wheelchair = submission.wheelchair,
                changingTable = submission.changingTable,
                isUnisex = false,
                isOpen247 = submission.isOpen247,
                openingHours = if (submission.isOpen247) "24/7" else null,
                hasBidet = submission.hasBidet,
                hasDrinkingWater = false,
                access = "public",
                operatorName = "OpenStreetMap / WCBul",
                level = null,
                indoor = submission.category == ToiletCategory.MALL ||
                    submission.category == ToiletCategory.PUBLIC_BUILDING,
                description = submission.notes.takeIf { it.isNotBlank() },
                category = submission.category,
                photoUri = submission.photoUri,
                isSaved = false,
                updatedAt = now
            ).toEntity()
        )
    }

    suspend fun fetchNearbyToilets(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<ToiletFetchResult> {
        val safeRadius = radiusMeters.coerceIn(300, 10000)

        // Fast-path for airplane mode / offline: read Room immediately without waiting for Overpass retries.
        if (!isNetworkAvailable()) {
            val cached = loadFromCache(latitude, longitude, safeRadius)
            return if (cached.isNotEmpty()) {
                Result.success(ToiletFetchResult(places = cached, isFromOfflineCache = true))
            } else {
                Result.failure(OverpassQueryException("Çevrimdışı mod — yerel önbellekte bu alan için kayıt yok"))
            }
        }

        val overpassQuery = buildExpandedRadiusQuery(latitude, longitude, safeRadius)

        return try {
            val response = queryWithMirrorFallback(overpassQuery)
            val savedIds = toiletDao.getSavedIds().toSet()
            val mappedOsm = response.elements
                .mapNotNull { mapElementToToilet(it, latitude, longitude, savedIds) }
                .distinctBy { it.osmId }

            val userPlaces = toiletDao.getApprovedUserToilets().map { entity ->
                val dist = calculateDistanceMeters(latitude, longitude, entity.latitude, entity.longitude)
                entity.toDomain().copy(distanceMeters = dist)
            }.filter { it.distanceMeters <= safeRadius * 2.0 }

            val combined = (userPlaces + mappedOsm)
                .distinctBy { it.osmId }
                .sortedBy { it.distanceMeters }

            if (mappedOsm.isNotEmpty()) {
                toiletDao.upsertAll(mappedOsm.map { it.toEntity() })
            }

            Result.success(ToiletFetchResult(places = combined, isFromOfflineCache = false))
        } catch (e: CancellationException) {
            throw e
        } catch (networkError: Exception) {
            val cached = loadFromCache(latitude, longitude, safeRadius)
            if (cached.isNotEmpty()) {
                Result.success(ToiletFetchResult(places = cached, isFromOfflineCache = true))
            } else {
                Result.failure(networkError)
            }
        }
    }

    suspend fun loadInBounds(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        originLat: Double,
        originLon: Double,
        accessScope: AccessScope = AccessScope.ALL,
        limit: Int = 1800
    ): List<ToiletPlace> = withContext(Dispatchers.IO) {
        val publicFlag = when (accessScope) {
            AccessScope.ALL -> null
            AccessScope.PUBLIC_ONLY -> 1
            AccessScope.PRIVATE_OR_CUSTOMERS -> 0
        }
        toiletDao.getInBoundsFiltered(
            minLat = minLat,
            maxLat = maxLat,
            minLon = minLon,
            maxLon = maxLon,
            isPublicFilter = publicFlag,
            limit = limit
        )
            .map { entity ->
                val distance = calculateDistanceMeters(originLat, originLon, entity.latitude, entity.longitude)
                entity.toDomain().copy(distanceMeters = distance)
            }
            .sortedBy { it.distanceMeters }
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Streams bundled `app/src/main/assets/data/wcbul_data.json.gz` (with `.json` fallback)
     * into Room using low-memory batch inserts (1000 records per transaction). Preserves saved
     * bookmarks and approved community submissions even when [resetExisting] is true.
     */
    suspend fun importBundledDataset(
        resetExisting: Boolean = false,
        onProgress: (BundledImportProgress) -> Unit = {}
    ): Result<Int> = withContext(Dispatchers.IO) {
        onProgress(
            BundledImportProgress(
                isRunning = true,
                importedCount = 0,
                statusMessage = if (resetExisting) "Yerel önbellek sıfırlanıyor…" else "Yerel veri paketi okunuyor…"
            )
        )
        try {
            val now = System.currentTimeMillis()
            val importBlock: suspend () -> Int = {
                val savedIds = toiletDao.getSavedIds().toSet()
                val batch = ArrayList<ToiletEntity>(IMPORT_BATCH_SIZE)
                var totalImported = 0
                var clearedForReset = false

                openBundledDatasetStream().use { stream ->
                    JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                            throw IllegalStateException(
                                "Geçersiz JSON formatı: dizi bekleniyordu ($BUNDLED_DATA_GZIP_ASSET_PATH / $BUNDLED_DATA_ASSET_PATH)"
                            )
                        }
                        reader.beginArray()
                        while (reader.hasNext()) {
                            currentCoroutineContext().ensureActive()
                            val entity = readBundledToiletObject(reader, savedIds, now)
                            if (entity != null) {
                                batch.add(entity)
                                totalImported++
                                if (batch.size >= IMPORT_BATCH_SIZE) {
                                    if (resetExisting && !clearedForReset) {
                                        toiletDao.clearNonSavedCache()
                                        clearedForReset = true
                                    }
                                    toiletDao.upsertAll(batch)
                                    batch.clear()
                                    onProgress(
                                        BundledImportProgress(
                                            isRunning = true,
                                            importedCount = totalImported,
                                            statusMessage = "$totalImported nokta yerel veritabanına aktarıldı…"
                                        )
                                    )
                                }
                            }
                        }
                        reader.endArray()
                    }
                }

                if (batch.isNotEmpty()) {
                    if (resetExisting && !clearedForReset) {
                        toiletDao.clearNonSavedCache()
                    }
                    toiletDao.upsertAll(batch)
                    batch.clear()
                }
                totalImported
            }

            val totalImported = if (database != null) {
                database.withTransaction { importBlock() }
            } else {
                importBlock()
            }

            val finalMsg = if (totalImported == 0) {
                "Yerel veri paketi henüz boş. Önce terminalde 'python3 scripts/fetch_wc.py' komutunu çalıştır."
            } else {
                "$totalImported nokta yerel paketten başarıyla içe aktarıldı."
            }
            onProgress(
                BundledImportProgress(
                    isRunning = false,
                    importedCount = totalImported,
                    statusMessage = finalMsg
                )
            )
            Result.success(totalImported)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FileNotFoundException) {
            val msg = "Veri dosyası bulunamadı ($BUNDLED_DATA_ASSET_PATH). 'python3 scripts/fetch_wc.py' çalıştır."
            onProgress(BundledImportProgress(isRunning = false, importedCount = 0, statusMessage = msg))
            Result.failure(FileNotFoundException(msg))
        } catch (e: Exception) {
            val msg = "Yerel veri aktarım hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
            onProgress(BundledImportProgress(isRunning = false, importedCount = 0, statusMessage = msg))
            Result.failure(e)
        }
    }

    suspend fun getTotalCachedCount(): Int = toiletDao.getTotalCachedCount()

    private fun openBundledDatasetStream(): InputStream {
        return try {
            GZIPInputStream(BufferedInputStream(appContext.assets.open(BUNDLED_DATA_GZIP_ASSET_PATH), 32 * 1024))
        } catch (_: FileNotFoundException) {
            BufferedInputStream(appContext.assets.open(BUNDLED_DATA_ASSET_PATH), 32 * 1024)
        }
    }

    private fun readBundledToiletObject(
        reader: JsonReader,
        savedIds: Set<String>,
        timestamp: Long
    ): ToiletEntity? {
        var id: String? = null
        var city: String? = null
        var province: String? = null
        var name: String? = null
        var categoryRaw: String? = null
        var lat: Double? = null
        var lon: Double? = null
        var feeRaw: String? = null
        var wheelchairRaw: String? = null
        var openingHours: String? = null
        var isPublicRaw: Boolean? = null
        var accessTypeRaw: String? = null
        var changingTableRaw: Boolean? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextStringOrNull()
                "city" -> city = reader.nextStringOrNull()
                "province" -> province = reader.nextStringOrNull()
                "name" -> name = reader.nextStringOrNull()
                "category" -> categoryRaw = reader.nextStringOrNull()
                "lat" -> lat = reader.nextDoubleOrNull()
                "lon" -> lon = reader.nextDoubleOrNull()
                "fee" -> feeRaw = reader.nextStringOrNull()
                "wheelchair" -> wheelchairRaw = reader.nextStringOrNull()
                "opening_hours" -> openingHours = reader.nextStringOrNull()
                "isPublic" -> isPublicRaw = reader.nextBooleanOrNull()
                "access_type" -> accessTypeRaw = reader.nextStringOrNull()
                "changing_table" -> changingTableRaw = reader.nextBooleanOrNull()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val osmId = id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val safeLat = lat?.takeIf { it.isFinite() && it in -90.0..90.0 } ?: return null
        val safeLon = lon?.takeIf { it.isFinite() && it in -180.0..180.0 } ?: return null
        val category = parseBundledCategory(categoryRaw)
        val osmType = osmId.substringBefore('_', "node")
        val feeStatus = when (feeRaw?.trim()?.lowercase(Locale.ROOT)) {
            "no", "free" -> FeeStatus.FREE
            "yes", "customers" -> FeeStatus.PAID
            else -> if (category == ToiletCategory.MALL || category == ToiletCategory.PUBLIC_BUILDING) {
                FeeStatus.FREE
            } else {
                FeeStatus.UNKNOWN
            }
        }
        val wheelchair = when (wheelchairRaw?.trim()?.lowercase(Locale.ROOT)) {
            "yes", "designated" -> WheelchairStatus.YES
            "limited" -> WheelchairStatus.LIMITED
            "no" -> WheelchairStatus.NO
            else -> WheelchairStatus.UNKNOWN
        }
        val accessTypeClean = accessTypeRaw?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
            ?: when (category) {
                ToiletCategory.CAFE_RESTAURANT, ToiletCategory.HOTEL -> "customers"
                else -> if (feeStatus == FeeStatus.PAID) "paid" else "public"
            }
        val isPublic = isPublicRaw ?: (accessTypeClean != "customers" && accessTypeClean != "private")
        val provinceClean = (province ?: city)?.trim()?.takeIf { it.isNotEmpty() }
        val hoursClean = openingHours?.trim()?.takeIf { it.isNotEmpty() }
        val isOpen247 = hoursClean?.replace(" ", "")?.equals("24/7", ignoreCase = true) == true ||
            (category == ToiletCategory.FUEL_STATION && hoursClean == null)

        return ToiletEntity(
            osmId = osmId,
            osmType = osmType,
            name = name?.trim()?.takeIf { it.isNotEmpty() } ?: category.labelTr,
            latitude = safeLat,
            longitude = safeLon,
            feeStatus = feeStatus.name,
            chargeText = null,
            wheelchair = wheelchair.name,
            changingTable = changingTableRaw ?: false,
            isUnisex = false,
            isOpen247 = isOpen247,
            openingHours = hoursClean,
            hasBidet = false,
            hasDrinkingWater = false,
            access = accessTypeClean,
            isPublic = isPublic,
            accessType = accessTypeClean,
            province = provinceClean,
            operatorName = provinceClean,
            level = null,
            indoor = category == ToiletCategory.MALL ||
                category == ToiletCategory.PUBLIC_BUILDING ||
                category == ToiletCategory.HOTEL ||
                category == ToiletCategory.CAFE_RESTAURANT,
            description = provinceClean?.let { "$it • Yerel veri paketi" },
            category = category.name,
            photoUri = null,
            isSaved = savedIds.contains(osmId),
            updatedAt = timestamp
        )
    }

    private fun parseBundledCategory(raw: String?): ToiletCategory {
        val value = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return ToiletCategory.entries.firstOrNull { it.name == value } ?: when (value) {
            "TOILETS", "WC", "PUBLIC_TOILET" -> ToiletCategory.PUBLIC_WC
            "AVM" -> ToiletCategory.MALL
            "FUEL", "GAS_STATION" -> ToiletCategory.FUEL_STATION
            "STATION", "BUS_STATION", "RAILWAY" -> ToiletCategory.TRANSIT
            "HOSPITAL", "TOWNHALL", "GOVERNMENT", "MUSEUM", "ATTRACTION" -> ToiletCategory.PUBLIC_BUILDING
            "CAFE", "RESTAURANT", "FAST_FOOD" -> ToiletCategory.CAFE_RESTAURANT
            "HOTEL", "HOSTEL" -> ToiletCategory.HOTEL
            else -> ToiletCategory.PUBLIC_WC
        }
    }

    private fun JsonReader.nextBooleanOrNull(): Boolean? {
        return when (peek()) {
            JsonToken.NULL -> {
                nextNull()
                null
            }
            JsonToken.BOOLEAN -> nextBoolean()
            JsonToken.STRING -> when (nextString().trim().lowercase(Locale.ROOT)) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> null
            }
            JsonToken.NUMBER -> nextInt() != 0
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return when (peek()) {
            JsonToken.NULL -> {
                nextNull()
                null
            }
            JsonToken.STRING -> nextString()
            JsonToken.NUMBER -> nextString()
            JsonToken.BOOLEAN -> nextBoolean().toString()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextDoubleOrNull(): Double? {
        return when (peek()) {
            JsonToken.NULL -> {
                nextNull()
                null
            }
            JsonToken.NUMBER -> nextDouble()
            JsonToken.STRING -> nextString().toDoubleOrNull()
            else -> {
                skipValue()
                null
            }
        }
    }

    /**
     * Fetches expanded OpenStreetMap datasets (public WC, malls, fuel stations,
     * public buildings, transit stations) region-by-region across 16 major Turkish cities
     * with User-Agent, 3 redundant Overpass mirrors, 3-attempt retry/backoff, and
     * 4-second inter-city delay. Reading Overpass requires NO API token.
     */
    suspend fun runBulkOsmImport(
        onProgress: (BulkSyncProgress) -> Unit
    ) {
        var sessionFetched = 0
        val startCount = toiletDao.getTotalCachedCount()
        onProgress(
            BulkSyncProgress(
                isRunning = true,
                currentRegion = "Başlatılıyor…",
                completedRegions = 0,
                totalRegions = BulkImportRegions.size,
                fetchedThisSession = 0,
                totalStoredCount = startCount,
                lastMessage = "Token gerekmez • 3 yedekli Overpass sunucusu kullanılıyor"
            )
        )

        var lastMsg: String? = null

        BulkImportRegions.forEachIndexed { idx, region ->
            currentCoroutineContext().ensureActive()
            val currentStoredCount = toiletDao.getTotalCachedCount()
            onProgress(
                BulkSyncProgress(
                    isRunning = true,
                    currentRegion = region.name,
                    completedRegions = idx,
                    totalRegions = BulkImportRegions.size,
                    fetchedThisSession = sessionFetched,
                    totalStoredCount = currentStoredCount,
                    lastMessage = lastMsg
                )
            )

            try {
                val query = buildBulkBboxQuery(region.south, region.west, region.north, region.east)
                val response = queryWithMirrorFallback(
                    query = query,
                    startMirrorIndex = idx,
                    onRetryStatus = { statusText ->
                        onProgress(
                            BulkSyncProgress(
                                isRunning = true,
                                currentRegion = region.name,
                                completedRegions = idx,
                                totalRegions = BulkImportRegions.size,
                                fetchedThisSession = sessionFetched,
                                totalStoredCount = currentStoredCount,
                                lastMessage = "${region.name}: $statusText"
                            )
                        )
                    }
                )
                val centerLat = (region.south + region.north) / 2.0
                val centerLon = (region.west + region.east) / 2.0
                val latestSavedIds = toiletDao.getSavedIds().toSet()
                val mapped = response.elements
                    .mapNotNull { mapElementToToilet(it, centerLat, centerLon, latestSavedIds) }
                    .distinctBy { it.osmId }

                if (mapped.isNotEmpty()) {
                    toiletDao.upsertAll(mapped.map { it.toEntity() })
                    sessionFetched += mapped.size
                    lastMsg = "${region.name}: ${mapped.size} nokta eklendi"
                } else {
                    lastMsg = "${region.name}: yeni kayıt bulunamadı"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: OverpassQueryException) {
                lastMsg = "${region.name}: ${e.userMessageTr} (3 deneme başarısız), atlandı"
            } catch (e: Exception) {
                lastMsg = "${region.name}: ${formatOverpassError(e)}, atlandı"
            }

            onProgress(
                BulkSyncProgress(
                    isRunning = true,
                    currentRegion = region.name,
                    completedRegions = idx + 1,
                    totalRegions = BulkImportRegions.size,
                    fetchedThisSession = sessionFetched,
                    totalStoredCount = toiletDao.getTotalCachedCount(),
                    lastMessage = lastMsg
                )
            )
            if (idx < BulkImportRegions.lastIndex) {
                delay(CITY_DELAY_MS)
            }
        }

        val finalTotal = toiletDao.getTotalCachedCount()
        onProgress(
            BulkSyncProgress(
                isRunning = false,
                currentRegion = "Tamamlandı",
                completedRegions = BulkImportRegions.size,
                totalRegions = BulkImportRegions.size,
                fetchedThisSession = sessionFetched,
                totalStoredCount = finalTotal,
                lastMessage = "Senkronizasyon bitti! Toplam $finalTotal nokta önbellekte (+$sessionFetched yeni)."
            )
        )
    }

    /**
     * Fetches ALL public toilets and key POIs across Turkey's remaining 71 provinces
     * using full OSM admin_level=4 provincial boundaries, saving each province
     * immediately into Room so progress is never lost.
     */
    suspend fun runRemaining71ProvincesImport(
        onProgress: (BulkSyncProgress) -> Unit
    ) {
        val provinces = Remaining71Provinces
        var sessionFetched = 0
        val startCount = toiletDao.getTotalCachedCount()
        onProgress(
            BulkSyncProgress(
                isRunning = true,
                currentRegion = "Başlatılıyor…",
                completedRegions = 0,
                totalRegions = provinces.size,
                fetchedThisSession = 0,
                totalStoredCount = startCount,
                lastMessage = "Kalan ${provinces.size} il için tam il sınırı taraması başlıyor (token gerekmez)…"
            )
        )

        var lastMsg: String? = null

        provinces.forEachIndexed { idx, province ->
            currentCoroutineContext().ensureActive()
            val currentStoredCount = toiletDao.getTotalCachedCount()
            onProgress(
                BulkSyncProgress(
                    isRunning = true,
                    currentRegion = province,
                    completedRegions = idx,
                    totalRegions = provinces.size,
                    fetchedThisSession = sessionFetched,
                    totalStoredCount = currentStoredCount,
                    lastMessage = lastMsg
                )
            )

            try {
                val query = buildProvinceAreaQuery(province)
                val response = queryWithMirrorFallback(
                    query = query,
                    startMirrorIndex = 0,
                    onRetryStatus = { statusText ->
                        onProgress(
                            BulkSyncProgress(
                                isRunning = true,
                                currentRegion = province,
                                completedRegions = idx,
                                totalRegions = provinces.size,
                                fetchedThisSession = sessionFetched,
                                totalStoredCount = currentStoredCount,
                                lastMessage = "$province: $statusText"
                            )
                        )
                    }
                )
                val latestSavedIds = toiletDao.getSavedIds().toSet()
                val mapped = response.elements
                    .mapNotNull { mapElementToToilet(it, 39.0, 35.0, latestSavedIds) }
                    .distinctBy { it.osmId }

                if (mapped.isNotEmpty()) {
                    toiletDao.upsertAll(mapped.map { it.toEntity() })
                    sessionFetched += mapped.size
                    lastMsg = "$province: ${mapped.size} nokta eklendi"
                } else {
                    lastMsg = "$province: yeni kayıt bulunamadı"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: OverpassQueryException) {
                lastMsg = "$province: ${e.userMessageTr} (3 deneme başarısız), atlandı"
            } catch (e: Exception) {
                lastMsg = "$province: ${formatOverpassError(e)}, atlandı"
            }

            onProgress(
                BulkSyncProgress(
                    isRunning = true,
                    currentRegion = province,
                    completedRegions = idx + 1,
                    totalRegions = provinces.size,
                    fetchedThisSession = sessionFetched,
                    totalStoredCount = toiletDao.getTotalCachedCount(),
                    lastMessage = lastMsg
                )
            )
            if (idx < provinces.lastIndex) {
                delay(CITY_DELAY_MS)
            }
        }

        val finalTotal = toiletDao.getTotalCachedCount()
        onProgress(
            BulkSyncProgress(
                isRunning = false,
                currentRegion = "Tamamlandı",
                completedRegions = provinces.size,
                totalRegions = provinces.size,
                fetchedThisSession = sessionFetched,
                totalStoredCount = finalTotal,
                lastMessage = "71 il taraması bitti! Toplam $finalTotal nokta Room veritabanında (+$sessionFetched yeni)."
            )
        )
    }

    /**
     * Persists ALL records currently stored in Room (top 10 cities + fetched remaining
     * provinces + user submissions + saved favorites) to a compact offline snapshot
     * file in app-private storage (`filesDir/offline/wcbul_offline_full.json`) using
     * streaming JsonWriter with zero extra storage permissions.
     */
    suspend fun saveAllDataOffline(
        onProgress: (OfflineExportState) -> Unit
    ): Result<OfflineExportState> = withContext(Dispatchers.IO) {
        onProgress(
            OfflineExportState(
                isRunning = true,
                statusMessage = "Tüm veriler çevrimdışı paket olarak kaydediliyor…"
            )
        )
        val dir = File(appContext.filesDir, OFFLINE_EXPORT_DIR).apply { mkdirs() }
        val outFile = File(dir, OFFLINE_EXPORT_FILE)
        val tmpFile = File(dir, "$OFFLINE_EXPORT_FILE.tmp")
        try {
            var offset = 0
            var exportedCount = 0

            FileOutputStream(tmpFile).use { fos ->
                JsonWriter(OutputStreamWriter(fos, Charsets.UTF_8)).use { writer ->
                    writer.beginArray()
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val page = toiletDao.getCachedPage(IMPORT_BATCH_SIZE, offset)
                        if (page.isEmpty()) break
                        for (entity in page) {
                            writer.beginObject()
                            writer.name("id").value(entity.osmId)
                            writer.name("city").value(entity.operatorName ?: "")
                            writer.name("province").value(entity.province ?: entity.operatorName ?: "")
                            writer.name("name").value(entity.name)
                            writer.name("category").value(entity.category)
                            writer.name("lat").value(entity.latitude)
                            writer.name("lon").value(entity.longitude)
                            writer.name("isPublic").value(entity.isPublic)
                            writer.name("access_type").value(entity.accessType)
                            writer.name("fee").value(
                                when (entity.feeStatus) {
                                    FeeStatus.FREE.name -> "no"
                                    FeeStatus.PAID.name -> "yes"
                                    else -> "unknown"
                                }
                            )
                            writer.name("wheelchair").value(entity.wheelchair.lowercase(Locale.ROOT))
                            writer.name("changing_table").value(entity.changingTable)
                            writer.name("opening_hours").value(entity.openingHours ?: "")
                            writer.name("saved").value(entity.isSaved)
                            writer.endObject()
                            exportedCount++
                        }
                        if (page.size < IMPORT_BATCH_SIZE) break
                        offset += page.size
                    }
                    writer.endArray()
                }
            }

            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }

            val sizeKb = (outFile.length() / 1024L).coerceAtLeast(1L)
            val savedAt = System.currentTimeMillis()
            val resultState = OfflineExportState(
                isRunning = false,
                savedCount = exportedCount,
                fileSizeKb = sizeKb,
                lastSavedAt = savedAt,
                statusMessage = "✓ $exportedCount nokta ($sizeKb KB) çevrimdışı olarak kaydedildi."
            )
            onProgress(resultState)
            Result.success(resultState)
        } catch (e: CancellationException) {
            if (tmpFile.exists()) tmpFile.delete()
            throw e
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            val failed = OfflineExportState(
                isRunning = false,
                statusMessage = "Çevrimdışı kaydetme hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
            )
            onProgress(failed)
            Result.failure(e)
        }
    }

    private fun buildProvinceAreaQuery(provinceName: String): String {
        val escaped = provinceName.replace("\"", "\\\"")
        return "[out:json][timeout:60];" +
            "area[\"name\"=\"$escaped\"][\"admin_level\"=\"4\"][\"boundary\"=\"administrative\"]->.city;" +
            "(" +
            "nwr[\"amenity\"=\"toilets\"](area.city);" +
            "nwr[\"toilets\"=\"yes\"](area.city);" +
            "nwr[\"shop\"~\"mall|department_store\"](area.city);" +
            "nwr[\"amenity\"=\"fuel\"](area.city);" +
            "nwr[\"amenity\"~\"bus_station|ferry_terminal|townhall|hospital|library|community_centre|university\"](area.city);" +
            "nwr[\"railway\"=\"station\"](area.city);" +
            ");" +
            "out center tags;"
    }

    private suspend fun queryWithMirrorFallback(
        query: String,
        startMirrorIndex: Int = 0,
        onRetryStatus: ((String) -> Unit)? = null
    ): OverpassResponse {
        val endpoints = OsmNetworkClient.OVERPASS_ENDPOINTS
        var lastError: Throwable? = null
        var lastReason = "Ağ Hatası"
        var lastCode: Int? = null

        if (!isNetworkAvailable()) {
            throw OverpassQueryException("İnternet bağlantısı yok (Çevrimdışı)")
        }

        for (attempt in 0 until OVERPASS_MAX_RETRIES) {
            currentCoroutineContext().ensureActive()
            val endpoint = endpoints[(startMirrorIndex + attempt) % endpoints.size]
            val mirrorHost = endpoint.substringAfter("://").substringBefore('/')
            try {
                if (attempt > 0) {
                    onRetryStatus?.invoke("Deneme ${attempt + 1}/$OVERPASS_MAX_RETRIES ($mirrorHost)…")
                }
                return overpassApi.queryToilets(endpoint, query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                lastCode = (e as? HttpException)?.code()
                lastReason = formatOverpassError(e)
                val shouldRetry = attempt < OVERPASS_MAX_RETRIES - 1 && isRetryableOverpassError(e)
                if (shouldRetry) {
                    val backoffMs = OVERPASS_BACKOFF_MS.getOrElse(attempt) { OVERPASS_BACKOFF_MS.last() }
                    onRetryStatus?.invoke("$lastReason ($mirrorHost), ${backoffMs / 1000} sn sonra yedek sunucu deneniyor…")
                    delay(backoffMs)
                } else if (lastCode != null && lastCode !in RETRYABLE_HTTP_CODES) {
                    break
                }
            }
        }
        throw OverpassQueryException(lastReason, lastCode, lastError)
    }

    private fun isRetryableOverpassError(error: Exception): Boolean {
        return when (error) {
            is HttpException -> error.code() in RETRYABLE_HTTP_CODES
            is SocketTimeoutException,
            is JsonDataException,
            is JsonEncodingException,
            is ConnectException -> true
            is UnknownHostException -> isNetworkAvailable()
            else -> true
        }
    }

    private fun formatOverpassError(error: Throwable): String {
        return when (error) {
            is HttpException -> when (error.code()) {
                429 -> "429 Limit"
                502 -> "502 Geçit Hatası"
                503 -> "503 Sunucu Meşgul"
                504 -> "504 Timeout"
                else -> "HTTP ${error.code()}"
            }
            is JsonDataException, is JsonEncodingException -> "Sunucu Hatası (Geçersiz JSON/XML)"
            is UnknownHostException -> "DNS / Bağlantı Hatası"
            is ConnectException -> "Sunucuya Bağlanılamadı"
            is SSLException -> "SSL Bağlantı Hatası"
            is SocketTimeoutException -> "Zaman Aşımı (Timeout)"
            else -> "Ağ Hatası"
        }
    }

    suspend fun searchPlaces(query: String): Result<List<PlaceSuggestion>> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return Result.success(emptyList())
        if (!isNetworkAvailable()) {
            return Result.success(searchOfflineFallback(trimmed))
        }
        return try {
            val results = nominatimApi.searchPlaces(trimmed).mapNotNull { item ->
                val lat = item.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lon = item.lon.toDoubleOrNull() ?: return@mapNotNull null
                val parts = item.displayName.split(",").map { it.trim() }
                val shortName = item.name?.takeIf { it.isNotBlank() } ?: parts.firstOrNull().orEmpty()
                val subtitle = parts.drop(1).take(3).joinToString(", ")
                PlaceSuggestion(
                    displayName = item.displayName,
                    shortName = shortName,
                    subtitle = subtitle,
                    latitude = lat,
                    longitude = lon
                )
            }
            Result.success(if (results.isNotEmpty()) results else searchOfflineFallback(trimmed))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(searchOfflineFallback(trimmed))
        }
    }

    private suspend fun searchOfflineFallback(trimmed: String): List<PlaceSuggestion> {
        val tr = Locale.forLanguageTag("tr-TR")
        val qLower = trimmed.lowercase(tr)
        val presetMatches = WorldwideCityPresets
            .filter {
                it.name.lowercase(tr).contains(qLower) ||
                    it.country.lowercase(tr).contains(qLower)
            }
            .map {
                PlaceSuggestion(
                    displayName = "${it.name}, ${it.country}",
                    shortName = it.name,
                    subtitle = "${it.country} • Çevrimdışı",
                    latitude = it.latitude,
                    longitude = it.longitude
                )
            }
        val safeLike = trimmed.replace("%", "").replace("_", "")
        val roomMatches = if (safeLike.length >= 2) {
            toiletDao.searchByNameOrCity(safeLike, limit = 8).map { entity ->
                val subtitle = listOfNotNull(
                    entity.operatorName?.takeIf { it.isNotBlank() },
                    "Yerel Önbellek"
                ).joinToString(" • ")
                PlaceSuggestion(
                    displayName = "${entity.name} ($subtitle)",
                    shortName = entity.name,
                    subtitle = subtitle,
                    latitude = entity.latitude,
                    longitude = entity.longitude
                )
            }
        } else {
            emptyList()
        }
        return (presetMatches + roomMatches)
            .distinctBy { "${it.shortName}_${it.latitude}_${it.longitude}" }
            .take(8)
    }

    suspend fun toggleSaved(place: ToiletPlace): Boolean {
        val newState = !place.isSaved
        val existing = toiletDao.getById(place.osmId)
        val now = System.currentTimeMillis()
        if (existing != null) {
            toiletDao.setSaved(place.osmId, newState, now)
        } else {
            toiletDao.upsert(place.copy(isSaved = newState, updatedAt = now).toEntity())
        }
        return newState
    }

    suspend fun clearCache() {
        toiletDao.clearNonSavedCache()
    }

    private suspend fun loadFromCache(
        lat: Double,
        lon: Double,
        radiusMeters: Int
    ): List<ToiletPlace> {
        val latDelta = radiusMeters / 111000.0
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val lonDelta = radiusMeters / (111000.0 * cosLat)
        return toiletDao.getInBounds(
            minLat = lat - latDelta,
            maxLat = lat + latDelta,
            minLon = lon - lonDelta,
            maxLon = lon + lonDelta
        ).map { entity ->
            val distance = calculateDistanceMeters(lat, lon, entity.latitude, entity.longitude)
            entity.toDomain().copy(distanceMeters = distance)
        }.filter { it.distanceMeters <= radiusMeters * 1.5 }
            .sortedBy { it.distanceMeters }
    }

    private fun buildExpandedRadiusQuery(lat: Double, lon: Double, radiusMeters: Int): String {
        return "[out:json][timeout:25];" +
            "(" +
            "node[\"amenity\"=\"toilets\"](around:$radiusMeters,$lat,$lon);" +
            "way[\"amenity\"=\"toilets\"](around:$radiusMeters,$lat,$lon);" +
            "nwr[\"shop\"~\"mall|department_store\"](around:$radiusMeters,$lat,$lon);" +
            "nwr[\"amenity\"=\"fuel\"](around:$radiusMeters,$lat,$lon);" +
            "nwr[\"amenity\"~\"townhall|library|hospital|university|bus_station|ferry_terminal|community_centre\"](around:$radiusMeters,$lat,$lon);" +
            "node[\"railway\"=\"station\"](around:$radiusMeters,$lat,$lon);" +
            ");" +
            "out center tags 220;"
    }

    private fun buildBulkBboxQuery(south: Double, west: Double, north: Double, east: Double): String {
        val bbox = "$south,$west,$north,$east"
        return "[out:json][timeout:60];" +
            "(" +
            "nwr[\"amenity\"=\"toilets\"]($bbox);" +
            "nwr[\"shop\"=\"mall\"]($bbox);" +
            "nwr[\"amenity\"=\"fuel\"]($bbox);" +
            "nwr[\"amenity\"~\"bus_station|townhall|hospital\"]($bbox);" +
            "nwr[\"railway\"=\"station\"]($bbox);" +
            ");" +
            "out center tags;"
    }

    private fun detectCategory(tags: Map<String, String>): ToiletCategory {
        val amenity = tags["amenity"]?.lowercase(Locale.ROOT).orEmpty()
        val shop = tags["shop"]?.lowercase(Locale.ROOT).orEmpty()
        val railway = tags["railway"]?.lowercase(Locale.ROOT).orEmpty()
        val tourism = tags["tourism"]?.lowercase(Locale.ROOT).orEmpty()
        val leisure = tags["leisure"]?.lowercase(Locale.ROOT).orEmpty()
        return when {
            amenity == "toilets" -> ToiletCategory.PUBLIC_WC
            shop == "mall" || shop == "department_store" -> ToiletCategory.MALL
            amenity == "fuel" -> ToiletCategory.FUEL_STATION
            railway == "station" || amenity == "bus_station" || amenity == "ferry_terminal" ->
                ToiletCategory.TRANSIT
            amenity in setOf(
                "townhall",
                "library",
                "hospital",
                "clinic",
                "university",
                "courthouse",
                "public_building",
                "community_centre"
            ) || tourism == "museum" || tourism == "attraction" -> ToiletCategory.PUBLIC_BUILDING
            tourism == "hotel" -> ToiletCategory.HOTEL
            amenity == "cafe" || amenity == "restaurant" || amenity == "fast_food" ->
                ToiletCategory.CAFE_RESTAURANT
            leisure == "park" -> ToiletCategory.PARK
            else -> ToiletCategory.PUBLIC_WC
        }
    }

    private fun mapElementToToilet(
        element: OverpassElement,
        originLat: Double,
        originLon: Double,
        savedIds: Set<String>
    ): ToiletPlace? {
        val lat = (element.lat ?: element.center?.lat)
            ?.takeIf { it.isFinite() && it in -90.0..90.0 } ?: return null
        val lon = (element.lon ?: element.center?.lon)
            ?.takeIf { it.isFinite() && it in -180.0..180.0 } ?: return null
        val tags = element.tags ?: emptyMap()
        val category = detectCategory(tags)
        val osmId = "${element.type}_${element.id}"

        val baseName = tags["name:tr"]?.takeIf { it.isNotBlank() }
            ?: tags["name"]?.takeIf { it.isNotBlank() }
            ?: tags["brand"]?.takeIf { it.isNotBlank() }
            ?: tags["operator"]?.takeIf { it.isNotBlank() }

        val name = when {
            baseName != null && category == ToiletCategory.PUBLIC_WC -> baseName
            baseName != null -> "$baseName (${category.labelTr})"
            else -> category.labelTr
        }

        val feeTag = tags["fee"]?.lowercase(Locale.ROOT)
        val chargeTag = tags["charge"]?.takeIf { it.isNotBlank() }
        val feeStatus = when {
            feeTag == "no" || feeTag == "free" -> FeeStatus.FREE
            feeTag == "yes" || feeTag == "customers" || chargeTag != null -> FeeStatus.PAID
            category == ToiletCategory.MALL || category == ToiletCategory.PUBLIC_BUILDING -> FeeStatus.FREE
            else -> FeeStatus.UNKNOWN
        }

        val rawAccess = (tags["access"] ?: tags["toilets:access"])?.trim()?.lowercase(Locale.ROOT)
        val (isPublic, accessType) = when {
            rawAccess in setOf("yes", "public", "permissive") ->
                true to if (feeStatus == FeeStatus.PAID) "paid" else "public"
            rawAccess == "customers" -> false to "customers"
            rawAccess in setOf("private", "no", "staff", "residents", "students", "members") ->
                false to "private"
            category == ToiletCategory.CAFE_RESTAURANT || category == ToiletCategory.HOTEL ->
                false to "customers"
            else -> true to if (feeStatus == FeeStatus.PAID) "paid" else "public"
        }

        val wheelchair = when (tags["wheelchair"]?.lowercase(Locale.ROOT)) {
            "yes", "designated" -> WheelchairStatus.YES
            "limited" -> WheelchairStatus.LIMITED
            "no" -> WheelchairStatus.NO
            else -> WheelchairStatus.UNKNOWN
        }

        val changingTag = tags["changing_table"]?.lowercase(Locale.ROOT)
        val diaperTag = tags["diaper"]?.lowercase(Locale.ROOT)
        val hasBabyChange = changingTag == "yes" || changingTag == "limited" ||
            diaperTag == "yes" || diaperTag == "1"

        val unisexTag = tags["unisex"]?.lowercase(Locale.ROOT) == "yes"
        val openingHours = tags["opening_hours"]?.takeIf { it.isNotBlank() }
        val isOpen247 = openingHours?.replace(" ", "")?.equals("24/7", ignoreCase = true) == true ||
            (category == ToiletCategory.FUEL_STATION && openingHours == null)

        val toiletsPosition = tags["toilets:position"]?.lowercase(Locale.ROOT).orEmpty()
        val hasBidet = tags["bidet"]?.lowercase(Locale.ROOT) == "yes" ||
            tags["toilets:bidet"]?.lowercase(Locale.ROOT) == "yes" ||
            tags["wash_basin"]?.lowercase(Locale.ROOT) == "yes" ||
            toiletsPosition.contains("squat")

        val hasDrinkingWater = tags["drinking_water"]?.lowercase(Locale.ROOT) == "yes"
        val indoor = tags["indoor"]?.lowercase(Locale.ROOT) == "yes" ||
            category == ToiletCategory.MALL ||
            category == ToiletCategory.PUBLIC_BUILDING ||
            category == ToiletCategory.HOTEL ||
            category == ToiletCategory.CAFE_RESTAURANT

        val distance = calculateDistanceMeters(originLat, originLon, lat, lon)

        return ToiletPlace(
            osmId = osmId,
            osmType = element.type,
            name = name,
            latitude = lat,
            longitude = lon,
            feeStatus = feeStatus,
            chargeText = chargeTag,
            wheelchair = wheelchair,
            changingTable = hasBabyChange,
            isUnisex = unisexTag,
            isOpen247 = isOpen247,
            openingHours = openingHours,
            hasBidet = hasBidet,
            hasDrinkingWater = hasDrinkingWater,
            access = rawAccess ?: accessType,
            isPublic = isPublic,
            accessType = accessType,
            province = tags["addr:province"]?.takeIf { it.isNotBlank() }
                ?: tags["addr:city"]?.takeIf { it.isNotBlank() },
            operatorName = tags["operator"]?.takeIf { it.isNotBlank() }
                ?: tags["brand"]?.takeIf { it.isNotBlank() },
            level = tags["level"]?.takeIf { it.isNotBlank() },
            indoor = indoor,
            description = tags["note"]?.takeIf { it.isNotBlank() }
                ?: tags["description"]?.takeIf { it.isNotBlank() },
            category = category,
            photoUri = null,
            isSaved = savedIds.contains(osmId),
            updatedAt = System.currentTimeMillis(),
            distanceMeters = distance
        )
    }

    companion object {
        const val BUNDLED_DATA_GZIP_ASSET_PATH = "data/wcbul_data.json.gz"
        const val BUNDLED_DATA_ASSET_PATH = "data/wcbul_data.json"
        private const val OFFLINE_EXPORT_DIR = "offline"
        private const val OFFLINE_EXPORT_FILE = "wcbul_offline_full.json"
        private const val IMPORT_BATCH_SIZE = 1000
        private const val OVERPASS_MAX_RETRIES = 3
        private const val CITY_DELAY_MS = 4000L
        private val OVERPASS_BACKOFF_MS = longArrayOf(3000L, 7000L)
        private val RETRYABLE_HTTP_CODES = setOf(429, 502, 503, 504)
    }
}
