package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DistanceUnit
import com.example.data.model.ToiletPlace
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ToiletCard

@Composable
fun SavedToiletsScreen(
    savedToilets: List<ToiletPlace>,
    distanceUnit: DistanceUnit,
    onSelectToilet: (ToiletPlace) -> Unit,
    onToggleSave: (ToiletPlace) -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_saved),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Çevrimdışı erişime hazır ${savedToilets.size} nokta",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (savedToilets.isEmpty()) {
            EmptyStateView(
                imageRes = R.drawable.img_empty_saved_1797693423396,
                title = stringResource(R.string.empty_saved_title),
                description = stringResource(R.string.empty_saved_desc),
                actionLabel = "Haritaya Dön",
                onAction = onExploreClick,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .testTag("saved_toilets_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedToilets, key = { it.osmId }) { place ->
                        ToiletCard(
                            place = place,
                            distanceUnit = distanceUnit,
                            showDistance = false,
                            onClick = { onSelectToilet(place) },
                            onToggleSave = { onToggleSave(place) }
                        )
                    }
                }
            }
        }
    }
}
