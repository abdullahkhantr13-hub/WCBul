package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ToiletReview
import com.example.ui.theme.AmberDarkPaid
import com.example.ui.theme.AmberDarkPaidContainer
import com.example.ui.theme.AmberOnPaidContainer
import com.example.ui.theme.AmberPaid
import com.example.ui.theme.AmberPaidContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

private val StarGoldLight = Color(0xFFD98200)
private val StarGoldDark = Color(0xFFF6BE5E)

@Composable
fun starGoldColor(): Color = if (isSystemInDarkTheme()) StarGoldDark else StarGoldLight

@Composable
fun CompactRatingPill(
    averageRating: Double,
    reviewCount: Int,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val formatted = String.format(Locale.forLanguageTag("tr-TR"), "%.1f", averageRating)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (isDark) AmberDarkPaidContainer else AmberPaidContainer,
        contentColor = if (isDark) AmberDarkPaid else AmberOnPaidContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = starGoldColor(),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$formatted ($reviewCount)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun StaticStarRow(
    rating: Double,
    starSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val gold = starGoldColor()
    val emptyTint = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier.semantics {
            contentDescription = String.format(Locale.getDefault(), "5 üzerinden %.1f yıldız", rating)
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 1..5) {
            val icon = when {
                rating >= index - 0.25 -> Icons.Rounded.Star
                rating >= floor(index - 0.75) && rating >= index - 0.75 -> Icons.Rounded.StarHalf
                else -> Icons.Outlined.StarOutline
            }
            val tint = if (rating >= index - 0.75) gold else emptyTint
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun InteractiveStarRatingBar(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    starSize: Dp = 32.dp,
    showLabel: Boolean = true,
    testTagPrefix: String = "star_rating",
    modifier: Modifier = Modifier
) {
    val gold = starGoldColor()
    val emptyTint = MaterialTheme.colorScheme.outlineVariant
    val caption = when (rating) {
        1 -> "Çok Kötü"
        2 -> "Zayıf"
        3 -> "Orta"
        4 -> "İyi"
        5 -> "Mükemmel"
        else -> "Puan seç"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (star in 1..5) {
                val isSelected = star <= rating
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "star_scale_$star"
                )
                IconButton(
                    onClick = { onRatingChange(star) },
                    modifier = Modifier.testTag("${testTagPrefix}_$star")
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = "$star yıldız",
                        tint = if (isSelected) gold else emptyTint,
                        modifier = Modifier
                            .size(starSize)
                            .scale(scale)
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (rating > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RatingSummaryCard(
    reviews: List<ToiletReview>,
    modifier: Modifier = Modifier
) {
    val count = reviews.size
    val average = if (count > 0) reviews.map { it.rating }.average() else 0.0
    val formattedAvg = String.format(Locale.forLanguageTag("tr-TR"), "%.1f", average)
    val gold = starGoldColor()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(86.dp)
            ) {
                Text(
                    text = formattedAvg,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StaticStarRow(rating = average, starSize = 14.dp)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.review_count_format, count),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (star in 5 downTo 1) {
                    val starCount = reviews.count { it.rating == star }
                    val fraction = if (count > 0) starCount.toFloat() / count.toFloat() else 0f
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$star",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(10.dp)
                        )
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = gold,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "$starCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewItemCard(
    review: ToiletReview,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initial = review.authorName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("review_item_${review.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StaticStarRow(rating = review.rating.toDouble(), starSize = 14.dp)
                        Text(
                            text = formatRelativeTime(review.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_review_${review.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.review_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_review_${review.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.review_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CleaningServices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Temizlik: ${review.cleanlinessRating}/5",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (review.comment.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (review.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    review.tags.forEach { tag ->
                        val isNegative = tag == "Koku Var" || tag == "Bakımsız"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isNegative) AmberPaidContainer
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = if (isNegative) AmberPaid
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(timestampMillis: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val diffMin = diffMs / 60_000L
    val diffHour = diffMin / 60L
    val diffDay = diffHour / 24L
    return when {
        diffMin < 1 -> "Az önce"
        diffMin < 60 -> "$diffMin dk önce"
        diffHour < 24 -> "$diffHour sa önce"
        diffDay < 7 -> "$diffDay gün önce"
        else -> SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date(timestampMillis))
    }
}
