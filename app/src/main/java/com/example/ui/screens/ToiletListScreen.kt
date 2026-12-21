package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import com.example.R
import com.example.data.model.AccessScope
import com.example.data.model.SortOption
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.ui.WcBulUiState
import com.example.ui.components.AccessScopeChipRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FilterChipRow
import com.example.ui.components.ToiletCard

@Composable
fun ToiletListScreen(
    state: WcBulUiState,
    onSelectToilet: (ToiletPlace) -> Unit,
    onToggleSave: (ToiletPlace) -> Unit,
    onToggleFree: () -> Unit,
    onToggleAccessible: () -> Unit,
    onToggleBabyChange: () -> Unit,
    onToggleOpen247: () -> Unit,
    onToggleBidet: () -> Unit,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onSelectCategory: (ToiletCategory?) -> Unit,
    onSelectAccessScope: (AccessScope) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.centerLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.label_results_count, state.filteredToilets.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("list_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_retry)
                    )
                }
                FilledTonalIconButton(
                    onClick = onOpenCityPicker,
                    modifier = Modifier.testTag("list_city_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationCity,
                        contentDescription = stringResource(R.string.choose_city),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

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

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val catOptions = listOf(
                null to "Tüm Türler",
                ToiletCategory.PUBLIC_WC to "Halka Açık WC",
                ToiletCategory.MALL to "AVM",
                ToiletCategory.FUEL_STATION to "Petrol İst.",
                ToiletCategory.PUBLIC_BUILDING to "Kamu Binası",
                ToiletCategory.TRANSIT to "İstasyon",
                ToiletCategory.CAFE_RESTAURANT to "Kafe / Rest.",
                ToiletCategory.HOTEL to "Otel"
            )
            catOptions.forEach { (cat, label) ->
                FilterChip(
                    selected = state.filters.categoryFilter == cat,
                    onClick = { onSelectCategory(cat) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("cat_chip_${cat?.name ?: "ALL"}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 16.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            SegmentedButton(
                selected = state.sortOption == SortOption.NEAREST,
                onClick = { onSelectSort(SortOption.NEAREST) },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("sort_nearest_button")
            ) {
                Text(stringResource(R.string.sort_nearest))
            }
            SegmentedButton(
                selected = state.sortOption == SortOption.TOP_RATED,
                onClick = { onSelectSort(SortOption.TOP_RATED) },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("sort_top_rated_button")
            ) {
                Text(stringResource(R.string.sort_top_rated))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.isFromOfflineCache) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.label_offline_banner),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        when {
            state.isLoading && state.allToilets.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Çevredeki tuvaletler aranıyor…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            state.errorMessage != null && state.filteredToilets.isEmpty() -> {
                EmptyStateView(
                    imageRes = R.drawable.img_hero_map_art_1797693421375,
                    title = "Bağlantı kurulamadı",
                    description = state.errorMessage,
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
            }

            state.filteredToilets.isEmpty() -> {
                EmptyStateView(
                    imageRes = R.drawable.img_hero_map_art_1797693421375,
                    title = stringResource(R.string.empty_list_title),
                    description = stringResource(R.string.empty_list_desc),
                    actionLabel = if (state.filters.activeChipCount > 0) {
                        stringResource(R.string.clear_filters)
                    } else {
                        stringResource(R.string.choose_city)
                    },
                    onAction = if (state.filters.activeChipCount > 0) onClearFilters else onOpenCityPicker,
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .testTag("toilet_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.filteredToilets, key = { it.osmId }) { place ->
                            ToiletCard(
                                place = place,
                                distanceUnit = state.preferences.distanceUnit,
                                onClick = { onSelectToilet(place) },
                                onToggleSave = { onToggleSave(place) }
                            )
                        }
                    }
                }
            }
        }
    }
}
