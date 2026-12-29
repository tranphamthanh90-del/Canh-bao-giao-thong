package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlertKind
import com.example.model.RoadPoint
import com.example.ui.components.SignBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.VietDriveTheme
import com.example.viewmodel.VietDriveUiState
import java.util.Locale

@Composable
fun DataVaultScreen(
    state: VietDriveUiState,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit,
    onAddManualPoint: (AlertKind, String, Double, Double, Int?) -> Unit,
    onDeletePoint: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VietDriveTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.data_vault_title_format, state.customPoints.size),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onImportJson,
                            colors = ButtonDefaults.buttonColors(containerColor = c.primaryAction),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = SignWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("  " + stringResource(R.string.data_import_json), color = SignWhite)
                        }

                        OutlinedButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, c.outline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = c.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("  " + stringResource(R.string.data_export_json), color = c.textPrimary)
                        }

                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_point_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.data_add_point),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // OSM Nearby Telemetry Pill
                    Surface(
                        color = c.surfaceHigh,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, c.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.secondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null,
                                    tint = c.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.data_osm_nearby_format, state.osmPoints.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            if (state.customPoints.isEmpty()) {
                item {
                    Surface(
                        color = c.surface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, c.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = c.textMuted,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.data_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(state.customPoints, key = { it.id }) { point ->
                    RoadPointCard(
                        point = point,
                        onDelete = { onDeletePoint(point.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddRoadPointDialog(
            defaultLat = state.gpsReading?.lat ?: 10.7769,
            defaultLng = state.gpsReading?.lng ?: 106.7009,
            onDismiss = { showAddDialog = false },
            onConfirm = { kind, title, lat, lng, value ->
                onAddManualPoint(kind, title, lat, lng, value)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RoadPointCard(
    point: RoadPoint,
    onDelete: () -> Unit
) {
    val c = VietDriveTheme.colors
    Surface(
        color = c.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(if (c.isGlass) 1.2.dp else 1.dp, c.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("road_point_card_${point.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SignBadge(
                kind = point.kind,
                value = point.value,
                size = 46.dp,
                contentDesc = stringResource(R.string.cd_road_sign)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = point.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary
                )
                Text(
                    text = String.format(Locale.US, "%.5f, %.5f", point.lat, point.lng),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .background(c.danger.copy(alpha = 0.14f), CircleShape)
                    .testTag("delete_point_${point.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_point),
                    tint = c.danger,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRoadPointDialog(
    defaultLat: Double,
    defaultLng: Double,
    onDismiss: () -> Unit,
    onConfirm: (AlertKind, String, Double, Double, Int?) -> Unit
) {
    val c = VietDriveTheme.colors
    var selectedKind by remember { mutableStateOf(AlertKind.SPEED_CAMERA) }
    var title by remember { mutableStateOf(AlertKind.SPEED_CAMERA.defaultTitle) }
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultLat)) }
    var lngText by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultLng)) }
    var speedText by remember { mutableStateOf("50") }

    val selectableKinds = listOf(
        AlertKind.SPEED_LIMIT,
        AlertKind.RESIDENTIAL_START,
        AlertKind.RESIDENTIAL_END,
        AlertKind.SPEED_CAMERA,
        AlertKind.TRAFFIC_LIGHT,
        AlertKind.NO_OVERTAKING,
        AlertKind.NO_STOPPING,
        AlertKind.NO_PARKING,
        AlertKind.NO_LEFT_TURN,
        AlertKind.NO_RIGHT_TURN,
        AlertKind.NO_U_TURN,
        AlertKind.NO_ENTRY
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (c.isGlass) c.chromeBar else c.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SignBadge(
                    kind = selectedKind,
                    value = speedText.toIntOrNull() ?: 50,
                    size = 44.dp
                )
                Text(
                    text = "Thêm điểm cảnh báo",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selectableKinds.forEach { kind ->
                        FilterChip(
                            selected = selectedKind == kind,
                            onClick = {
                                selectedKind = kind
                                title = kind.defaultTitle
                            },
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(kind.shortLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên cảnh báo") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedKind == AlertKind.SPEED_LIMIT) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(40, 50, 60, 70, 80, 90, 100, 120).forEach { spd ->
                            FilterChip(
                                selected = speedText == spd.toString(),
                                onClick = {
                                    speedText = spd.toString()
                                    title = "GIỚI HẠN TỐC ĐỘ $spd KM/H"
                                },
                                shape = RoundedCornerShape(14.dp),
                                label = { Text("$spd km/h") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Giới hạn tốc độ (km/h)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Vĩ độ (Lat)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Kinh độ (Lng)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull() ?: defaultLat
                    val lng = lngText.toDoubleOrNull() ?: defaultLng
                    val speedVal = if (selectedKind == AlertKind.SPEED_LIMIT) {
                        speedText.toIntOrNull() ?: 50
                    } else null
                    onConfirm(selectedKind, title, lat, lng, speedVal)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                )
            ) {
                Text("Lưu điểm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = c.textSecondary)
            }
        }
    )
}
