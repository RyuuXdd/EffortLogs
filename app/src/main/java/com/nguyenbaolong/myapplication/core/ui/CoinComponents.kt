package com.nguyenbaolong.myapplication.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEvent
import com.nguyenbaolong.myapplication.ui.theme.CoinGold
import com.nguyenbaolong.myapplication.ui.theme.CoinGoldDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.CoinGoldDeep
import com.nguyenbaolong.myapplication.ui.theme.CoinGoldSoft
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Compose Canvas golden Effort Coin vector icon.
 * Crisp at 12.dp up to 48.dp with zero external assets or raw emojis.
 */
@Composable
fun EffortCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = minOf(w, h) * 0.46f

        // Outer golden rim
        drawCircle(
            color = Color(0xFFD97706),
            radius = radius,
            center = Offset(cx, cy)
        )
        // Bright gold inner face
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = radius * 0.84f,
            center = Offset(cx, cy)
        )
        // Subtle embossed inner ring
        drawCircle(
            color = Color(0xFFFDE68A),
            radius = radius * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(width = radius * 0.11f)
        )
        // Top-left gloss crescent dot
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = radius * 0.16f,
            center = Offset(cx - radius * 0.30f, cy - radius * 0.32f)
        )
        // Crisp 4-point star emblem in center
        val starR = radius * 0.42f
        val innerR = radius * 0.16f
        val star = Path().apply {
            moveTo(cx, cy - starR)
            lineTo(cx + innerR, cy - innerR)
            lineTo(cx + starR, cy)
            lineTo(cx + innerR, cy + innerR)
            lineTo(cx, cy + starR)
            lineTo(cx - innerR, cy + innerR)
            lineTo(cx - starR, cy)
            lineTo(cx - innerR, cy - innerR)
            close()
        }
        drawPath(star, color = Color(0xFFFFFBEB))
    }
}

/**
 * Tiny golden reward pill displayed on unchecked Today/Task/Habit cards (e.g., "[Coin] +10").
 */
@Composable
fun CoinRewardChip(
    amount: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isDarkTheme) CoinGoldDarkSoft else CoinGoldSoft,
        border = BorderStroke(1.dp, CoinGold.copy(alpha = if (isDarkTheme) 0.30f else 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            EffortCoinIcon(size = 13.dp)
            Text(
                text = "+$amount",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).withTabularNumbers(),
                fontWeight = FontWeight.Bold,
                color = if (isDarkTheme) Color(0xFFFCD34D) else CoinGoldDeep,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Compact golden Coin Balance Pill for the Today Scenic Stage & Shop header.
 */
@Composable
fun CoinBalancePill(
    coins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    frostedDark: Boolean = true
) {
    val bgColor = if (frostedDark) {
        Color(0xFF131520).copy(alpha = 0.50f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (frostedDark) {
        Color(0xFFFCD34D).copy(alpha = 0.45f)
    } else {
        CoinGold.copy(alpha = 0.45f)
    }
    val textColor = if (frostedDark) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.bounceClick(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EffortCoinIcon(size = 15.dp)
            AnimatedRollingNumber(
                value = coins,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
        }
    }
}

/**
 * Global top-overlay Coin Reward Notification Host.
 * Queues multiple [CoinRewardEvent] rewards cleanly, triggers haptic + sparkle burst +
 * spinning coin shimmer, and auto-dismisses after 2.2s without intercepting screen taps.
 */
@Composable
fun CoinRewardNotificationHost(
    coinRewards: SharedFlow<CoinRewardEvent>,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val soundEffects = LocalSoundEffects.current
    val queue = remember { Channel<CoinRewardEvent>(Channel.UNLIMITED) }

    var activeEvent by remember { mutableStateOf<CoinRewardEvent?>(null) }
    var visible by remember { mutableStateOf(false) }

    // Collect incoming rewards into an unbounded FIFO queue so back-to-back rewards never get dropped
    LaunchedEffect(coinRewards) {
        coinRewards.collect { event ->
            queue.send(event)
        }
    }

    // Sequentially display queued coin notifications with a subtle 140ms musical offset
    // so COIN_EARN blooms right as the pill bounces in without clashing with Task/Habit chimes.
    LaunchedEffect(queue) {
        for (event in queue) {
            activeEvent = event
            visible = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(140L)
            soundEffects.play(SoundEffect.COIN_EARN)
            delay(2060L)
            visible = false
            delay(260L)
        }
    }

    // Coin spin & sparkle burst animation per reward event
    val coinSpin = remember { Animatable(1f) }
    val sparkleProgress = remember { Animatable(0f) }

    LaunchedEffect(activeEvent?.id, reduceMotion) {
        if (activeEvent != null && !reduceMotion) {
            launch {
                coinSpin.snapTo(0.25f)
                coinSpin.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                sparkleProgress.snapTo(0f)
                sparkleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
        } else {
            coinSpin.snapTo(1f)
            sparkleProgress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible && activeEvent != null,
            enter = if (reduceMotion) {
                fadeIn(tween(180))
            } else {
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { -it } + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(160))
            } else {
                slideOutVertically(tween(220)) { -it } + fadeOut(tween(200))
            }
        ) {
            activeEvent?.let { event ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF1A1B24).copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, CoinGold.copy(alpha = 0.72f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Coin + subtle sparkle burst
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val sp = sparkleProgress.value
                            if (!reduceMotion && sp in 0.02f..0.95f) {
                                Canvas(modifier = Modifier.size(28.dp)) {
                                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                    val r = (size.minDimension * 0.55f) * sp
                                    val alpha = (1f - sp).coerceIn(0f, 1f)
                                    for (i in 0 until 6) {
                                        val angle = (i * 60.0) * PI / 180.0
                                        val px = c.x + (r * cos(angle)).toFloat()
                                        val py = c.y + (r * sin(angle)).toFloat()
                                        drawCircle(
                                            color = Color(0xFFFDE68A).copy(alpha = alpha),
                                            radius = 2.2.dp.toPx() * (1f - sp * 0.4f),
                                            center = Offset(px, py)
                                        )
                                    }
                                }
                            }
                            EffortCoinIcon(
                                size = 22.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = coinSpin.value
                                }
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = "+${event.amount}",
                            style = MaterialTheme.typography.titleSmall.withTabularNumbers(),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFCD34D),
                            maxLines = 1,
                            softWrap = false
                        )

                        Spacer(Modifier.width(7.dp))

                        Text(
                            text = event.reason,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.width(10.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CoinGold.copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                EffortCoinIcon(size = 12.dp)
                                AnimatedRollingNumber(
                                    value = event.newBalance,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFEF3C7)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
