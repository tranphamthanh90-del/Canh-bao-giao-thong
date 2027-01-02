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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricMoped
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.VietDriveTheme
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
    val c = VietDriveTheme.colors
    val scrollState = rememberScrollState()
    var showSpeedPinDialog by remember { mutableStateOf(false) }
    var quickPinExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.locationPermissionGranted && !state.simMode) {
                Surface(
                    color = c.secondaryDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.secondary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = c.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cần quyền Vị trí (GPS)",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Đo tốc độ, độ cao & cảnh báo phía trước.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                        Button(
                            onClick = onRequestLocationPermission,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primaryAction),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("grant_gps_button")
                        ) {
                            Text(stringResource(R.string.grant_gps_permission), color = SignWhite)
                        }
                    }
                }
            }

            // 1. Sleek Compact Vehicle Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleType.entries.forEach { vehicle ->
                    val selected = state.settings.vehicle == vehicle
                    val icon = when (vehicle) {
                        VehicleType.MOTORBIKE -> Icons.Rounded.TwoWheeler
                        VehicleType.CAR -> Icons.Rounded.DirectionsCar
                        VehicleType.MOPED -> Icons.Rounded.ElectricMoped
                        VehicleType.TRUCK -> Icons.Rounded.LocalShipping
                    }
                    Surface(
                        onClick = { onSelectVehicle(vehicle) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) c.accentDeep else c.surface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) c.accent else c.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("vehicle_${vehicle.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = vehicle.fullLabel,
                                tint = if (selected) c.accent else c.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = vehicle.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) c.textPrimary else c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Clean Hero Cockpit Card (Speed + P.127 + R.420/R.421 + Live Weather & Altitude Strip)
            CockpitSpeedometerCard(
                state = state,
                onToggleUrban = onToggleUrban
            )

            // 3. Minimal 2-Pill Essential Controls (Road Type + Voice Alert)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactTogglePill(
                    label = if (state.settings.isDualRoad) {
                        stringResource(R.string.road_dual)
                    } else {
                        stringResource(R.string.road_two_way)
                    },
                    icon = Icons.Rounded.Route,
                    containerColor = c.surface,
                    borderColor = c.outline,
                    contentColor = c.textPrimary,
                    onClick = onToggleDualRoad,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_dual_road_button")
                )

                CompactTogglePill(
                    label = if (state.settings.voiceEnabled) {
                        stringResource(R.string.voice_on)
                    } else {
                        stringResource(R.string.voice_off)
                    },
                    icon = if (state.settings.voiceEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    containerColor = if (state.settings.voiceEnabled) c.accentDeep else c.surface,
                    borderColor = if (state.settings.voiceEnabled) c.accent else c.outline,
                    contentColor = if (state.settings.voiceEnabled) c.accentOnContainer else c.textMuted,
                    onClick = onToggleVoice,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_voice_button")
                )
            }

            // 4. Compact Collapsible Quick Pinning Card (Collapsed by default for clean driving HUD)
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(if (c.isGlass) 1.2.dp else 1.dp, c.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.secondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                tint = c.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.pin_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Always-handy 1-tap Camera & Speed mini pills even when collapsed
                        MiniPinPill(
                            text = stringResource(R.string.pin_camera),
                            containerColor = c.secondaryDeep,
                            borderColor = c.primaryAction,
                            onClick = {
                                onPinLocation(
                                    AlertKind.SPEED_CAMERA,
                                    AlertKind.SPEED_CAMERA.defaultTitle,
                                    AlertKind.SPEED_CAMERA.defaultVoiceText,
                                    null
                                )
                            },
                            modifier = Modifier.testTag("pin_camera_button")
                        )
                        MiniPinPill(
                            text = stringResource(R.string.pin_speed_short),
                            containerColor = c.dangerDeep,
                            borderColor = c.danger,
                            onClick = { showSpeedPinDialog = true },
                            modifier = Modifier.testTag("pin_speed_limit_button")
                        )

                        IconButton(
                            onClick = { quickPinExpanded = !quickPinExpanded },
                            modifier = Modifier.testTag("toggle_quick_pin_expand_button")
                        ) {
                            Icon(
                                imageVector = if (quickPinExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (quickPinExpanded) {
                                    stringResource(R.string.pin_collapse)
                                } else {
                                    stringResource(R.string.pin_expand_more)
                                },
                                tint = c.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = quickPinExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = c.outline.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PinActionButton(
                                    text = stringResource(R.string.pin_residential_start),
                                    containerColor = c.cautionDeep,
                                    borderColor = c.caution,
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
                                    containerColor = c.accentDeep,
                                    borderColor = c.accent,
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
                                PinActionButton(
                                    text = stringResource(R.string.pin_traffic_light),
                                    containerColor = c.cautionDeep,
                                    borderColor = c.caution,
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
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PinActionButton(
                                    text = stringResource(R.string.pin_no_overtaking),
                                    containerColor = c.dangerDeep,
                                    borderColor = c.danger,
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
                                PinActionButton(
                                    text = stringResource(R.string.pin_no_stopping),
                                    containerColor = c.dangerDeep,
                                    borderColor = c.danger,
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
                                    containerColor = c.secondaryDeep,
                                    borderColor = c.secondary,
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
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PinActionButton(
                                    text = stringResource(R.string.pin_no_left),
                                    containerColor = c.dangerDeep,
                                    borderColor = c.danger,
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
                                PinActionButton(
                                    text = stringResource(R.string.pin_no_uturn),
                                    containerColor = c.cautionDeep,
                                    borderColor = c.caution,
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
                                    containerColor = c.dangerDeep,
                                    borderColor = c.danger,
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
                }
            }

            // 5. Compact Home Simulation Mode Card
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = if (c.isGlass) 1.2.dp else 1.dp,
                    color = if (state.simMode) c.simAccent else c.simAccent.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.simAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = c.simAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.sim_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = c.simAccent
                            )
                        }
                        Switch(
                            checked = state.simMode,
                            onCheckedChange = { onToggleSimMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SignWhite,
                                checkedTrackColor = c.simAccent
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
                                    color = c.textSecondary
                                )
                                Text(
                                    text = "${state.simSpeedKmh} km/h",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = c.accent
                                )
                            }

                            Slider(
                                value = state.simSpeedKmh.toFloat(),
                                onValueChange = { onSimSpeedChange(it.roundToInt()) },
                                valueRange = 0f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = c.simAccent,
                                    activeTrackColor = c.simAccent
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

            // 6. Clean Footer
            Text(
                text = stringResource(R.string.hud_author_footer),
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("hud_author_footer")
            )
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
    val c = VietDriveTheme.colors
    val speedOptions = listOf(40, 50, 60, 70, 80, 90, 100, 120)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (c.isGlass) c.chromeBar else c.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.pin_speed_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary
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
                                shape = RoundedCornerShape(18.dp),
                                color = c.surfaceHigh,
                                border = BorderStroke(1.dp, c.outline),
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
                Text("Đóng", color = c.textSecondary)
            }
        }
    )
}

@Composable
private fun CockpitSpeedometerCard(
    state: VietDriveUiState,
    onToggleUrban: () -> Unit
) {
    val c = VietDriveTheme.colors
    val speedColor by animateColorAsState(
        targetValue = when {
            state.isOverspeed -> c.danger
            state.isNearLimit -> c.caution
            else -> c.accent
        },
        label = "hud_speed_color"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            state.isOverspeed -> c.danger
            state.isNearLimit -> c.caution.copy(alpha = 0.75f)
            else -> c.outline
        },
        label = "hud_card_border"
    )

    val cardBg by animateColorAsState(
        targetValue = if (state.isOverspeed) c.dangerDeep else c.surface,
        label = "hud_card_bg"
    )

    val ratio = (state.currentSpeedKmh.toFloat() / (state.speedLimitKmh.coerceAtLeast(1) * 1.25f))
        .coerceIn(0f, 1f)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(if (c.isGlass) 1.5.dp else 2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hud_speedometer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                speedColor.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.34f, size.height * 0.44f),
                            radius = size.width * 0.65f
                        )
                    )
                }
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        modifier = Modifier.size(168.dp)
                    ) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = c.outline.copy(alpha = 0.45f),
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
                            color = c.textSecondary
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
                        size = 94.dp,
                        contentDesc = stringResource(R.string.cd_speed_sign),
                        modifier = Modifier.testTag("hud_speed_limit_sign")
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceHigh)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = state.limitSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }

                    // Live QCVN 41 R.420 / R.421 Residential Zone Road Sign (clickable to toggle)
                    Surface(
                        onClick = onToggleUrban,
                        color = if (state.settings.isUrban) c.cautionDeep else c.secondaryDeep,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.settings.isUrban) c.caution else c.secondary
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
                                color = if (state.settings.isUrban) c.cautionOnContainer else c.secondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Live Weather & Altitude Telemetry Strip cleanly integrated at bottom of Hero Cockpit Card
            HorizontalDivider(color = c.outline.copy(alpha = 0.55f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_weather_altitude_strip"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val weather = state.weatherInfo
                val weatherIcon = weatherIconFor(weather?.weatherCode)
                val weatherTint = when {
                    weather == null -> c.textMuted
                    weather.weatherCode == 0 -> c.caution
                    weather.weatherCode >= 51 -> c.secondary
                    else -> c.accent
                }

                // Weather telemetry pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(weatherTint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = "Thời tiết",
                            tint = weatherTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (weather != null) {
                            val hum = weather.humidityPercent?.let { " • $it%" } ?: ""
                            "${weather.temperatureC}°C • ${weather.conditionLabel}$hum"
                        } else {
                            stringResource(R.string.hud_weather_loading)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hud_weather_text")
                    )
                }

                // Altitude telemetry pill
                Surface(
                    color = c.surfaceHigh.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, c.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("hud_altitude_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terrain,
                            contentDescription = stringResource(R.string.hud_altitude_label),
                            tint = c.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        val altText = state.displayAltitudeMeters?.let { "$it m" } ?: "-- m"
                        Text(
                            text = altText,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_altitude_text")
                        )
                    }
                }
            }
        }
    }
}

private fun weatherIconFor(code: Int?): ImageVector = when {
    code == null -> Icons.Rounded.Cloud
    code == 0 -> Icons.Rounded.WbSunny
    code in 1..48 -> Icons.Rounded.Cloud
    code in 51..82 -> Icons.Rounded.WaterDrop
    code >= 95 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

@Composable
private fun CompactTogglePill(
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
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniPinPill(
    text: String,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VietDriveTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1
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
    val c = VietDriveTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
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
                color = c.textPrimary,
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
    val c = VietDriveTheme.colors
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.simDeep,
            contentColor = c.textPrimary
        ),
        border = BorderStroke(1.dp, c.simAccent.copy(alpha = 0.4f)),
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
