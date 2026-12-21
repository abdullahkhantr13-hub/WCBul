package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BulkSyncProgress
import com.example.data.model.BundledImportProgress
import com.example.data.model.OfflineExportState
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserSubmission
import com.example.data.remote.OsmChangesetXmlBuilder
import com.example.ui.components.AdvancedDataToolsAccordion
import com.example.ui.components.OfflineDataHeroCard
import com.example.ui.components.formatCountTr
import java.util.Locale

@Composable
fun AdminPanelScreen(
    submissions: List<UserSubmission>,
    cachedCount: Int,
    provinceCount: Int = 0,
    isSyncing: Boolean = false,
    bulkSyncProgress: BulkSyncProgress,
    remaining71Progress: BulkSyncProgress,
    offlineSaveState: OfflineExportState,
    bundledImportProgress: BundledImportProgress,
    osmFeedbackMessage: String?,
    onApprove: (UserSubmission) -> Unit,
    onReject: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onSendToOsm: (UserSubmission, String) -> Unit,
    onClearFeedback: () -> Unit,
    onStartBulkSync: () -> Unit,
    onCancelBulkSync: () -> Unit,
    onStartRemaining71: () -> Unit,
    onCancelRemaining71: () -> Unit,
    onSaveAllOffline: () -> Unit,
    onImportBundledData: (resetExisting: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filterStatus by remember { mutableStateOf<SubmissionStatus?>(null) }
    var osmToken by remember { mutableStateOf("") }
    var showTokenField by remember { mutableStateOf(false) }
    var advancedToolsExpanded by remember { mutableStateOf(false) }
    var pendingOsmUpload by remember { mutableStateOf<UserSubmission?>(null) }

    val visibleSubmissions = if (filterStatus == null) submissions
    else submissions.filter { it.status == filterStatus }

    val pendingCount = submissions.count { it.status == SubmissionStatus.PENDING }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("admin_panel_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column {
                        Text(
                            text = "Admin & Veri Paneli",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${formatCountTr(cachedCount)} kayıt • $pendingCount bekleyen başvuru",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Single, clean primary status card (replaces the 3 overlapping technical cards)
            item {
                OfflineDataHeroCard(
                    cachedCount = cachedCount,
                    provinceCount = provinceCount,
                    isSyncing = isSyncing,
                    bulkSyncProgress = bulkSyncProgress,
                    remaining71Progress = remaining71Progress,
                    offlineSaveState = offlineSaveState,
                    bundledImportProgress = bundledImportProgress,
                    onStartUpdate = onStartRemaining71,
                    onCancelLiveSync = {
                        if (remaining71Progress.isRunning) onCancelRemaining71()
                        if (bulkSyncProgress.isRunning) onCancelBulkSync()
                    },
                    onDownloadInitial = { onImportBundledData(false) },
                    onResetToDefault = { onImportBundledData(true) }
                )
            }

            // Collapsible accordion (default closed) for technical/power-user controls
            item {
                AdvancedDataToolsAccordion(
                    expanded = advancedToolsExpanded,
                    onToggleExpanded = { advancedToolsExpanded = !advancedToolsExpanded },
                    cachedCount = cachedCount,
                    isSyncing = isSyncing,
                    bulkSyncProgress = bulkSyncProgress,
                    remaining71Progress = remaining71Progress,
                    offlineSaveState = offlineSaveState,
                    bundledImportProgress = bundledImportProgress,
                    osmToken = osmToken,
                    onOsmTokenChange = { osmToken = it },
                    showTokenField = showTokenField,
                    onToggleTokenField = { showTokenField = !showTokenField },
                    onStartBulkSync = onStartBulkSync,
                    onCancelBulkSync = onCancelBulkSync,
                    onStartRemaining71 = onStartRemaining71,
                    onCancelRemaining71 = onCancelRemaining71,
                    onSaveAllOffline = onSaveAllOffline,
                    onImportBundledData = onImportBundledData
                )
            }

            // Status feedback banner
            if (!osmFeedbackMessage.isNullOrBlank()) {
                item {
                    Surface(
                        onClick = onClearFeedback,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = osmFeedbackMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }

            // Section header for user submissions
            item {
                Text(
                    text = "Topluluk Başvuruları",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Submission Status Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("Tümü (${submissions.size})", maxLines = 1) }
                    )
                    SubmissionStatus.entries.forEach { st ->
                        val count = submissions.count { it.status == st }
                        FilterChip(
                            selected = filterStatus == st,
                            onClick = { filterStatus = st },
                            label = { Text("${st.labelTr} ($count)", maxLines = 1) }
                        )
                    }
                }
            }

            if (visibleSubmissions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Henüz kullanıcı başvurusu yok",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Harita üzerinde herhangi bir noktaya uzun basarak yeni tuvalet ekleyebilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(visibleSubmissions, key = { it.id }) { sub ->
                    AdminSubmissionCard(
                        submission = sub,
                        osmToken = osmToken,
                        onApprove = { onApprove(sub) },
                        onReject = { onReject(sub.id) },
                        onDelete = { onDelete(sub.id) },
                        onSendToOsm = {
                            if (osmToken.isBlank()) {
                                Toast.makeText(
                                    context,
                                    "Doğrudan yükleme için Gelişmiş Ayarlar'dan OSM Token gir veya iD Editörde aç.",
                                    Toast.LENGTH_LONG
                                ).show()
                                advancedToolsExpanded = true
                                showTokenField = true
                            } else {
                                pendingOsmUpload = sub
                            }
                        },
                        onCopyXml = {
                            val xml = OsmChangesetXmlBuilder.buildNodeXml(sub, "NEW_CHANGESET")
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            if (cb != null) {
                                cb.setPrimaryClip(ClipData.newPlainText("osm_xml", xml))
                                Toast.makeText(context, "OSM Node XML kopyalandı", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Pano erişilemedi", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenOsmEditor = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sub.osmEditUrl)))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Tarayıcı açılamadı", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }

    pendingOsmUpload?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingOsmUpload = null },
            title = { Text(stringResource(R.string.osm_upload_confirm_title)) },
            text = { Text(stringResource(R.string.osm_upload_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingOsmUpload = null
                        onSendToOsm(target, osmToken)
                    }
                ) {
                    Text(stringResource(R.string.osm_upload_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOsmUpload = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun AdminSubmissionCard(
    submission: UserSubmission,
    osmToken: String,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit,
    onSendToOsm: () -> Unit,
    onCopyXml: () -> Unit,
    onOpenOsmEditor: () -> Unit
) {
    val statusColors = when (submission.status) {
        SubmissionStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SubmissionStatus.APPROVED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        SubmissionStatus.SENT_TO_OSM -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        SubmissionStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("submission_card_${submission.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                if (!submission.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = submission.photoUri,
                        contentDescription = submission.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColors.first,
                        contentColor = statusColors.second
                    ) {
                        Text(
                            text = submission.status.labelTr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = submission.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${submission.category.labelTr} • ${String.format(Locale.US, "%.5f, %.5f", submission.latitude, submission.longitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (submission.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = submission.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            submission.osmChangesetId?.let { cs ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "OSM Changeset: $cs",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            if (submission.status == SubmissionStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_submission_${submission.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Onayla", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reddet", maxLines = 1)
                    }
                }
            }

            if (submission.status == SubmissionStatus.APPROVED || submission.status == SubmissionStatus.SENT_TO_OSM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSendToOsm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_osm_${submission.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (osmToken.isNotBlank()) "OSM'e Gönder" else "OSM Gönder",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onCopyXml,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = "XML Kopyala", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onOpenOsmEditor,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "OSM iD Editör", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
