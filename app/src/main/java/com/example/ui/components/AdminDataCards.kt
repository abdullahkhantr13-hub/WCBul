package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BulkSyncProgress
import com.example.data.model.BundledImportProgress
import com.example.data.model.OfflineExportState
import java.text.NumberFormat
import java.util.Locale

private val turkishLocale: Locale = Locale.forLanguageTag("tr-TR")

fun formatCountTr(count: Int): String {
    return NumberFormat.getIntegerInstance(turkishLocale).format(count)
}

@Composable
private fun highContrastPrimaryButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
)

@Composable
private fun highContrastTonalButtonColors() = ButtonDefaults.filledTonalButtonColors(
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
)

@Composable
private fun highContrastOutlinedButtonColors() = ButtonDefaults.outlinedButtonColors(
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
)

private fun activeOperationSummary(
    remaining71Progress: BulkSyncProgress,
    bulkSyncProgress: BulkSyncProgress,
    bundledImportProgress: BundledImportProgress,
    offlineSaveState: OfflineExportState
): String? {
    if (remaining71Progress.isRunning) {
        val pct = if (remaining71Progress.totalRegions > 0) {
            (remaining71Progress.completedRegions * 100) / remaining71Progress.totalRegions
        } else 0
        val region = remaining71Progress.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        return "Canlı tarama sürüyor (%$pct$region)"
    }
    if (bulkSyncProgress.isRunning) {
        val pct = if (bulkSyncProgress.totalRegions > 0) {
            (bulkSyncProgress.completedRegions * 100) / bulkSyncProgress.totalRegions
        } else 0
        val region = bulkSyncProgress.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        return "Şehir taraması sürüyor (%$pct$region)"
    }
    if (bundledImportProgress.isRunning) {
        val count = if (bundledImportProgress.importedCount > 0) {
            " • ${formatCountTr(bundledImportProgress.importedCount)} nokta"
        } else ""
        return "Veriler yükleniyor$count"
    }
    if (offlineSaveState.isRunning) {
        return "Çevrimdışı yedek kaydediliyor…"
    }
    return null
}

/**
 * Single, calm, non-technical status card shown at the top of Admin & Veri Paneli.
 * Replaces the previous 3 overlapping cards with one clear status summary,
 * one primary action (turns into progress + cancel when running), and a safe reset link.
 */
@Composable
fun OfflineDataHeroCard(
    cachedCount: Int,
    provinceCount: Int = 0,
    isSyncing: Boolean = false,
    bulkSyncProgress: BulkSyncProgress,
    remaining71Progress: BulkSyncProgress,
    offlineSaveState: OfflineExportState,
    bundledImportProgress: BundledImportProgress,
    onStartUpdate: () -> Unit,
    onCancelLiveSync: () -> Unit,
    onDownloadInitial: () -> Unit,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }

    val isLiveScanRunning = remaining71Progress.isRunning || bulkSyncProgress.isRunning
    val isAnyBusy = isSyncing || isLiveScanRunning || bundledImportProgress.isRunning || offlineSaveState.isRunning
    val resolvedProvinceCount = when {
        provinceCount > 0 -> provinceCount
        cachedCount >= 70_000 -> 81
        else -> 0
    }
    val isFullTurkeyReady = resolvedProvinceCount >= 81 || cachedCount >= 70_000

    val activeSummary = activeOperationSummary(
        remaining71Progress = remaining71Progress,
        bulkSyncProgress = bulkSyncProgress,
        bundledImportProgress = bundledImportProgress,
        offlineSaveState = offlineSaveState
    )

    val badgeColors = when {
        isAnyBusy -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        cachedCount > 0 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    val badgeLabel = when {
        isAnyBusy -> "Güncelleniyor"
        cachedCount > 0 -> "Hazır"
        else -> "Yüklenmedi"
    }

    val statusLine = when {
        isFullTurkeyReady -> "$resolvedProvinceCount İl Hazır • ${formatCountTr(cachedCount)} nokta cihazda kayıtlı (Çevrimdışı kullanıma hazır)"
        cachedCount > 0 -> "${formatCountTr(cachedCount)} nokta cihazda kayıtlı (Çevrimdışı kullanıma hazır)"
        else -> "81 il paketi ilk açılışta otomatik olarak yüklenir"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAnyBusy) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeColors.first),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isAnyBusy -> Icons.Rounded.Sync
                                cachedCount > 0 -> Icons.Rounded.CloudDone
                                else -> Icons.Rounded.CloudDownload
                            },
                            contentDescription = null,
                            tint = badgeColors.second,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Çevrimdışı Veri Durumu",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFullTurkeyReady && !isAnyBusy) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Tüm Türkiye çevrimdışı hazır",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeColors.first
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColors.second,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = statusLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Active progress bar & concise step label
            AnimatedVisibility(
                visible = isAnyBusy,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    val progressTuple = when {
                        remaining71Progress.isRunning -> {
                            val ratio = if (remaining71Progress.totalRegions > 0) {
                                (remaining71Progress.completedRegions.toFloat() / remaining71Progress.totalRegions.toFloat())
                                    .coerceIn(0f, 1f)
                            } else null
                            val pct = ratio?.let { (it * 100).toInt() } ?: 0
                            val region = remaining71Progress.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Triple(ratio, "Güncelleniyor... (%$pct)$region", "${remaining71Progress.completedRegions}/${remaining71Progress.totalRegions}")
                        }
                        bulkSyncProgress.isRunning -> {
                            val ratio = if (bulkSyncProgress.totalRegions > 0) {
                                (bulkSyncProgress.completedRegions.toFloat() / bulkSyncProgress.totalRegions.toFloat())
                                    .coerceIn(0f, 1f)
                            } else null
                            val pct = ratio?.let { (it * 100).toInt() } ?: 0
                            val region = bulkSyncProgress.currentRegion.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Triple(ratio, "Güncelleniyor... (%$pct)$region", "${bulkSyncProgress.completedRegions}/${bulkSyncProgress.totalRegions}")
                        }
                        else -> Triple(null, activeSummary ?: "İşlem sürüyor…", null)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progressTuple.second,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val rightLabel = progressTuple.third
                        if (rightLabel != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = rightLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val progressRatio = progressTuple.first
                    if (progressRatio != null) {
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Single primary CTA (switches cleanly to Cancel when live scan runs)
            if (isLiveScanRunning) {
                OutlinedButton(
                    onClick = onCancelLiveSync,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cancel_primary_sync_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Durdur",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            } else {
                Button(
                    onClick = if (cachedCount == 0) onDownloadInitial else onStartUpdate,
                    enabled = !isAnyBusy,
                    colors = highContrastPrimaryButtonColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("primary_offline_action_button")
                ) {
                    Icon(
                        imageVector = if (cachedCount == 0) Icons.Rounded.CloudDownload else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            bundledImportProgress.isRunning -> "Yükleniyor…"
                            offlineSaveState.isRunning -> "Kaydediliyor…"
                            cachedCount == 0 -> "81 İli Yükle"
                            else -> "Verileri Güncelle"
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Secondary quiet action (single line, never clips) + single-sentence reassurance note
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = { showResetDialog = true },
                    enabled = !isAnyBusy,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_default_data_text_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Varsayılana Sıfırla",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "Favorileriniz ve eklediğiniz noktalar korunur.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Varsayılana Sıfırla") },
            text = {
                Text("Çevrimdışı noktalar uygulama içi varsayılan paketle yenilenecek. Kayıtlı favorileriniz ve eklediğiniz noktalar silinmez.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetToDefault()
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Yeniden Yükle", maxLines = 1)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Vazgeç", maxLines = 1)
                }
            }
        )
    }
}

/**
 * Collapsible accordion (default CLOSED) housing all power-user / technical controls:
 * offline snapshot backup, bundled JSON/GZIP import & reset, live Overpass scans, and OSM write token.
 */
@Composable
fun AdvancedDataToolsAccordion(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    cachedCount: Int,
    isSyncing: Boolean = false,
    bulkSyncProgress: BulkSyncProgress,
    remaining71Progress: BulkSyncProgress,
    offlineSaveState: OfflineExportState,
    bundledImportProgress: BundledImportProgress,
    osmToken: String,
    onOsmTokenChange: (String) -> Unit,
    showTokenField: Boolean,
    onToggleTokenField: () -> Unit,
    onStartBulkSync: () -> Unit,
    onCancelBulkSync: () -> Unit,
    onStartRemaining71: () -> Unit,
    onCancelRemaining71: () -> Unit,
    onSaveAllOffline: () -> Unit,
    onImportBundledData: (resetExisting: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "advanced_tools_chevron"
    )

    val activeSummary = activeOperationSummary(
        remaining71Progress = remaining71Progress,
        bulkSyncProgress = bulkSyncProgress,
        bundledImportProgress = bundledImportProgress,
        offlineSaveState = offlineSaveState
    )
    val isAnyBusy = isSyncing || activeSummary != null

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Accordion Header (min 56.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { onToggleExpanded() }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("advanced_data_tools_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Gelişmiş Ayarlar",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeSummary ?: "Canlı güncelleme, yedekleme, yerel paket ve katkı ayarları",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeSummary != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Kapat" else "Aç",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 1) Offline Backup Snapshot
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Çevrimdışı Yedekleme",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Mevcut tüm yerel kayıtları cihaz içi özel alana anlık yedek dosyası olarak kaydeder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        offlineSaveState.statusMessage?.let { status ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onSaveAllOffline,
                            enabled = !isAnyBusy && cachedCount > 0,
                            colors = highContrastTonalButtonColors(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_all_offline_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (offlineSaveState.isRunning) "Kaydediliyor…" else "Yedek Kaydet",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 2) Bundled Offline Dataset Import / Reset
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Yerel Veri Paketi (Offline JSON / GZIP)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "assets/data/wcbul_data.json.gz içindeki 76.280+ kaydı 1000'li toplu işlemle Room veritabanına aktarır. Favoriler ve başvurular korunur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        bundledImportProgress.statusMessage?.let { status ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onImportBundledData(false) },
                                enabled = !isAnyBusy,
                                colors = highContrastPrimaryButtonColors(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_bundled_data_button")
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "İçe Aktar",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onImportBundledData(true) },
                                enabled = !isAnyBusy,
                                colors = highContrastOutlinedButtonColors(),
                                border = BorderStroke(
                                    1.dp,
                                    if (isAnyBusy) MaterialTheme.colorScheme.outlineVariant
                                    else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_bundled_data_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sıfırla",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 3) Live Overpass Sync (81 Provinces & 16 Major Cities)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Canlı Bölge Taraması (Overpass API)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Token gerekmez • Tam il sınırı (admin_level=4) • 3 yedekli sunucu (overpass-api.de, kumi.systems, lz4) • 429/504 backoff ve 4 sn bekleme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        remaining71Progress.lastMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (remaining71Progress.isRunning) {
                                OutlinedButton(
                                    onClick = onCancelRemaining71,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("cancel_remaining_71_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Durdur", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onStartRemaining71,
                                    enabled = !isAnyBusy,
                                    colors = highContrastTonalButtonColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("start_remaining_71_button")
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("İl Bazlı Tara", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            if (bulkSyncProgress.isRunning) {
                                OutlinedButton(
                                    onClick = onCancelBulkSync,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Durdur", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onStartBulkSync,
                                    enabled = !isAnyBusy,
                                    colors = highContrastOutlinedButtonColors(),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAnyBusy) MaterialTheme.colorScheme.outlineVariant
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("start_bulk_osm_sync_button")
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("16 Şehir Tara", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        bulkSyncProgress.lastMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 4) Optional OSM OAuth2 Write Token
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "OSM Katkı Tokenı (Sadece Yazma)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Veri okuma ve güncelleme için gerekmez",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onToggleTokenField,
                                shape = RoundedCornerShape(10.dp),
                                colors = highContrastOutlinedButtonColors(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (showTokenField) "Gizle" else "Ayarla",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        AnimatedVisibility(visible = showTokenField) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = osmToken,
                                    onValueChange = onOsmTokenChange,
                                    label = { Text("OSM OAuth2 Bearer Token (isteğe bağlı)") },
                                    placeholder = { Text("Sadece onaylanan kayıtları OSM'e göndermek için") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Token girmeden de tüm verileri indirebilirsin. Onaylanan kullanıcı kayıtlarını XML olarak kopyalayabilir veya OSM iD Editörde açabilirsin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
