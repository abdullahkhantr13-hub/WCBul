package com.example.ui.sheets

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CityPreset
import com.example.data.model.DistanceUnit
import com.example.data.model.FeeStatus
import com.example.data.model.FilterOptions
import com.example.data.model.ReviewQuickTags
import com.example.data.model.ToiletPlace
import com.example.data.model.ToiletReview
import com.example.data.model.WorldwideCityPresets
import com.example.data.model.formatDistance
import com.example.ui.components.CompactRatingPill
import com.example.ui.components.InteractiveStarRatingBar
import com.example.ui.components.RatingSummaryCard
import com.example.ui.components.ReviewItemCard
import com.example.ui.components.ToiletBadgesRow
import com.example.ui.components.ToiletIntentHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToiletDetailBottomSheet(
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
    var reviewPendingDelete by remember { mutableStateOf<ToiletReview?>(null) }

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
            Text(
                text = place.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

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
            ToiletBadgesRow(place = place)

            Spacer(modifier = Modifier.height(18.dp))

            // Primary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { ToiletIntentHelper.openDirections(context, place) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_directions_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_directions))
                }

                FilledTonalButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .height(50.dp)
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

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Metadata rows
            DetailInfoRow(
                icon = Icons.Rounded.Euro,
                label = stringResource(R.string.label_fee),
                value = when (place.feeStatus) {
                    FeeStatus.FREE -> stringResource(R.string.badge_free)
                    FeeStatus.PAID -> place.chargeText ?: stringResource(R.string.badge_paid)
                    FeeStatus.UNKNOWN -> stringResource(R.string.badge_unknown_fee)
                }
            )

            DetailInfoRow(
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
                DetailInfoRow(
                    icon = Icons.Rounded.LockOpen,
                    label = stringResource(R.string.label_access),
                    value = accessTr
                )
            }

            if (!place.operatorName.isNullOrBlank()) {
                DetailInfoRow(
                    icon = Icons.Rounded.Business,
                    label = stringResource(R.string.label_operator),
                    value = place.operatorName
                )
            }

            if (!place.level.isNullOrBlank()) {
                DetailInfoRow(
                    icon = Icons.Rounded.Layers,
                    label = stringResource(R.string.label_level),
                    value = place.level
                )
            }

            DetailInfoRow(
                icon = Icons.Rounded.Place,
                label = stringResource(R.string.action_copy_coords),
                value = place.formattedCoords
            )

            if (!place.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = place.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Secondary actions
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

            // Reviews section
            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reviews_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = onWriteReview,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("write_review_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RateReview,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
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
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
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
                    Text(
                        stringResource(R.string.review_delete),
                        color = MaterialTheme.colorScheme.error
                    )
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewComposerSheet(
    placeName: String,
    editingReview: ToiletReview?,
    onDismiss: () -> Unit,
    onSubmit: (
        rating: Int,
        cleanlinessRating: Int,
        authorName: String,
        comment: String,
        tags: List<String>,
        editingReviewId: Long?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var rating by remember(editingReview) { mutableIntStateOf(editingReview?.rating ?: 0) }
    var cleanliness by remember(editingReview) { mutableIntStateOf(editingReview?.cleanlinessRating ?: 0) }
    var authorName by remember(editingReview) { mutableStateOf(editingReview?.authorName?.takeIf { it != "Anonim" } ?: "") }
    var comment by remember(editingReview) { mutableStateOf(editingReview?.comment ?: "") }
    var selectedTags by remember(editingReview) { mutableStateOf(editingReview?.tags?.toSet() ?: emptySet()) }
    var showRatingError by remember { mutableStateOf(false) }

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
            Text(
                text = stringResource(
                    if (editingReview != null) R.string.review_edit_title else R.string.review_new_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = placeName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Overall 5-star rating
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (showRatingError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.review_rating_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    InteractiveStarRatingBar(
                        rating = rating,
                        onRatingChange = {
                            rating = it
                            if (cleanliness == 0) cleanliness = it
                            showRatingError = false
                        },
                        starSize = 36.dp,
                        testTagPrefix = "overall_star"
                    )
                    if (showRatingError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.rating_required_error),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cleanliness 5-star rating
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.review_cleanliness_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                InteractiveStarRatingBar(
                    rating = cleanliness,
                    onRatingChange = { cleanliness = it },
                    starSize = 24.dp,
                    showLabel = false,
                    testTagPrefix = "cleanliness_star"
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick tags
            Text(
                text = stringResource(R.string.review_tags_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReviewQuickTags.forEach { tag ->
                    val selected = selectedTags.contains(tag)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedTags = if (selected) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = authorName,
                onValueChange = { authorName = it.take(40) },
                label = { Text(stringResource(R.string.review_name_label)) },
                placeholder = { Text(stringResource(R.string.review_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_author_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it.take(500) },
                label = { Text(stringResource(R.string.review_comment_label)) },
                placeholder = { Text(stringResource(R.string.review_comment_placeholder)) },
                minLines = 3,
                maxLines = 5,
                supportingText = { Text("${comment.length}/500") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_comment_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.review_cancel))
                }
                val reviewSavedMsg = stringResource(R.string.review_saved_toast)
                Button(
                    onClick = {
                        if (rating !in 1..5) {
                            showRatingError = true
                            return@Button
                        }
                        val safeCleanliness = if (cleanliness in 1..5) cleanliness else rating
                        onSubmit(
                            rating,
                            safeCleanliness,
                            authorName,
                            comment,
                            selectedTags.toList(),
                            editingReview?.id
                        )
                        Toast.makeText(
                            context,
                            reviewSavedMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("submit_review_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        stringResource(
                            if (editingReview != null) R.string.review_update else R.string.review_submit
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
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
            modifier = Modifier.width(116.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    currentFilters: FilterOptions,
    onDismiss: () -> Unit,
    onApply: (FilterOptions) -> Unit
) {
    var draft by remember(currentFilters) { mutableStateOf(currentFilters) }
    var radiusFloat by remember(currentFilters) { mutableFloatStateOf(currentFilters.radiusMeters.toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filter_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                TextButton(
                    onClick = {
                        draft = FilterOptions(radiusMeters = radiusFloat.roundToInt())
                    }
                ) {
                    Text(stringResource(R.string.clear_filters))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val roundedRadius = ((radiusFloat / 250f).roundToInt() * 250).coerceIn(500, 5000)
            val radiusText = if (roundedRadius >= 1000) {
                String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.1f km", roundedRadius / 1000.0)
                    .replace(",0 ", " ")
                    .replace(".0 ", " ")
            } else {
                "$roundedRadius m"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.radius_label),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = radiusText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = radiusFloat,
                onValueChange = { radiusFloat = it },
                valueRange = 500f..5000f,
                steps = 17
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.label_features),
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = draft.freeOnly,
                    onClick = { draft = draft.copy(freeOnly = !draft.freeOnly) },
                    label = { Text(stringResource(R.string.filter_free)) },
                    leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = draft.accessibleOnly,
                    onClick = { draft = draft.copy(accessibleOnly = !draft.accessibleOnly) },
                    label = { Text(stringResource(R.string.filter_accessible)) },
                    leadingIcon = { Icon(Icons.Rounded.Accessible, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = draft.babyChangeOnly,
                    onClick = { draft = draft.copy(babyChangeOnly = !draft.babyChangeOnly) },
                    label = { Text(stringResource(R.string.filter_baby_change)) },
                    leadingIcon = { Icon(Icons.Rounded.BabyChangingStation, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = draft.open247Only,
                    onClick = { draft = draft.copy(open247Only = !draft.open247Only) },
                    label = { Text(stringResource(R.string.filter_open_247)) },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = draft.bidetOnly,
                    onClick = { draft = draft.copy(bidetOnly = !draft.bidetOnly) },
                    label = { Text(stringResource(R.string.filter_bidet)) },
                    leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = draft.unisexOnly,
                    onClick = { draft = draft.copy(unisexOnly = !draft.unisexOnly) },
                    label = { Text(stringResource(R.string.filter_unisex)) },
                    leadingIcon = { Icon(Icons.Rounded.Wc, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = { onApply(draft.copy(radiusMeters = roundedRadius)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_filters_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.apply_filters))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerBottomSheet(
    currentLabel: String,
    onDismiss: () -> Unit,
    onSelectCity: (CityPreset) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Dünya Geneli Hızlı Şehir Seç",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                items(WorldwideCityPresets) { city ->
                    val isSelected = city.name == currentLabel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCity(city) }
                            .padding(vertical = 13.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = city.country,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
