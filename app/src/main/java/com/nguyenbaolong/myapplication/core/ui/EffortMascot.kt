package com.nguyenbaolong.myapplication.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout
import com.nguyenbaolong.myapplication.ui.theme.AiIndigo
import com.nguyenbaolong.myapplication.ui.theme.LocalMascotLoadout
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.MascotBeak
import com.nguyenbaolong.myapplication.ui.theme.MascotBlush
import com.nguyenbaolong.myapplication.ui.theme.MascotCream
import com.nguyenbaolong.myapplication.ui.theme.MascotInk
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.MascotOrangeDeep
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Dynamic mood states for Effy, the Effort Logs vector mascot.
 */
enum class MascotMood {
    IDLE,
    HAPPY,
    CHEERING,
    WORKOUT,
    SLEEPY
}

private val DefaultCheerMessages = listOf(
    "One small step today counts!",
    "Keep showing up, you've got this!",
    "Steady effort beats perfection.",
    "Proud of your focus today!",
    "Ready for a quick win?"
)

/**
 * Living flat-vector mascot ("Effy") drawn purely with Compose [Canvas],
 * synchronized with the Effort Logs orange owl/penguin launcher icon.
 *
 * Features:
 * - 4 visual evolution stages (`stageNumber` 1..4 matching `getCompanionStage(xp)`).
 * - 5 dynamic moods ([MascotMood]).
 * - Smooth breathing/floating idle animation & natural eye blink every ~3.5s.
 * - Optional interactive Tap-to-Cheer spring jump, wing wave, haptic pulse,
 *   and auto-fading editorial speech pill (3s).
 * - Respects [LocalReduceMotion] gracefully.
 */
@Composable
fun EffortMascot(
    stageNumber: Int = 1,
    mood: MascotMood = MascotMood.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    interactive: Boolean = true,
    showSpeechBubbleOnTap: Boolean = true,
    cheerMessages: List<String> = DefaultCheerMessages,
    loadout: MascotLoadout = LocalMascotLoadout.current,
    onTap: (() -> Unit)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val soundEffects = LocalSoundEffects.current
    val clampedStage = stageNumber.coerceIn(1, 4)

    // Interactive Tap-to-Cheer state
    var tapCount by remember { mutableIntStateOf(0) }
    var activeCheerMessage by remember { mutableStateOf<String?>(null) }
    val jumpOffsetY = remember { Animatable(0f) }
    val tapWingWave = remember { Animatable(0f) }

    // Natural eye blink state
    var isBlinking by remember { mutableStateOf(false) }

    LaunchedEffect(reduceMotion, mood) {
        if (reduceMotion || mood == MascotMood.SLEEPY || mood == MascotMood.HAPPY) {
            isBlinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay(3400L)
            isBlinking = true
            delay(140L)
            isBlinking = false
        }
    }

    // Tap-to-Cheer spring jump, wing wave & 3-second auto-fading speech bubble
    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect

        if (showSpeechBubbleOnTap && cheerMessages.isNotEmpty()) {
            activeCheerMessage = cheerMessages[(tapCount - 1) % cheerMessages.size]
        }

        if (!reduceMotion) {
            launch {
                jumpOffsetY.snapTo(0f)
                jumpOffsetY.animateTo(
                    targetValue = -18f,
                    animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                )
                jumpOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                tapWingWave.snapTo(0f)
                tapWingWave.animateTo(38f, tween(110, easing = FastOutSlowInEasing))
                tapWingWave.animateTo(-10f, tween(110, easing = FastOutSlowInEasing))
                tapWingWave.animateTo(26f, tween(110, easing = FastOutSlowInEasing))
                tapWingWave.animateTo(0f, tween(140, easing = FastOutSlowInEasing))
            }
        }

        if (showSpeechBubbleOnTap) {
            delay(3000L)
            activeCheerMessage = null
        }
    }

    // Idle breathing / floating / workout bobbing / cosmic star orbit
    val infiniteTransition = rememberInfiniteTransition(label = "mascotLife")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MascotMood.WORKOUT -> 520
                    MascotMood.CHEERING -> 720
                    MascotMood.SLEEPY -> 2800
                    else -> 1900
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascotBreath"
    )

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascotOrbit"
    )

    val effectiveBreath = if (reduceMotion) 0.5f else breathPhase
    val effectiveOrbit = if (reduceMotion) 35f else orbitAngle

    val floatDeltaY = when {
        reduceMotion -> 0f
        mood == MascotMood.WORKOUT -> (effectiveBreath - 0.5f) * -14f
        mood == MascotMood.CHEERING -> (effectiveBreath - 0.5f) * -10f
        mood == MascotMood.SLEEPY -> (effectiveBreath - 0.5f) * -3f
        else -> (effectiveBreath - 0.5f) * -6f
    }

    val breathScaleX = if (reduceMotion) 1f else 1f + (effectiveBreath - 0.5f) * 0.03f
    val breathScaleY = if (reduceMotion) 1f else 1f - (effectiveBreath - 0.5f) * 0.03f

    val moodWingAngle = when {
        reduceMotion -> 0f
        mood == MascotMood.CHEERING -> 24f + effectiveBreath * 18f
        mood == MascotMood.WORKOUT -> -6f + effectiveBreath * 32f
        mood == MascotMood.HAPPY -> 10f + effectiveBreath * 8f
        else -> effectiveBreath * 5f
    }
    val totalWingAngle = moodWingAngle + tapWingWave.value

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (showSpeechBubbleOnTap) {
            AnimatedVisibility(
                visible = activeCheerMessage != null,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.88f),
                exit = fadeOut(tween(220)) + scaleOut(tween(180), targetScale = 0.92f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier.widthIn(max = 180.dp)
                ) {
                    Text(
                        text = activeCheerMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (activeCheerMessage != null) {
                Spacer(Modifier.height(6.dp))
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .then(
                    if (interactive) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            soundEffects.play(SoundEffect.EFFY_CHEER)
                            tapCount++
                            onTap?.invoke()
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Canvas(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationY = floatDeltaY + jumpOffsetY.value
                        scaleX = breathScaleX
                        scaleY = breathScaleY
                    }
            ) {
                drawEffyMascot(
                    stageNumber = clampedStage,
                    mood = mood,
                    isBlinking = isBlinking,
                    wingAngle = totalWingAngle,
                    breathPhase = effectiveBreath,
                    orbitAngle = effectiveOrbit,
                    jumpProgress = (-jumpOffsetY.value / 18f).coerceIn(0f, 1f),
                    loadout = loadout
                )
            }
        }
    }
}

private fun DrawScope.drawEffyMascot(
    stageNumber: Int,
    mood: MascotMood,
    isBlinking: Boolean,
    wingAngle: Float,
    breathPhase: Float,
    orbitAngle: Float,
    jumpProgress: Float,
    loadout: MascotLoadout = MascotLoadout.Default
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.56f
    val r = min(w, h) * 0.34f
    val palette = MascotCatalog.featherPaletteFor(loadout.featherColorId)
    val hasCustomHeadwear = loadout.headwearId != MascotCatalog.NONE_HEADWEAR
    val hasCustomNeck = loadout.neckOutfitId != MascotCatalog.NONE_NECK
    val hasCustomHandheld = loadout.handheldId != MascotCatalog.NONE_HANDHELD

    // 1. Subtle stage halo / orbiting stars (behind mascot)
    if (stageNumber == 3) {
        drawCircle(
            color = Color(0xFFEC4899).copy(alpha = 0.16f),
            radius = r * 1.28f,
            center = Offset(cx, cy - r * 0.04f),
            style = Stroke(width = r * 0.06f)
        )
    } else if (stageNumber == 4) {
        drawCircle(
            color = ProgressMid.copy(alpha = 0.22f),
            radius = r * 1.32f,
            center = Offset(cx, cy - r * 0.04f),
            style = Stroke(width = r * 0.055f)
        )
        // Delicate orbiting 4-point star accents
        for (i in 0 until 3) {
            val rad = Math.toRadians((orbitAngle + i * 120f).toDouble())
            val sx = cx + (cos(rad) * r * 1.34f).toFloat()
            val sy = (cy - r * 0.04f) + (sin(rad) * r * 1.18f).toFloat()
            drawFourPointStar(
                center = Offset(sx, sy),
                radius = r * (if (i == 0) 0.15f else 0.11f),
                color = if (i == 1) palette.body else Color(0xFFF59E0B)
            )
        }
    }

    // 1b. Hero Cape layer behind body (if equipped)
    if (loadout.neckOutfitId == MascotCatalog.NECK_CAPE) {
        val capeSway = breathPhase * r * 0.06f
        val capePath = Path().apply {
            moveTo(cx - r * 0.68f, cy + r * 0.14f)
            quadraticTo(cx - r * 1.18f, cy + r * 0.56f, cx - r * 1.05f - capeSway, cy + r * 0.96f)
            quadraticTo(cx, cy + r * 1.06f, cx + r * 1.05f + capeSway, cy + r * 0.96f)
            quadraticTo(cx + r * 1.18f, cy + r * 0.56f, cx + r * 0.68f, cy + r * 0.14f)
            close()
        }
        drawPath(capePath, color = Color(0xFF7C3AED))
        drawPath(capePath, color = Color(0xFF5B21B6), style = Stroke(width = r * 0.045f))
    }

    // 2. Soft ground shadow (contracts gently on jump)
    val shadowScale = 1f - jumpProgress * 0.22f
    drawOval(
        color = Color.Black.copy(alpha = 0.08f * shadowScale),
        topLeft = Offset(cx - r * 0.62f * shadowScale, cy + r * 0.88f),
        size = Size(r * 1.24f * shadowScale, r * 0.22f)
    )

    // 3. Cute little golden feet
    drawOval(
        color = MascotBeak,
        topLeft = Offset(cx - r * 0.44f, cy + r * 0.74f),
        size = Size(r * 0.34f, r * 0.22f)
    )
    drawOval(
        color = MascotBeak,
        topLeft = Offset(cx + r * 0.10f, cy + r * 0.74f),
        size = Size(r * 0.34f, r * 0.22f)
    )

    // 4. Left & Right animated wings + Right-wing Handheld Prop
    val leftPivot = Offset(cx - r * 0.78f, cy + r * 0.08f)
    rotate(degrees = 14f + wingAngle, pivot = leftPivot) {
        drawOval(
            color = palette.wing,
            topLeft = Offset(cx - r * 1.12f, cy - r * 0.08f),
            size = Size(r * 0.46f, r * 0.68f)
        )
    }

    val rightPivot = Offset(cx + r * 0.78f, cy + r * 0.08f)
    rotate(degrees = -14f - wingAngle, pivot = rightPivot) {
        drawOval(
            color = palette.wing,
            topLeft = Offset(cx + r * 0.66f, cy - r * 0.08f),
            size = Size(r * 0.46f, r * 0.68f)
        )
        if (hasCustomHandheld) {
            drawHandheldProp(
                handheldId = loadout.handheldId,
                anchorX = cx + r * 1.00f,
                anchorY = cy + r * 0.28f,
                r = r
            )
        }
    }

    // 5. Top feather crest tufts (matches Effort Logs owl/penguin icon)
    val crestPath = Path().apply {
        moveTo(cx - r * 0.22f, cy - r * 0.76f)
        quadraticTo(cx - r * 0.06f, cy - r * 1.18f, cx + r * 0.08f, cy - r * 0.84f)
        quadraticTo(cx + r * 0.22f, cy - r * 1.12f, cx + r * 0.28f, cy - r * 0.74f)
        close()
    }
    drawPath(path = crestPath, color = palette.body)

    // 6. Main plump rounded body
    drawOval(
        color = palette.body,
        topLeft = Offset(cx - r * 0.90f, cy - r * 0.86f),
        size = Size(r * 1.80f, r * 1.72f)
    )

    // 7. Warm cream owl-face mask & belly patch
    drawCircle(
        color = palette.belly,
        radius = r * 0.44f,
        center = Offset(cx - r * 0.26f, cy - r * 0.14f)
    )
    drawCircle(
        color = palette.belly,
        radius = r * 0.44f,
        center = Offset(cx + r * 0.26f, cy - r * 0.14f)
    )
    drawOval(
        color = palette.belly,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.10f),
        size = Size(r * 1.24f, r * 0.90f)
    )

    // 8. Rosy blush cheeks
    drawOval(
        color = MascotBlush.copy(alpha = 0.65f),
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.02f),
        size = Size(r * 0.24f, r * 0.14f)
    )
    drawOval(
        color = MascotBlush.copy(alpha = 0.65f),
        topLeft = Offset(cx + r * 0.38f, cy - r * 0.02f),
        size = Size(r * 0.24f, r * 0.14f)
    )

    // 9. Expressive Eyes (adapts to mood & blink)
    val leftEyeCenter = Offset(cx - r * 0.30f, cy - r * 0.18f)
    val rightEyeCenter = Offset(cx + r * 0.30f, cy - r * 0.18f)
    val eyeRadius = r * 0.16f

    when {
        isBlinking -> {
            drawClosedEyeArc(leftEyeCenter, eyeRadius)
            drawClosedEyeArc(rightEyeCenter, eyeRadius)
        }
        mood == MascotMood.HAPPY || mood == MascotMood.CHEERING -> {
            // Left eye expressive open sparkle, right eye playful wink (matches app icon!)
            drawOpenEye(leftEyeCenter, eyeRadius)
            drawHappyWinkArc(rightEyeCenter, eyeRadius)
        }
        mood == MascotMood.SLEEPY -> {
            drawSleepyEye(leftEyeCenter, eyeRadius)
            drawSleepyEye(rightEyeCenter, eyeRadius)
        }
        else -> {
            drawOpenEye(leftEyeCenter, eyeRadius)
            drawOpenEye(rightEyeCenter, eyeRadius)
        }
    }

    // 10. Cute Golden Beak
    val beakPath = Path().apply {
        moveTo(cx, cy - r * 0.14f)
        lineTo(cx - r * 0.14f, cy - r * 0.01f)
        quadraticTo(cx, cy + r * 0.10f, cx + r * 0.14f, cy - r * 0.01f)
        close()
    }
    drawPath(path = beakPath, color = MascotBeak)

    if (mood == MascotMood.HAPPY || mood == MascotMood.CHEERING) {
        // Small joyful open mouth accent beneath beak
        drawArc(
            color = Color(0xFFB45309),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = true,
            topLeft = Offset(cx - r * 0.10f, cy + r * 0.01f),
            size = Size(r * 0.20f, r * 0.14f)
        )
    }

    // 11. Stage-Specific Evolution Accessories (only when not overridden by custom equipped outfit)
    if (!hasCustomHeadwear && !hasCustomNeck) {
        when (stageNumber) {
            1 -> drawStage1Sprout(cx, cy, r, breathPhase)
            2 -> drawStage2HeadbandAndNotebook(cx, cy, r)
            3 -> drawStage3ScarfAndCrown(cx, cy, r)
            4 -> drawStage4GoldenCrown(cx, cy, r)
        }
    }

    // 11b. Equipped Cosmetic Layers (Neck/Outfit -> Eyewear -> Headwear)
    if (hasCustomNeck) {
        drawNeckOutfit(loadout.neckOutfitId, cx, cy, r)
    }
    if (loadout.eyewearId != MascotCatalog.NONE_EYEWEAR) {
        drawEyewear(loadout.eyewearId, leftEyeCenter, rightEyeCenter, r)
    }
    if (hasCustomHeadwear) {
        drawHeadwear(loadout.headwearId, cx, cy, r)
    }

    // 12. Mood-specific micro-accents (Sleepy "z" or Cheering sparkles)
    if (mood == MascotMood.SLEEPY) {
        val zX = cx + r * 0.85f
        val zY = cy - r * 0.82f - breathPhase * r * 0.10f
        val zSize = r * 0.18f
        val zPath = Path().apply {
            moveTo(zX, zY)
            lineTo(zX + zSize, zY)
            lineTo(zX, zY + zSize)
            lineTo(zX + zSize, zY + zSize)
        }
        drawPath(
            path = zPath,
            color = AiIndigo.copy(alpha = 0.55f),
            style = Stroke(width = r * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    } else if (mood == MascotMood.CHEERING) {
        drawFourPointStar(
            center = Offset(cx - r * 1.05f, cy - r * 0.72f),
            radius = r * 0.13f,
            color = MascotBeak
        )
        drawFourPointStar(
            center = Offset(cx + r * 1.08f, cy - r * 0.62f),
            radius = r * 0.10f,
            color = MascotOrange
        )
    }
}

private fun DrawScope.drawOpenEye(center: Offset, radius: Float) {
    drawCircle(color = MascotInk, radius = radius, center = center)
    // Primary white sparkle highlight
    drawCircle(
        color = Color.White,
        radius = radius * 0.36f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
    // Secondary tiny bottom sparkle
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius * 0.16f,
        center = Offset(center.x + radius * 0.26f, center.y + radius * 0.28f)
    )
}

private fun DrawScope.drawHappyWinkArc(center: Offset, radius: Float) {
    val path = Path().apply {
        moveTo(center.x - radius, center.y + radius * 0.12f)
        quadraticTo(center.x, center.y - radius * 0.85f, center.x + radius, center.y + radius * 0.12f)
    }
    drawPath(
        path = path,
        color = MascotInk,
        style = Stroke(width = radius * 0.42f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawClosedEyeArc(center: Offset, radius: Float) {
    val path = Path().apply {
        moveTo(center.x - radius * 0.9f, center.y)
        quadraticTo(center.x, center.y + radius * 0.45f, center.x + radius * 0.9f, center.y)
    }
    drawPath(
        path = path,
        color = MascotInk,
        style = Stroke(width = radius * 0.34f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSleepyEye(center: Offset, radius: Float) {
    drawArc(
        color = MascotInk,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f)
    )
    drawLine(
        color = MascotInk,
        start = Offset(center.x - radius * 1.05f, center.y),
        end = Offset(center.x + radius * 1.05f, center.y),
        strokeWidth = radius * 0.30f,
        cap = StrokeCap.Round
    )
}

/** Stage 1 (Seedling): Fresh twin-leaf green sprout on top of head. */
private fun DrawScope.drawStage1Sprout(cx: Float, cy: Float, r: Float, breathPhase: Float) {
    val sway = (breathPhase - 0.5f) * 6f
    val stemBase = Offset(cx, cy - r * 0.86f)
    rotate(degrees = sway, pivot = stemBase) {
        drawLine(
            color = ProgressHigh,
            start = stemBase,
            end = Offset(cx, cy - r * 1.16f),
            strokeWidth = r * 0.08f,
            cap = StrokeCap.Round
        )
        // Left leaf
        val leftLeaf = Path().apply {
            moveTo(cx, cy - r * 1.10f)
            quadraticTo(cx - r * 0.34f, cy - r * 1.32f, cx - r * 0.36f, cy - r * 1.04f)
            quadraticTo(cx - r * 0.16f, cy - r * 0.98f, cx, cy - r * 1.10f)
            close()
        }
        drawPath(path = leftLeaf, color = ProgressHigh)

        // Right leaf
        val rightLeaf = Path().apply {
            moveTo(cx, cy - r * 1.12f)
            quadraticTo(cx + r * 0.34f, cy - r * 1.36f, cx + r * 0.36f, cy - r * 1.06f)
            quadraticTo(cx + r * 0.16f, cy - r * 1.00f, cx, cy - r * 1.12f)
            close()
        }
        drawPath(path = rightLeaf, color = Color(0xFF22C55E))
    }
}

/** Stage 2 (Sapling): Sporty indigo headband + tiny Effort notebook held in front. */
private fun DrawScope.drawStage2HeadbandAndNotebook(cx: Float, cy: Float, r: Float) {
    // Sporty headband across forehead
    val bandPath = Path().apply {
        moveTo(cx - r * 0.72f, cy - r * 0.48f)
        quadraticTo(cx, cy - r * 0.64f, cx + r * 0.72f, cy - r * 0.48f)
    }
    drawPath(
        path = bandPath,
        color = AiIndigo,
        style = Stroke(width = r * 0.17f, cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color.White,
        radius = r * 0.06f,
        center = Offset(cx, cy - r * 0.56f)
    )

    // Tiny Effort Notebook held at belly
    val nbLeft = cx - r * 0.28f
    val nbTop = cy + r * 0.26f
    val nbW = r * 0.56f
    val nbH = r * 0.46f
    rotate(degrees = -7f, pivot = Offset(cx, cy + r * 0.49f)) {
        drawRoundRect(
            color = Color(0xFF5C3A21),
            topLeft = Offset(nbLeft, nbTop),
            size = Size(nbW, nbH),
            cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
        )
        // Little gold bookmark tab
        drawRect(
            color = MascotBeak,
            topLeft = Offset(nbLeft + nbW * 0.18f, nbTop),
            size = Size(nbW * 0.14f, nbH * 0.28f)
        )
        // Tiny upward effort bar lines on notebook cover
        drawLine(
            color = MascotBeak,
            start = Offset(nbLeft + nbW * 0.24f, nbTop + nbH * 0.74f),
            end = Offset(nbLeft + nbW * 0.76f, nbTop + nbH * 0.46f),
            strokeWidth = r * 0.055f,
            cap = StrokeCap.Round
        )
    }
}

/** Stage 3 (Blooming): Hero scarf around neck + blooming leaf crown. */
private fun DrawScope.drawStage3ScarfAndCrown(cx: Float, cy: Float, r: Float) {
    // Hero scarf wrapped cleanly below beak
    val scarfPath = Path().apply {
        moveTo(cx - r * 0.66f, cy + r * 0.24f)
        quadraticTo(cx, cy + r * 0.44f, cx + r * 0.66f, cy + r * 0.24f)
    }
    drawPath(
        path = scarfPath,
        color = AiIndigo,
        style = Stroke(width = r * 0.20f, cap = StrokeCap.Round)
    )
    // Flowing scarf tail
    drawRoundRect(
        color = Color(0xFF6366F1),
        topLeft = Offset(cx + r * 0.34f, cy + r * 0.26f),
        size = Size(r * 0.22f, r * 0.44f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
    )

    // Blooming leaf & petal crown on top
    val crownY = cy - r * 0.86f
    drawCircle(color = ProgressHigh, radius = r * 0.12f, center = Offset(cx - r * 0.24f, crownY + r * 0.04f))
    drawCircle(color = ProgressHigh, radius = r * 0.12f, center = Offset(cx + r * 0.24f, crownY + r * 0.04f))
    drawCircle(color = Color(0xFFEC4899), radius = r * 0.15f, center = Offset(cx, crownY - r * 0.02f))
    drawCircle(color = MascotBeak, radius = r * 0.06f, center = Offset(cx, crownY - r * 0.02f))
}

/** Stage 4 (Cosmic Guardian): Minimalist golden crown on head. */
private fun DrawScope.drawStage4GoldenCrown(cx: Float, cy: Float, r: Float) {
    val baseY = cy - r * 0.80f
    val crownPath = Path().apply {
        moveTo(cx - r * 0.36f, baseY)
        lineTo(cx - r * 0.42f, baseY - r * 0.34f)
        lineTo(cx - r * 0.16f, baseY - r * 0.16f)
        lineTo(cx, baseY - r * 0.42f)
        lineTo(cx + r * 0.16f, baseY - r * 0.16f)
        lineTo(cx + r * 0.42f, baseY - r * 0.34f)
        lineTo(cx + r * 0.36f, baseY)
        close()
    }
    drawPath(path = crownPath, color = Color(0xFFF59E0B))
    // Jewel center accent
    drawCircle(
        color = AiIndigo,
        radius = r * 0.065f,
        center = Offset(cx, baseY - r * 0.12f)
    )
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

// ── Layered Equipped Cosmetic Drawers ─────────────────────────────────────────

private fun DrawScope.drawHeadwear(headwearId: String, cx: Float, cy: Float, r: Float) {
    when (headwearId) {
        MascotCatalog.HEAD_BEANIE -> {
            val dome = Path().apply {
                moveTo(cx - r * 0.72f, cy - r * 0.56f)
                quadraticTo(cx, cy - r * 1.48f, cx + r * 0.72f, cy - r * 0.56f)
                close()
            }
            drawPath(dome, color = Color(0xFFEF4444))
            drawRoundRect(
                color = Color(0xFFB91C1C),
                topLeft = Offset(cx - r * 0.76f, cy - r * 0.66f),
                size = Size(r * 1.52f, r * 0.22f),
                cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
            )
            // Pom-pom
            drawCircle(color = Color(0xFFFEF3C7), radius = r * 0.16f, center = Offset(cx, cy - r * 1.12f))
        }

        MascotCatalog.HEAD_EXPLORER -> {
            // Wide warm brim
            drawOval(
                color = Color(0xFFB45309),
                topLeft = Offset(cx - r * 0.96f, cy - r * 0.78f),
                size = Size(r * 1.92f, r * 0.30f)
            )
            // Hat crown
            drawRoundRect(
                color = Color(0xFFD97706),
                topLeft = Offset(cx - r * 0.52f, cy - r * 1.12f),
                size = Size(r * 1.04f, r * 0.46f),
                cornerRadius = CornerRadius(r * 0.20f, r * 0.20f)
            )
            // Ribbon band
            drawRect(
                color = Color(0xFF78350F),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.76f),
                size = Size(r * 1.04f, r * 0.11f)
            )
        }

        MascotCatalog.HEAD_EARMUFFS -> {
            // Band curving over head (like Finch's iconic cozy earmuffs!)
            drawArc(
                color = Color(0xFF7C4A2D),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.94f, cy - r * 0.96f),
                size = Size(r * 1.88f, r * 1.60f),
                style = Stroke(width = r * 0.13f, cap = StrokeCap.Round)
            )
            // Fluffy cream & cocoa ear pads
            drawOval(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(cx - r * 1.08f, cy - r * 0.42f),
                size = Size(r * 0.28f, r * 0.52f)
            )
            drawOval(
                color = Color(0xFF7C4A2D),
                topLeft = Offset(cx - r * 1.08f, cy - r * 0.38f),
                size = Size(r * 0.16f, r * 0.44f)
            )
            drawOval(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(cx + r * 0.80f, cy - r * 0.42f),
                size = Size(r * 0.28f, r * 0.52f)
            )
            drawOval(
                color = Color(0xFF7C4A2D),
                topLeft = Offset(cx + r * 0.92f, cy - r * 0.38f),
                size = Size(r * 0.16f, r * 0.44f)
            )
        }

        MascotCatalog.HEAD_CAT_HOOD -> {
            // Left & right cute cat ears on top of crown
            val leftEar = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.66f)
                lineTo(cx - r * 0.48f, cy - r * 1.18f)
                lineTo(cx - r * 0.14f, cy - r * 0.82f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + r * 0.62f, cy - r * 0.66f)
                lineTo(cx + r * 0.48f, cy - r * 1.18f)
                lineTo(cx + r * 0.14f, cy - r * 0.82f)
                close()
            }
            drawPath(leftEar, color = Color(0xFFF472B6))
            drawPath(rightEar, color = Color(0xFFF472B6))
            val innerL = Path().apply {
                moveTo(cx - r * 0.52f, cy - r * 0.74f)
                lineTo(cx - r * 0.44f, cy - r * 1.04f)
                lineTo(cx - r * 0.24f, cy - r * 0.82f)
                close()
            }
            val innerR = Path().apply {
                moveTo(cx + r * 0.52f, cy - r * 0.74f)
                lineTo(cx + r * 0.44f, cy - r * 1.04f)
                lineTo(cx + r * 0.24f, cy - r * 0.82f)
                close()
            }
            drawPath(innerL, color = Color(0xFFFCE7F3))
            drawPath(innerR, color = Color(0xFFFCE7F3))
        }

        MascotCatalog.HEAD_WIZARD -> {
            drawOval(
                color = Color(0xFF4338CA),
                topLeft = Offset(cx - r * 0.94f, cy - r * 0.76f),
                size = Size(r * 1.88f, r * 0.28f)
            )
            val cone = Path().apply {
                moveTo(cx - r * 0.54f, cy - r * 0.64f)
                lineTo(cx + r * 0.10f, cy - r * 1.56f)
                lineTo(cx + r * 0.54f, cy - r * 0.64f)
                close()
            }
            drawPath(cone, color = Color(0xFF6366F1))
            drawFourPointStar(
                center = Offset(cx - r * 0.04f, cy - r * 0.98f),
                radius = r * 0.14f,
                color = Color(0xFFFDE68A)
            )
        }

        MascotCatalog.HEAD_CROWN -> {
            drawStage4GoldenCrown(cx, cy, r)
        }
    }
}

private fun DrawScope.drawEyewear(
    eyewearId: String,
    leftEye: Offset,
    rightEye: Offset,
    r: Float
) {
    when (eyewearId) {
        MascotCatalog.EYE_COOL_SHADES -> {
            val frame = Color(0xFF0F172A)
            val lensW = r * 0.46f
            val lensH = r * 0.34f
            // Bridge
            drawLine(
                color = frame,
                start = Offset(leftEye.x + lensW * 0.38f, leftEye.y - lensH * 0.15f),
                end = Offset(rightEye.x - lensW * 0.38f, rightEye.y - lensH * 0.15f),
                strokeWidth = r * 0.08f,
                cap = StrokeCap.Round
            )
            // Left & right dark shades with crisp white diagonal reflection
            drawRoundRect(
                color = frame,
                topLeft = Offset(leftEye.x - lensW * 0.52f, leftEye.y - lensH * 0.48f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            drawRoundRect(
                color = frame,
                topLeft = Offset(rightEye.x - lensW * 0.48f, rightEye.y - lensH * 0.48f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.42f),
                start = Offset(leftEye.x - lensW * 0.28f, leftEye.y - lensH * 0.25f),
                end = Offset(leftEye.x - lensW * 0.05f, leftEye.y + lensH * 0.16f),
                strokeWidth = r * 0.055f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.42f),
                start = Offset(rightEye.x - lensW * 0.24f, rightEye.y - lensH * 0.25f),
                end = Offset(rightEye.x - lensW * 0.02f, rightEye.y + lensH * 0.16f),
                strokeWidth = r * 0.055f,
                cap = StrokeCap.Round
            )
        }

        MascotCatalog.EYE_ROUND_GLASSES -> {
            val rim = Color(0xFF334155)
            val lensR = r * 0.24f
            drawCircle(color = Color.White.copy(alpha = 0.22f), radius = lensR, center = leftEye)
            drawCircle(color = Color.White.copy(alpha = 0.22f), radius = lensR, center = rightEye)
            drawCircle(color = rim, radius = lensR, center = leftEye, style = Stroke(width = r * 0.06f))
            drawCircle(color = rim, radius = lensR, center = rightEye, style = Stroke(width = r * 0.06f))
            drawLine(
                color = rim,
                start = Offset(leftEye.x + lensR, leftEye.y),
                end = Offset(rightEye.x - lensR, rightEye.y),
                strokeWidth = r * 0.055f
            )
        }

        MascotCatalog.EYE_STAR_SHADES -> {
            val pink = Color(0xFFEC4899)
            drawLine(
                color = pink,
                start = Offset(leftEye.x + r * 0.14f, leftEye.y),
                end = Offset(rightEye.x - r * 0.14f, rightEye.y),
                strokeWidth = r * 0.07f
            )
            drawFourPointStar(leftEye, r * 0.30f, pink)
            drawFourPointStar(rightEye, r * 0.30f, pink)
            drawFourPointStar(leftEye, r * 0.15f, Color(0xFFFDE68A))
            drawFourPointStar(rightEye, r * 0.15f, Color(0xFFFDE68A))
        }
    }
}

private fun DrawScope.drawNeckOutfit(neckId: String, cx: Float, cy: Float, r: Float) {
    val neckY = cy + r * 0.22f
    when (neckId) {
        MascotCatalog.NECK_BOWTIE -> {
            val bowColor = Color(0xFFEF4444)
            val leftWing = Path().apply {
                moveTo(cx, neckY)
                lineTo(cx - r * 0.34f, neckY - r * 0.16f)
                lineTo(cx - r * 0.34f, neckY + r * 0.16f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(cx, neckY)
                lineTo(cx + r * 0.34f, neckY - r * 0.16f)
                lineTo(cx + r * 0.34f, neckY + r * 0.16f)
                close()
            }
            drawPath(leftWing, color = bowColor)
            drawPath(rightWing, color = bowColor)
            drawCircle(color = Color(0xFFB91C1C), radius = r * 0.09f, center = Offset(cx, neckY))
        }

        MascotCatalog.NECK_SCARF -> {
            drawRoundRect(
                color = Color(0xFF0EA5E9),
                topLeft = Offset(cx - r * 0.68f, neckY - r * 0.08f),
                size = Size(r * 1.36f, r * 0.24f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            // Hanging knit scarf tail with cream stripe
            drawRoundRect(
                color = Color(0xFF0284C7),
                topLeft = Offset(cx + r * 0.22f, neckY + r * 0.06f),
                size = Size(r * 0.24f, r * 0.44f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
            drawRect(
                color = Color(0xFFBAE6FD),
                topLeft = Offset(cx + r * 0.22f, neckY + r * 0.34f),
                size = Size(r * 0.24f, r * 0.06f)
            )
        }

        MascotCatalog.NECK_HOODIE -> {
            // Cozy emerald hoodie collar + tiny drawstrings
            drawArc(
                color = Color(0xFF10B981),
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.72f, neckY - r * 0.24f),
                size = Size(r * 1.44f, r * 0.56f),
                style = Stroke(width = r * 0.18f, cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - r * 0.14f, neckY + r * 0.14f),
                end = Offset(cx - r * 0.18f, neckY + r * 0.46f),
                strokeWidth = r * 0.055f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + r * 0.14f, neckY + r * 0.14f),
                end = Offset(cx + r * 0.18f, neckY + r * 0.46f),
                strokeWidth = r * 0.055f,
                cap = StrokeCap.Round
            )
        }

        MascotCatalog.NECK_CAPE -> {
            // Golden clasp + collar band holding the cape drawn behind Effy
            drawLine(
                color = Color(0xFF5B21B6),
                start = Offset(cx - r * 0.52f, neckY),
                end = Offset(cx + r * 0.52f, neckY),
                strokeWidth = r * 0.11f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFFF59E0B), radius = r * 0.11f, center = Offset(cx, neckY))
        }
    }
}

private fun DrawScope.drawHandheldProp(
    handheldId: String,
    anchorX: Float,
    anchorY: Float,
    r: Float
) {
    when (handheldId) {
        MascotCatalog.HAND_BOOK -> {
            drawRoundRect(
                color = Color(0xFF2563EB),
                topLeft = Offset(anchorX - r * 0.16f, anchorY - r * 0.24f),
                size = Size(r * 0.42f, r * 0.50f),
                cornerRadius = CornerRadius(r * 0.07f, r * 0.07f)
            )
            drawRect(
                color = Color(0xFFEFF6FF),
                topLeft = Offset(anchorX - r * 0.06f, anchorY - r * 0.14f),
                size = Size(r * 0.24f, r * 0.14f)
            )
        }

        MascotCatalog.HAND_COFFEE -> {
            drawCircle(
                color = Color(0xFF92400E),
                radius = r * 0.10f,
                center = Offset(anchorX + r * 0.24f, anchorY + r * 0.02f),
                style = Stroke(width = r * 0.055f)
            )
            drawRoundRect(
                color = Color(0xFFF5F5F4),
                topLeft = Offset(anchorX - r * 0.12f, anchorY - r * 0.16f),
                size = Size(r * 0.34f, r * 0.36f),
                cornerRadius = CornerRadius(r * 0.07f, r * 0.07f)
            )
            drawRect(
                color = Color(0xFFB45309),
                topLeft = Offset(anchorX - r * 0.12f, anchorY - r * 0.02f),
                size = Size(r * 0.34f, r * 0.10f)
            )
        }

        MascotCatalog.HAND_DUMBBELL -> {
            drawLine(
                color = Color(0xFF64748B),
                start = Offset(anchorX - r * 0.14f, anchorY + r * 0.18f),
                end = Offset(anchorX + r * 0.30f, anchorY - r * 0.26f),
                strokeWidth = r * 0.09f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFF334155), radius = r * 0.14f, center = Offset(anchorX - r * 0.14f, anchorY + r * 0.18f))
            drawCircle(color = Color(0xFF334155), radius = r * 0.14f, center = Offset(anchorX + r * 0.30f, anchorY - r * 0.26f))
        }

        MascotCatalog.HAND_PENCIL_WAND -> {
            drawLine(
                color = Color(0xFFF59E0B),
                start = Offset(anchorX - r * 0.06f, anchorY + r * 0.22f),
                end = Offset(anchorX + r * 0.34f, anchorY - r * 0.42f),
                strokeWidth = r * 0.11f,
                cap = StrokeCap.Round
            )
            drawFourPointStar(
                center = Offset(anchorX + r * 0.38f, anchorY - r * 0.48f),
                radius = r * 0.18f,
                color = Color(0xFFFDE68A)
            )
        }

        MascotCatalog.HAND_SWORD -> {
            // Hero adventure sword (inspired by Finch's iconic purple toy sword!)
            val blade = Path().apply {
                moveTo(anchorX - r * 0.02f, anchorY + r * 0.02f)
                lineTo(anchorX + r * 0.42f, anchorY - r * 0.54f)
                lineTo(anchorX + r * 0.46f, anchorY - r * 0.32f)
                lineTo(anchorX + r * 0.12f, anchorY + r * 0.12f)
                close()
            }
            drawPath(blade, color = Color(0xFFA855F7))
            drawPath(blade, color = Color(0xFF6B21A8), style = Stroke(width = r * 0.035f))
            // Crossguard & hilt
            drawLine(
                color = Color(0xFF6B21A8),
                start = Offset(anchorX - r * 0.14f, anchorY - r * 0.08f),
                end = Offset(anchorX + r * 0.20f, anchorY + r * 0.18f),
                strokeWidth = r * 0.09f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF581C87),
                start = Offset(anchorX + r * 0.02f, anchorY + r * 0.06f),
                end = Offset(anchorX - r * 0.12f, anchorY + r * 0.24f),
                strokeWidth = r * 0.09f,
                cap = StrokeCap.Round
            )
        }
    }
}
