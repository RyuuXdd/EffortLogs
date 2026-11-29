package com.nguyenbaolong.myapplication.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom multi-tone flat-vector mini-icons for the Bottom Navigation Dock.
 * Crisp, warm, and playful at 24-26.dp with zero external dependencies or raw emojis.
 */
@Composable
fun NavDockIcon(
    route: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val alpha = if (isSelected) 1f else 0.76f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when {
            route == "today" -> {
                // Cozy warm birdhouse / home
                val roofColor = Color(0xFFF97316).copy(alpha = alpha)
                val wallColor = Color(0xFFFCD34D).copy(alpha = alpha)
                val doorColor = Color(0xFFFFFFFF).copy(alpha = alpha)
                val outline = Color(0xFF9A3412).copy(alpha = if (isSelected) 0.55f else 0.30f)

                // Chimney
                drawRoundRect(
                    color = roofColor,
                    topLeft = Offset(w * 0.67f, h * 0.16f),
                    size = Size(w * 0.14f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                // Body
                drawRoundRect(
                    color = wallColor,
                    topLeft = Offset(w * 0.18f, h * 0.42f),
                    size = Size(w * 0.64f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                // Roof triangle
                val roof = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.92f, h * 0.48f)
                    lineTo(w * 0.08f, h * 0.48f)
                    close()
                }
                drawPath(roof, color = roofColor)
                // Cozy arched door
                drawRoundRect(
                    color = doorColor,
                    topLeft = Offset(w * 0.39f, h * 0.57f),
                    size = Size(w * 0.22f, h * 0.33f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
                )
                // Tiny perched roof accent line
                drawPath(roof, color = outline, style = Stroke(width = w * 0.045f))
            }

            route.startsWith("planner") -> {
                // Playful Quest/Checklist Board with golden clip & crisp checks
                val boardColor = Color(0xFF6366F1).copy(alpha = alpha)
                val pageColor = Color(0xFFEEF2FF).copy(alpha = alpha)
                val clipColor = Color(0xFFF59E0B).copy(alpha = alpha)
                val checkColor = Color(0xFF16A34A).copy(alpha = alpha)

                drawRoundRect(
                    color = boardColor,
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.68f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                )
                drawRoundRect(
                    color = pageColor,
                    topLeft = Offset(w * 0.24f, h * 0.28f),
                    size = Size(w * 0.52f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // Golden top clip
                drawRoundRect(
                    color = clipColor,
                    topLeft = Offset(w * 0.34f, h * 0.09f),
                    size = Size(w * 0.32f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // Two mini check rows
                drawCircle(color = checkColor, radius = w * 0.06f, center = Offset(w * 0.35f, h * 0.45f))
                drawLine(
                    color = boardColor,
                    start = Offset(w * 0.46f, h * 0.45f),
                    end = Offset(w * 0.67f, h * 0.45f),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = clipColor, radius = w * 0.06f, center = Offset(w * 0.35f, h * 0.66f))
                drawLine(
                    color = boardColor,
                    start = Offset(w * 0.46f, h * 0.66f),
                    end = Offset(w * 0.63f, h * 0.66f),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
            }

            route == "journal" -> {
                // Warm Coral Notebook with bookmark ribbon
                val coverColor = Color(0xFFEC4899).copy(alpha = alpha)
                val spineColor = Color(0xFFBE185D).copy(alpha = alpha)
                val pageColor = Color(0xFFFFF1F2).copy(alpha = alpha)
                val bookmarkColor = Color(0xFFF59E0B).copy(alpha = alpha)

                drawRoundRect(
                    color = coverColor,
                    topLeft = Offset(w * 0.16f, h * 0.12f),
                    size = Size(w * 0.68f, h * 0.78f),
                    cornerRadius = CornerRadius(w * 0.15f, w * 0.15f)
                )
                // Spine strip
                drawRoundRect(
                    color = spineColor,
                    topLeft = Offset(w * 0.16f, h * 0.12f),
                    size = Size(w * 0.16f, h * 0.78f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                // Cream label plate on cover
                drawRoundRect(
                    color = pageColor,
                    topLeft = Offset(w * 0.40f, h * 0.30f),
                    size = Size(w * 0.34f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                // Golden ribbon bookmark peeking at bottom
                val ribbon = Path().apply {
                    moveTo(w * 0.60f, h * 0.74f)
                    lineTo(w * 0.74f, h * 0.74f)
                    lineTo(w * 0.74f, h * 0.96f)
                    lineTo(w * 0.67f, h * 0.88f)
                    lineTo(w * 0.60f, h * 0.96f)
                    close()
                }
                drawPath(ribbon, color = bookmarkColor)
            }

            route == "progress" -> {
                // Vibrant Multi-Color Rising Stats Bars
                val bar1 = Color(0xFF38BDF8).copy(alpha = alpha)
                val bar2 = Color(0xFFF59E0B).copy(alpha = alpha)
                val bar3 = Color(0xFF10B981).copy(alpha = alpha)
                val baseColor = Color(0xFF64748B).copy(alpha = alpha * 0.7f)

                drawRoundRect(
                    color = bar1,
                    topLeft = Offset(w * 0.14f, h * 0.54f),
                    size = Size(w * 0.20f, h * 0.32f),
                    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
                )
                drawRoundRect(
                    color = bar2,
                    topLeft = Offset(w * 0.40f, h * 0.36f),
                    size = Size(w * 0.20f, h * 0.50f),
                    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
                )
                drawRoundRect(
                    color = bar3,
                    topLeft = Offset(w * 0.66f, h * 0.18f),
                    size = Size(w * 0.20f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
                )
                // Baseline
                drawLine(
                    color = baseColor,
                    start = Offset(w * 0.10f, h * 0.90f),
                    end = Offset(w * 0.90f, h * 0.90f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round
                )
            }

            else -> {
                // Friendly Sky-Blue Effy Companion / Settings Avatar Badge
                val ringColor = Color(0xFF38BDF8).copy(alpha = alpha)
                val faceColor = Color(0xFFE0F2FE).copy(alpha = alpha)
                val eyeColor = Color(0xFF1E293B).copy(alpha = alpha)
                val beakColor = Color(0xFFF59E0B).copy(alpha = alpha)
                val blushColor = Color(0xFFFDA4AF).copy(alpha = alpha * 0.85f)

                drawCircle(color = ringColor, radius = w * 0.44f, center = Offset(w * 0.50f, h * 0.52f))
                drawOval(
                    color = faceColor,
                    topLeft = Offset(w * 0.18f, h * 0.28f),
                    size = Size(w * 0.64f, h * 0.56f)
                )
                // Cute eyes
                drawCircle(color = eyeColor, radius = w * 0.065f, center = Offset(w * 0.36f, h * 0.50f))
                drawCircle(color = eyeColor, radius = w * 0.065f, center = Offset(w * 0.64f, h * 0.50f))
                // Blush cheeks
                drawCircle(color = blushColor, radius = w * 0.06f, center = Offset(w * 0.26f, h * 0.60f))
                drawCircle(color = blushColor, radius = w * 0.06f, center = Offset(w * 0.74f, h * 0.60f))
                // Tiny beak
                val beak = Path().apply {
                    moveTo(w * 0.43f, h * 0.57f)
                    lineTo(w * 0.57f, h * 0.57f)
                    lineTo(w * 0.50f, h * 0.68f)
                    close()
                }
                drawPath(beak, color = beakColor)
            }
        }
    }
}
