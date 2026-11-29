package com.nguyenbaolong.myapplication.feature.today.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.nguyenbaolong.myapplication.core.ui.AnimatedCompletionCheck
import com.nguyenbaolong.myapplication.core.ui.AnimatedRollingNumber
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.FullScreenConfettiOverlay
import com.nguyenbaolong.myapplication.core.ui.StaggeredEntrance
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitUiItem
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitUiState
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModel
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.planner.presentation.AiProposalSheet
import com.nguyenbaolong.myapplication.feature.quickmove.presentation.QuickMoveSheet
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.task.data.local.TaskEntity
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskUiState
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModel
import com.nguyenbaolong.myapplication.ui.theme.AiIndigo
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoSoft
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoral
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralSoft
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

internal fun shouldShowRescueMode(hourOfDay: Int, completionPercentage: Int): Boolean =
    hourOfDay >= 19 && completionPercentage < 30

/**
 * Ultra-Clean Editorial Bento Today Dashboard:
 * 1. Compact Header: Date & Greeting + Streak Flame Pill + AI Sparkle Icon Button
 * 2. Unified Hero Card: Living Mascot + Single Semantic Progress Ring + XP Strip
 *    + Conditional Anti-Guilt "Rescue Mode" Nudge (after 19:00 and < 30% completion)
 * 3. Equal-Height 2-Column Bento Row: Quick Move | AI Planner
 * 4. Unified Compact "Up Next" Card: Inline segmented Schedule/Habits toggle (max 2 items)
 * 5. Slim 1-Line Effort Journal Bar (Voice Mic + Quick Write — no overlapping FAB)
 */
@Composable
fun TodayScreen(
    taskViewModel: TaskViewModel,
    habitViewModel: HabitViewModel,
    journalViewModel: JournalViewModel? = null,
    settingsManager: SettingsManager? = null,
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

    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    var showAiProposalSheet by remember { mutableStateOf(false) }
    var showQuickMoveSheet by remember { mutableStateOf(false) }
    var showShieldTooltip by remember { mutableStateOf(false) }
    var selectedFocusTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var rescueDismissed by remember { mutableStateOf(false) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val primaryGoal = appSettings?.primaryGoal ?: "Master Daily Consistency"
    val companionName = appSettings?.companionName ?: "Effort Sprout"
    val companionXp = appSettings?.companionXp ?: 0
    val streakShields = appSettings?.streakShields ?: 1
    val startOfDayHour = appSettings?.startOfDayHour ?: 5
    val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = startOfDayHour)
    val quickMovesToday = appSettings?.let {
        if (it.quickMovesTodayEpochDay == effectiveDate.toEpochDay()) it.quickMovesTodayCount else 0
    } ?: 0

    val today = LocalDate.now()
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    val (greeting, greetingIcon) = when (hour) {
        in 5..11 -> "Good morning" to AppIcons.Morning
        in 12..17 -> "Good afternoon" to AppIcons.Afternoon
        else -> "Good evening" to AppIcons.Evening
    }

    val formattedDate = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))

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
    val completionPercentage = if (totalGoals > 0) (completedGoals * 100) / totalGoals else 0
    val bestActiveStreak = remember(currentHabits) { currentHabits.maxOfOrNull { it.currentStreak } ?: 0 }

    // Fire full-screen confetti once when transitioning to 100% completion
    var previousPercentage by remember { mutableIntStateOf(completionPercentage) }
    LaunchedEffect(completionPercentage, totalGoals) {
        if (totalGoals > 0 && completionPercentage == 100 && previousPercentage < 100) {
            confettiTrigger++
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
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Row 1: Compact Editorial Header ───────────────────────────
                item(key = "today_header") {
                    StaggeredEntrance(index = 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = greetingIcon,
                                        contentDescription = null,
                                        tint = MascotOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Compact Streak Flame Pill
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Streak,
                                            contentDescription = "Active Streak",
                                            tint = ProgressMid,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        AnimatedRollingNumber(
                                            value = bestActiveStreak,
                                            suffix = "d",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Sleek Streak Shield Pill
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.bounceClick { showShieldTooltip = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Shield,
                                            contentDescription = "Streak Shields",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        AnimatedRollingNumber(
                                            value = streakShields,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Subtle AI Sparkle Quick Trigger
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft,
                                    border = BorderStroke(1.dp, AiIndigo.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .bounceClick { showAiProposalSheet = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.Sparkle,
                                            contentDescription = "Open AI Planner",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Row 2: Unified Mascot + Semantic Ring Hero Card ───────────
                item(key = "today_hero") {
                    StaggeredEntrance(index = 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoalCompanionCard(
                                primaryGoal = primaryGoal,
                                companionName = companionName,
                                companionXp = companionXp,
                                completedGoals = completedGoals,
                                totalGoals = totalGoals,
                                completionPercentage = completionPercentage,
                                hourOfDay = hour,
                                onUpdateGoal = { newGoal, newName ->
                                    settingsManager?.setPrimaryGoal(newGoal)
                                    settingsManager?.setCompanionName(newName)
                                },
                                onLevelUp = { confettiTrigger++ }
                            )

                            // Conditional Anti-Guilt "Rescue Mode" Nudge (after 19:00 & <30%)
                            AnimatedVisibility(
                                visible = showRescueNudge,
                                enter = fadeIn(tween(220)),
                                exit = fadeOut(tween(180))
                            ) {
                                RescueModeNudgeBanner(
                                    isDarkTheme = isDarkTheme,
                                    onActionClick = triggerQuickMove,
                                    onDismiss = { rescueDismissed = true }
                                )
                            }
                        }
                    }
                }

                // ── Row 3: Equal-Height 2-Column Bento Action Row ─────────────
                item(key = "today_bento_actions") {
                    StaggeredEntrance(index = 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val quickMoveBadge = when (quickMovesToday) {
                                0 -> null
                                1 -> "1 move today"
                                else -> "$quickMovesToday moves today"
                            }
                            BentoActionTile(
                                title = "Quick Move",
                                subtitle = "Bored? 1–3m move",
                                icon = AppIcons.Fitness,
                                accentColor = QuickMoveCoral,
                                containerColor = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft,
                                badgeText = quickMoveBadge,
                                onClick = triggerQuickMove,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            BentoActionTile(
                                title = "AI Planner",
                                subtitle = "Build a routine",
                                icon = AppIcons.Sparkle,
                                accentColor = MaterialTheme.colorScheme.primary,
                                containerColor = if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft,
                                onClick = { showAiProposalSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                // ── Row 4: Unified Compact "Up Next" Focus Card ───────────────
                item(key = "today_up_next") {
                    StaggeredEntrance(index = 3) {
                        UnifiedUpNextCard(
                            selectedTab = selectedFocusTab,
                            onSelectTab = { selectedFocusTab = it },
                            totalTasks = totalTasks,
                            pendingTasks = pendingTasks,
                            totalHabits = totalHabits,
                            pendingHabits = pendingHabits,
                            onToggleTask = { task ->
                                val willComplete = !task.isCompleted
                                taskViewModel.toggleComplete(task)
                                if (willComplete) {
                                    settingsManager?.addCompanionXp(10)
                                }
                            },
                            onToggleHabit = { item ->
                                val willComplete = !item.completedToday
                                habitViewModel.toggleToday(item.habit.id)
                                if (willComplete) {
                                    settingsManager?.addCompanionXp(15)
                                }
                            },
                            onOpenPlanner = {
                                if (selectedFocusTab == 0) onNavigateToSchedule() else onNavigateToHabits()
                            }
                        )
                    }
                }

                // ── Row 5: Slim 1-Line Effort Journal Bar ─────────────────────
                item(key = "today_journal_bar") {
                    StaggeredEntrance(index = 4) {
                        SlimJournalQuickBar(
                            onOpenJournal = onNavigateToJournal
                        )
                    }
                }
            }

            if (showAiProposalSheet) {
                AiProposalSheet(
                    taskViewModel = taskViewModel,
                    habitViewModel = habitViewModel,
                    onDismiss = { showAiProposalSheet = false }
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
                            text = "Streak Shields ($streakShields/${SettingsManager.MAX_STREAK_SHIELDS})",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = "Real effort earns protection! You receive +1 Streak Shield every ${SettingsManager.XP_PER_STREAK_SHIELD} XP (up to ${SettingsManager.MAX_STREAK_SHIELDS}) to safeguard your streaks on genuine rest or sick days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        Button(onClick = { showShieldTooltip = false }) { Text("Got it") }
                    }
                )
            }
        }

        // Full-Screen Milestone Confetti Overlay (non-blocking)
        FullScreenConfettiOverlay(triggerKey = confettiTrigger)
    }
}

@Composable
private fun RescueModeNudgeBanner(
    isDarkTheme: Boolean,
    onActionClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDarkTheme) QuickMoveCoralDarkSoft else Color(0xFFFFFBEB),
        border = BorderStroke(1.dp, ProgressMid.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick { onActionClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Bolt,
                contentDescription = null,
                tint = ProgressMid,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Busy day? Keep momentum alive with a 60s Quick Move.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss nudge",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BentoActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = modifier.bounceClick { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.16f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UnifiedUpNextCard(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    totalTasks: Int,
    pendingTasks: List<TaskEntity>,
    totalHabits: Int,
    pendingHabits: List<HabitUiItem>,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleHabit: (HabitUiItem) -> Unit,
    onOpenPlanner: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header + Inline Segmented Pill Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val tabs = listOf(
                            "Schedule (${pendingTasks.size})",
                            "Habits (${pendingHabits.size})"
                        )
                        tabs.forEachIndexed { index, label ->
                            val isSelected = selectedTab == index
                            Surface(
                                onClick = { onSelectTab(index) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Active Tab Content (at most 2 upcoming items)
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "upNextTabContent"
            ) { tab ->
                if (tab == 0) {
                    when {
                        totalTasks == 0 -> UpNextMicroState(
                            icon = AppIcons.Schedule,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            message = "No tasks scheduled yet. Plan your day in Planner."
                        )
                        pendingTasks.isEmpty() -> UpNextMicroState(
                            icon = AppIcons.Done,
                            tint = ProgressHigh,
                            message = "All scheduled tasks completed for today!"
                        )
                        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pendingTasks.take(2).forEach { task ->
                                CompactTaskSummaryRow(
                                    task = task,
                                    onToggle = { onToggleTask(task) }
                                )
                            }
                        }
                    }
                } else {
                    when {
                        totalHabits == 0 -> UpNextMicroState(
                            icon = AppIcons.Habits,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            message = "No habits tracked yet. Create a recurring habit."
                        )
                        pendingHabits.isEmpty() -> UpNextMicroState(
                            icon = AppIcons.Streak,
                            tint = ProgressHigh,
                            message = "All core habits checked off today!"
                        )
                        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pendingHabits.take(2).forEach { item ->
                                CompactHabitSummaryRow(
                                    item = item,
                                    onToggle = { onToggleHabit(item) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            Spacer(Modifier.height(10.dp))

            // Clean Footer Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPlanner() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Open Full Planner",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun UpNextMicroState(
    icon: ImageVector,
    tint: Color,
    message: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SlimJournalQuickBar(
    onOpenJournal: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick { onOpenJournal() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Journal,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Log today's win...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))

            // Compact Voice Mic Icon Button
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(34.dp)
                    .bounceClick { onOpenJournal() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Mic,
                        contentDescription = "Voice Effort Entry",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            // Compact Write Icon Button
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(34.dp)
                    .bounceClick { onOpenJournal() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Action,
                        contentDescription = "Write Effort Entry",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTaskSummaryRow(
    task: TaskEntity,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedCompletionCheck(
                checked = task.isCompleted,
                onToggle = onToggle,
                size = 24.dp,
                checkedColor = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                task.timeOfDay?.let { tod ->
                    val (todIcon, todLabel) = when (tod) {
                        TimeOfDay.MORNING -> AppIcons.Morning to "Morning"
                        TimeOfDay.AFTERNOON -> AppIcons.Afternoon to "Afternoon"
                        TimeOfDay.EVENING -> AppIcons.Evening to "Evening"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = todIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = todLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHabitSummaryRow(
    item: HabitUiItem,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedCompletionCheck(
                checked = item.completedToday,
                onToggle = onToggle,
                size = 24.dp,
                checkedColor = ProgressHigh
            )

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    item.habit.cue?.let { cue ->
                        Icon(
                            imageVector = AppIcons.Reminder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "$cue  ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.currentStreak > 0) {
                        Icon(
                            imageVector = AppIcons.Streak,
                            contentDescription = null,
                            tint = ProgressMid,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${item.currentStreak}d streak",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ProgressMid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
