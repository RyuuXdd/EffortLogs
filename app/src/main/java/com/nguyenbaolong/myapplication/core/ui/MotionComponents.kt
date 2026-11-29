package com.nguyenbaolong.myapplication.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.PrimaryLight
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile press-scale modifier: scales down gently to `0.96f` while pressed,
 * rebounds with spring physics, and fires subtle haptic feedback on click.
 * Automatically disables scaling when [LocalReduceMotion] is enabled.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceClickScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/**
 * Smooth vertical digit-rolling counter for percentages, XP, streaks, and timers.
 * Enforces OpenType tabular numerals (`tnum`) so changing digits never jitter horizontally.
 * Degrades cleanly to a subtle fade when [LocalReduceMotion] is enabled.
 */
@Composable
fun AnimatedRollingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = ""
) {
    val reduceMotion = LocalReduceMotion.current
    val tabularStyle = remember(style) { style.withTabularNumbers() }

    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(150)) togetherWith fadeOut(tween(150))
            } else if (targetState > initialState) {
                (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { height -> height / 2 } +
                    fadeIn(tween(180)))
                    .togetherWith(
                        slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { height -> -height / 2 } +
                            fadeOut(tween(150))
                    )
            } else {
                (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { height -> -height / 2 } +
                    fadeIn(tween(180)))
                    .togetherWith(
                        slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { height -> height / 2 } +
                            fadeOut(tween(150))
                    )
            }
        },
        label = "rollingNumber"
    ) { targetValue ->
        Text(
            text = "$prefix$targetValue$suffix",
            style = tabularStyle,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Subtle staggered entrance for dashboard cards: fades in and slides up `12.dp`.
 * Respects [LocalReduceMotion] by falling back to a calm fade with zero translation.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val startOffsetPx = with(density) { 12.dp.toPx() }

    val alphaAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(if (reduceMotion) 0f else startOffsetPx) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            offsetYAnim.snapTo(0f)
            alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 160))
        } else {
            delay(index.coerceIn(0, 6) * 45L)
            launch {
                alphaAnim.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
            }
            launch {
                offsetYAnim.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
        }
    ) {
        content()
    }
}

/**
 * Flat editorial linear progress bar with a gentle moving highlight shimmer
 * gliding across the filled portion. Pauses shimmer when [LocalReduceMotion] is enabled.
 */
@Composable
fun ShimmerProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = color.copy(alpha = 0.14f),
    height: Dp = 8.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val clampedProgress = progress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 180)
        } else {
            tween(durationMillis = 650, easing = FastOutSlowInEasing)
        },
        label = "shimmerBarProgress"
    )

    val shimmerOffset = if (!reduceMotion && animatedProgress > 0.04f) {
        val infiniteTransition = rememberInfiniteTransition(label = "shimmerSweep")
        val offset by infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerX"
        )
        offset
    } else {
        -1f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)

        // Track
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = corner
        )

        val fillWidth = (size.width * animatedProgress).coerceAtLeast(0f)
        if (fillWidth > 0f) {
            // Filled progress bar
            drawRoundRect(
                color = color,
                size = Size(fillWidth, size.height),
                cornerRadius = corner
            )

            // Subtle soft shimmer highlight sweep
            if (!reduceMotion && shimmerOffset >= -0.35f) {
                val bandWidth = (size.width * 0.28f).coerceAtLeast(24.dp.toPx())
                val centerX = shimmerOffset * fillWidth
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        ),
                        startX = centerX - bandWidth / 2f,
                        endX = centerX + bandWidth / 2f
                    ),
                    size = Size(fillWidth, size.height),
                    cornerRadius = corner
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val drift: Float,
    val spinSpeed: Float,
    val isRibbon: Boolean,
    val sizeDp: Float,
    val colorIndex: Int
)

/**
 * Lightweight full-screen Compose Canvas confetti burst (36 ribbons & circles
 * with launch velocity, gravity, drift, and spin) triggered whenever [triggerKey]
 * increments to a positive value. Non-blocking; respects [LocalReduceMotion].
 */
@Composable
fun FullScreenConfettiOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(1f) }

    val particles = remember {
        List(36) { idx ->
            // Deterministic pseudo-random distribution for zero runtime allocation jitter
            val seed1 = ((idx * 37 + 13) % 100) / 100f
            val seed2 = ((idx * 53 + 29) % 100) / 100f
            val seed3 = ((idx * 71 + 7) % 100) / 100f
            val spreadAngle = Math.toRadians((-155.0) + seed1 * 130.0).toFloat() // Fan upward
            ConfettiParticle(
                angleRad = spreadAngle,
                speed = 0.45f + seed2 * 0.65f,
                drift = (seed3 - 0.5f) * 0.35f,
                spinSpeed = (if (idx % 2 == 0) 1f else -1f) * (180f + seed2 * 360f),
                isRibbon = idx % 3 != 0,
                sizeDp = 5f + seed1 * 4f,
                colorIndex = idx % 6
            )
        }
    }

    val palette = remember {
        listOf(
            MascotOrange,
            PrimaryLight,
            ProgressHigh,
            ProgressMid,
            Color(0xFFEC4899),
            Color(0xFF0EA5E9)
        )
    }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey > 0 && !reduceMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1400, easing = LinearEasing)
            )
        } else {
            progress.snapTo(1f)
        }
    }

    val t = progress.value
    if (t in 0.001f..0.999f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val originX = size.width * 0.5f
            val originY = size.height * 0.34f
            val velocityScale = size.minDimension * 0.85f
            val gravity = size.height * 1.15f
            val fadeAlpha = if (t < 0.7f) 1f else ((1f - t) / 0.3f).coerceIn(0f, 1f)

            particles.forEach { p ->
                val vx = cos(p.angleRad) * p.speed * velocityScale
                val vy = sin(p.angleRad) * p.speed * velocityScale

                val x = originX + vx * t + sin(t * 8f + p.angleRad) * p.drift * size.width * 0.12f
                val y = originY + vy * t + 0.5f * gravity * t * t

                if (y <= size.height + 24.dp.toPx()) {
                    val color = palette[p.colorIndex].copy(alpha = fadeAlpha)
                    val pxSize = p.sizeDp.dp.toPx()

                    if (p.isRibbon) {
                        rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x - pxSize * 0.7f, y - pxSize * 0.35f),
                                size = Size(pxSize * 1.4f, pxSize * 0.7f),
                                cornerRadius = CornerRadius(pxSize * 0.25f, pxSize * 0.25f)
                            )
                        }
                    } else {
                        drawCircle(
                            color = color,
                            radius = pxSize * 0.45f,
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}
