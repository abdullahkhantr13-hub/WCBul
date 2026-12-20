package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.WcBulViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.MapExploreScreen
import com.example.ui.screens.SavedToiletsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToiletListScreen
import com.example.ui.sheets.AddToiletBottomSheet
import com.example.ui.sheets.CityPickerBottomSheet
import com.example.ui.sheets.FilterBottomSheet
import com.example.ui.sheets.ReviewComposerSheet
import com.example.ui.sheets.ToiletProfileBottomSheet
import com.example.ui.theme.WcBulTheme

enum class WcBulTab(
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MAP(R.string.nav_explore, Icons.Rounded.Map, Icons.Outlined.Map, "tab_map"),
    LIST(
        R.string.nav_list,
        Icons.AutoMirrored.Rounded.FormatListBulleted,
        Icons.AutoMirrored.Outlined.FormatListBulleted,
        "tab_list"
    ),
    SAVED(R.string.nav_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "tab_saved"),
    ADMIN(R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "tab_admin"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WcBulApp()
        }
    }
}

@Composable
fun WcBulApp(viewModel: WcBulViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedReviews by viewModel.selectedPlaceReviews.collectAsStateWithLifecycle()
    val submissions by viewModel.submissions.collectAsStateWithLifecycle()
    val bulkSyncProgress by viewModel.bulkSyncProgress.collectAsStateWithLifecycle()
    val remaining71Progress by viewModel.remaining71Progress.collectAsStateWithLifecycle()
    val offlineSaveState by viewModel.offlineSaveState.collectAsStateWithLifecycle()
    val bundledImportProgress by viewModel.bundledImportProgress.collectAsStateWithLifecycle()
    val provinceCount by viewModel.provinceCount.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val osmFeedback by viewModel.osmFeedbackMessage.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(WcBulTab.MAP) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.onLocationPermissionResult(true)
        }
    }

    val requestOrUseLocation: () -> Unit = {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.moveToUserLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    BackHandler(enabled = currentTab != WcBulTab.MAP) {
        currentTab = WcBulTab.MAP
    }

    WcBulTheme(themeMode = state.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.navigationBars,
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            WcBulTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            savedCount = state.savedToilets.size,
                                            pendingCount = state.pendingSubmissionCount
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            WcBulTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            savedCount = state.savedToilets.size,
                                            pendingCount = state.pendingSubmissionCount
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentTab) {
                            WcBulTab.MAP -> MapExploreScreen(
                                state = state,
                                onSearchQueryChange = viewModel::onSearchQueryChanged,
                                onClearSearch = viewModel::clearSearch,
                                onSuggestionClick = { lat, lon, label ->
                                    viewModel.searchAtCoordinates(lat, lon, label, recenter = true)
                                },
                                onSearchArea = { lat, lon ->
                                    viewModel.searchAtCoordinates(lat, lon, "Seçili Alan", recenter = false)
                                },
                                onRequestLocation = requestOrUseLocation,
                                onDismissPermissionBanner = viewModel::dismissPermissionBanner,
                                onOpenCityPicker = { viewModel.setShowCityPickerSheet(true) },
                                onOpenFilters = { viewModel.setShowFilterSheet(true) },
                                onToggleFree = viewModel::toggleFreeOnly,
                                onToggleAccessible = viewModel::toggleAccessibleOnly,
                                onToggleBabyChange = viewModel::toggleBabyChangeOnly,
                                onToggleOpen247 = viewModel::toggleOpen247Only,
                                onToggleBidet = viewModel::toggleBidetOnly,
                                onSelectAccessScope = viewModel::setAccessScope,
                                onViewportChanged = viewModel::onMapViewportChanged,
                                onSelectToilet = viewModel::selectToilet,
                                onMapLongPress = viewModel::onMapLongPress,
                                onRetry = viewModel::retryFetch
                            )

                            WcBulTab.LIST -> ToiletListScreen(
                                state = state,
                                onSelectToilet = viewModel::selectToilet,
                                onToggleSave = viewModel::toggleSaved,
                                onToggleFree = viewModel::toggleFreeOnly,
                                onToggleAccessible = viewModel::toggleAccessibleOnly,
                                onToggleBabyChange = viewModel::toggleBabyChangeOnly,
                                onToggleOpen247 = viewModel::toggleOpen247Only,
                                onToggleBidet = viewModel::toggleBidetOnly,
                                onOpenFilters = { viewModel.setShowFilterSheet(true) },
                                onClearFilters = viewModel::clearFilters,
                                onOpenCityPicker = { viewModel.setShowCityPickerSheet(true) },
                                onSelectSort = viewModel::setSortOption,
                                onSelectCategory = viewModel::setCategoryFilter,
                                onSelectAccessScope = viewModel::setAccessScope,
                                onRetry = viewModel::retryFetch
                            )

                            WcBulTab.SAVED -> SavedToiletsScreen(
                                savedToilets = state.savedToilets,
                                distanceUnit = state.preferences.distanceUnit,
                                onSelectToilet = viewModel::selectToilet,
                                onToggleSave = viewModel::toggleSaved,
                                onExploreClick = { currentTab = WcBulTab.MAP }
                            )

                            WcBulTab.ADMIN -> AdminPanelScreen(
                                submissions = submissions,
                                cachedCount = state.cachedCount,
                                provinceCount = provinceCount,
                                isSyncing = isSyncing,
                                bulkSyncProgress = bulkSyncProgress,
                                remaining71Progress = remaining71Progress,
                                offlineSaveState = offlineSaveState,
                                bundledImportProgress = bundledImportProgress,
                                osmFeedbackMessage = osmFeedback,
                                onApprove = viewModel::approveSubmission,
                                onReject = viewModel::rejectSubmission,
                                onDelete = viewModel::deleteSubmission,
                                onSendToOsm = viewModel::sendSubmissionToOsm,
                                onClearFeedback = viewModel::clearOsmFeedback,
                                onStartBulkSync = viewModel::startBulkOsmImport,
                                onCancelBulkSync = viewModel::cancelBulkOsmImport,
                                onStartRemaining71 = viewModel::startRemaining71Import,
                                onCancelRemaining71 = viewModel::cancelRemaining71Import,
                                onSaveAllOffline = viewModel::saveAllDataOffline,
                                onImportBundledData = viewModel::importBundledDataset
                            )

                            WcBulTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onSetDefaultRadius = viewModel::setDefaultRadius,
                                onSetDistanceUnit = viewModel::setDistanceUnit,
                                onSetThemeMode = viewModel::setThemeMode,
                                onClearCache = viewModel::clearOfflineCache,
                                onSelectCityPreset = { city ->
                                    viewModel.selectCityPreset(city)
                                    currentTab = WcBulTab.MAP
                                }
                            )
                        }
                    }
                }
            }
        }

        // Long-press New Toilet Addition Form
        state.addToiletCoords?.let { (lat, lon) ->
            AddToiletBottomSheet(
                latitude = lat,
                longitude = lon,
                onDismiss = viewModel::dismissAddToiletSheet,
                onSubmit = { name, category, photoUri, fee, charge, wc, baby, open247, bidet, notes ->
                    viewModel.submitNewToilet(
                        name = name,
                        category = category,
                        latitude = lat,
                        longitude = lon,
                        photoUri = photoUri,
                        feeStatus = fee,
                        chargeText = charge,
                        wheelchair = wc,
                        changingTable = baby,
                        isOpen247 = open247,
                        hasBidet = bidet,
                        notes = notes
                    )
                }
            )
        }

        // Tabbed Restroom Profile Sheet (Genel / Olanaklar / Yorumlar)
        state.selectedPlace?.let { selected ->
            ToiletProfileBottomSheet(
                place = selected,
                reviews = selectedReviews,
                distanceUnit = state.preferences.distanceUnit,
                onDismiss = { viewModel.selectToilet(null) },
                onToggleSave = { viewModel.toggleSaved(selected) },
                onWriteReview = { viewModel.openReviewComposer(null) },
                onEditReview = { review -> viewModel.openReviewComposer(review) },
                onDeleteReview = viewModel::deleteReview
            )

            if (state.showReviewComposer) {
                ReviewComposerSheet(
                    placeName = selected.name,
                    editingReview = state.editingReview,
                    onDismiss = viewModel::closeReviewComposer,
                    onSubmit = { rating, cleanliness, author, comment, tags, editingId ->
                        viewModel.submitReview(
                            osmId = selected.osmId,
                            rating = rating,
                            cleanlinessRating = cleanliness,
                            authorName = author,
                            comment = comment,
                            tags = tags,
                            editingReviewId = editingId
                        )
                    }
                )
            }
        }

        if (state.showFilterSheet) {
            FilterBottomSheet(
                currentFilters = state.filters,
                onDismiss = { viewModel.setShowFilterSheet(false) },
                onApply = viewModel::applyFilterOptions
            )
        }

        if (state.showCityPickerSheet) {
            CityPickerBottomSheet(
                currentLabel = state.centerLabel,
                onDismiss = { viewModel.setShowCityPickerSheet(false) },
                onSelectCity = { city ->
                    viewModel.selectCityPreset(city)
                    currentTab = WcBulTab.MAP
                }
            )
        }
    }
}

@Composable
private fun TabIcon(
    tab: WcBulTab,
    selected: Boolean,
    savedCount: Int,
    pendingCount: Int
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    val badgeCount = when (tab) {
        WcBulTab.SAVED -> savedCount
        WcBulTab.ADMIN -> pendingCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = stringResource(tab.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = iconVector,
            contentDescription = stringResource(tab.labelRes)
        )
    }
}
