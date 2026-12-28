package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricMoped
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlertKind
import com.example.model.VehicleType
import com.example.ui.components.SignBadge
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionDeep
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDeep
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EmeraldSafeDeep
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.SimIndigo
import com.example.ui.theme.SimIndigoDeep
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryCyanDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VietDriveUiState
import kotlin.math.roundToInt

@Composable
fun HudScreen(
    state: VietDriveUiState,
    onRequestLocationPermission: () -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onToggleUrban: () -> Unit,
    onToggleDualRoad: () -> Unit,
    onToggleVoice: () -> Unit,
    onPinLocation: (AlertKind, String, String, Int?) -> Unit,
    onToggleSimMode: () -> Unit,
    onSimSpeedChange: (Int) -> Unit,
    onSimAlert: (AlertKind, Int) -> Unit,
    onSimToggleLimit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showSpeedPinDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.locationPermissionGranted && !state.simMode) {
                Surface(
                    color = TelemetryCyanDeep,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cần quyền Vị trí (GPS)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Để đo tốc độ thực tế và cảnh báo camera phía trước.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = onRequestLocationPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("grant_gps_button")
                        ) {
                            Text(stringResource(R.string.grant_gps_permission), color = SignWhite)
                        }
                    }
                }
            }

            // 1. Vehicle Quick Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleType.entries.forEach { vehicle ->
                    val selected = state.settings.vehicle == vehicle
                    val icon = when (vehicle) {
                        VehicleType.MOTORBIKE -> Icons.Default.TwoWheeler
                        VehicleType.CAR -> Icons.Default.DirectionsCar
                        VehicleType.MOPED -> Icons.Default.ElectricMoped
                        VehicleType.TRUCK -> Icons.Default.LocalShipping
                    }
                    Surface(
                        onClick = { onSelectVehicle(vehicle) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) EmeraldSafeDeep else CockpitSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) EmeraldSafe else CockpitOutline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("vehicle_${vehicle.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = vehicle.fullLabel,
                                tint = if (selected) EmeraldSafe else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = vehicle.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Hero Cockpit Speedometer HUD Card (with live P.127 Speed Limit & R.420/R.421 Residential Sign)
            CockpitSpeedometerCard(
                state = state,
                onToggleUrban = onToggleUrban
            )

            // 3. Quick Environment Controls (Urban / Road Type / Voice)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickToggleTile(
                    label = if (state.settings.isUrban) {
                        stringResource(R.string.urban_inside)
                    } else {
                        stringResource(R.string.urban_outside)
                    },
                    icon = if (state.settings.isUrban) Icons.Default.Apartment else Icons.Default.Landscape,
                    containerColor = if (state.settings.isUrban) AmberCautionDeep else TelemetryCyanDeep,
                    borderColor = if (state.settings.isUrban) AmberCaution else TelemetryCyan,
                    contentColor = if (state.settings.isUrban) AmberOnContainer else TelemetryCyan,
                    onClick = onToggleUrban,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_urban_button")
                )

                QuickToggleTile(
                    label = if (state.settings.isDualRoad) {
                        stringResource(R.string.road_dual)
                    } else {
                        stringResource(R.string.road_two_way)
                    },
                    icon = Icons.Default.Route,
                    containerColor = CockpitSurfaceHigh,
                    borderColor = CockpitOutline,
                    contentColor = TextPrimary,
                    onClick = onToggleDualRoad,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_dual_road_button")
                )

                QuickToggleTile(
                    label = if (state.settings.voiceEnabled) {
                        stringResource(R.string.voice_on)
                    } else {
                        stringResource(R.string.voice_off)
                    },
                    icon = if (state.settings.voiceEnabled) {
                        Icons.AutoMirrored.Filled.VolumeUp
                    } else {
                        Icons.AutoMirrored.Filled.VolumeOff
                    },
                    containerColor = if (state.settings.voiceEnabled) EmeraldSafeDeep else CockpitSurface,
                    borderColor = if (state.settings.voiceEnabled) EmeraldSafe else CockpitOutline,
                    contentColor = if (state.settings.voiceEnabled) EmeraldOnContainer else TextMuted,
                    onClick = onToggleVoice,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_voice_button")
                )
            }

            // 4. 1-Tap Quick Pinning Card
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddLocationAlt,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.pin_section_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinActionButton(
                            text = stringResource(R.string.pin_speed_limit),
                            containerColor = CrimsonAlertDeep,
                            borderColor = CrimsonAlert,
                            onClick = { showSpeedPinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_speed_limit_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_residential_start),
                            containerColor = AmberCautionDeep,
                            borderColor = AmberCaution,
                            onClick = {
                                onPinLocation(
                                    AlertKind.RESIDENTIAL_START,
                                    AlertKind.RESIDENTIAL_START.defaultTitle,
                                    AlertKind.RESIDENTIAL_START.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_residential_start_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_residential_end),
                            containerColor = EmeraldSafeDeep,
                            borderColor = EmeraldSafe,
                            onClick = {
                                onPinLocation(
                                    AlertKind.RESIDENTIAL_END,
                                    AlertKind.RESIDENTIAL_END.defaultTitle,
                                    AlertKind.RESIDENTIAL_END.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_residential_end_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinActionButton(
                            text = stringResource(R.string.pin_camera),
                            containerColor = TelemetryCyanDeep,
                            borderColor = TelemetryBlue,
                            onClick = {
                                onPinLocation(
                                    AlertKind.SPEED_CAMERA,
                                    AlertKind.SPEED_CAMERA.defaultTitle,
                                    AlertKind.SPEED_CAMERA.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_camera_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_traffic_light),
                            containerColor = AmberCautionDeep,
                            borderColor = AmberCaution,
                            onClick = {
                                onPinLocation(
                                    AlertKind.TRAFFIC_LIGHT,
                                    AlertKind.TRAFFIC_LIGHT.defaultTitle,
                                    AlertKind.TRAFFIC_LIGHT.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_traffic_light_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_no_overtaking),
                            containerColor = CrimsonAlertDeep,
                            borderColor = CrimsonAlert,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_OVERTAKING,
                                    AlertKind.NO_OVERTAKING.defaultTitle,
                                    AlertKind.NO_OVERTAKING.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_overtaking_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinActionButton(
                            text = stringResource(R.string.pin_no_stopping),
                            containerColor = CrimsonAlertDeep,
                            borderColor = CrimsonAlert,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_STOPPING,
                                    AlertKind.NO_STOPPING.defaultTitle,
                                    AlertKind.NO_STOPPING.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_stopping_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_no_parking),
                            containerColor = TelemetryCyanDeep,
                            borderColor = TelemetryCyan,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_PARKING,
                                    AlertKind.NO_PARKING.defaultTitle,
                                    AlertKind.NO_PARKING.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_parking_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_no_left),
                            containerColor = CrimsonAlertDeep,
                            borderColor = CrimsonAlert,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_LEFT_TURN,
                                    AlertKind.NO_LEFT_TURN.defaultTitle,
                                    AlertKind.NO_LEFT_TURN.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_left_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinActionButton(
                            text = stringResource(R.string.pin_no_uturn),
                            containerColor = AmberCautionDeep,
                            borderColor = AmberCaution,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_U_TURN,
                                    AlertKind.NO_U_TURN.defaultTitle,
                                    AlertKind.NO_U_TURN.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_uturn_button")
                        )
                        PinActionButton(
                            text = stringResource(R.string.pin_no_entry),
                            containerColor = CrimsonAlertDeep,
                            borderColor = CrimsonAlert,
                            onClick = {
                                onPinLocation(
                                    AlertKind.NO_ENTRY,
                                    AlertKind.NO_ENTRY.defaultTitle,
                                    AlertKind.NO_ENTRY.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_no_entry_button")
                        )
                    }
                }
            }

            // 5. Home Simulation Mode Card
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.simMode) SimIndigo else SimIndigo.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = SimIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.sim_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = SimIndigo
                            )
                        }
                        Switch(
                            checked = state.simMode,
                            onCheckedChange = { onToggleSimMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SignWhite,
                                checkedTrackColor = SimIndigo
                            ),
                            modifier = Modifier.testTag("sim_mode_switch")
                        )
                    }

                    AnimatedVisibility(visible = state.simMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.sim_speed_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${state.simSpeedKmh} km/h",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSafe
                                )
                            }

                            Slider(
                                value = state.simSpeedKmh.toFloat(),
                                onValueChange = { onSimSpeedChange(it.roundToInt()) },
                                valueRange = 0f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = SimIndigo,
                                    activeTrackColor = SimIndigo
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sim_speed_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_residential_in),
                                    onClick = { onSimAlert(AlertKind.RESIDENTIAL_START, 150) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_residential_in_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_residential_out),
                                    onClick = { onSimAlert(AlertKind.RESIDENTIAL_END, 150) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_residential_out_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_speed_limit),
                                    onClick = onSimToggleLimit,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_limit_button")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_camera),
                                    onClick = { onSimAlert(AlertKind.SPEED_CAMERA, 160) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_camera_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_traffic_light),
                                    onClick = { onSimAlert(AlertKind.TRAFFIC_LIGHT, 140) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_traffic_light_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_no_overtaking),
                                    onClick = { onSimAlert(AlertKind.NO_OVERTAKING, 120) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_no_overtaking_button")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_no_stopping),
                                    onClick = { onSimAlert(AlertKind.NO_STOPPING, 100) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_no_stopping_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_no_parking),
                                    onClick = { onSimAlert(AlertKind.NO_PARKING, 110) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_no_parking_button")
                                )
                                SimActionButton(
                                    text = stringResource(R.string.sim_test_no_left),
                                    onClick = { onSimAlert(AlertKind.NO_LEFT_TURN, 90) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sim_no_left_button")
                                )
                            }
                        }
                    }
                }
            }

            // 6. Live GPS Telemetry Status & Author Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = state.gpsStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.hud_author_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("hud_author_footer")
                )
            }
        }
    }

    if (showSpeedPinDialog) {
        SpeedLimitPinDialog(
            onDismiss = { showSpeedPinDialog = false },
            onSelectSpeed = { speedKmh ->
                showSpeedPinDialog = false
                onPinLocation(
                    AlertKind.SPEED_LIMIT,
                    "GIỚI HẠN TỐC ĐỘ $speedKmh KM/H",
                    "Phía trước biển báo giới hạn tốc độ $speedKmh ki lô mét trên giờ",
                    speedKmh
                )
            }
        )
    }
}

@Composable
private fun SpeedLimitPinDialog(
    onDismiss: () -> Unit,
    onSelectSpeed: (Int) -> Unit
) {
    val speedOptions = listOf(40, 50, 60, 70, 80, 90, 100, 120)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitSurface,
        title = {
            Text(
                text = stringResource(R.string.pin_speed_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                speedOptions.chunked(4).forEach { rowValues ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowValues.forEach { spd ->
                            Surface(
                                onClick = { onSelectSpeed(spd) },
                                shape = RoundedCornerShape(14.dp),
                                color = CockpitSurfaceHigh,
                                border = BorderStroke(1.dp, CockpitOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("pin_speed_option_$spd")
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SignBadge(
                                        kind = AlertKind.SPEED_LIMIT,
                                        value = spd,
                                        size = 48.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CockpitSpeedometerCard(
    state: VietDriveUiState,
    onToggleUrban: () -> Unit
) {
    val speedColor by animateColorAsState(
        targetValue = when {
            state.isOverspeed -> CrimsonAlert
            state.isNearLimit -> AmberCaution
            else -> EmeraldSafe
        },
        label = "hud_speed_color"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            state.isOverspeed -> CrimsonAlert
            state.isNearLimit -> AmberCaution.copy(alpha = 0.7f)
            else -> CockpitOutline
        },
        label = "hud_card_border"
    )

    val cardBg by animateColorAsState(
        targetValue = if (state.isOverspeed) CrimsonAlertDeep else CockpitSurface,
        label = "hud_card_bg"
    )

    val ratio = (state.currentSpeedKmh.toFloat() / (state.speedLimitKmh.coerceAtLeast(1) * 1.25f))
        .coerceIn(0f, 1f)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hud_speedometer_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                speedColor.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.34f, size.height * 0.5f),
                            radius = size.width * 0.65f
                        )
                    )
                }
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Speed readout + telemetry arc
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(164.dp)
                    ) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = CockpitOutline.copy(alpha = 0.45f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = speedColor,
                            startAngle = 140f,
                            sweepAngle = 260f * ratio,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.currentSpeedKmh.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = speedColor,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_current_speed_text")
                        )
                        Text(
                            text = stringResource(R.string.kmh_unit),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }

                // Right sign stack: P.127 Speed Limit Sign + R.420/R.421 Residential Zone Sign
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 10.dp)
                ) {
                    SignBadge(
                        kind = AlertKind.SPEED_LIMIT,
                        value = state.speedLimitKmh,
                        size = 92.dp,
                        contentDesc = stringResource(R.string.cd_speed_sign),
                        modifier = Modifier.testTag("hud_speed_limit_sign")
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CockpitSurfaceHigh)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = state.limitSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    // Live QCVN 41 R.420 / R.421 Residential Zone Road Sign (clickable to toggle)
                    Surface(
                        onClick = onToggleUrban,
                        color = if (state.settings.isUrban) AmberCautionDeep else TelemetryCyanDeep,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.settings.isUrban) AmberCaution else TelemetryCyan
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hud_residential_zone_sign")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SignBadge(
                                kind = if (state.settings.isUrban) {
                                    AlertKind.RESIDENTIAL_START
                                } else {
                                    AlertKind.RESIDENTIAL_END
                                },
                                size = 38.dp
                            )
                            Text(
                                text = if (state.settings.isUrban) {
                                    stringResource(R.string.hud_residential_in)
                                } else {
                                    stringResource(R.string.hud_residential_out)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.settings.isUrban) AmberOnContainer else TelemetryCyan,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PinActionButton(
    text: String,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SimActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SimIndigoDeep,
            contentColor = TextPrimary
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
