package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.VietDriveTheme
import com.example.ui.theme.paletteFor
import com.example.viewmodel.VietDriveUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: VietDriveUiState,
    onSelectTheme: (AppThemeMode) -> Unit,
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
    val c = VietDriveTheme.colors
    val cardBorderWidth = if (c.isGlass) 1.2.dp else 1.dp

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
                color = c.textPrimary
            )

            // 0. Theme Selector Card (Mặc định, Cam đất, Glass)
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_theme_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionIconHeader(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.settings_theme_title),
                        tint = c.accent
                    )
                    Text(
                        text = stringResource(R.string.settings_theme_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            ThemePreviewTile(
                                mode = mode,
                                selected = state.settings.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_option_${mode.id}")
                            )
                        }
                    }
                }
            }

            // 1. Vietnamese Voice Alert Engine Card
            val ttsContext = LocalContext.current
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_voice_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionIconHeader(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = stringResource(R.string.settings_voice_title),
                        tint = c.accent
                    )

                    // Live TTS engine diagnostic status badge
                    val voiceStatus = state.voiceEngineStatus
                    val statusTint = when {
                        voiceStatus.isReady && voiceStatus.hasVietnameseVoice -> c.accent
                        voiceStatus.engineError -> c.caution
                        else -> c.secondary
                    }
                    Surface(
                        color = statusTint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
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

                    HorizontalDivider(color = c.outline)

                    // Speech Rate Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_voice_rate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", state.settings.voiceRate),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = c.accent
                            )
                        }
                        Slider(
                            value = state.settings.voiceRate,
                            onValueChange = onVoiceRateChange,
                            valueRange = 0.75f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.accent,
                                activeTrackColor = c.accent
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
                                color = c.textSecondary
                            )
                            Text(
                                text = "${(state.settings.voiceVolume * 100f).roundToInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = c.secondary
                            )
                        }
                        Slider(
                            value = state.settings.voiceVolume,
                            onValueChange = onVoiceVolumeChange,
                            valueRange = 0.3f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.secondary,
                                activeTrackColor = c.secondary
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
                            color = c.textSecondary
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
                                    shape = RoundedCornerShape(14.dp),
                                    label = { Text(voice.displayLabel) }
                                )
                            }
                        }
                    } else if (state.voiceEngineStatus.engineError ||
                        (state.voiceEngineStatus.isReady && !state.voiceEngineStatus.hasVietnameseVoice)
                    ) {
                        Surface(
                            color = c.cautionDeep,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, c.caution),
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
                                    color = c.cautionOnContainer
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
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_install_vi_tts_button")
                                ) {
                                    Text(stringResource(R.string.settings_voice_install_vi), color = c.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val ttsSettingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                                        runCatching { ttsContext.startActivity(ttsSettingsIntent) }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_tts_button")
                                ) {
                                    Text(stringResource(R.string.settings_voice_open_tts), color = c.textPrimary)
                                }
                            }
                        }
                    }

                    // Test Voice Button
                    Button(
                        onClick = onTestVoice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accent,
                            contentColor = c.onAccent
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("settings_test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "  " + stringResource(R.string.settings_voice_test_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Overspeed tolerance slider
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.outline),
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
                        SectionIconHeader(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.settings_tolerance_title),
                            tint = c.accent
                        )
                        Text(
                            text = "+${state.settings.toleranceKmh} km/h",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                    }

                    Slider(
                        value = state.settings.toleranceKmh.toFloat(),
                        onValueChange = { onToleranceChange(it.roundToInt()) },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = c.accent,
                            activeTrackColor = c.accent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_tolerance_slider")
                    )

                    Text(
                        text = stringResource(R.string.settings_tolerance_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }

            // 3. Native Android Picture-in-Picture Guide Card
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.secondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionIconHeader(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = stringResource(R.string.settings_pip_guide_title),
                        tint = c.secondary
                    )
                    Text(
                        text = stringResource(R.string.settings_pip_guide_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Button(
                        onClick = onEnterPipMode,
                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryAction),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("settings_open_pip_button")
                    ) {
                        Text(stringResource(R.string.pip_button_enter), color = SignWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Vietnam Circular 38/2024 Reference Table
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionIconHeader(
                        icon = Icons.Rounded.Gavel,
                        title = stringResource(R.string.settings_law_title),
                        tint = c.caution
                    )

                    LawRow("Phương tiện", "Trong KDC", "Ngoài KDC", isHeader = true)
                    HorizontalDivider(color = c.outline)
                    LawRow("Ô tô con", "50 / 60", "80 / 90")
                    LawRow("Xe máy (>50cc)", "50 / 60", "60 / 70")
                    LawRow("Xe tải / Khách", "50 / 60", "70 / 80")
                    LawRow("Xe gắn máy (<50cc)", "40", "40")
                }
            }

            // 5. Camera AI Status Card
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionIconHeader(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.settings_ai_status_title),
                        tint = c.caution
                    )
                    Text(
                        text = stringResource(R.string.settings_ai_status_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }

            // 6. Author & Version Info Card (v4.0)
            val context = LocalContext.current
            val phoneNumber = stringResource(R.string.about_phone_value)
            Surface(
                color = c.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(cardBorderWidth, c.accent.copy(alpha = 0.45f)),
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
                        SectionIconHeader(
                            icon = Icons.Rounded.Person,
                            title = stringResource(R.string.about_section_title),
                            tint = c.accent
                        )
                        Surface(
                            color = c.accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = stringResource(R.string.about_version_value),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = c.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = c.outline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_author_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.about_author_value),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_phone_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                        Text(
                            text = phoneNumber,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.secondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.about_version_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.about_version_value),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
                            runCatching { context.startActivity(dialIntent) }
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("call_author_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = c.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  Liên hệ tác giả ($phoneNumber)",
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionIconHeader(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    val c = VietDriveTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary
        )
    }
}

@Composable
private fun ThemePreviewTile(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VietDriveTheme.colors
    val previewPalette = paletteFor(mode)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) c.accentDeep else c.surfaceHigh,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) c.accent else c.outline
        ),
        modifier = modifier.heightIn(min = 112.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Rounded mini theme swatch card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                previewPalette.background,
                                previewPalette.backgroundGradientEnd
                            )
                        )
                    )
                    .border(1.dp, previewPalette.outline, RoundedCornerShape(14.dp))
                    .padding(6.dp)
            ) {
                // Mini frosted / clay / obsidian surface pill inside preview
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewPalette.surface)
                        .border(0.75.dp, previewPalette.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(previewPalette.accent)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(previewPalette.secondary)
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = c.onAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) c.accentOnContainer else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.description,
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val c = VietDriveTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SignWhite,
                checkedTrackColor = c.accent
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
    val c = VietDriveTheme.colors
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
            color = if (isHeader) c.textSecondary else c.textPrimary,
            modifier = Modifier.weight(1.4f)
        )
        Text(
            text = col2,
            fontFamily = if (isHeader) null else JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = if (isHeader) c.textSecondary else c.caution,
            modifier = Modifier.weight(0.8f)
        )
        Text(
            text = col3,
            fontFamily = if (isHeader) null else JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = if (isHeader) c.textSecondary else c.accent,
            modifier = Modifier.weight(0.8f)
        )
    }
}
