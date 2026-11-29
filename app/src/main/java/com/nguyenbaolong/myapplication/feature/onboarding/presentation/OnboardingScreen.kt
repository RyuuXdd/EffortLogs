package com.nguyenbaolong.myapplication.feature.onboarding.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.ui.theme.AiIndigo
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoral
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers

data class OnboardingStep(
    val stepIndex: Int,
    val mascotMood: MascotMood,
    val mascotStage: Int,
    val badgeIcon: ImageVector,
    val badge: String,
    val title: String,
    val description: String,
    val highlightPills: List<String>,
    val accentColor: Color
)

val onboardingSteps = listOf(
    OnboardingStep(
        stepIndex = 0,
        mascotMood = MascotMood.IDLE,
        mascotStage = 1,
        badgeIcon = AppIcons.Bolt,
        badge = "Today Dashboard & Mascot",
        title = "One Calm Ring for Your Whole Day",
        description = "See your daily tasks and core habits combined into a single semantic progress ring alongside Effy, your living effort companion. No clutter, no noise.",
        highlightPills = listOf(
            "Single Overall Progress Ring (Red / Amber / Green)",
            "Living Companion Effy — Tap to Cheer & Level Up",
            "Anti-Guilt Evening Rescue Mode on Tough Days"
        ),
        accentColor = MascotOrange
    ),
    OnboardingStep(
        stepIndex = 1,
        mascotMood = MascotMood.HAPPY,
        mascotStage = 2,
        badgeIcon = AppIcons.Sparkle,
        badge = "Planner & AI Smart Plan",
        title = "Daily Schedule Meets Core Habits",
        description = "Separate one-off schedule tasks from recurring habits with rest-day protection. Build structured routines in seconds using the 100% offline AI Planner.",
        highlightPills = listOf(
            "Morning, Afternoon & Evening Schedule Grouping",
            "Offline Interactive AI Routine Proposals",
            "Streak Shields Earned Purely Through Real Effort"
        ),
        accentColor = AiIndigo
    ),
    OnboardingStep(
        stepIndex = 2,
        mascotMood = MascotMood.WORKOUT,
        mascotStage = 3,
        badgeIcon = AppIcons.Fitness,
        badge = "Quick Move & Focus Sprint",
        title = "Break Inertia in 60 Seconds",
        description = "Stuck at your desk? Spin a random zero-equipment Quick Move, lock into a distraction-free Focus Sprint, or reset your mind with 4-4-4-4 Box Breathing.",
        highlightPills = listOf(
            "24 Zero-Equipment Quick Move Micro-Exercises",
            "10–45m Focus Sprint Countdown with Live Ring",
            "1-Minute Guided 4-4-4-4 Box Breathing Pacer"
        ),
        accentColor = QuickMoveCoral
    ),
    OnboardingStep(
        stepIndex = 3,
        mascotMood = MascotMood.CHEERING,
        mascotStage = 4,
        badgeIcon = AppIcons.Receipt,
        badge = "Effort Journal & Daily Receipt",
        title = "100% On-Device Journal & Insights",
        description = "Log efforts by voice or text with zero cloud tracking. Tag your Energy Pulse, revisit Effort Echo flashbacks, and share crisp Daily Effort Receipts.",
        highlightPills = listOf(
            "On-Device Voice Waveform & Offline NLP Parser",
            "Energy Pulse Tags & 7/30-Day Effort Echo",
            "Personal Insights & Exportable Daily Effort Receipt"
        ),
        accentColor = ProgressHigh
    )
)

/**
 * Skippable First-Time Onboarding Walkthrough & Settings Tutorial Replay.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val step = onboardingSteps[currentStepIndex]
    val isLastStep = currentStepIndex == onboardingSteps.size - 1
    val reduceMotion = LocalReduceMotion.current

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Step ${currentStepIndex + 1} of ${onboardingSteps.size}",
                        style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Clear Skip button visible on every step
                TextButton(
                    onClick = onFinish,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Expanding Pager Indicators
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        onboardingSteps.forEachIndexed { index, item ->
                            val isSelected = index == currentStepIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 8.dp,
                                animationSpec = tween(if (reduceMotion) 0 else 220),
                                label = "onboardingDotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) item.accentColor
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }

                    // Navigation Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (currentStepIndex > 0) {
                            OutlinedButton(
                                onClick = { currentStepIndex-- },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Back",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) {
                                    onFinish()
                                } else {
                                    currentStepIndex++
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = step.accentColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(if (currentStepIndex > 0) 1.5f else 1f)
                                .height(50.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isLastStep) "Get Started" else "Next",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(140)).togetherWith(fadeOut(tween(120)))
                } else if (targetState.stepIndex > initialState.stepIndex) {
                    (slideInHorizontally(tween(260)) { width -> width / 3 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(220)) { width -> -width / 3 } + fadeOut(tween(220)))
                } else {
                    (slideInHorizontally(tween(260)) { width -> -width / 3 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(220)) { width -> width / 3 } + fadeOut(tween(220)))
                }
            },
            label = "onboardingSlide",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { currentItem ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Editorial Framed Living Mascot Hero
                Surface(
                    shape = CircleShape,
                    color = currentItem.accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, currentItem.accentColor.copy(alpha = 0.28f)),
                    modifier = Modifier.size(136.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        EffortMascot(
                            mood = currentItem.mascotMood,
                            stageNumber = currentItem.mascotStage,
                            size = 112.dp,
                            interactive = true,
                            showSpeechBubbleOnTap = false
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Crisp Category Badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = currentItem.accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, currentItem.accentColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = currentItem.badgeIcon,
                            contentDescription = null,
                            tint = currentItem.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = currentItem.badge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = currentItem.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Editorial Title
                Text(
                    text = currentItem.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(10.dp))

                // Concise Description
                Text(
                    text = currentItem.description,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Spacer(Modifier.height(22.dp))

                // Hairline-Bordered Feature Highlight Cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentItem.highlightPills.forEach { pill ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = currentItem.accentColor.copy(alpha = 0.14f),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = currentItem.accentColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = pill,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
