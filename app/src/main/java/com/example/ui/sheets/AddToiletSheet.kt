package com.example.ui.sheets

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.model.FeeStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.WheelchairStatus
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddToiletBottomSheet(
    latitude: Double,
    longitude: Double,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: ToiletCategory,
        photoUri: Uri?,
        feeStatus: FeeStatus,
        chargeText: String?,
        wheelchair: WheelchairStatus,
        changingTable: Boolean,
        isOpen247: Boolean,
        hasBidet: Boolean,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ToiletCategory.PUBLIC_WC) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var feeStatus by remember { mutableStateOf(FeeStatus.FREE) }
    var chargeText by remember { mutableStateOf("") }
    var accessible by remember { mutableStateOf(false) }
    var babyChange by remember { mutableStateOf(false) }
    var open247 by remember { mutableStateOf(false) }
    var hasBidet by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri
        }
    }

    val selectableCategories = listOf(
        ToiletCategory.PUBLIC_WC,
        ToiletCategory.MALL,
        ToiletCategory.FUEL_STATION,
        ToiletCategory.PUBLIC_BUILDING,
        ToiletCategory.TRANSIT,
        ToiletCategory.CAFE_RESTAURANT,
        ToiletCategory.HOTEL,
        ToiletCategory.PARK
    )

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
                text = "Yeni Tuvalet Ekle",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Coordinates badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.5f, %.5f", latitude, longitude),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Photo Picker box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("pick_toilet_photo_box"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (photoUri != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Seçilen tuvalet fotoğrafı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        IconButton(
                            onClick = { photoUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fotoğrafı kaldır")
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Fotoğraf Ekle (İsteğe bağlı)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Galeriden seçmek için dokun",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    nameError = false
                },
                label = { Text("Tuvalet / Mekan Adı *") },
                placeholder = { Text("Örn: Forum AVM Zemin Kat WC") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Lütfen bir isim gir.") }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_toilet_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Tuvalet Türü",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectableCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelTr) },
                        modifier = Modifier.testTag("add_category_${cat.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Ücret Durumu",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    FeeStatus.FREE to "Ücretsiz",
                    FeeStatus.PAID to "Ücretli",
                    FeeStatus.UNKNOWN to "Belirsiz"
                )
                options.forEachIndexed { idx, (status, label) ->
                    SegmentedButton(
                        selected = feeStatus == status,
                        onClick = { feeStatus = status },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size)
                    ) {
                        Text(label)
                    }
                }
            }

            if (feeStatus == FeeStatus.PAID) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = chargeText,
                    onValueChange = { chargeText = it.take(30) },
                    label = { Text("Ücret Tutarı (isteğe bağlı)") },
                    placeholder = { Text("Örn: 10 TL / 1 €") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Olanaklar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = accessible,
                    onClick = { accessible = !accessible },
                    label = { Text("Engelli Uygun") },
                    leadingIcon = { Icon(Icons.Rounded.Accessible, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = babyChange,
                    onClick = { babyChange = !babyChange },
                    label = { Text("Bebek Bakım") },
                    leadingIcon = { Icon(Icons.Rounded.BabyChangingStation, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = open247,
                    onClick = { open247 = !open247 },
                    label = { Text("7/24 Açık") },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = hasBidet,
                    onClick = { hasBidet = !hasBidet },
                    label = { Text("Taharet / Su") },
                    leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Not / Tarif (isteğe bağlı)") },
                placeholder = { Text("Kat bilgisi, temizlik durumu, şifre veya giriş tarifi…") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.add_toilet_local_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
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
                    Text("Vazgeç")
                }
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            nameError = true
                            return@Button
                        }
                        onSubmit(
                            name,
                            category,
                            photoUri,
                            feeStatus,
                            chargeText,
                            if (accessible) WheelchairStatus.YES else WheelchairStatus.UNKNOWN,
                            babyChange,
                            open247,
                            hasBidet,
                            notes
                        )
                        Toast.makeText(
                            context,
                            "Başvuru kaydedildi ve Admin onay kuyruğuna eklendi!",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("submit_new_toilet_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Onaya Gönder")
                }
            }
        }
    }
}
