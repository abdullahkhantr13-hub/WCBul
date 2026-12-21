package com.example.ui.sheets

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DistanceUnit
import com.example.data.model.FeeStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.data.model.ToiletReview
import com.example.data.model.WheelchairStatus
import com.example.data.model.formatDistance
import com.example.ui.components.CompactRatingPill
import com.example.ui.components.RatingSummaryCard
import com.example.ui.components.ReviewItemCard
import com.example.ui.components.ToiletBadgesRow
import com.example.ui.components.ToiletIntentHelper

fun categoryIcon(category: ToiletCategory): ImageVector = when (category) {
    ToiletCategory.PUBLIC_WC -> Icons.Rounded.Wc
    ToiletCategory.MALL -> Icons.Rounded.LocalMall
    ToiletCategory.FUEL_STATION -> Icons.Rounded.LocalGasStation
    ToiletCategory.PUBLIC_BUILDING -> Icons.Rounded.AccountBalance
    ToiletCategory.TRANSIT -> Icons.Rounded.Train
    ToiletCategory.CAFE_RESTAURANT -> Icons.Rounded.Restaurant
    ToiletCategory.HOTEL -> Icons.Rounded.Hotel
    ToiletCategory.PARK -> Icons.Rounded.Park
    ToiletCategory.USER_ADDED -> Icons.Rounded.Wc
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToiletProfileBottomSheet(
    place: ToiletPlace,
    reviews: List<ToiletReview>,
    distanceUnit: DistanceUnit,
    onDismiss: () -> Unit,
    onToggleSave: () -> Unit,
    onWriteReview: () -> Unit,
    onEditReview: (ToiletReview) -> Unit,
    onDeleteReview: (Long) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(place.osmId) { mutableIntStateOf(0) }
    var reviewPendingDelete by remember { mutableStateOf<ToiletReview?>(null) }

    val tabTitles = listOf("Genel", "Olanaklar", "Yorumlar (${reviews.size})")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Profile Hero Banner (real submitted photo or stylized light-blue/light-brown category banner)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (!place.photoUri.isNullOrBlank()) 170.dp else 108.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    )
            ) {
                if (!place.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = place.photoUri,
                        contentDescription = place.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(170.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                            .align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(place.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column {
                            Text(
                                text = place.category.labelTr,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = place.category.labelTr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!place.photoUri.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (place.averageRating != null && place.reviewCount > 0) {
                    CompactRatingPill(
                        averageRating = place.averageRating,
                        reviewCount = place.reviewCount
                    )
                }
                if (place.distanceMeters > 0) {
                    Text(
                        text = formatDistance(place.distanceMeters, distanceUnit),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${place.walkingMinutes} ${stringResource(R.string.label_walking_time)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { ToiletIntentHelper.openDirections(context, place) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_directions_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_directions))
                }

                FilledTonalButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("detail_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (place.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (place.isSaved) R.string.action_saved else R.string.action_save
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tabbed Profile Bar
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("profile_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> {
                    // GENEL TAB
                    ToiletBadgesRow(place = place)
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    ProfileInfoRow(
                        icon = Icons.Rounded.Euro,
                        label = stringResource(R.string.label_fee),
                        value = when (place.feeStatus) {
                            FeeStatus.FREE -> stringResource(R.string.badge_free)
                            FeeStatus.PAID -> place.chargeText ?: stringResource(R.string.badge_paid)
                            FeeStatus.UNKNOWN -> stringResource(R.string.badge_unknown_fee)
                        }
                    )
                    ProfileInfoRow(
                        icon = Icons.Rounded.Schedule,
                        label = stringResource(R.string.label_opening_hours),
                        value = place.openingHours ?: if (place.isOpen247) "7/24 Açık" else "Belirtilmemiş"
                    )
                    if (!place.access.isNullOrBlank()) {
                        val accessTr = when (place.access.lowercase(java.util.Locale.ROOT)) {
                            "yes", "public" -> "Herkese açık"
                            "customers" -> "Sadece müşterilere"
                            "permissive" -> "İzinli kullanım"
                            "private" -> "Özel"
                            else -> place.access
                        }
                        ProfileInfoRow(
                            icon = Icons.Rounded.LockOpen,
                            label = stringResource(R.string.label_access),
                            value = accessTr
                        )
                    }
                    if (!place.operatorName.isNullOrBlank()) {
                        ProfileInfoRow(
                            icon = Icons.Rounded.Business,
                            label = stringResource(R.string.label_operator),
                            value = place.operatorName
                        )
                    }
                    if (!place.level.isNullOrBlank()) {
                        ProfileInfoRow(
                            icon = Icons.Rounded.Layers,
                            label = stringResource(R.string.label_level),
                            value = place.level
                        )
                    }
                    ProfileInfoRow(
                        icon = Icons.Rounded.Place,
                        label = stringResource(R.string.action_copy_coords),
                        value = place.formattedCoords
                    )
                    if (!place.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = place.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { ToiletIntentHelper.sharePlace(context, place) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_share), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { ToiletIntentHelper.copyCoordinates(context, place) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_copy_coords), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { ToiletIntentHelper.openOsmPage(context, place) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("OSM", maxLines = 1)
                        }
                    }
                    if (place.osmType != "user") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { ToiletIntentHelper.openOsmNote(context, place) },
                                modifier = Modifier.testTag("report_issue_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_report_issue),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // OLANAKLAR TAB
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmenityDetailTile(
                            icon = Icons.Rounded.Accessible,
                            title = "Engelli Erişimi",
                            status = when (place.wheelchair) {
                                WheelchairStatus.YES -> "Tam Uygun"
                                WheelchairStatus.LIMITED -> "Kısmi Erişim"
                                WheelchairStatus.NO -> "Uygun Değil"
                                WheelchairStatus.UNKNOWN -> "Belirtilmemiş"
                            },
                            available = place.wheelchair == WheelchairStatus.YES
                        )
                        AmenityDetailTile(
                            icon = Icons.Rounded.BabyChangingStation,
                            title = "Bebek Bakım Ünitesi",
                            status = if (place.changingTable) "Mevcut" else "Belirtilmemiş",
                            available = place.changingTable
                        )
                        AmenityDetailTile(
                            icon = Icons.Rounded.WaterDrop,
                            title = "Taharet / Bide / Su",
                            status = if (place.hasBidet) "Mevcut" else "Belirtilmemiş",
                            available = place.hasBidet
                        )
                        AmenityDetailTile(
                            icon = Icons.Rounded.Schedule,
                            title = "7/24 Kullanım",
                            status = if (place.isOpen247) "Açık" else "Belirli Saatler",
                            available = place.isOpen247
                        )
                        AmenityDetailTile(
                            icon = Icons.Rounded.Wc,
                            title = "Unisex Kullanım",
                            status = if (place.isUnisex) "Evet" else "Ayrılmış / Belirsiz",
                            available = place.isUnisex
                        )
                        AmenityDetailTile(
                            icon = Icons.Rounded.HomeWork,
                            title = "Konum Tipi",
                            status = if (place.indoor) "Kapalı Alan" else "Açık Alan / Belirsiz",
                            available = place.indoor
                        )
                    }
                }

                else -> {
                    // PUAN & YORUM TAB
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.reviews_section_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        FilledTonalButton(
                            onClick = onWriteReview,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("write_review_button")
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.review_write_button))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.review_local_notice),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (reviews.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.review_empty_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.review_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        RatingSummaryCard(reviews = reviews)
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            reviews.forEach { review ->
                                ReviewItemCard(
                                    review = review,
                                    onEdit = { onEditReview(review) },
                                    onDelete = { reviewPendingDelete = review }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reviewPendingDelete?.let { pending ->
        val reviewDeletedMsg = stringResource(R.string.review_deleted_toast)
        AlertDialog(
            onDismissRequest = { reviewPendingDelete = null },
            title = { Text("Değerlendirmeyi sil?") },
            text = { Text("Bu puan ve yorum kalıcı olarak silinecek.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteReview(pending.id)
                        reviewPendingDelete = null
                        Toast.makeText(
                            context,
                            reviewDeletedMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(stringResource(R.string.review_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewPendingDelete = null }) {
                    Text(stringResource(R.string.review_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(118.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AmenityDetailTile(
    icon: ImageVector,
    title: String,
    status: String,
    available: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (available) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (available) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (available) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (available) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
