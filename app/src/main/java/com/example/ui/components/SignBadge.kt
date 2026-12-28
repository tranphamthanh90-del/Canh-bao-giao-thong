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
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.ui.theme.SignGreen
import com.example.ui.theme.SignRed
import com.example.ui.theme.SignWhite
import com.example.ui.theme.SignYellow

@Composable
fun SignBadge(
    kind: AlertKind,
    value: Int? = null,
    size: Dp = 64.dp,
    contentDesc: String? = null,
    modifier: Modifier = Modifier
) {
    val desc = contentDesc ?: when (kind) {
        AlertKind.SPEED_LIMIT -> "Biển báo giới hạn tốc độ ${value ?: 50} km/h P.127"
        AlertKind.RESIDENTIAL_START -> "Biển báo bắt đầu khu đông dân cư R.420"
        AlertKind.RESIDENTIAL_END -> "Biển báo hết khu đông dân cư R.421"
        AlertKind.SPEED_CAMERA -> "Biển báo camera phạt nguội"
        AlertKind.TRAFFIC_LIGHT -> "Biển cảnh báo đèn tín hiệu giao thông"
        AlertKind.NO_OVERTAKING -> "Biển cấm vượt P.125"
        AlertKind.NO_STOPPING -> "Biển cấm dừng và đỗ xe P.130"
        AlertKind.NO_PARKING -> "Biển cấm đỗ xe P.131a"
        AlertKind.NO_LEFT_TURN -> "Biển cấm rẽ trái"
        AlertKind.NO_RIGHT_TURN -> "Biển cấm rẽ phải"
        AlertKind.NO_U_TURN -> "Biển cấm quay đầu"
        AlertKind.NO_ENTRY -> "Biển cấm đi ngược chiều"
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
                    drawCircle(color = SignWhite, radius = radius, center = center)
                    drawCircle(
                        color = SignRed,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                }
                Text(
                    text = (value ?: 50).toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.38f).sp,
                    color = SignBlack,
                    maxLines = 1
                )
            }

            // QCVN 41 R.420 (Bắt đầu khu đông dân cư) & R.421 (Hết khu đông dân cư)
            AlertKind.RESIDENTIAL_START, AlertKind.RESIDENTIAL_END -> {
                val isEnd = kind == AlertKind.RESIDENTIAL_END
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val padX = w * 0.04f
                    val padY = h * 0.14f
                    val rectW = w - padX * 2f
                    val rectH = h - padY * 2f
                    val corner = CornerRadius(w * 0.08f, w * 0.08f)

                    // White rectangular sign background with crisp black QCVN 41 border
                    drawRoundRect(
                        color = SignWhite,
                        topLeft = Offset(padX, padY),
                        size = Size(rectW, rectH),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = SignBlack,
                        topLeft = Offset(padX, padY),
                        size = Size(rectW, rectH),
                        cornerRadius = corner,
                        style = Stroke(width = w * 0.055f)
                    )

                    val baseY = padY + rectH * 0.84f

                    // Ground line
                    drawLine(
                        color = SignBlack,
                        start = Offset(padX + rectW * 0.08f, baseY),
                        end = Offset(padX + rectW * 0.92f, baseY),
                        strokeWidth = w * 0.035f
                    )

                    // Left pitched-roof house
                    val house1Roof = Path().apply {
                        moveTo(padX + rectW * 0.10f, baseY - rectH * 0.34f)
                        lineTo(padX + rectW * 0.23f, baseY - rectH * 0.56f)
                        lineTo(padX + rectW * 0.36f, baseY - rectH * 0.34f)
                        close()
                    }
                    drawPath(house1Roof, color = SignBlack)
                    drawRect(
                        color = SignBlack,
                        topLeft = Offset(padX + rectW * 0.13f, baseY - rectH * 0.35f),
                        size = Size(rectW * 0.20f, rectH * 0.35f)
                    )
                    // House window
                    drawRect(
                        color = SignWhite,
                        topLeft = Offset(padX + rectW * 0.19f, baseY - rectH * 0.25f),
                        size = Size(rectW * 0.08f, rectH * 0.11f)
                    )

                    // Center tall urban apartment block
                    drawRect(
                        color = SignBlack,
                        topLeft = Offset(padX + rectW * 0.39f, baseY - rectH * 0.66f),
                        size = Size(rectW * 0.24f, rectH * 0.66f)
                    )
                    // Apartment windows (2x3 grid)
                    val winW = rectW * 0.055f
                    val winH = rectH * 0.10f
                    for (row in 0..2) {
                        for (col in 0..1) {
                            drawRect(
                                color = SignWhite,
                                topLeft = Offset(
                                    padX + rectW * (0.435f + col * 0.095f),
                                    baseY - rectH * (0.58f - row * 0.18f)
                                ),
                                size = Size(winW, winH)
                            )
                        }
                    }

                    // Right medium building + small tree
                    drawRect(
                        color = SignBlack,
                        topLeft = Offset(padX + rectW * 0.66f, baseY - rectH * 0.45f),
                        size = Size(rectW * 0.18f, rectH * 0.45f)
                    )
                    val house2Roof = Path().apply {
                        moveTo(padX + rectW * 0.64f, baseY - rectH * 0.44f)
                        lineTo(padX + rectW * 0.75f, baseY - rectH * 0.60f)
                        lineTo(padX + rectW * 0.86f, baseY - rectH * 0.44f)
                        close()
                    }
                    drawPath(house2Roof, color = SignBlack)
                    drawRect(
                        color = SignWhite,
                        topLeft = Offset(padX + rectW * 0.72f, baseY - rectH * 0.32f),
                        size = Size(rectW * 0.06f, rectH * 0.10f)
                    )

                    // R.421 red diagonal end-of-zone stripe
                    if (isEnd) {
                        drawLine(
                            color = SignRed,
                            start = Offset(padX + rectW * 0.10f, padY + rectH * 0.90f),
                            end = Offset(padX + rectW * 0.90f, padY + rectH * 0.10f),
                            strokeWidth = w * 0.11f,
                            cap = StrokeCap.Butt
                        )
                    }
                }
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
                    drawRoundRect(
                        color = SignWhite,
                        topLeft = Offset(w * 0.22f, h * 0.35f),
                        size = Size(w * 0.40f, h * 0.30f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    val lensPath = Path().apply {
                        moveTo(w * 0.64f, h * 0.43f)
                        lineTo(w * 0.80f, h * 0.34f)
                        lineTo(w * 0.80f, h * 0.66f)
                        lineTo(w * 0.64f, h * 0.57f)
                        close()
                    }
                    drawPath(lensPath, color = SignWhite)
                    drawCircle(
                        color = SignBlue,
                        radius = w * 0.08f,
                        center = Offset(w * 0.42f, h * 0.50f)
                    )
                }
            }

            // QCVN 41 W.209: Yellow warning triangle with red border & traffic light
            AlertKind.TRAFFIC_LIGHT -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val triangle = Path().apply {
                        moveTo(w * 0.50f, h * 0.08f)
                        lineTo(w * 0.93f, h * 0.88f)
                        lineTo(w * 0.07f, h * 0.88f)
                        close()
                    }
                    drawPath(triangle, color = SignYellow)
                    drawPath(
                        triangle,
                        color = SignRed,
                        style = Stroke(width = w * 0.09f, join = StrokeJoin.Round)
                    )
                    // Traffic light box
                    drawRoundRect(
                        color = SignBlack,
                        topLeft = Offset(w * 0.40f, h * 0.34f),
                        size = Size(w * 0.20f, h * 0.46f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                    )
                    val dotR = w * 0.052f
                    drawCircle(color = SignRed, radius = dotR, center = Offset(w * 0.50f, h * 0.43f))
                    drawCircle(color = SignYellow, radius = dotR, center = Offset(w * 0.50f, h * 0.57f))
                    drawCircle(color = SignGreen, radius = dotR, center = Offset(w * 0.50f, h * 0.71f))
                }
            }

            // QCVN 41 P.130: Blue circle, red border, bold red X (Cấm dừng và đỗ xe)
            AlertKind.NO_STOPPING -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokeW = w * 0.11f
                    val radius = (w - strokeW) / 2f
                    drawCircle(color = SignBlue, radius = radius, center = center)
                    drawCircle(
                        color = SignRed,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                    drawLine(
                        color = SignRed,
                        start = Offset(w * 0.23f, h * 0.23f),
                        end = Offset(w * 0.77f, h * 0.77f),
                        strokeWidth = w * 0.10f,
                        cap = StrokeCap.Butt
                    )
                    drawLine(
                        color = SignRed,
                        start = Offset(w * 0.77f, h * 0.23f),
                        end = Offset(w * 0.23f, h * 0.77f),
                        strokeWidth = w * 0.10f,
                        cap = StrokeCap.Butt
                    )
                }
            }

            // QCVN 41 P.131a: Blue circle, red border, single red diagonal slash (Cấm đỗ xe)
            AlertKind.NO_PARKING -> {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokeW = w * 0.11f
                    val radius = (w - strokeW) / 2f
                    drawCircle(color = SignBlue, radius = radius, center = center)
                    drawCircle(
                        color = SignRed,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                    drawLine(
                        color = SignRed,
                        start = Offset(w * 0.23f, h * 0.23f),
                        end = Offset(w * 0.77f, h * 0.77f),
                        strokeWidth = w * 0.10f,
                        cap = StrokeCap.Butt
                    )
                }
            }

            // QCVN 41 P.125: White circle, red border, red car + black car + red slash (Cấm vượt)
            AlertKind.NO_OVERTAKING -> {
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
                    // Left passing car (Red)
                    drawRoundRect(
                        color = SignRed,
                        topLeft = Offset(w * 0.22f, h * 0.42f),
                        size = Size(w * 0.23f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    drawRoundRect(
                        color = SignRed,
                        topLeft = Offset(w * 0.26f, h * 0.34f),
                        size = Size(w * 0.15f, h * 0.11f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                    // Right car (Black)
                    drawRoundRect(
                        color = SignBlack,
                        topLeft = Offset(w * 0.55f, h * 0.42f),
                        size = Size(w * 0.23f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    drawRoundRect(
                        color = SignBlack,
                        topLeft = Offset(w * 0.59f, h * 0.34f),
                        size = Size(w * 0.15f, h * 0.11f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                    // Prohibition slash
                    drawLine(
                        color = SignRed,
                        start = Offset(w * 0.21f, h * 0.21f),
                        end = Offset(w * 0.79f, h * 0.79f),
                        strokeWidth = w * 0.08f,
                        cap = StrokeCap.Round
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
