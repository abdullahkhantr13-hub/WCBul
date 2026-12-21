package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AccessScope
import com.example.data.model.FeeStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.data.model.WheelchairStatus
import com.example.data.model.formatDistance
import com.example.ui.WcBulUiState
import com.example.ui.components.AccessScopeChipRow
import com.example.ui.components.CompactRatingPill
import com.example.ui.components.FilterChipRow
import com.example.ui.components.ToiletBadgesRow
import com.example.ui.components.ToiletIntentHelper
import com.example.ui.theme.AccessibleBlue
import com.example.ui.theme.AmberPaid
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.LatteBrownSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.TealPrimary
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import kotlin.math.abs

private const val VIEWPORT_DEBOUNCE_MS = 220L
private const val VIEWPORT_BUFFER_RATIO = 0.15
private const val MAX_MARKERS_WIDE_ZOOM = 40
private const val MAX_MARKERS_MID_ZOOM = 90
private const val MAX_MARKERS_CLOSE_ZOOM = 140
private const val MAX_MARKERS_STREET_ZOOM = 200

@Composable
fun MapExploreScreen(
    state: WcBulUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSuggestionClick: (Double, Double, String) -> Unit,
    onSearchArea: (Double, Double) -> Unit,
    onRequestLocation: () -> Unit,
    onDismissPermissionBanner: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleFree: () -> Unit,
    onToggleAccessible: () -> Unit,
    onToggleBabyChange: () -> Unit,
    onToggleOpen247: () -> Unit,
    onToggleBidet: () -> Unit,
    onSelectAccessScope: (AccessScope) -> Unit,
    onViewportChanged: (Double, Double, Double, Double) -> Unit,
    onSelectToilet: (ToiletPlace?) -> Unit,
    onMapLongPress: (Double, Double) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val myLocationTitle = stringResource(R.string.my_location)

    remember {
        Configuration.getInstance().apply {
            userAgentValue = "WCBul-Android/5.4.2 (Universal Restroom Finder)"
            val osmBase = java.io.File(context.cacheDir, "osmdroid").apply { mkdirs() }
            val osmTiles = java.io.File(osmBase, "tiles").apply { mkdirs() }
            osmdroidBasePath = osmBase
            osmdroidTileCache = osmTiles
            load(context, context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE))
        }
        true
    }

    var mapCenter by remember { mutableStateOf(GeoPoint(state.centerLat, state.centerLon)) }
    var showSearchAreaButton by remember { mutableStateOf(false) }
    var visibleBoundingBox by remember { mutableStateOf<BoundingBox?>(null) }
    var currentZoom by remember { mutableDoubleStateOf(15.2) }
    val latestCenterLat by rememberUpdatedState(state.centerLat)
    val latestCenterLon by rememberUpdatedState(state.centerLon)
    val latestOnLongPress by rememberUpdatedState(onMapLongPress)
    val latestOnSelectToilet by rememberUpdatedState(onSelectToilet)
    val latestOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val pendingViewportRunnable = remember { arrayOfNulls<Runnable>(1) }

    val mapEventsOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (p != null) {
                    latestOnLongPress(p.latitude, p.longitude)
                    return true
                }
                return false
            }
        })
    }

    val scheduleViewportSync: (MapView) -> Unit = remember {
        { view ->
            pendingViewportRunnable[0]?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                val current = view.mapCenterGeoPoint()
                val box = view.boundingBox
                mapCenter = current
                visibleBoundingBox = box
                currentZoom = view.zoomLevelDouble
                if (box != null && box.isValidBounds()) {
                    latestOnViewportChanged(box.latSouth, box.latNorth, box.lonWest, box.lonEast)
                }
                val moved = abs(current.latitude - latestCenterLat) > 0.004 ||
                    abs(current.longitude - latestCenterLon) > 0.004
                showSearchAreaButton = moved
            }
            pendingViewportRunnable[0] = runnable
            mainHandler.postDelayed(runnable, VIEWPORT_DEBOUNCE_MS)
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(15.2)
            controller.setCenter(GeoPoint(state.centerLat, state.centerLon))
            overlays.add(0, mapEventsOverlay)
            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    scheduleViewportSync(this@apply)
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    scheduleViewportSync(this@apply)
                    return false
                }
            })
            post {
                visibleBoundingBox = boundingBox
                currentZoom = zoomLevelDouble
            }
        }
    }

    val markerCache = remember { mutableMapOf<String, Drawable>() }
    val renderedMarkers = remember { mutableMapOf<String, Marker>() }
    val renderedMarkerKeys = remember { mutableMapOf<String, String>() }
    val userMarkerRef = remember { arrayOfNulls<Marker>(1) }

    LaunchedEffect(state.mapRecenterToken) {
        if (state.mapRecenterToken > 0L) {
            runCatching {
                mapView.controller.animateTo(GeoPoint(state.centerLat, state.centerLon), 15.4, 500L)
            }
            showSearchAreaButton = false
            scheduleViewportSync(mapView)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            pendingViewportRunnable[0]?.let { mainHandler.removeCallbacks(it) }
            pendingViewportRunnable[0] = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderedMarkers.clear()
            renderedMarkerKeys.clear()
            userMarkerRef[0] = null
            markerCache.clear()
            mapView.onDetach()
        }
    }

    // Lazy viewport culling, zoom-based clustering & marker cap for smooth panning with 12,500+ points.
    val visibleClusterItems = remember(
        state.filteredToilets,
        visibleBoundingBox,
        currentZoom,
        state.selectedPlace?.osmId
    ) {
        val box = visibleBoundingBox
        val inViewport = if (box == null || !box.isValidBounds()) {
            state.filteredToilets
        } else {
            val latPad = abs(box.latNorth - box.latSouth) * VIEWPORT_BUFFER_RATIO
            val lonPad = abs(box.lonEast - box.lonWest) * VIEWPORT_BUFFER_RATIO
            val north = box.latNorth + latPad
            val south = box.latSouth - latPad
            val east = box.lonEast + lonPad
            val west = box.lonWest - lonPad
            state.filteredToilets.filter { place ->
                place.latitude in south..north && place.longitude in west..east
            }
        }

        val selectedId = state.selectedPlace?.osmId
        if (currentZoom < CLUSTER_MAX_ZOOM && box != null && box.isValidBounds() && inViewport.size > 12) {
            val latStep = (abs(box.latNorth - box.latSouth) / CLUSTER_GRID_DIVISIONS).coerceAtLeast(0.002)
            val lonStep = (abs(box.lonEast - box.lonWest) / CLUSTER_GRID_DIVISIONS).coerceAtLeast(0.002)
            val selectedPlace = inViewport.firstOrNull { it.osmId == selectedId }
            val clusterable = if (selectedPlace != null) inViewport.filter { it.osmId != selectedId } else inViewport

            val grouped = clusterable.groupBy { place ->
                val row = (place.latitude / latStep).toInt()
                val col = (place.longitude / lonStep).toInt()
                row to col
            }
            val items = ArrayList<MapRenderItem>(grouped.size + 1)
            grouped.forEach { (cell, list) ->
                if (list.size == 1) {
                    items.add(MapRenderItem.Single(list.first()))
                } else {
                    val avgLat = list.sumOf { it.latitude } / list.size
                    val avgLon = list.sumOf { it.longitude } / list.size
                    items.add(
                        MapRenderItem.Cluster(
                            id = "cluster_${cell.first}_${cell.second}",
                            latitude = avgLat,
                            longitude = avgLon,
                            count = list.size
                        )
                    )
                }
            }
            if (selectedPlace != null) {
                items.add(MapRenderItem.Single(selectedPlace))
            }
            items.take(MAX_MARKERS_MID_ZOOM)
        } else {
            val maxMarkers = when {
                currentZoom < 12.5 -> MAX_MARKERS_WIDE_ZOOM
                currentZoom < 14.0 -> MAX_MARKERS_MID_ZOOM
                currentZoom < 15.5 -> MAX_MARKERS_CLOSE_ZOOM
                else -> MAX_MARKERS_STREET_ZOOM
            }
            val capped = if (inViewport.size > maxMarkers) inViewport.take(maxMarkers) else inViewport
            val selected = state.selectedPlace
            val withSelected = if (selected != null && capped.none { it.osmId == selected.osmId }) {
                capped + selected
            } else {
                capped
            }
            withSelected.map { MapRenderItem.Single(it) }
        }
    }
    val visiblePointCount = remember(visibleClusterItems) {
        visibleClusterItems.sumOf { item ->
            when (item) {
                is MapRenderItem.Single -> 1
                is MapRenderItem.Cluster -> item.count
            }
        }
    }
    val isMarkersCulled = state.filteredToilets.size > visiblePointCount && visiblePointCount > 0

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                var needsInvalidate = false

                // Ensure long-press overlay stays anchored at index 0.
                if (view.overlays.isEmpty() || view.overlays[0] !== mapEventsOverlay) {
                    view.overlays.remove(mapEventsOverlay)
                    view.overlays.add(0, mapEventsOverlay)
                    needsInvalidate = true
                }

                // Update user GPS marker in place.
                val uLat = state.userLat
                val uLon = state.userLon
                if (uLat != null && uLon != null) {
                    val existingUser = userMarkerRef[0]
                    if (existingUser == null) {
                        val userMarker = Marker(view).apply {
                            position = GeoPoint(uLat, uLon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = markerCache.getOrPut("user_dot") {
                                createUserLocationDrawable(context)
                            }
                            title = myLocationTitle
                            setOnMarkerClickListener { _, _ -> true }
                        }
                        userMarkerRef[0] = userMarker
                        view.overlays.add(userMarker)
                        needsInvalidate = true
                    } else if (existingUser.position.latitude != uLat || existingUser.position.longitude != uLon) {
                        existingUser.position = GeoPoint(uLat, uLon)
                        needsInvalidate = true
                    }
                } else if (userMarkerRef[0] != null) {
                    view.overlays.remove(userMarkerRef[0])
                    userMarkerRef[0] = null
                    needsInvalidate = true
                }

                // Incremental marker diffing: remove off-screen/filtered markers & clusters.
                val visibleIds = visibleClusterItems.mapTo(HashSet(visibleClusterItems.size)) { it.key }
                val iterator = renderedMarkers.entries.iterator()
                while (iterator.hasNext()) {
                    val (id, marker) = iterator.next()
                    if (id !in visibleIds) {
                        view.overlays.remove(marker)
                        renderedMarkerKeys.remove(id)
                        iterator.remove()
                        needsInvalidate = true
                    }
                }

                // Add newly visible markers/clusters or update only when visual state changed.
                val selectedId = state.selectedPlace?.osmId
                val clusterColorInt = SkyBluePrimary.toArgb()
                val clusterBorderInt = LatteBrownSecondary.toArgb()
                visibleClusterItems.forEach { item ->
                    when (item) {
                        is MapRenderItem.Cluster -> {
                            val badgeLabel = if (item.count > 99) "99+" else item.count.toString()
                            val visualKey = "cluster_${badgeLabel}"
                            val existing = renderedMarkers[item.id]
                            if (existing == null) {
                                val marker = Marker(view).apply {
                                    position = GeoPoint(item.latitude, item.longitude)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = markerCache.getOrPut(visualKey) {
                                        createClusterDrawable(context, badgeLabel, clusterColorInt, clusterBorderInt)
                                    }
                                    title = "${item.count} nokta"
                                    setOnMarkerClickListener { _, _ ->
                                        val nextZoom = (view.zoomLevelDouble + 1.8).coerceAtMost(18.0)
                                        runCatching {
                                            view.controller.animateTo(GeoPoint(item.latitude, item.longitude), nextZoom, 380L)
                                        }
                                        true
                                    }
                                }
                                renderedMarkers[item.id] = marker
                                renderedMarkerKeys[item.id] = visualKey
                                view.overlays.add(marker)
                                needsInvalidate = true
                            } else {
                                if (renderedMarkerKeys[item.id] != visualKey) {
                                    existing.icon = markerCache.getOrPut(visualKey) {
                                        createClusterDrawable(context, badgeLabel, clusterColorInt, clusterBorderInt)
                                    }
                                    existing.title = "${item.count} nokta"
                                    renderedMarkerKeys[item.id] = visualKey
                                    needsInvalidate = true
                                }
                                if (existing.position.latitude != item.latitude ||
                                    existing.position.longitude != item.longitude
                                ) {
                                    existing.position = GeoPoint(item.latitude, item.longitude)
                                    needsInvalidate = true
                                }
                            }
                        }

                        is MapRenderItem.Single -> {
                            val place = item.place
                            val isSelected = selectedId == place.osmId
                            val isRestricted = !place.isPublic
                            val colorKey = when {
                                isSelected -> "selected"
                                isRestricted -> if (place.category == ToiletCategory.HOTEL) "restricted_hotel" else "restricted"
                                place.category == ToiletCategory.MALL -> "mall"
                                place.category == ToiletCategory.FUEL_STATION -> "fuel"
                                place.category == ToiletCategory.PUBLIC_BUILDING -> "public_bldg"
                                place.category == ToiletCategory.TRANSIT -> "transit"
                                place.feeStatus == FeeStatus.FREE -> "free"
                                place.wheelchair == WheelchairStatus.YES -> "accessible"
                                place.feeStatus == FeeStatus.PAID -> "paid"
                                else -> "default"
                            }
                            val colorInt = when (colorKey) {
                                "restricted_hotel" -> android.graphics.Color.parseColor("#6D4C41")
                                "restricted" -> android.graphics.Color.parseColor("#7B3E5E")
                                "mall" -> LatteBrownSecondary.toArgb()
                                "fuel" -> AmberPaid.toArgb()
                                "public_bldg" -> SkyBluePrimary.toArgb()
                                "transit" -> AccessibleBlue.toArgb()
                                "free" -> EmeraldFree.toArgb()
                                "accessible" -> AccessibleBlue.toArgb()
                                "paid" -> AmberPaid.toArgb()
                                else -> TealPrimary.toArgb()
                            }
                            val sizeDp = if (isSelected) 38 else 28
                            val visualKey = "${colorKey}_${sizeDp}_${isRestricted}_${place.name}"
                            val cacheKey = "${colorKey}_${sizeDp}_$isRestricted"
                            val existing = renderedMarkers[place.osmId]

                            if (existing == null) {
                                val marker = Marker(view).apply {
                                    position = GeoPoint(place.latitude, place.longitude)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = markerCache.getOrPut(cacheKey) {
                                        createPinDrawable(context, colorInt, sizeDp, isSelected, isRestricted)
                                    }
                                    title = place.name
                                    setOnMarkerClickListener { _, _ ->
                                        latestOnSelectToilet(place)
                                        runCatching {
                                            view.controller.animateTo(GeoPoint(place.latitude, place.longitude))
                                        }
                                        true
                                    }
                                }
                                renderedMarkers[place.osmId] = marker
                                renderedMarkerKeys[place.osmId] = visualKey
                                view.overlays.add(marker)
                                needsInvalidate = true
                            } else {
                                val oldKey = renderedMarkerKeys[place.osmId]
                                if (oldKey != visualKey) {
                                    existing.icon = markerCache.getOrPut(cacheKey) {
                                        createPinDrawable(context, colorInt, sizeDp, isSelected, isRestricted)
                                    }
                                    existing.title = place.name
                                    renderedMarkerKeys[place.osmId] = visualKey
                                    needsInvalidate = true
                                }
                                if (existing.position.latitude != place.latitude ||
                                    existing.position.longitude != place.longitude
                                ) {
                                    existing.position = GeoPoint(place.latitude, place.longitude)
                                    needsInvalidate = true
                                }
                            }
                        }
                    }
                }

                if (needsInvalidate) {
                    view.invalidate()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("osm_map_view")
        )

        // Top search bar + filter chips overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = state.centerLabel,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    state.placeSuggestions.firstOrNull()?.let { first ->
                                        onSuggestionClick(first.latitude, first.longitude, first.shortName)
                                    }
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .testTag("search_input")
                        )
                    }

                    if (state.isSearchingPlaces) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onClearSearch()
                                focusManager.clearFocus()
                            },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.clear_filters)
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = onOpenCityPicker,
                        modifier = Modifier.testTag("city_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationCity,
                            contentDescription = stringResource(R.string.choose_city),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Nominatim suggestions dropdown
            AnimatedVisibility(
                visible = state.placeSuggestions.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        state.placeSuggestions.forEachIndexed { index, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        focusManager.clearFocus()
                                        onSuggestionClick(
                                            suggestion.latitude,
                                            suggestion.longitude,
                                            suggestion.shortName
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.shortName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (suggestion.subtitle.isNotBlank()) {
                                        Text(
                                            text = suggestion.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (index < state.placeSuggestions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AccessScopeChipRow(
                selectedScope = state.filters.accessScope,
                onSelectScope = onSelectAccessScope
            )

            Spacer(modifier = Modifier.height(6.dp))

            FilterChipRow(
                filters = state.filters,
                onToggleFree = onToggleFree,
                onToggleAccessible = onToggleAccessible,
                onToggleBabyChange = onToggleBabyChange,
                onToggleOpen247 = onToggleOpen247,
                onToggleBidet = onToggleBidet,
                onOpenFullFilters = onOpenFilters
            )

            // Status / Search this area pill
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSearchAreaButton && !state.isLoading) {
                    Surface(
                        onClick = {
                            showSearchAreaButton = false
                            onSearchArea(mapCenter.latitude, mapCenter.longitude)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 4.dp,
                        modifier = Modifier.testTag("search_this_area_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.refresh_area),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (state.isLoading) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Taranıyor…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else if (state.errorMessage != null) {
                    Surface(
                        onClick = onRetry,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shadowElevation = 3.dp,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = state.errorMessage.take(64),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (state.isFromOfflineCache) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_offline_banner),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                } else if (isMarkersCulled) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("viewport_count_badge")
                    ) {
                        Text(
                            text = "Görünümde $visiblePointCount / ${state.filteredToilets.size} nokta",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else if (!showSearchAreaButton) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                        contentColor = MaterialTheme.colorScheme.secondary,
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "Tuvalet eklemek için haritaya uzun bas",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Bottom controls (GPS FAB + OSM credit + Nearest Preview Card / Permission Prompt)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    SmallFloatingActionButton(
                        onClick = onRetry,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("refresh_map_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.refresh_area)
                        )
                    }
                    FloatingActionButton(
                        onClick = onRequestLocation,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("my_location_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = stringResource(R.string.my_location)
                        )
                    }
                }
            }

            // Permission callout banner (when permission not yet granted)
            AnimatedVisibility(
                visible = !state.hasLocationPermission && state.showPermissionBanner,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.location_permission_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.location_permission_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onDismissPermissionBanner) {
                            Text("Sonra")
                        }
                        Button(
                            onClick = onRequestLocation,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("grant_location_button")
                        ) {
                            Text("İzin Ver")
                        }
                    }
                }
            }

            // Nearest toilet quick preview card (when permission banner hidden or granted)
            val previewPlace = state.filteredToilets.firstOrNull()
            AnimatedVisibility(
                visible = previewPlace != null && (state.hasLocationPermission || !state.showPermissionBanner),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                if (previewPlace != null) {
                    NearestToiletPreviewCard(
                        place = previewPlace,
                        totalCount = state.filteredToilets.size,
                        distanceText = formatDistance(
                            previewPlace.distanceMeters,
                            state.preferences.distanceUnit
                        ),
                        onOpenDetail = { onSelectToilet(previewPlace) },
                        onDirections = { ToiletIntentHelper.openDirections(context, previewPlace) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestToiletPreviewCard(
    place: ToiletPlace,
    totalCount: Int,
    distanceText: String,
    onOpenDetail: () -> Unit,
    onDirections: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenDetail,
        modifier = modifier.testTag("nearest_preview_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "EN YAKIN · $totalCount sonuç",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (place.averageRating != null && place.reviewCount > 0) {
                        CompactRatingPill(
                            averageRating = place.averageRating,
                            reviewCount = place.reviewCount
                        )
                    }
                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${place.walkingMinutes} dk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ToiletBadgesRow(place = place)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("preview_directions_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Git")
                }
            }
        }
    }
}

private const val CLUSTER_MAX_ZOOM = 14.5
private const val CLUSTER_GRID_DIVISIONS = 6.5

private sealed interface MapRenderItem {
    val key: String

    data class Single(val place: ToiletPlace) : MapRenderItem {
        override val key: String get() = place.osmId
    }

    data class Cluster(
        val id: String,
        val latitude: Double,
        val longitude: Double,
        val count: Int
    ) : MapRenderItem {
        override val key: String get() = id
    }
}

private fun MapView.mapCenterGeoPoint(): GeoPoint {
    val c = this.mapCenter
    return GeoPoint(c.latitude, c.longitude)
}

private fun BoundingBox.isValidBounds(): Boolean {
    return latNorth > latSouth && lonEast > lonWest &&
        abs(latNorth - latSouth) < 180.0 && abs(lonEast - lonWest) < 360.0
}

private fun createClusterDrawable(
    context: Context,
    label: String,
    fillColor: Int,
    ringColor: Int
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (40 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val outerRadius = sizePx * 0.45f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 0, 0, 0)
    }
    canvas.drawCircle(cx, cy + density * 1.5f, outerRadius, shadowPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColor
    }
    canvas.drawCircle(cx, cy, outerRadius, ringPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, outerRadius - density * 2f, whitePaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    canvas.drawCircle(cx, cy, outerRadius - density * 4f, fillPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 12f * density
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    sizeDp: Int,
    selected: Boolean,
    restricted: Boolean = false
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * (if (selected) 0.44f else 0.40f)

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 0, 0, 0)
    }
    canvas.drawCircle(cx, cy + density * 1.5f, radius, shadowPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (restricted) android.graphics.Color.parseColor("#F6E4EE") else android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, radius, borderPaint)

    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    canvas.drawCircle(cx, cy, radius - density * (if (selected) 3f else 2.2f), innerPaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    if (restricted) {
        // Draw small horizontal bar inside restricted/customer-only pin for clear distinction
        val halfW = radius * 0.34f
        val halfH = radius * 0.14f
        canvas.drawRoundRect(
            cx - halfW,
            cy - halfH,
            cx + halfW,
            cy + halfH,
            halfH,
            halfH,
            centerPaint
        )
    } else {
        canvas.drawCircle(cx, cy, radius * 0.28f, centerPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserLocationDrawable(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (26 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(60, 11, 110, 117)
    }
    canvas.drawCircle(cx, cy, sizePx * 0.48f, haloPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, sizePx * 0.28f, whitePaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TealPrimary.toArgb()
    }
    canvas.drawCircle(cx, cy, sizePx * 0.20f, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}
