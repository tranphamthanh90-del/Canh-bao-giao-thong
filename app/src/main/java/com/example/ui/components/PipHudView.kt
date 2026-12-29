package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertKind
import com.example.ui.theme.CrimsonAlertBright
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.CrimsonAlertFlash
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignWhite
import com.example.ui.theme.VietDriveTheme
import com.example.viewmodel.VietDriveUiState

/**
 * Compact floating HUD displayed automatically when Android enters native Picture-in-Picture mode
 * over Google Maps or other navigation apps.
 */
@Composable
fun PipHudView(state: VietDriveUiState) {
    val c = VietDriveTheme.colors
    val flashTransition = rememberInfiniteTransition(label = "pip_flash")
    val flashProgress by flashTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(450),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_bg_lerp"
    )

    val bgBrush = if (state.isOverspeed) {
        val flashColor = lerp(CrimsonAlertDark, CrimsonAlertFlash, flashProgress)
        Brush.verticalGradient(listOf(flashColor, flashColor))
    } else {
        Brush.verticalGradient(listOf(c.background, c.backgroundGradientEnd))
    }

    val borderColor by animateColorAsState(
        targetValue = if (state.isOverspeed) CrimsonAlertBright else c.outline,
        label = "pip_border"
    )

    val speedColor = when {
        state.isOverspeed -> SignWhite
        state.isNearLimit -> c.caution
        else -> c.accent
    }

    val alert = state.activeAlert
    val bannerText = when {
        alert != null -> {
            val dist = if (alert.distanceMeters > 0) " • ${alert.distanceMeters}m" else ""
            "${alert.point.title}$dist"
        }
        state.isOverspeed -> "QUÁ TỐC ĐỘ (+${state.currentSpeedKmh - state.speedLimitKmh} km/h)"
        else -> "${if (state.settings.isUrban) "TRONG KDC" else "NGOÀI KDC"} • ${state.settings.vehicle.shortLabel}"
    }

    val bannerBg = if (alert != null || state.isOverspeed) c.danger else c.surfaceHigh
    val pipShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(pipShape)
            .background(bgBrush)
            .border(2.5.dp, borderColor, pipShape),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = state.currentSpeedKmh.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 46.sp,
                    lineHeight = 46.sp,
                    color = speedColor,
                    maxLines = 1
                )
                Text(
                    text = "km/h",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isOverspeed) SignWhite else c.textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SignBadge(
                    kind = AlertKind.SPEED_LIMIT,
                    value = state.speedLimitKmh,
                    size = 58.dp
                )
                SignBadge(
                    kind = if (state.settings.isUrban) AlertKind.RESIDENTIAL_START else AlertKind.RESIDENTIAL_END,
                    size = 46.dp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerBg)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = SignWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
