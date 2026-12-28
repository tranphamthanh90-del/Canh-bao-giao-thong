package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlertKind
import com.example.model.RoadPoint
import com.example.ui.components.SignBadge
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onImportJson,
                            colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = null,
                                tint = SignWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("  " + stringResource(R.string.data_import_json), color = SignWhite)
                        }

                        OutlinedButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("  " + stringResource(R.string.data_export_json), color = TextPrimary)
                        }

                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSafe,
                                contentColor = CockpitObsidian
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_point_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.data_add_point),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // OSM Nearby Telemetry Pill
                    Surface(
                        color = CockpitSurfaceHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = null,
                                tint = TelemetryCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.data_osm_nearby_format, state.osmPoints.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (state.customPoints.isEmpty()) {
                item {
                    Surface(
                        color = CockpitSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.data_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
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
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CockpitOutline),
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
                    color = TextPrimary
                )
                Text(
                    text = String.format(Locale.US, "%.5f, %.5f", point.lat, point.lng),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_point_${point.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_point),
                    tint = CrimsonAlert,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AddRoadPointDialog(
    defaultLat: Double,
    defaultLng: Double,
    onDismiss: () -> Unit,
    onConfirm: (AlertKind, String, Double, Double, Int?) -> Unit
) {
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
        containerColor = CockpitSurface,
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
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.foundation.layout.FlowRow(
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
                            label = { Text(kind.shortLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên cảnh báo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedKind == AlertKind.SPEED_LIMIT) {
                    androidx.compose.foundation.layout.FlowRow(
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
                                label = { Text("$spd km/h") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it.filter { c -> c.isDigit() } },
                        label = { Text("Giới hạn tốc độ (km/h)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Vĩ độ (Lat)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Kinh độ (Lng)") },
                        singleLine = true,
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSafe,
                    contentColor = CockpitObsidian
                )
            ) {
                Text("Lưu điểm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = TextSecondary)
            }
        }
    )
}
