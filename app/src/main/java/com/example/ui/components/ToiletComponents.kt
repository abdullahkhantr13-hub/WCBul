package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccessScope
import com.example.data.model.DistanceUnit
import com.example.data.model.FeeStatus
import com.example.data.model.FilterOptions
import com.example.data.model.ToiletPlace
import com.example.data.model.WheelchairStatus
import com.example.data.model.formatDistance
import com.example.ui.theme.AccessibleBlue
import com.example.ui.theme.AccessibleBlueContainer
import com.example.ui.theme.AccessibleDarkBlue
import com.example.ui.theme.AccessibleDarkBlueContainer
import com.example.ui.theme.AccessibleOnBlueContainer
import com.example.ui.theme.AmberDarkPaid
import com.example.ui.theme.AmberDarkPaidContainer
import com.example.ui.theme.AmberOnPaidContainer
import com.example.ui.theme.AmberPaid
import com.example.ui.theme.AmberPaidContainer
import com.example.ui.theme.EmeraldDarkFree
import com.example.ui.theme.EmeraldDarkFreeContainer
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.EmeraldFreeContainer
import com.example.ui.theme.EmeraldOnFreeContainer

@Composable
fun AmenityBadge(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToiletBadgesRow(place: ToiletPlace, modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!place.isPublic) {
            val isCustomers = place.accessType == "customers"
            AmenityBadge(
                label = if (isCustomers) "Müşteriye Özel" else "Halka Kapalı",
                icon = if (isCustomers) Icons.Rounded.Storefront else Icons.Rounded.Lock,
                containerColor = if (isDark) Color(0xFF4A2538) else Color(0xFFF6E4EE),
                contentColor = if (isDark) Color(0xFFF3BDD8) else Color(0xFF7B3E5E)
            )
        } else if (place.accessType == "public") {
            AmenityBadge(
                label = "Halka Açık",
                icon = Icons.Rounded.Public,
                containerColor = if (isDark) EmeraldDarkFreeContainer else EmeraldFreeContainer,
                contentColor = if (isDark) EmeraldDarkFree else EmeraldOnFreeContainer
            )
        }
        when (place.feeStatus) {
            FeeStatus.FREE -> AmenityBadge(
                label = stringResource(R.string.badge_free),
                icon = Icons.Rounded.CheckCircle,
                containerColor = if (isDark) EmeraldDarkFreeContainer else EmeraldFreeContainer,
                contentColor = if (isDark) EmeraldDarkFree else EmeraldOnFreeContainer
            )
            FeeStatus.PAID -> AmenityBadge(
                label = place.chargeText ?: stringResource(R.string.badge_paid),
                icon = Icons.Rounded.Euro,
                containerColor = if (isDark) AmberDarkPaidContainer else AmberPaidContainer,
                contentColor = if (isDark) AmberDarkPaid else AmberOnPaidContainer
            )
            FeeStatus.UNKNOWN -> Unit
        }

        when (place.wheelchair) {
            WheelchairStatus.YES -> AmenityBadge(
                label = stringResource(R.string.badge_accessible),
                icon = Icons.Rounded.Accessible,
                containerColor = if (isDark) AccessibleDarkBlueContainer else AccessibleBlueContainer,
                contentColor = if (isDark) AccessibleDarkBlue else AccessibleOnBlueContainer
            )
            WheelchairStatus.LIMITED -> AmenityBadge(
                label = stringResource(R.string.badge_limited_accessible),
                icon = Icons.Rounded.Accessible,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            else -> Unit
        }

        if (place.changingTable) {
            AmenityBadge(
                label = stringResource(R.string.badge_baby_change),
                icon = Icons.Rounded.BabyChangingStation,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (place.isOpen247) {
            AmenityBadge(
                label = stringResource(R.string.badge_247),
                icon = Icons.Rounded.Schedule,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        if (place.hasBidet) {
            AmenityBadge(
                label = stringResource(R.string.badge_bidet),
                icon = Icons.Rounded.WaterDrop,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (place.isUnisex) {
            AmenityBadge(
                label = stringResource(R.string.badge_unisex),
                icon = Icons.Rounded.Wc,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ToiletCard(
    place: ToiletPlace,
    distanceUnit: DistanceUnit,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    showDistance: Boolean = true
) {
    val accentColor = when {
        place.feeStatus == FeeStatus.FREE -> EmeraldFree
        place.wheelchair == WheelchairStatus.YES -> AccessibleBlue
        place.feeStatus == FeeStatus.PAID -> AmberPaid
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("toilet_card_${place.osmId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = com.example.ui.sheets.categoryIcon(place.category),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.category.labelTr,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (place.averageRating != null && place.reviewCount > 0) {
                        CompactRatingPill(
                            averageRating = place.averageRating,
                            reviewCount = place.reviewCount
                        )
                    }
                    if (showDistance) {
                        Text(
                            text = formatDistance(place.distanceMeters, distanceUnit),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${place.walkingMinutes} ${stringResource(R.string.label_walking_time)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (!place.operatorName.isNullOrBlank()) {
                        Text(
                            text = place.operatorName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!place.openingHours.isNullOrBlank() && !place.isOpen247) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = place.openingHours,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                ToiletBadgesRow(place = place)
            }

            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.testTag("save_button_${place.osmId}")
            ) {
                Icon(
                    imageVector = if (place.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = stringResource(
                        if (place.isSaved) R.string.action_saved else R.string.action_save
                    ),
                    tint = if (place.isSaved) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun mapOverlayChipColors(
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) = FilterChipDefaults.elevatedFilterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = selectedContainerColor,
    selectedLabelColor = selectedContentColor,
    selectedLeadingIconColor = selectedContentColor
)

@Composable
private fun mapOverlayChipElevation(isSelected: Boolean) =
    FilterChipDefaults.elevatedFilterChipElevation(
        elevation = if (isSelected) 4.dp else 3.dp,
        pressedElevation = 5.dp,
        focusedElevation = 4.dp,
        hoveredElevation = 4.dp
    )

@Composable
private fun mapOverlayChipBorder(isSelected: Boolean): BorderStroke? =
    if (isSelected) null
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

@Composable
fun AccessScopeChipRow(
    selectedScope: AccessScope,
    onSelectScope: (AccessScope) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val options = listOf(
            AccessScope.ALL to "Tümü",
            AccessScope.PUBLIC_ONLY to "Halka Açık",
            AccessScope.PRIVATE_OR_CUSTOMERS to "Halka Kapalı / Müşteriye Özel"
        )
        options.forEach { (scope, label) ->
            val isSelected = selectedScope == scope
            val colors = when (scope) {
                AccessScope.PUBLIC_ONLY -> mapOverlayChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                AccessScope.PRIVATE_OR_CUSTOMERS -> mapOverlayChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                AccessScope.ALL -> mapOverlayChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            val icon = when (scope) {
                AccessScope.ALL -> null
                AccessScope.PUBLIC_ONLY -> Icons.Rounded.Public
                AccessScope.PRIVATE_OR_CUSTOMERS -> Icons.Rounded.Lock
            }
            ElevatedFilterChip(
                selected = isSelected,
                onClick = { onSelectScope(scope) },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = icon?.let {
                    {
                        Icon(
                            imageVector = it,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                shape = CircleShape,
                colors = colors,
                elevation = mapOverlayChipElevation(isSelected),
                border = mapOverlayChipBorder(isSelected),
                modifier = Modifier.testTag("access_scope_${scope.name}")
            )
        }
    }
}

@Composable
fun FilterChipRow(
    filters: FilterOptions,
    onToggleFree: () -> Unit,
    onToggleAccessible: () -> Unit,
    onToggleBabyChange: () -> Unit,
    onToggleOpen247: () -> Unit,
    onToggleBidet: () -> Unit,
    onOpenFullFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultChipColors = mapOverlayChipColors()
    val freeChipColors = mapOverlayChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
        selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer
    )
    val accessibleChipColors = mapOverlayChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    val filtersActive = filters.activeChipCount > 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ElevatedFilterChip(
            selected = filtersActive,
            onClick = onOpenFullFilters,
            label = {
                val radiusLabel = if (filters.radiusMeters >= 1000) {
                    "${filters.radiusMeters / 1000.0} km".replace(".0 ", " ")
                } else {
                    "${filters.radiusMeters} m"
                }
                Text(
                    text = if (filtersActive) "$radiusLabel · ${filters.activeChipCount}" else radiusLabel,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.filter_title),
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = defaultChipColors,
            elevation = mapOverlayChipElevation(filtersActive),
            border = mapOverlayChipBorder(filtersActive),
            modifier = Modifier.testTag("open_filters_chip")
        )

        ElevatedFilterChip(
            selected = filters.freeOnly,
            onClick = onToggleFree,
            label = {
                Text(
                    text = stringResource(R.string.filter_free),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = freeChipColors,
            elevation = mapOverlayChipElevation(filters.freeOnly),
            border = mapOverlayChipBorder(filters.freeOnly),
            modifier = Modifier.testTag("filter_free_chip")
        )

        ElevatedFilterChip(
            selected = filters.accessibleOnly,
            onClick = onToggleAccessible,
            label = {
                Text(
                    text = stringResource(R.string.filter_accessible),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Accessible,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = accessibleChipColors,
            elevation = mapOverlayChipElevation(filters.accessibleOnly),
            border = mapOverlayChipBorder(filters.accessibleOnly),
            modifier = Modifier.testTag("filter_accessible_chip")
        )

        ElevatedFilterChip(
            selected = filters.babyChangeOnly,
            onClick = onToggleBabyChange,
            label = {
                Text(
                    text = stringResource(R.string.filter_baby_change),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.BabyChangingStation,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = defaultChipColors,
            elevation = mapOverlayChipElevation(filters.babyChangeOnly),
            border = mapOverlayChipBorder(filters.babyChangeOnly),
            modifier = Modifier.testTag("filter_baby_chip")
        )

        ElevatedFilterChip(
            selected = filters.open247Only,
            onClick = onToggleOpen247,
            label = {
                Text(
                    text = stringResource(R.string.filter_open_247),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = defaultChipColors,
            elevation = mapOverlayChipElevation(filters.open247Only),
            border = mapOverlayChipBorder(filters.open247Only),
            modifier = Modifier.testTag("filter_247_chip")
        )

        ElevatedFilterChip(
            selected = filters.bidetOnly,
            onClick = onToggleBidet,
            label = {
                Text(
                    text = stringResource(R.string.filter_bidet),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            shape = CircleShape,
            colors = defaultChipColors,
            elevation = mapOverlayChipElevation(filters.bidetOnly),
            border = mapOverlayChipBorder(filters.bidetOnly),
            modifier = Modifier.testTag("filter_bidet_chip")
        )
    }
}

@Composable
fun EmptyStateView(
    @DrawableRes imageRes: Int,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

object ToiletIntentHelper {
    fun openDirections(context: Context, place: ToiletPlace) {
        val label = Uri.encode(place.name)
        val geoUri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}($label)")
        val intent = Intent(Intent.ACTION_VIEW, geoUri)
        val launchedGeo = try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else false
        } catch (_: Exception) {
            false
        }
        if (!launchedGeo) {
            val webUri = Uri.parse(
                "https://www.openstreetmap.org/directions?route=;${place.latitude},${place.longitude}"
            )
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_no_map_app),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun openOsmPage(context: Context, place: ToiletPlace) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(place.osmUrl))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_no_map_app),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openOsmNote(context: Context, place: ToiletPlace) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(place.osmNoteUrl))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_no_map_app),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun sharePlace(context: Context, place: ToiletPlace) {
        val shareText = buildString {
            appendLine(place.name)
            appendLine("Konum: https://www.openstreetmap.org/?mlat=${place.latitude}&mlon=${place.longitude}#map=18/${place.latitude}/${place.longitude}")
            if (place.feeStatus == FeeStatus.FREE) appendLine("• Ücretsiz")
            if (place.wheelchair == WheelchairStatus.YES) appendLine("• Engelli erişimine uygun")
            if (place.changingTable) appendLine("• Bebek bakım ünitesi mevcut")
            if (place.isOpen247) appendLine("• 7/24 açık")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        try {
            context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.action_share)))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_no_map_app),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun copyCoordinates(context: Context, place: ToiletPlace) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("coords", place.formattedCoords))
        Toast.makeText(
            context,
            context.getString(R.string.toast_coords_copied),
            Toast.LENGTH_SHORT
        ).show()
    }
}
