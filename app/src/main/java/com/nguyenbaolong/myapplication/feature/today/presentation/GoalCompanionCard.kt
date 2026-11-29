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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.AnimatedRollingNumber
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.CoinBalancePill
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ScenicHabitatCanvas
import com.nguyenbaolong.myapplication.core.ui.ShimmerProgressBar
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.ui.theme.BagTangerine
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import com.nguyenbaolong.myapplication.ui.theme.ShopViolet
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

private val ShortCheerMessages = listOf(
    "You got this!",
    "Nice step!",
    "Keep going!",
    "Proud of you!",
    "Small wins count!"
)

/**
 * Full-bleed Living Scenic Companion Stage for TodayScreen.
 * Visual-first, minimal-text header combining:
 * - Dynamic [ScenicHabitatCanvas] adapting to time of day & selected habitat
 * - Centered interactive [EffortMascot] (Tap-to-Cheer)
 * - Compact translucent overlay pills: Streak, Shield, Semantic Progress Ring, Shop & Bag triggers
 */
@Composable
fun ScenicCompanionStage(
    habitatTheme: HabitatTheme,
    isDarkTheme: Boolean,
    primaryGoal: String,
    companionName: String,
    companionXp: Int,
    effortCoins: Int,
    ownedCosmeticIds: Set<String> = MascotCatalog.defaultFreeIds,
    bestActiveStreak: Int,
    streakShields: Int,
    completedGoals: Int,
    totalGoals: Int,
    completionPercentage: Int,
    hourOfDay: Int,
    onUpdateGoal: (newGoal: String, newName: String) -> Unit,
    onSelectHabitat: (HabitatTheme) -> Unit,
    onShieldClick: () -> Unit,
    onShopClick: () -> Unit,
    onBagClick: () -> Unit,
    onAiCoachClick: (() -> Unit)? = null,
    onLevelUp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val stage = remember(companionXp) { getCompanionStage(companionXp) }
    val strings = LocalAppStrings.current
    var showProgressSheet by remember { mutableStateOf(false) }
    var previousStage by remember { mutableIntStateOf(stage.stageNumber) }
    var showLevelUpPill by remember { mutableStateOf(false) }

    LaunchedEffect(stage.stageNumber) {
        if (stage.stageNumber > previousStage) {
            showLevelUpPill = true
            onLevelUp()
        }
        previousStage = stage.stageNumber
    }

    val mascotMood = remember(completionPercentage, totalGoals, hourOfDay, showLevelUpPill) {
        when {
            showLevelUpPill -> MascotMood.CHEERING
            totalGoals > 0 && completionPercentage >= 100 -> MascotMood.CHEERING
            totalGoals > 0 && completionPercentage >= 70 -> MascotMood.HAPPY
            hourOfDay >= 21 || (hourOfDay >= 19 && completionPercentage < 30) -> MascotMood.SLEEPY
            else -> MascotMood.IDLE
        }
    }

    val frostedBg = Color(0xFF131520).copy(alpha = 0.44f)
    val frostedBorder = Color.White.copy(alpha = 0.20f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(252.dp)
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
    ) {
        // 1. Living Scenic Habitat Backdrop
        ScenicHabitatCanvas(
            theme = habitatTheme,
            hourOfDay = hourOfDay,
            isDarkTheme = isDarkTheme,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Translucent Pill Bar (Left: Streak + Shield | Right: Semantic Ring + Shop + Bag)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Pills: Streak Flame + Streak Shield
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = frostedBg,
                    border = BorderStroke(1.dp, frostedBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Streak,
                            contentDescription = "Streak",
                            tint = ProgressMid,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        AnimatedRollingNumber(
                            value = bestActiveStreak,
                            suffix = "d",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = frostedBg,
                    border = BorderStroke(1.dp, frostedBorder),
                    modifier = Modifier.bounceClick(onClick = onShieldClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Shield,
                            contentDescription = "Shields",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        AnimatedRollingNumber(
                            value = streakShields,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            // Right Pills: Coin Balance + Compact Semantic Progress Ring + Shop + Bag
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBalancePill(
                    coins = effortCoins,
                    onClick = onShopClick,
                    frostedDark = true
                )

                CompactSemanticProgressPill(
                    percentage = completionPercentage,
                    hasGoals = totalGoals > 0,
                    onClick = { showProgressSheet = true }
                )

                // Shop quick button (ready for Phase 3)
                Surface(
                    shape = CircleShape,
                    color = ShopViolet.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(32.dp)
                        .bounceClick(onClick = onShopClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Sparkle,
                            contentDescription = "Shop",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Bag / Wardrobe quick button (ready for Phase 3)
                Surface(
                    shape = CircleShape,
                    color = BagTangerine.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(32.dp)
                        .bounceClick(onClick = onBagClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Goal,
                            contentDescription = "Wardrobe",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // 3. Centered Interactive Effy standing naturally on the scenic ground
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EffortMascot(
                stageNumber = stage.stageNumber,
                mood = mascotMood,
                size = 112.dp,
                interactive = true,
                showSpeechBubbleOnTap = true,
                cheerMessages = strings.cheerMessages
            )

            Spacer(Modifier.height(4.dp))

            // Compact 1-line Companion / Level pill + quick AI Coach pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier.bounceClick {
                        showLevelUpPill = false
                        showProgressSheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (showLevelUpPill) "${strings.levelUpPrefix} Lv.${stage.stageNumber}" else companionName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (showLevelUpPill) stage.accentColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Lv.${stage.stageNumber}",
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = stage.accentColor
                        )
                    }
                }

                if (onAiCoachClick != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.bounceClick(onClick = onAiCoachClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Chat,
                                contentDescription = strings.aiCoachTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.aiCoachTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProgressSheet) {
        GoalProgressMicroSheet(
            primaryGoal = primaryGoal,
            companionName = companionName,
            companionXp = companionXp,
            stage = stage,
            completedGoals = completedGoals,
            totalGoals = totalGoals,
            completionPercentage = completionPercentage,
            selectedHabitat = habitatTheme,
            ownedCosmeticIds = ownedCosmeticIds,
            onSelectHabitat = onSelectHabitat,
            onOpenShop = {
                showProgressSheet = false
                onShopClick()
            },
            onSaveGoal = { newGoal, newName ->
                onUpdateGoal(newGoal, newName)
            },
            onDismiss = { showProgressSheet = false }
        )
    }
}

/**
 * Compact Semantic Progress Ring pill overlaid cleanly in the top-right of the Scenic Stage.
 * Strict color coding: <50% Red, 50-69% Amber, >=70% Green.
 */
@Composable
private fun CompactSemanticProgressPill(
    percentage: Int,
    hasGoals: Boolean,
    onClick: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val targetFraction = if (hasGoals) (percentage / 100f).coerceIn(0f, 1f) else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 360f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550, easing = FastOutSlowInEasing),
        label = "compactRingSweep"
    )
    val ringColor by animateColorAsState(
        targetValue = if (hasGoals) progressColorFor(percentage) else Color(0xFFCBD5E1),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 300),
        label = "compactRingColor"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF131520).copy(alpha = 0.52f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = Modifier.bounceClick(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val stroke = 3.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (animatedSweep > 0.5f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            AnimatedRollingNumber(
                value = if (hasGoals) percentage else 0,
                suffix = "%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

/**
 * Clean on-demand bottom sheet for viewing Stage XP, editing Primary Goal & Companion Name,
 * and previewing/switching the 6 Scenic Habitats. Keeps TodayScreen visually airy and text-light.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalProgressMicroSheet(
    primaryGoal: String,
    companionName: String,
    companionXp: Int,
    stage: CompanionStage,
    completedGoals: Int,
    totalGoals: Int,
    completionPercentage: Int,
    selectedHabitat: HabitatTheme,
    ownedCosmeticIds: Set<String>,
    onSelectHabitat: (HabitatTheme) -> Unit,
    onOpenShop: () -> Unit,
    onSaveGoal: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    var isEditing by remember { mutableStateOf(false) }
    var goalInput by remember(primaryGoal) { mutableStateOf(primaryGoal) }
    var nameInput by remember(companionName) { mutableStateOf(companionName) }

    val xpProgress = ((companionXp - stage.minXp).toFloat() / (stage.maxXp - stage.minXp).coerceAtLeast(1))
        .coerceIn(0f, 1f)
    val ringColor = if (totalGoals > 0) progressColorFor(completionPercentage) else MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Companion + Progress Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stage.stageTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = stage.accentColor
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = primaryGoal,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ringColor.copy(alpha = 0.14f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$completionPercentage%",
                            style = MaterialTheme.typography.titleMedium.withTabularNumbers(),
                            fontWeight = FontWeight.ExtraBold,
                            color = ringColor
                        )
                        Text(
                            text = "$completedGoals/$totalGoals",
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // XP Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = companionName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$companionXp / ${stage.maxXp} XP",
                        style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = stage.accentColor
                    )
                }
                ShimmerProgressBar(
                    progress = xpProgress,
                    color = stage.accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    height = 8.dp
                )
            }

            // Inline Goal / Name Edit Section
            AnimatedVisibility(visible = isEditing, enter = fadeIn(), exit = fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        label = { Text(strings.primaryGoalLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(strings.companionNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isEditing = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.cancel)
                        }
                        Button(
                            onClick = {
                                onSaveGoal(goalInput, nameInput)
                                isEditing = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.save, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!isEditing) {
                OutlinedButton(
                    onClick = { isEditing = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.editGoalAndName, fontWeight = FontWeight.SemiBold)
                }
            }

            // Habitat Scene Switcher (Owned habitats switch immediately; locked ones jump to Shop)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.scenicHabitatLabel,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitatTheme.entries.forEach { theme ->
                        val isOwned = theme == HabitatTheme.SUNNY_MEADOW || theme.id in ownedCosmeticIds
                        val isSelected = theme == selectedHabitat
                        val swatchColor = Color(theme.previewColorHex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                isOwned -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable {
                                if (isOwned) onSelectHabitat(theme) else onOpenShop()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor.copy(alpha = if (isOwned) 1f else 0.45f))
                                )
                                Text(
                                    text = MascotCatalog.localizedHabitatName(theme, isVi),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isOwned -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else if (!isOwned) {
                                    Icon(
                                        imageVector = AppIcons.Privacy,
                                        contentDescription = "Locked",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
