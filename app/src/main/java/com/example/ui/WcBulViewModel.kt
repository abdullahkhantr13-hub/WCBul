package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WcBulDatabase
import com.example.data.model.AccessScope
import com.example.data.model.BulkSyncProgress
import com.example.data.model.BundledImportProgress
import com.example.data.model.CityPreset
import com.example.data.model.DistanceUnit
import com.example.data.model.FeeStatus
import com.example.data.model.FilterOptions
import com.example.data.model.OfflineExportState
import com.example.data.model.PlaceSuggestion
import com.example.data.model.Remaining71Provinces
import com.example.data.model.ReviewSummary
import com.example.data.model.SortOption
import com.example.data.model.ThemeMode
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.data.model.ToiletReview
import com.example.data.model.UserSubmission
import com.example.data.model.WheelchairStatus
import com.example.data.model.matchesFilters
import com.example.data.remote.OverpassQueryException
import com.example.data.repository.ToiletRepository
import com.example.location.LocationHelper
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WcBulUiState(
    val centerLat: Double = 41.0369,
    val centerLon: Double = 28.9850,
    val centerLabel: String = "İstanbul (Taksim)",
    val userLat: Double? = null,
    val userLon: Double? = null,
    val allToilets: List<ToiletPlace> = emptyList(),
    val filteredToilets: List<ToiletPlace> = emptyList(),
    val savedToilets: List<ToiletPlace> = emptyList(),
    val cachedCount: Int = 0,
    val pendingSubmissionCount: Int = 0,
    val filters: FilterOptions = FilterOptions(),
    val sortOption: SortOption = SortOption.NEAREST,
    val selectedPlace: ToiletPlace? = null,
    val isLoading: Boolean = false,
    val isFromOfflineCache: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val isSearchingPlaces: Boolean = false,
    val placeSuggestions: List<PlaceSuggestion> = emptyList(),
    val showCityPickerSheet: Boolean = false,
    val showFilterSheet: Boolean = false,
    val showReviewComposer: Boolean = false,
    val editingReview: ToiletReview? = null,
    val addToiletCoords: Pair<Double, Double>? = null,
    val hasLocationPermission: Boolean = false,
    val showPermissionBanner: Boolean = true,
    val preferences: AppPreferences = AppPreferences(),
    val mapRecenterToken: Long = 0L
)

private data class SearchState(
    val query: String = "",
    val isSearching: Boolean = false,
    val suggestions: List<PlaceSuggestion> = emptyList()
)

private data class SheetState(
    val selectedOsmId: String? = null,
    val showCityPicker: Boolean = false,
    val showFilters: Boolean = false,
    val showReviewComposer: Boolean = false,
    val editingReview: ToiletReview? = null,
    val addToiletCoords: Pair<Double, Double>? = null,
    val hasLocationPermission: Boolean = false,
    val showPermissionBanner: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class WcBulViewModel(application: Application) : AndroidViewModel(application) {
    private val database = WcBulDatabase.getInstance(application)
    private val repository = ToiletRepository(
        toiletDao = database.toiletDao(),
        reviewDao = database.reviewDao(),
        submissionDao = database.submissionDao(),
        appContext = application,
        database = database
    )
    private val preferencesRepo = UserPreferencesRepository(application)
    private val locationHelper = LocationHelper(application)

    private val _centerLat = MutableStateFlow(41.0369)
    private val _centerLon = MutableStateFlow(28.9850)
    private val _centerLabel = MutableStateFlow("İstanbul (Taksim)")
    private val _userLat = MutableStateFlow<Double?>(null)
    private val _userLon = MutableStateFlow<Double?>(null)
    private val _allToilets = MutableStateFlow<List<ToiletPlace>>(emptyList())
    private val _filters = MutableStateFlow(FilterOptions())
    private val _sortOption = MutableStateFlow(SortOption.NEAREST)
    private val _isLoading = MutableStateFlow(false)
    private val _isFromOfflineCache = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _searchState = MutableStateFlow(SearchState())
    private val _sheetState = MutableStateFlow(SheetState())
    private val _selectedOsmId = MutableStateFlow<String?>(null)
    private val _mapRecenterToken = MutableStateFlow(0L)

    private val _bulkSyncProgress = MutableStateFlow(BulkSyncProgress())
    val bulkSyncProgress: StateFlow<BulkSyncProgress> = _bulkSyncProgress.asStateFlow()

    private val _remaining71Progress = MutableStateFlow(
        BulkSyncProgress(totalRegions = Remaining71Provinces.size)
    )
    val remaining71Progress: StateFlow<BulkSyncProgress> = _remaining71Progress.asStateFlow()

    private val _offlineSaveState = MutableStateFlow(OfflineExportState())
    val offlineSaveState: StateFlow<OfflineExportState> = _offlineSaveState.asStateFlow()

    private val _bundledImportProgress = MutableStateFlow(BundledImportProgress())
    val bundledImportProgress: StateFlow<BundledImportProgress> = _bundledImportProgress.asStateFlow()

    val provinceCount: StateFlow<Int> = repository.provinceCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    // Single source of truth preventing overlapping live scans, bundled imports, or offline exports
    val isSyncing: StateFlow<Boolean> = combine(
        _remaining71Progress,
        _bulkSyncProgress,
        _bundledImportProgress,
        _offlineSaveState
    ) { rem, bulk, imp, save ->
        rem.isRunning || bulk.isRunning || imp.isRunning || save.isRunning
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val submissions: StateFlow<List<UserSubmission>> = repository.allSubmissions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _osmFeedbackMessage = MutableStateFlow<String?>(null)
    val osmFeedbackMessage: StateFlow<String?> = _osmFeedbackMessage.asStateFlow()

    private var fetchJob: Job? = null
    private var searchJob: Job? = null
    private var bulkSyncJob: Job? = null
    private var remaining71Job: Job? = null
    private var offlineSaveJob: Job? = null
    private var bundledImportJob: Job? = null
    private var locationJob: Job? = null
    private var viewportJob: Job? = null

    private var lastSearchedQuery: String = ""
    private var lastFetchedLat: Double? = null
    private var lastFetchedLon: Double? = null
    private var lastFetchedRadius: Int? = null

    val selectedPlaceReviews: StateFlow<List<ToiletReview>> = _selectedOsmId
        .flatMapLatest { osmId ->
            if (osmId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReviewsForToilet(osmId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private data class LocationState(
        val centerLat: Double,
        val centerLon: Double,
        val centerLabel: String,
        val userLat: Double?,
        val userLon: Double?,
        val recenterToken: Long
    )

    private data class DataState(
        val allToilets: List<ToiletPlace>,
        val savedToilets: List<ToiletPlace>,
        val reviewSummaries: Map<String, ReviewSummary>,
        val cachedCount: Int,
        val pendingCount: Int,
        val isLoading: Boolean,
        val isFromOfflineCache: Boolean,
        val errorMessage: String?
    )

    private val locationFlow = combine(
        _centerLat, _centerLon, _centerLabel, _userLat, _userLon
    ) { cLat, cLon, label, uLat, uLon ->
        LocationState(cLat, cLon, label, uLat, uLon, _mapRecenterToken.value)
    }.combine(_mapRecenterToken) { loc, token ->
        loc.copy(recenterToken = token)
    }

    private val dataFlow = combine(
        _allToilets,
        repository.savedToilets,
        repository.reviewSummaries,
        repository.cachedCount,
        repository.pendingSubmissionCount
    ) { all, saved, summaries, cached, pending ->
        DataState(
            allToilets = all,
            savedToilets = saved,
            reviewSummaries = summaries,
            cachedCount = cached,
            pendingCount = pending,
            isLoading = _isLoading.value,
            isFromOfflineCache = _isFromOfflineCache.value,
            errorMessage = _errorMessage.value
        )
    }.combine(_isLoading) { data, loading ->
        data.copy(isLoading = loading)
    }.combine(_isFromOfflineCache) { data, offline ->
        data.copy(isFromOfflineCache = offline)
    }.combine(_errorMessage) { data, error ->
        data.copy(errorMessage = error)
    }

    val uiState: StateFlow<WcBulUiState> = combine(
        locationFlow,
        dataFlow,
        _filters,
        _searchState,
        _sheetState
    ) { loc, data, filters, search, sheets ->
        val savedIds = data.savedToilets.map { it.osmId }.toSet()
        val syncedAll = data.allToilets.map { place ->
            val summary = data.reviewSummaries[place.osmId]
            place.copy(
                isSaved = savedIds.contains(place.osmId),
                averageRating = summary?.averageRating,
                reviewCount = summary?.reviewCount ?: 0
            )
        }
        val syncedSaved = data.savedToilets.map { place ->
            val summary = data.reviewSummaries[place.osmId]
            place.copy(
                averageRating = summary?.averageRating,
                reviewCount = summary?.reviewCount ?: 0
            )
        }
        val filtered = syncedAll.filter { matchesFilters(it, filters) }
        val selected = sheets.selectedOsmId?.let { id ->
            syncedAll.firstOrNull { it.osmId == id }
                ?: syncedSaved.firstOrNull { it.osmId == id }
        }
        WcBulUiState(
            centerLat = loc.centerLat,
            centerLon = loc.centerLon,
            centerLabel = loc.centerLabel,
            userLat = loc.userLat,
            userLon = loc.userLon,
            allToilets = syncedAll,
            filteredToilets = filtered,
            savedToilets = syncedSaved,
            cachedCount = data.cachedCount,
            pendingSubmissionCount = data.pendingCount,
            filters = filters,
            selectedPlace = selected,
            isLoading = data.isLoading,
            isFromOfflineCache = data.isFromOfflineCache,
            errorMessage = data.errorMessage,
            searchQuery = search.query,
            isSearchingPlaces = search.isSearching,
            placeSuggestions = search.suggestions,
            showCityPickerSheet = sheets.showCityPicker,
            showFilterSheet = sheets.showFilters,
            showReviewComposer = sheets.showReviewComposer,
            editingReview = sheets.editingReview,
            addToiletCoords = sheets.addToiletCoords,
            hasLocationPermission = sheets.hasLocationPermission,
            showPermissionBanner = sheets.showPermissionBanner,
            mapRecenterToken = loc.recenterToken
        )
    }.combine(_sortOption) { state, sortOption ->
        val sorted = when (sortOption) {
            SortOption.NEAREST -> state.filteredToilets.sortedBy { it.distanceMeters }
            SortOption.TOP_RATED -> state.filteredToilets.sortedWith(
                compareByDescending<ToiletPlace> { it.reviewCount > 0 }
                    .thenByDescending { it.averageRating ?: 0.0 }
                    .thenByDescending { it.reviewCount }
                    .thenBy { it.distanceMeters }
            )
        }
        state.copy(sortOption = sortOption, filteredToilets = sorted)
    }.combine(preferencesRepo.preferencesFlow) { state, prefs ->
        state.copy(preferences = prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WcBulUiState()
    )

    init {
        viewModelScope.launch {
            val prefs = preferencesRepo.preferencesFlow.first()
            _centerLat.value = prefs.lastLat
            _centerLon.value = prefs.lastLon
            _centerLabel.value = prefs.lastPlaceLabel
            _filters.update { it.copy(radiusMeters = prefs.defaultRadiusMeters) }
            _mapRecenterToken.value = System.currentTimeMillis()
            val datasetPrefs = getApplication<Application>()
                .getSharedPreferences("wcbul_dataset_prefs", android.content.Context.MODE_PRIVATE)
            val savedOfflineCount = datasetPrefs.getInt(KEY_OFFLINE_SAVED_COUNT, 0)
            val savedOfflineSizeKb = datasetPrefs.getLong(KEY_OFFLINE_SAVED_SIZE_KB, 0L)
            val savedOfflineAt = datasetPrefs.getLong(KEY_OFFLINE_SAVED_AT, 0L)
            if (savedOfflineCount > 0 && savedOfflineAt > 0L) {
                _offlineSaveState.value = OfflineExportState(
                    isRunning = false,
                    savedCount = savedOfflineCount,
                    fileSizeKb = savedOfflineSizeKb,
                    lastSavedAt = savedOfflineAt,
                    statusMessage = "Son çevrimdışı kayıt: $savedOfflineCount nokta ($savedOfflineSizeKb KB)"
                )
            }
            val installedVersion = datasetPrefs.getInt(KEY_BUNDLED_DATASET_VERSION, 0)
            if (repository.getTotalCachedCount() == 0 || installedVersion < BUNDLED_DATASET_VERSION) {
                bundledImportJob = viewModelScope.launch {
                    repository.importBundledDataset(resetExisting = false) { progress ->
                        if (progress.importedCount > 0 || progress.isRunning) {
                            _bundledImportProgress.value = progress
                        }
                    }.onSuccess { imported ->
                        if (imported > 0) {
                            datasetPrefs.edit()
                                .putInt(KEY_BUNDLED_DATASET_VERSION, BUNDLED_DATASET_VERSION)
                                .apply()
                        }
                    }
                }
                bundledImportJob?.join()
            }
            refreshToilets(prefs.lastLat, prefs.lastLon, prefs.defaultRadiusMeters)
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _sheetState.update {
            it.copy(
                hasLocationPermission = granted,
                showPermissionBanner = !granted
            )
        }
        if (granted) {
            moveToUserLocation()
        }
    }

    fun dismissPermissionBanner() {
        _sheetState.update { it.copy(showPermissionBanner = false) }
    }

    fun moveToUserLocation(forceFresh: Boolean = false) {
        if (!locationHelper.isLocationServicesEnabled()) {
            _errorMessage.value = "Cihaz konum servisleri (GPS) kapalı. Lütfen açın veya şehir seçin."
            _isLoading.value = false
            if (_allToilets.value.isEmpty()) {
                refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters)
            }
            return
        }
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val location = locationHelper.getBestCurrentLocation(forceFresh = forceFresh)
            if (location != null) {
                val movedMeaningfully = !LocationHelper.shouldSkipRefresh(
                    newLat = location.latitude,
                    newLon = location.longitude,
                    lastLat = _centerLat.value,
                    lastLon = _centerLon.value,
                    minMeters = LOCATION_MOVE_THRESHOLD_M
                )
                _userLat.value = location.latitude
                _userLon.value = location.longitude
                _centerLat.value = location.latitude
                _centerLon.value = location.longitude
                _centerLabel.value = "Konumum"
                _mapRecenterToken.value = System.currentTimeMillis()
                preferencesRepo.setLastLocation(location.latitude, location.longitude, "Konumum")
                if (movedMeaningfully || _allToilets.value.isEmpty() || forceFresh) {
                    refreshToilets(
                        location.latitude,
                        location.longitude,
                        _filters.value.radiusMeters,
                        forceRefresh = forceFresh
                    )
                } else {
                    _isLoading.value = false
                }
            } else {
                _isLoading.value = false
                if (_allToilets.value.isEmpty()) {
                    refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters)
                } else {
                    _errorMessage.value = "Konum alınamadı. Mevcut şehir gösteriliyor."
                }
            }
        }
    }

    fun searchAtCoordinates(latitude: Double, longitude: Double, label: String, recenter: Boolean = true) {
        _centerLat.value = latitude
        _centerLon.value = longitude
        _centerLabel.value = label
        if (recenter) {
            _mapRecenterToken.value = System.currentTimeMillis()
        }
        lastSearchedQuery = ""
        searchJob?.cancel()
        _searchState.value = SearchState()
        _sheetState.update { it.copy(showCityPicker = false) }
        viewModelScope.launch {
            preferencesRepo.setLastLocation(latitude, longitude, label)
        }
        refreshToilets(latitude, longitude, _filters.value.radiusMeters)
    }

    fun selectCityPreset(city: CityPreset) {
        searchAtCoordinates(city.latitude, city.longitude, city.name, recenter = true)
    }

    fun retryFetch() {
        refreshToilets(
            _centerLat.value,
            _centerLon.value,
            _filters.value.radiusMeters,
            forceRefresh = true
        )
    }

    fun refreshToilets(
        lat: Double,
        lon: Double,
        radiusMeters: Int = _filters.value.radiusMeters,
        forceRefresh: Boolean = false
    ) {
        val sameRadius = lastFetchedRadius == radiusMeters
        val barelyMoved = LocationHelper.shouldSkipRefresh(
            newLat = lat,
            newLon = lon,
            lastLat = lastFetchedLat,
            lastLon = lastFetchedLon,
            minMeters = DUPLICATE_FETCH_DISTANCE_M
        )
        if (!forceRefresh && sameRadius && barelyMoved && _allToilets.value.isNotEmpty()) {
            return
        }
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.fetchNearbyToilets(lat, lon, radiusMeters)
                .onSuccess { result ->
                    lastFetchedLat = lat
                    lastFetchedLon = lon
                    lastFetchedRadius = radiusMeters
                    _allToilets.value = result.places
                    _isFromOfflineCache.value = result.isFromOfflineCache
                    _errorMessage.value = null
                }
                .onFailure { error ->
                    _errorMessage.value = (error as? OverpassQueryException)?.userMessageTr
                        ?: "Veriler alınamadı. İnternet bağlantını kontrol et veya tekrar dene."
                    _isFromOfflineCache.value = false
                }
            _isLoading.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchState.update { it.copy(query = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        val normalized = trimmed.lowercase(TURKISH_LOCALE)
        if (trimmed.length < MIN_SEARCH_QUERY_LENGTH) {
            lastSearchedQuery = ""
            _searchState.update { it.copy(isSearching = false, suggestions = emptyList()) }
            return
        }
        if (normalized == lastSearchedQuery && _searchState.value.suggestions.isNotEmpty()) {
            _searchState.update { it.copy(isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            _searchState.update { it.copy(isSearching = true) }
            repository.searchPlaces(trimmed)
                .onSuccess { list ->
                    if (_searchState.value.query.trim().lowercase(TURKISH_LOCALE) == normalized) {
                        lastSearchedQuery = normalized
                        _searchState.update { it.copy(isSearching = false, suggestions = list) }
                    }
                }
                .onFailure {
                    if (_searchState.value.query.trim().lowercase(TURKISH_LOCALE) == normalized) {
                        _searchState.update { it.copy(isSearching = false, suggestions = emptyList()) }
                    }
                }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        lastSearchedQuery = ""
        _searchState.value = SearchState()
    }

    fun selectToilet(place: ToiletPlace?) {
        _selectedOsmId.value = place?.osmId
        _sheetState.update {
            it.copy(
                selectedOsmId = place?.osmId,
                showReviewComposer = false,
                editingReview = null
            )
        }
    }

    fun toggleSaved(place: ToiletPlace) {
        viewModelScope.launch {
            repository.toggleSaved(place)
        }
    }

    // Map long-press submission flow
    fun onMapLongPress(latitude: Double, longitude: Double) {
        _sheetState.update { it.copy(addToiletCoords = latitude to longitude) }
    }

    fun dismissAddToiletSheet() {
        _sheetState.update { it.copy(addToiletCoords = null) }
    }

    fun submitNewToilet(
        name: String,
        category: ToiletCategory,
        latitude: Double,
        longitude: Double,
        photoUri: Uri?,
        feeStatus: FeeStatus,
        chargeText: String?,
        wheelchair: WheelchairStatus,
        changingTable: Boolean,
        isOpen247: Boolean,
        hasBidet: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val savedPhotoPath = photoUri?.let { repository.persistPickedPhoto(it) }
            repository.submitNewToilet(
                name = name,
                category = category,
                latitude = latitude,
                longitude = longitude,
                photoUri = savedPhotoPath,
                feeStatus = feeStatus,
                chargeText = chargeText,
                wheelchair = wheelchair,
                changingTable = changingTable,
                isOpen247 = isOpen247,
                hasBidet = hasBidet,
                notes = notes
            )
            _sheetState.update { it.copy(addToiletCoords = null) }
        }
    }

    // Admin panel moderation actions
    fun approveSubmission(submission: UserSubmission) {
        viewModelScope.launch {
            repository.approveSubmission(submission)
            refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters, forceRefresh = true)
        }
    }

    fun rejectSubmission(submissionId: Long) {
        viewModelScope.launch {
            repository.rejectSubmission(submissionId)
        }
    }

    fun deleteSubmission(submissionId: Long) {
        viewModelScope.launch {
            repository.deleteSubmission(submissionId)
        }
    }

    fun sendSubmissionToOsm(submission: UserSubmission, bearerToken: String) {
        viewModelScope.launch {
            _osmFeedbackMessage.value = "OpenStreetMap API'ye gönderiliyor…"
            repository.sendSubmissionToOsm(submission, bearerToken)
                .onSuccess { changesetInfo ->
                    _osmFeedbackMessage.value = "OSM'e gönderildi! Changeset: $changesetInfo"
                    refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters, forceRefresh = true)
                }
                .onFailure { err ->
                    _osmFeedbackMessage.value = "Gönderilemedi: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                }
        }
    }

    fun clearOsmFeedback() {
        _osmFeedbackMessage.value = null
    }

    private fun activeOperationMessage(): String? {
        val rem = _remaining71Progress.value
        if (rem.isRunning) {
            val pct = if (rem.totalRegions > 0) (rem.completedRegions * 100) / rem.totalRegions else 0
            val region = rem.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
            return "Canlı tarama sürüyor (%$pct$region) — lütfen bitmesini bekleyin."
        }
        val bulk = _bulkSyncProgress.value
        if (bulk.isRunning) {
            val pct = if (bulk.totalRegions > 0) (bulk.completedRegions * 100) / bulk.totalRegions else 0
            val region = bulk.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
            return "Şehir taraması sürüyor (%$pct$region) — lütfen bitmesini bekleyin."
        }
        val imp = _bundledImportProgress.value
        if (imp.isRunning) {
            val count = if (imp.importedCount > 0) " (${imp.importedCount} nokta)" else ""
            return "Yerel veri paketi aktarılıyor$count — lütfen bitmesini bekleyin."
        }
        if (_offlineSaveState.value.isRunning) {
            return "Çevrimdışı yedekleme sürüyor — lütfen bitmesini bekleyin."
        }
        return null
    }

    // Bundled offline JSON importer (no Overpass API call required)
    fun importBundledDataset(resetExisting: Boolean = false) {
        if (bundledImportJob?.isActive == true ||
            bulkSyncJob?.isActive == true ||
            remaining71Job?.isActive == true ||
            offlineSaveJob?.isActive == true
        ) {
            val busyMsg = activeOperationMessage() ?: "Devam eden bir veri işlemi var — lütfen bitmesini bekleyin."
            _bundledImportProgress.update { it.copy(statusMessage = busyMsg) }
            return
        }
        bundledImportJob = viewModelScope.launch {
            repository.importBundledDataset(resetExisting = resetExisting) { progress ->
                _bundledImportProgress.value = progress
            }.onSuccess { imported ->
                if (imported > 0 || resetExisting) {
                    lastFetchedLat = null
                    lastFetchedLon = null
                    lastFetchedRadius = null
                    refreshToilets(
                        _centerLat.value,
                        _centerLon.value,
                        _filters.value.radiusMeters,
                        forceRefresh = true
                    )
                }
            }
        }
    }

    // Remaining 71 Turkish provinces full-boundary Overpass importer
    fun startRemaining71Import() {
        if (remaining71Job?.isActive == true ||
            bulkSyncJob?.isActive == true ||
            bundledImportJob?.isActive == true ||
            offlineSaveJob?.isActive == true
        ) {
            val busyMsg = activeOperationMessage()
            if (busyMsg != null) {
                _remaining71Progress.update { it.copy(lastMessage = busyMsg) }
            }
            return
        }
        remaining71Job = viewModelScope.launch {
            repository.runRemaining71ProvincesImport { progress ->
                _remaining71Progress.value = progress
            }
            refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters, forceRefresh = true)
        }
    }

    fun cancelRemaining71Import() {
        remaining71Job?.cancel()
        _remaining71Progress.update {
            it.copy(isRunning = false, lastMessage = "Tarama durduruldu; şimdiye kadar eklenen noktalar korundu.")
        }
    }

    // Save ALL Room records (top 10 + fetched 71 + user additions + favorites) offline
    fun saveAllDataOffline() {
        if (offlineSaveJob?.isActive == true ||
            remaining71Job?.isActive == true ||
            bulkSyncJob?.isActive == true ||
            bundledImportJob?.isActive == true
        ) {
            val busyMsg = activeOperationMessage()
            if (busyMsg != null) {
                _offlineSaveState.update { it.copy(statusMessage = busyMsg) }
            }
            return
        }
        offlineSaveJob = viewModelScope.launch {
            repository.saveAllDataOffline { exportState ->
                _offlineSaveState.value = exportState
            }.onSuccess { result ->
                getApplication<Application>()
                    .getSharedPreferences("wcbul_dataset_prefs", android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_OFFLINE_SAVED_COUNT, result.savedCount)
                    .putLong(KEY_OFFLINE_SAVED_SIZE_KB, result.fileSizeKb)
                    .putLong(KEY_OFFLINE_SAVED_AT, result.lastSavedAt ?: System.currentTimeMillis())
                    .apply()
            }
        }
    }

    // Bulk 12,500+ OSM importer
    fun startBulkOsmImport() {
        if (bulkSyncJob?.isActive == true ||
            remaining71Job?.isActive == true ||
            bundledImportJob?.isActive == true ||
            offlineSaveJob?.isActive == true
        ) {
            val busyMsg = activeOperationMessage()
            if (busyMsg != null) {
                _bulkSyncProgress.update { it.copy(lastMessage = busyMsg) }
            }
            return
        }
        bulkSyncJob = viewModelScope.launch {
            repository.runBulkOsmImport { progress ->
                _bulkSyncProgress.value = progress
            }
            refreshToilets(_centerLat.value, _centerLon.value, _filters.value.radiusMeters, forceRefresh = true)
        }
    }

    fun cancelBulkOsmImport() {
        bulkSyncJob?.cancel()
        _bulkSyncProgress.update {
            it.copy(isRunning = false, lastMessage = "Senkronizasyon durduruldu.")
        }
    }

    // Reviews
    fun openReviewComposer(editing: ToiletReview? = null) {
        _sheetState.update {
            it.copy(showReviewComposer = true, editingReview = editing)
        }
    }

    fun closeReviewComposer() {
        _sheetState.update {
            it.copy(showReviewComposer = false, editingReview = null)
        }
    }

    fun submitReview(
        osmId: String,
        rating: Int,
        cleanlinessRating: Int,
        authorName: String,
        comment: String,
        tags: List<String>,
        editingReviewId: Long?
    ) {
        viewModelScope.launch {
            repository.saveReview(
                osmId = osmId,
                authorName = authorName,
                rating = rating,
                cleanlinessRating = cleanlinessRating,
                comment = comment,
                tags = tags,
                editingReviewId = editingReviewId
            )
            _sheetState.update {
                it.copy(showReviewComposer = false, editingReview = null)
            }
        }
    }

    fun deleteReview(reviewId: Long) {
        viewModelScope.launch {
            repository.deleteReview(reviewId)
        }
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun setAccessScope(scope: AccessScope) {
        _filters.update { it.copy(accessScope = scope) }
        lastViewportBounds?.let { (south, north, west, east) ->
            onMapViewportChanged(south, north, west, east)
        }
    }

    private var lastViewportBounds: List<Double>? = null

    fun onMapViewportChanged(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double) {
        if (maxLat <= minLat || maxLon <= minLon) return
        lastViewportBounds = listOf(minLat, maxLat, minLon, maxLon)
        viewportJob?.cancel()
        viewportJob = viewModelScope.launch {
            val loaded = repository.loadInBounds(
                minLat = minLat,
                maxLat = maxLat,
                minLon = minLon,
                maxLon = maxLon,
                originLat = _centerLat.value,
                originLon = _centerLon.value,
                accessScope = _filters.value.accessScope,
                limit = 1800
            )
            if (loaded.isNotEmpty()) {
                _allToilets.value = loaded
                _isFromOfflineCache.value = true
                _errorMessage.value = null
            }
        }
    }

    fun setCategoryFilter(category: ToiletCategory?) {
        _filters.update { it.copy(categoryFilter = category) }
    }

    fun toggleFreeOnly() {
        _filters.update { it.copy(freeOnly = !it.freeOnly) }
    }

    fun toggleAccessibleOnly() {
        _filters.update { it.copy(accessibleOnly = !it.accessibleOnly) }
    }

    fun toggleBabyChangeOnly() {
        _filters.update { it.copy(babyChangeOnly = !it.babyChangeOnly) }
    }

    fun toggleOpen247Only() {
        _filters.update { it.copy(open247Only = !it.open247Only) }
    }

    fun toggleBidetOnly() {
        _filters.update { it.copy(bidetOnly = !it.bidetOnly) }
    }

    fun toggleUnisexOnly() {
        _filters.update { it.copy(unisexOnly = !it.unisexOnly) }
    }

    fun applyFilterOptions(newFilters: FilterOptions) {
        val radiusChanged = newFilters.radiusMeters != _filters.value.radiusMeters
        _filters.value = newFilters
        _sheetState.update { it.copy(showFilters = false) }
        if (radiusChanged) {
            refreshToilets(_centerLat.value, _centerLon.value, newFilters.radiusMeters)
        }
    }

    fun clearFilters() {
        val currentRadius = _filters.value.radiusMeters
        _filters.value = FilterOptions(radiusMeters = currentRadius)
    }

    fun setShowFilterSheet(show: Boolean) {
        _sheetState.update { it.copy(showFilters = show) }
    }

    fun setShowCityPickerSheet(show: Boolean) {
        _sheetState.update { it.copy(showCityPicker = show) }
    }

    fun setDefaultRadius(radiusMeters: Int) {
        viewModelScope.launch {
            preferencesRepo.setDefaultRadius(radiusMeters)
            _filters.update { it.copy(radiusMeters = radiusMeters) }
            refreshToilets(_centerLat.value, _centerLon.value, radiusMeters)
        }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        viewModelScope.launch {
            preferencesRepo.setDistanceUnit(unit)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepo.setThemeMode(mode)
        }
    }

    fun clearOfflineCache() {
        if (isSyncing.value) return
        viewModelScope.launch {
            repository.clearCache()
            lastFetchedLat = null
            lastFetchedLon = null
            lastFetchedRadius = null
        }
    }

    override fun onCleared() {
        fetchJob?.cancel()
        searchJob?.cancel()
        bulkSyncJob?.cancel()
        remaining71Job?.cancel()
        offlineSaveJob?.cancel()
        bundledImportJob?.cancel()
        locationJob?.cancel()
        viewportJob?.cancel()
        super.onCleared()
    }

    companion object {
        private val TURKISH_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
        private const val SEARCH_DEBOUNCE_MS = 500L
        private const val MIN_SEARCH_QUERY_LENGTH = 2
        private const val DUPLICATE_FETCH_DISTANCE_M = 40f
        private const val LOCATION_MOVE_THRESHOLD_M = 35f
        private const val KEY_BUNDLED_DATASET_VERSION = "bundled_dataset_version"
        private const val BUNDLED_DATASET_VERSION = 4
        private const val KEY_OFFLINE_SAVED_COUNT = "offline_saved_count"
        private const val KEY_OFFLINE_SAVED_SIZE_KB = "offline_saved_size_kb"
        private const val KEY_OFFLINE_SAVED_AT = "offline_saved_at"
    }
}
