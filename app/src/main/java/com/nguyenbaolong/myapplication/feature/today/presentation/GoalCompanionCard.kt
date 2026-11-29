package com.nguyenbaolong.myapplication.feature.today.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenbaolong.myapplication.core.ui.AnimatedRollingNumber
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ShimmerProgressBar
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.progressColorFor
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers

data class CompanionStage(
    val stageNumber: Int,
    val name: String,
    val icon: ImageVector,
    val stageTitle: String,
    val minXp: Int,
    val maxXp: Int,
    val quote: String,
    val accentColor: Color
)

fun getCompanionStage(xp: Int): CompanionStage {
    return when {
        xp < 60 -> CompanionStage(
            stageNumber = 1,
            name = "Effort Sprout",
            icon = AppIcons.Meditation,
            stageTitle = "Stage 1 • Seedling",
            minXp = 0,
            maxXp = 60,
            quote = "Every small action plants a seed for greatness.",
            accentColor = ProgressHigh
        )
        xp < 160 -> CompanionStage(
            stageNumber = 2,
            name = "Growing Sapling",
            icon = AppIcons.Trophy,
            stageTitle = "Stage 2 • Sapling",
            minXp = 60,
            maxXp = 160,
            quote = "Your roots are deepening. Consistency is taking hold!",
            accentColor = Color(0xFF059669)
        )
        xp < 320 -> CompanionStage(
            stageNumber = 3,
            name = "Blooming Tree",
            icon = AppIcons.AiBot,
            stageTitle = "Stage 3 • Blooming",
            minXp = 160,
            maxXp = 320,
            quote = "Daily effort blooms into incredible habits and results!",
            accentColor = Color(0xFFEC4899)
        )
        else -> CompanionStage(
            stageNumber = 4,
            name = "Cosmic Guardian",
            icon = AppIcons.Goal,
            stageTitle = "Stage 4 • Legendary",
            minXp = 320,
            maxXp = 500,
            quote = "Unstoppable momentum! A shining beacon of dedication.",
            accentColor = MascotOrange
        )
    }
}

/**
 * Unified Editorial Hero Card combining:
 * 1. Living Vector Mascot ([EffortMascot]) + Editable Primary Goal & Stage Pill
 * 2. Single Overall Progress Ring with strict semantic colors (<50% Red, 50-69% Amber, >=70% Green)
 * 3. Compact Bottom XP Evolution Bar ([ShimmerProgressBar])
 */
@Composable
fun GoalCompanionCard(
    primaryGoal: String,
    companionName: String,
    companionXp: Int,
    completedGoals: Int = 0,
    totalGoals: Int = 0,
    completionPercentage: Int = 0,
    hourOfDay: Int = 12,
    onUpdateGoal: (newGoal: String, newName: String) -> Unit,
    onLevelUp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val stage = remember(companionXp) { getCompanionStage(companionXp) }

    val xpProgress = ((companionXp - stage.minXp).toFloat() / (stage.maxXp - stage.minXp).coerceAtLeast(1))
        .coerceIn(0f, 1f)

    var showEditDialog by remember { mutableStateOf(false) }
    var previousStage by remember { mutableIntStateOf(stage.stageNumber) }
    var showLevelUpBanner by remember { mutableStateOf(false) }

    LaunchedEffect(stage.stageNumber) {
        if (stage.stageNumber > previousStage) {
            showLevelUpBanner = true
            onLevelUp()
        }
        previousStage = stage.stageNumber
    }

    val mascotMood = remember(completionPercentage, totalGoals, hourOfDay, showLevelUpBanner) {
        when {
            showLevelUpBanner -> MascotMood.CHEERING
            totalGoals > 0 && completionPercentage >= 100 -> MascotMood.CHEERING
            totalGoals > 0 && completionPercentage >= 70 -> MascotMood.HAPPY
            hourOfDay >= 21 || (hourOfDay >= 19 && completionPercentage < 30) -> MascotMood.SLEEPY
            else -> MascotMood.IDLE
        }
    }

    val contextualCheerMessages = remember(stage.quote, completionPercentage, totalGoals) {
        listOf(
            stage.quote,
            if (totalGoals == 0) "Add one small goal to get rolling!" else "$completedGoals of $totalGoals done — keep going!",
            "Steady effort beats perfection.",
            "You're building real momentum today!"
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Dismissible Level-Up Celebration Banner
            AnimatedVisibility(
                visible = showLevelUpBanner,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180))
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = stage.accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, stage.accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Celebrate,
                                contentDescription = null,
                                tint = stage.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Level Up! Evolved to ${stage.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = stage.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showLevelUpBanner = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = stage.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Main Hero Row: Left = Mascot + Goal, Right = Single Semantic Overall Progress Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EffortMascot(
                        stageNumber = stage.stageNumber,
                        mood = mascotMood,
                        size = 76.dp,
                        interactive = true,
                        showSpeechBubbleOnTap = true,
                        cheerMessages = contextualCheerMessages
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = stage.accentColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = stage.stageTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = stage.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showEditDialog = true }
                        ) {
                            Text(
                                text = primaryGoal,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Goal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = companionName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                OverallSemanticProgressRing(
                    percentage = completionPercentage,
                    completedGoals = completedGoals,
                    totalGoals = totalGoals
                )
            }

            Spacer(Modifier.height(14.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

            Spacer(Modifier.height(10.dp))

            // Compact Bottom XP Evolution Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stage.name} Evolution",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedRollingNumber(
                    value = companionXp,
                    suffix = " / ${stage.maxXp} XP",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = stage.accentColor
                )
            }

            Spacer(Modifier.height(6.dp))

            ShimmerProgressBar(
                progress = xpProgress,
                color = stage.accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                height = 6.dp
            )
        }
    }

    if (showEditDialog) {
        var goalText by remember { mutableStateOf(primaryGoal) }
        var nameText by remember { mutableStateOf(companionName) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text(
                    text = "Customize Primary Goal",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Set your main north star. Effy evolves as you complete daily tasks, habits, and quick moves.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = { Text("Primary Goal") },
                        placeholder = { Text("e.g. Master Kotlin, Run 10K") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("Companion Name") },
                        placeholder = { Text("e.g. Effy") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateGoal(goalText, nameText)
                        showEditDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Single Overall Progress Ring combining today's scheduled tasks + core habits.
 * Enforces strict semantic ring colors:
 * - `< 50%` -> Crimson Red (`#DC2626`)
 * - `50..69%` -> Amber Yellow (`#D97706`)
 * - `>= 70%` -> Emerald Green (`#16A34A`)
 */
@Composable
private fun OverallSemanticProgressRing(
    percentage: Int,
    completedGoals: Int,
    totalGoals: Int
) {
    val reduceMotion = LocalReduceMotion.current
    val clampedPercent = percentage.coerceIn(0, 100)
    val targetSweep = if (totalGoals == 0) 0f else clampedPercent / 100f
    val targetColor = if (totalGoals == 0) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        progressColorFor(clampedPercent)
    }

    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 150)
        } else {
            tween(durationMillis = 700, easing = FastOutSlowInEasing)
        },
        label = "overallRingSweep"
    )

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 350),
        label = "overallRingColor"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val strokePx = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0.005f) {
                drawArc(
                    color = animatedColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep * 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedRollingNumber(
                value = clampedPercent,
                suffix = "%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = animatedColor
            )
            Text(
                text = if (totalGoals == 0) "0 goals" else "$completedGoals/$totalGoals done",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).withTabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
