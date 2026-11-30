package com.nguyenbaolong.myapplication.feature.today.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.ui.AnimatedCompletionCheck
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.CoinRewardChip
import com.nguyenbaolong.myapplication.core.ui.FullScreenConfettiOverlay
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.StaggeredEntrance
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.focus.presentation.FocusSprintSheet
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildAiPlanPromptUseCase
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachSheet
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachViewModel
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitUiItem
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitUiState
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModel
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan
import com.nguyenbaolong.myapplication.feature.planner.presentation.AiProposalSheet
import com.nguyenbaolong.myapplication.feature.quickmove.presentation.QuickMoveSheet
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.presentation.ShopSheet
import com.nguyenbaolong.myapplication.feature.shop.presentation.WardrobeBagSheet
import com.nguyenbaolong.myapplication.feature.task.data.local.TaskEntity
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskUiState
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModel
import com.nguyenbaolong.myapplication.ui.theme.AiIndigo
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoSoft
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoral
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralSoft
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlinx.coroutines.launch
import java.util.Calendar

internal fun shouldShowRescueMode(hourOfDay: Int, completionPercentage: Int): Boolean =
    hourOfDay >= 19 && completionPercentage < 30

/**
 * Visual-first, minimal-text Today Dashboard:
 * 1. Full-bleed Living Scenic Companion Stage (Habitat + Effy + compact frosted overlay pills)
 * 2. Optional 1-line Anti-Guilt Rescue Mode pill (after 19:00 & <30%)
 * 3. Crisp 1-row 4-tile Action Strip (Quick Move | Focus | AI Plan | Journal — zero subtitles)
 * 4. Airy Finch-style Goal List directly on warm linen/slate canvas (no nested card-inside-card)
 */
@Composable
fun TodayScreen(
    taskViewModel: TaskViewModel,
    habitViewModel: HabitViewModel,
    journalViewModel: JournalViewModel? = null,
    settingsManager: SettingsManager? = null,
    aiCoachViewModel: AiCoachViewModel? = null,
    buildAiPlanPromptUseCase: BuildAiPlanPromptUseCase? = null,
    initialTab: Int = 0,
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToHabits: () -> Unit = {},
    onNavigateToJournal: () -> Unit = {},
    onOpenQuickMove: (() -> Unit)? = null
) {
    val taskState by taskViewModel.uiState.collectAsStateWithLifecycle()
    val habitState by habitViewModel.uiState.collectAsStateWithLifecycle()
    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current

    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    var showAiProposalSheet by remember { mutableStateOf(false) }
    var showAiCoachSheet by remember { mutableStateOf(false) }
    var pendingCoachPlan by remember { mutableStateOf<ProposalPlan?>(null) }
    var showQuickMoveSheet by remember { mutableStateOf(false) }
    var showFocusSprintSheet by remember { mutableStateOf(false) }
    var showShopSheet by remember { mutableStateOf(false) }
    var showBagSheet by remember { mutableStateOf(false) }
    var showShieldTooltip by remember { mutableStateOf(false) }
    var selectedFocusTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var rescueDismissed by remember { mutableStateOf(false) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val primaryGoal = appSettings?.primaryGoal ?: "Master Daily Consistency"
    val companionName = appSettings?.companionName ?: "Effort Sprout"
    val companionXp = appSettings?.companionXp ?: 0
    val effortCoins = appSettings?.effortCoins ?: CoinRewardEngine.WELCOME_BONUS_COINS
    val ownedCosmeticIds = appSettings?.ownedCosmeticIds ?: MascotCatalog.defaultFreeIds
    val streakShields = appSettings?.streakShields ?: 1
    val startOfDayHour = appSettings?.startOfDayHour ?: 5
    val selectedHabitat = HabitatTheme.fromId(appSettings?.selectedHabitatId)
    val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = startOfDayHour)
    val quickMovesToday = appSettings?.let {
        if (it.quickMovesTodayEpochDay == effectiveDate.toEpochDay()) it.quickMovesTodayCount else 0
    } ?: 0

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    val currentTasks = (taskState as? TaskUiState.Success)?.tasks ?: emptyList()
    val currentHabits = (habitState as? HabitUiState.Success)?.habits ?: emptyList()

    val pendingTasks = remember(currentTasks) { currentTasks.filter { !it.isCompleted } }
    val pendingHabits = remember(currentHabits) { currentHabits.filter { !it.completedToday } }

    val totalTasks = currentTasks.size
    val completedTasks = totalTasks - pendingTasks.size
    val totalHabits = currentHabits.size
    val completedHabits = totalHabits - pendingHabits.size

    val totalGoals = totalTasks + totalHabits
    val completedGoals = completedTasks + completedHabits
    val remainingTotal = pendingTasks.size + pendingHabits.size
    val completionPercentage = if (totalGoals > 0) (completedGoals * 100) / totalGoals else 0
    val bestActiveStreak = remember(currentHabits) { currentHabits.maxOfOrNull { it.currentStreak } ?: 0 }

    // Default to whichever tab actually has pending items on first load if Tasks is empty
    LaunchedEffect(totalTasks, totalHabits) {
        if (pendingTasks.isEmpty() && pendingHabits.isNotEmpty() && selectedFocusTab == 0) {
            selectedFocusTab = 1
        }
    }

    // Fire full-screen confetti & once-per-day All-Done Coin Bonus when reaching 100%
    var previousPercentage by remember { mutableIntStateOf(completionPercentage) }
    LaunchedEffect(completionPercentage, totalGoals) {
        if (totalGoals > 0 && completionPercentage == 100 && previousPercentage < 100) {
            confettiTrigger++
            soundEffects.play(SoundEffect.CELEBRATION)
            settingsManager?.awardCoinsOnce(
                rewardKey = CoinRewardEngine.dailyAllDoneBonusKey(effectiveDate),
                amount = CoinRewardEngine.DAILY_ALL_DONE_BONUS,
                reason = strings.coinAllDone,
                effectiveDate = effectiveDate
            )
        }
        previousPercentage = completionPercentage
    }

    val showRescueNudge = shouldShowRescueMode(hour, completionPercentage) && !rescueDismissed

    val triggerQuickMove: () -> Unit = {
        if (onOpenQuickMove != null) {
            onOpenQuickMove()
        } else {
            showQuickMoveSheet = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── 1. Full-Bleed Living Scenic Companion Stage ───────────────
                item(key = "today_scenic_stage") {
                    ScenicCompanionStage(
                        habitatTheme = selectedHabitat,
                        isDarkTheme = isDarkTheme,
                        primaryGoal = primaryGoal,
                        companionName = companionName,
                        companionXp = companionXp,
                        effortCoins = effortCoins,
                        ownedCosmeticIds = ownedCosmeticIds,
                        bestActiveStreak = bestActiveStreak,
                        streakShields = streakShields,
                        completedGoals = completedGoals,
                        totalGoals = totalGoals,
                        completionPercentage = completionPercentage,
                        hourOfDay = hour,
                        onUpdateGoal = { newGoal, newName ->
                            settingsManager?.setPrimaryGoal(newGoal)
                            settingsManager?.setCompanionName(newName)
                        },
                        onSelectHabitat = { theme ->
                            settingsManager?.setSelectedHabitat(theme.id)
                        },
                        onShieldClick = { showShieldTooltip = true },
                        onShopClick = { showShopSheet = true },
                        onBagClick = { showBagSheet = true },
                        onAiCoachClick = if (aiCoachViewModel != null) ({ showAiCoachSheet = true }) else null,
                        onLevelUp = {
                            confettiTrigger++
                            soundEffects.play(SoundEffect.CELEBRATION)
                        }
                    )
                }

                // ── 2. Conditional 1-Line Rescue Mode Pill ───────────────────
                if (showRescueNudge) {
                    item(key = "today_rescue_pill") {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(220)),
                            exit = fadeOut(tween(180))
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                RescueModeSlimPill(
                                    isDarkTheme = isDarkTheme,
                                    onActionClick = triggerQuickMove,
                                    onDismiss = { rescueDismissed = true }
                                )
                            }
                        }
                    }
                }

                // ── 3. Crisp 1-Row 4-Tile Action Strip (ZERO Subtitles!) ─────
                item(key = "today_action_strip") {
                    StaggeredEntrance(index = 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactActionTile(
                                label = strings.quickMove,
                                icon = AppIcons.Fitness,
                                accentColor = QuickMoveCoral,
                                iconContainer = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft,
                                badgeCount = quickMovesToday,
                                onClick = triggerQuickMove,
                                modifier = Modifier.weight(1f)
                            )
                            CompactActionTile(
                                label = strings.focus,
                                icon = AppIcons.Reminder,
                                accentColor = ProgressHigh,
                                iconContainer = if (isDarkTheme) Color(0xFF143123) else Color(0xFFDCFCE7),
                                onClick = { showFocusSprintSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            CompactActionTile(
                                label = strings.aiPlan,
                                icon = AppIcons.Sparkle,
                                accentColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else AiIndigo,
                                iconContainer = if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft,
                                onClick = { showAiProposalSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            CompactActionTile(
                                label = strings.journal,
                                icon = AppIcons.Mic,
                                accentColor = Color(0xFFEC4899),
                                iconContainer = if (isDarkTheme) Color(0xFF3A1A2D) else Color(0xFFFCE7F3),
                                onClick = onNavigateToJournal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // ── 4. Clean 1-Line Goals Header + Schedule/Habits Toggle ────
                item(key = "today_goals_header") {
                    StaggeredEntrance(index = 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    totalGoals == 0 -> strings.todayTitle
                                    remainingTotal == 0 -> strings.allDoneToday
                                    remainingTotal == 1 -> strings.oneGoalLeft
                                    else -> strings.goalsLeftFormat(remainingTotal)
                                },
                                style = MaterialTheme.typography.titleMedium.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Compact Schedule / Habits segmented toggle
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(modifier = Modifier.padding(3.dp)) {
                                        MiniSegmentTab(
                                            label = strings.tasksTab,
                                            selected = selectedFocusTab == 0,
                                            onClick = { selectedFocusTab = 0 }
                                        )
                                        MiniSegmentTab(
                                            label = strings.habitsTab,
                                            selected = selectedFocusTab == 1,
                                            onClick = { selectedFocusTab = 1 }
                                        )
                                    }
                                }

                                // Compact "+" button jumping to Planner
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .bounceClick {
                                            if (selectedFocusTab == 0) onNavigateToSchedule() else onNavigateToHabits()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = strings.add,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── 5. Airy Finch-Style Individual Goal Cards (No wrapper!) ──
                if (selectedFocusTab == 0) {
                    if (pendingTasks.isEmpty()) {
                        item(key = "today_tasks_empty") {
                            CompactEmptyRow(
                                message = if (totalTasks == 0) strings.noTasksYetTapPlus else strings.allTasksDone,
                                isSuccess = totalTasks > 0,
                                onClick = onNavigateToSchedule
                            )
                        }
                    } else {
                        items(pendingTasks.take(6), key = { "today_task_${it.id}" }) { task ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                FinchStyleTaskRow(
                                    task = task,
                                    isDarkTheme = isDarkTheme,
                                    onToggle = {
                                        val willComplete = !task.isCompleted
                                        taskViewModel.toggleComplete(task)
                                        if (willComplete) {
                                            soundEffects.play(SoundEffect.TASK_COMPLETE)
                                            settingsManager?.addCompanionXp(10)
                                            settingsManager?.awardCoinsOnce(
                                                rewardKey = CoinRewardEngine.taskRewardKey(task.id),
                                                amount = CoinRewardEngine.TASK_COMPLETE,
                                                reason = strings.coinTaskDone,
                                                effectiveDate = effectiveDate
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    if (pendingHabits.isEmpty()) {
                        item(key = "today_habits_empty") {
                            CompactEmptyRow(
                                message = if (totalHabits == 0) strings.noHabitsYetTapPlus else strings.allHabitsDone,
                                isSuccess = totalHabits > 0,
                                onClick = onNavigateToHabits
                            )
                        }
                    } else {
                        items(pendingHabits.take(6), key = { "today_habit_${it.habit.id}" }) { item ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                FinchStyleHabitRow(
                                    item = item,
                                    isDarkTheme = isDarkTheme,
                                    onToggle = {
                                        val willComplete = !item.completedToday
                                        habitViewModel.toggleToday(item.habit.id)
                                        if (willComplete) {
                                            soundEffects.play(SoundEffect.HABIT_COMPLETE)
                                            settingsManager?.addCompanionXp(15)
                                            settingsManager?.awardCoinsOnce(
                                                rewardKey = CoinRewardEngine.habitRewardKey(item.habit.id),
                                                amount = CoinRewardEngine.HABIT_COMPLETE,
                                                reason = strings.coinHabitDone,
                                                effectiveDate = effectiveDate
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Modals & Sheets
            if (showAiProposalSheet) {
                AiProposalSheet(
                    taskViewModel = taskViewModel,
                    habitViewModel = habitViewModel,
                    buildAiPlanPromptUseCase = buildAiPlanPromptUseCase,
                    initialPlan = pendingCoachPlan,
                    initialFromServer = pendingCoachPlan != null,
                    onOpenAiCoach = if (aiCoachViewModel != null) ({
                        pendingCoachPlan = null
                        showAiCoachSheet = true
                    }) else null,
                    onDismiss = {
                        pendingCoachPlan = null
                        showAiProposalSheet = false
                    }
                )
            }

            if (showAiCoachSheet && aiCoachViewModel != null) {
                AiCoachSheet(
                    viewModel = aiCoachViewModel,
                    onTurnIntoPlan = { plan ->
                        pendingCoachPlan = plan
                        showAiCoachSheet = false
                        showAiProposalSheet = true
                    },
                    onDismiss = { showAiCoachSheet = false }
                )
            }

            if (showQuickMoveSheet) {
                QuickMoveSheet(
                    journalViewModel = journalViewModel,
                    settingsManager = settingsManager,
                    onDismiss = { showQuickMoveSheet = false },
                    onMoveCompleted = { confettiTrigger++ }
                )
            }

            if (showFocusSprintSheet) {
                FocusSprintSheet(
                    journalViewModel = journalViewModel,
                    settingsManager = settingsManager,
                    onDismiss = { showFocusSprintSheet = false }
                )
            }

            if (showShopSheet && settingsManager != null) {
                ShopSheet(
                    settingsManager = settingsManager,
                    isDarkTheme = isDarkTheme,
                    onDismiss = { showShopSheet = false }
                )
            }

            if (showBagSheet && settingsManager != null) {
                WardrobeBagSheet(
                    settingsManager = settingsManager,
                    isDarkTheme = isDarkTheme,
                    onOpenShop = { showShopSheet = true },
                    onDismiss = { showBagSheet = false }
                )
            }

            if (showShieldTooltip) {
                AlertDialog(
                    onDismissRequest = { showShieldTooltip = false },
                    icon = {
                        Icon(
                            imageVector = AppIcons.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    title = {
                        Text(
                            text = strings.shieldTitleFormat(streakShields, SettingsManager.MAX_STREAK_SHIELDS),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = strings.shieldDescriptionFormat(SettingsManager.XP_PER_STREAK_SHIELD, SettingsManager.MAX_STREAK_SHIELDS),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        Button(onClick = { showShieldTooltip = false }) { Text(strings.gotIt) }
                    }
                )
            }
        }

        // Full-Screen Celebratory Confetti Overlay
        FullScreenConfettiOverlay(
            triggerKey = confettiTrigger,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Crisp 1-row icon action tile: colorful circular icon + 1 short label ONLY (zero subtitles).
 */
@Composable
private fun CompactActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    iconContainer: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.bounceClick(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 9) "9+" else "$badgeCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp).withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Airy Finch-style standalone Task card: Tinted Icon Circle + Short Title + Reward Chip + Check Square.
 */
@Composable
private fun FinchStyleTaskRow(
    task: TaskEntity,
    isDarkTheme: Boolean,
    onToggle: () -> Unit
) {
    val (periodIcon, periodTint, periodBg) = when (task.timeOfDay) {
        TimeOfDay.MORNING -> Triple(AppIcons.Morning, MascotOrange, if (isDarkTheme) Color(0xFF3A2411) else Color(0xFFFFF3E6))
        TimeOfDay.AFTERNOON -> Triple(AppIcons.Afternoon, Color(0xFF0284C7), if (isDarkTheme) Color(0xFF102A3A) else Color(0xFFE0F2FE))
        TimeOfDay.EVENING -> Triple(AppIcons.Evening, AiIndigo, if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft)
        null -> Triple(AppIcons.Schedule, MaterialTheme.colorScheme.primary, if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = periodBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = periodIcon,
                        contentDescription = null,
                        tint = periodTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (!task.isCompleted) {
                Spacer(Modifier.width(8.dp))
                CoinRewardChip(
                    amount = CoinRewardEngine.TASK_COMPLETE,
                    isDarkTheme = isDarkTheme
                )
            }

            Spacer(Modifier.width(10.dp))

            AnimatedCompletionCheck(
                checked = task.isCompleted,
                onToggle = { onToggle() },
                size = 28.dp,
                shape = RoundedCornerShape(9.dp),
                checkedColor = ProgressHigh
            )
        }
    }
}

/**
 * Airy Finch-style standalone Habit card: Tinted Icon Circle + Short Name + Streak/Reward Chip + Check Square.
 */
@Composable
private fun FinchStyleHabitRow(
    item: HabitUiItem,
    isDarkTheme: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDarkTheme) Color(0xFF143123) else Color(0xFFDCFCE7),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Habits,
                        contentDescription = null,
                        tint = ProgressHigh,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.completedToday) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.currentStreak > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Streak,
                            contentDescription = null,
                            tint = MascotOrange,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${item.currentStreak}d",
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = MascotOrange
                        )
                    }
                }
            }

            if (!item.completedToday) {
                Spacer(Modifier.width(8.dp))
                CoinRewardChip(
                    amount = CoinRewardEngine.HABIT_COMPLETE,
                    isDarkTheme = isDarkTheme
                )
            }

            Spacer(Modifier.width(10.dp))

            AnimatedCompletionCheck(
                checked = item.completedToday,
                onToggle = { onToggle() },
                size = 28.dp,
                shape = RoundedCornerShape(9.dp),
                checkedColor = ProgressHigh
            )
        }
    }
}

@Composable
private fun CompactEmptyRow(
    message: String,
    isSuccess: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .bounceClick(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isSuccess) AppIcons.Done else AppIcons.Schedule,
                contentDescription = null,
                tint = if (isSuccess) ProgressHigh else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (isSuccess) ProgressHigh else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RescueModeSlimPill(
    isDarkTheme: Boolean,
    onActionClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft,
        border = BorderStroke(1.dp, QuickMoveCoral.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Fitness,
                contentDescription = null,
                tint = QuickMoveCoral,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.rescuePrompt,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = QuickMoveCoral,
                modifier = Modifier.bounceClick(onClick = onActionClick)
            ) {
                Text(
                    text = strings.rescueMoveCta,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.close,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
