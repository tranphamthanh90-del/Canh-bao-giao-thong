package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertKind
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignBlack
import com.example.ui.theme.SignBlue
import com.example.ui.theme.SignRed
import com.example.ui.theme.SignWhite

@Composable
fun SignBadge(
    kind: AlertKind,
    value: Int? = null,
    size: Dp = 64.dp,
    contentDesc: String? = null,
    modifier: Modifier = Modifier
) {
    val desc = contentDesc ?: when (kind) {
        AlertKind.SPEED_LIMIT -> "Biển giới hạn tốc độ ${value ?: 50} km/h"
        AlertKind.SPEED_CAMERA -> "Biển báo camera phạt nguội"
        AlertKind.NO_LEFT_TURN -> "Biển cấm rẽ trái"
        AlertKind.NO_RIGHT_TURN -> "Biển cấm rẽ phải"
        AlertKind.NO_U_TURN -> "Biển cấm quay đầu"
        AlertKind.NO_ENTRY -> "Biển cấm đi ngược chiều"
        AlertKind.NO_OVERTAKING -> "Biển cấm vượt"
        AlertKind.CUSTOM -> "Biển cảnh báo giao thông"
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            AlertKind.SPEED_LIMIT -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeW = this.size.minDimension * 0.11f
                    val radius = (this.size.minDimension - strokeW) / 2f
                    drawCircle(
                        color = SignWhite,
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = SignRed,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                }
                val fontSize = (size.value * 0.38f).sp
                Text(
                    text = (value ?: 50).toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fontSize,
                    color = SignBlack,
                    maxLines = 1
                )
            }

            AlertKind.SPEED_CAMERA -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val pad = w * 0.06f
                    drawRoundRect(
                        color = SignBlue,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2f, h - pad * 2f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawRoundRect(
                        color = SignWhite,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2f, h - pad * 2f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                        style = Stroke(width = w * 0.05f)
                    )
                    // Camera body
                    drawRoundRect(
                        color = SignWhite,
                        topLeft = Offset(w * 0.22f, h * 0.35f),
                        size = Size(w * 0.40f, h * 0.30f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    // Lens triangle
                    val lensPath = Path().apply {
                        moveTo(w * 0.64f, h * 0.43f)
                        lineTo(w * 0.80f, h * 0.34f)
                        lineTo(w * 0.80f, h * 0.66f)
                        lineTo(w * 0.64f, h * 0.57f)
                        close()
                    }
                    drawPath(lensPath, color = SignWhite)
                    // Aperture circle
                    drawCircle(
                        color = SignBlue,
                        radius = w * 0.08f,
                        center = Offset(w * 0.42f, h * 0.50f)
                    )
                }
            }

            AlertKind.NO_ENTRY -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = this.size.minDimension * 0.46f
                    drawCircle(color = SignRed, radius = radius, center = center)
                    drawRoundRect(
                        color = SignWhite,
                        topLeft = Offset(this.size.width * 0.18f, this.size.height * 0.41f),
                        size = Size(this.size.width * 0.64f, this.size.height * 0.18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }

            else -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokeW = w * 0.10f
                    val radius = (w - strokeW) / 2f
                    drawCircle(color = SignWhite, radius = radius, center = center)
                    drawCircle(
                        color = SignRed,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                }
                val symbol = when (kind) {
                    AlertKind.NO_LEFT_TURN -> "↰"
                    AlertKind.NO_RIGHT_TURN -> "↱"
                    AlertKind.NO_U_TURN -> "↶"
                    AlertKind.NO_OVERTAKING -> "⇄"
                    else -> "!"
                }
                Text(
                    text = symbol,
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.Black,
                    color = SignBlack
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    drawLine(
                        color = SignRed,
                        start = Offset(w * 0.21f, h * 0.21f),
                        end = Offset(w * 0.79f, h * 0.79f),
                        strokeWidth = w * 0.085f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
