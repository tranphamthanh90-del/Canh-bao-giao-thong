package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionDeep
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VietDriveUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: VietDriveUiState,
    onToleranceChange: (Int) -> Unit,
    onToggleVoice: () -> Unit,
    onToggleBeep: () -> Unit,
    onToggleWarnNearLimit: () -> Unit,
    onVoiceRateChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onTestVoice: () -> Unit,
    onEnterPipMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            // 0. Vietnamese Voice Alert Engine Card
            val ttsContext = LocalContext.current
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, EmeraldSafe.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_voice_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = EmeraldSafe,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_voice_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    // Live TTS engine diagnostic status badge
                    val voiceStatus = state.voiceEngineStatus
                    val statusTint = when {
                        voiceStatus.isReady && voiceStatus.hasVietnameseVoice -> EmeraldSafe
                        voiceStatus.engineError -> AmberCaution
                        else -> TelemetryCyan
                    }
                    Surface(
                        color = statusTint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_voice_status_badge")
                    ) {
                        Text(
                            text = voiceStatus.statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusTint,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    VoiceSwitchRow(
                        label = stringResource(R.string.settings_voice_master),
                        checked = state.settings.voiceEnabled,
                        onCheckedChange = { onToggleVoice() },
                        testTag = "settings_voice_master_switch"
                    )

                    VoiceSwitchRow(
                        label = stringResource(R.string.settings_voice_beep),
                        checked = state.settings.beepEnabled,
                        onCheckedChange = { onToggleBeep() },
                        testTag = "settings_voice_beep_switch"
                    )

                    VoiceSwitchRow(
                        label = stringResource(R.string.settings_voice_near_limit),
                        checked = state.settings.warnNearLimitEnabled,
                        onCheckedChange = { onToggleWarnNearLimit() },
                        testTag = "settings_voice_near_limit_switch"
                    )

                    HorizontalDivider(color = CockpitOutline)

                    // Speech Rate Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_voice_rate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", state.settings.voiceRate),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSafe
                            )
                        }
                        Slider(
                            value = state.settings.voiceRate,
                            onValueChange = onVoiceRateChange,
                            valueRange = 0.75f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldSafe,
                                activeTrackColor = EmeraldSafe
                            ),
                            modifier = Modifier.testTag("settings_voice_rate_slider")
                        )
                    }

                    // Speech Volume Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_voice_volume),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${(state.settings.voiceVolume * 100f).roundToInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TelemetryCyan
                            )
                        }
                        Slider(
                            value = state.settings.voiceVolume,
                            onValueChange = onVoiceVolumeChange,
                            valueRange = 0.3f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = TelemetryCyan,
                                activeTrackColor = TelemetryCyan
                            ),
                            modifier = Modifier.testTag("settings_voice_volume_slider")
                        )
                    }

                    // Installed Vietnamese Voice Selector Chips
                    val viVoices = state.voiceEngineStatus.availableVietnameseVoices
                    if (viVoices.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_voice_picker),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            viVoices.take(6).forEach { voice ->
                                val isSelected = state.settings.selectedVoiceName == voice.name ||
                                    (state.settings.selectedVoiceName.isBlank() && voice == viVoices.first())
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectVoice(voice.name) },
                                    label = { Text(voice.displayLabel) }
                                )
                            }
                        }
                    } else if (state.voiceEngineStatus.engineError ||
                        (state.voiceEngineStatus.isReady && !state.voiceEngineStatus.hasVietnameseVoice)
                    ) {
                        Surface(
                            color = AmberCautionDeep,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AmberCaution),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (state.voiceEngineStatus.engineError) {
                                        stringResource(R.string.settings_voice_engine_error)
                                    } else {
                                        stringResource(R.string.settings_voice_missing_vi)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmberOnContainer
                                )
                                OutlinedButton(
                                    onClick = {
                                        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                        val opened = runCatching {
                                            ttsContext.startActivity(installIntent)
                                            true
                                        }.getOrDefault(false)
                                        if (!opened) {
                                            runCatching {
                                                ttsContext.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_install_vi_tts_button")
                                ) {
                                    Text(stringResource(R.string.settings_voice_install_vi), color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val ttsSettingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                                        runCatching { ttsContext.startActivity(ttsSettingsIntent) }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_tts_button")
                                ) {
                                    Text(stringResource(R.string.settings_voice_open_tts), color = TextPrimary)
                                }
                            }
                        }
                    }

                    // Test Voice Button
                    Button(
                        onClick = onTestVoice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSafe,
                            contentColor = CockpitObsidian
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  " + stringResource(R.string.settings_voice_test_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 1. Overspeed tolerance slider
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = EmeraldSafe,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_tolerance_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "+${state.settings.toleranceKmh} km/h",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSafe
                        )
                    }

                    Slider(
                        value = state.settings.toleranceKmh.toFloat(),
                        onValueChange = { onToleranceChange(it.roundToInt()) },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldSafe,
                            activeTrackColor = EmeraldSafe
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_tolerance_slider")
                    )

                    Text(
                        text = stringResource(R.string.settings_tolerance_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // 2. Native Android Picture-in-Picture Guide Card
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureInPictureAlt,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_pip_guide_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_pip_guide_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onEnterPipMode,
                        colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_pip_button")
                    ) {
                        Text(stringResource(R.string.pip_button_enter), color = SignWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. Vietnam Circular 38/2024 Reference Table
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = AmberCaution,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_law_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    LawRow("Phương tiện", "Trong KDC", "Ngoài KDC", isHeader = true)
                    HorizontalDivider(color = CockpitOutline)
                    LawRow("Ô tô con", "50 / 60", "80 / 90")
                    LawRow("Xe máy (>50cc)", "50 / 60", "60 / 70")
                    LawRow("Xe tải / Khách", "50 / 60", "70 / 80")
                    LawRow("Xe gắn máy (<50cc)", "40", "40")
                }
            }

            // 4. Camera AI Status Card
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AmberCaution,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_ai_status_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_ai_status_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // 5. Author & Version Info Card
            val context = LocalContext.current
            val phoneNumber = stringResource(R.string.about_phone_value)
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, EmeraldSafe.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_author_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = EmeraldSafe,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            color = EmeraldSafe.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmeraldSafe.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = stringResource(R.string.about_version_value),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSafe,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = CockpitOutline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_author_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = stringResource(R.string.about_author_value),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_phone_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = phoneNumber,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TelemetryCyan
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_version_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = stringResource(R.string.about_version_value),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSafe
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
                            runCatching { context.startActivity(dialIntent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("call_author_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = TelemetryCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  Liên hệ tác giả ($phoneNumber)",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SignWhite,
                checkedTrackColor = EmeraldSafe
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun LawRow(
    col1: String,
    col2: String,
    col3: String,
    isHeader: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = col1,
            style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = if (isHeader) TextSecondary else TextPrimary,
            modifier = Modifier.weight(1.4f)
        )
        Text(
            text = col2,
            fontFamily = if (isHeader) null else JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = if (isHeader) TextSecondary else AmberCaution,
            modifier = Modifier.weight(0.8f)
        )
        Text(
            text = col3,
            fontFamily = if (isHeader) null else JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = if (isHeader) TextSecondary else EmeraldSafe,
            modifier = Modifier.weight(0.8f)
        )
    }
}
