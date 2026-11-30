package com.nguyenbaolong.myapplication.feature.habit.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.ui.AnimatedCompletionCheck
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.CoinRewardChip
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.feature.habit.data.local.HabitEntity
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.ui.theme.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Modern Habits Screen matching Image 5 Right.
 * Features:
 * 1. "This week" 7-day circular tracker header (M T W T F S S)
 * 2. "ACTIVE HABITS • X" section header
 * 3. Habit cards with icon box, name, cue, streak and 7-day completion pills
 * 4. Glowing violet FAB (+)
 */
@Composable
fun HabitScreen(
    viewModel: HabitViewModel,
    settingsManager: SettingsManager? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })
    val streakShields = appSettings?.streakShields ?: 1
    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = appSettings?.startOfDayHour ?: 5)

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<HabitUiItem?>(null) }
    var showShieldTooltip by remember { mutableStateOf(false) }

    val hasHabits = (state as? HabitUiState.Success)?.habits?.isNotEmpty() == true

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            when (val s = state) {
                is HabitUiState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp, color = MaterialTheme.colorScheme.primary)
                }

                is HabitUiState.Success -> {
                    val today = LocalDate.now()
                    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        // 1. "This week" 7-Day Completion Tracker (Image 5 Right)
                        item(key = "habit_this_week") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = strings.thisWeek,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))

                                    val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        weekdays.forEachIndexed { idx, label ->
                                            val dayDate = monday.plusDays(idx.toLong())
                                            val isPastOrToday = !dayDate.isAfter(today)
                                            val isCompletedAnyHabit = s.habits.any { it.completionDates.contains(dayDate) }
                                            val isTodayDate = dayDate == today

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.width(38.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isTodayDate) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isTodayDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(6.dp))

                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = when {
                                                        isCompletedAnyHabit -> MaterialTheme.colorScheme.primary
                                                        isPastOrToday -> MaterialTheme.colorScheme.surfaceVariant
                                                        else -> Color.Transparent
                                                    },
                                                    border = if (!isCompletedAnyHabit && isPastOrToday)
                                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                                    else null,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        if (isCompletedAnyHabit) {
                                                            Icon(
                                                                imageVector = AppIcons.Done,
                                                                contentDescription = "Completed",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        } else {
                                                            Text(
                                                                text = "-",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        // 2. Active Habits Section Header + Streak Shield Pill
                        item(key = "habit_section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.activeHabitsFormat(s.habits.size),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.bounceClick { showShieldTooltip = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Shield,
                                            contentDescription = "Streak Shields",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$streakShields ${if (streakShields == 1) "Shield" else "Shields"}",
                                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Habit Cards
                        if (s.habits.isEmpty()) {
                            item(key = "habit_empty_state") {
                                ModernHabitEmptyState(onAddHabit = { showAddDialog = true })
                            }
                        } else {
                            items(s.habits, key = { it.habit.id }) { item ->
                                ModernHabitCard(
                                    item = item,
                                    isDarkTheme = isDarkTheme,
                                    onToggle = {
                                        val willComplete = !item.completedToday
                                        viewModel.toggleToday(item.habit.id)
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
                                    },
                                    onEdit = { editingItem = item },
                                    onDelete = { viewModel.deleteHabit(item.habit) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hide bottom-right FAB when empty-state card (+ Create First Habit) is visible
        if (hasHabits) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 20.dp, end = 20.dp),
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Habit", modifier = Modifier.size(26.dp))
            }
        }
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
            title = { Text(strings.shieldTitleFormat(streakShields, SettingsManager.MAX_STREAK_SHIELDS), fontWeight = FontWeight.Bold) },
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

    if (showAddDialog) {
        HabitDialog(
            title = "New Core Habit",
            initialName = "",
            initialCue = "",
            initialFrequencyType = "DAILY",
            initialTargetDays = "",
            initialTargetPerWeek = 7,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, cue, targetPerWeek, freqType, targetDays ->
                viewModel.addHabit(
                    name = name,
                    cue = cue.ifBlank { null },
                    targetPerWeek = targetPerWeek,
                    frequencyType = freqType,
                    targetDays = targetDays
                )
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        HabitDialog(
            title = "Edit Habit",
            initialName = item.habit.name,
            initialCue = item.habit.cue ?: "",
            initialFrequencyType = item.habit.frequencyType,
            initialTargetDays = item.habit.targetDays,
            initialTargetPerWeek = item.habit.targetCompletionsPerWeek,
            onDismiss = { editingItem = null },
            onConfirm = { name, cue, targetPerWeek, freqType, targetDays ->
                viewModel.updateHabit(
                    habit = item.habit,
                    newName = name,
                    newCue = cue.ifBlank { null },
                    newTargetPerWeek = targetPerWeek,
                    newFrequencyType = freqType,
                    newTargetDays = targetDays
                )
                editingItem = null
            }
        )
    }
}

/**
 * Modern Habit Card matching Image 5 Right:
 * [ Icon ] Name, Cue | Streak badge
 * Sub-row: M T W T F S S with individual day completion pills!
 */
@Composable
private fun ModernHabitCard(
    item: HabitUiItem,
    isDarkTheme: Boolean = false,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val habitIcon = when {
        item.habit.name.contains("water", ignoreCase = true) || item.habit.name.contains("uống", ignoreCase = true) -> AppIcons.Water
        item.habit.name.contains("meditat", ignoreCase = true) || item.habit.name.contains("thiền", ignoreCase = true) -> AppIcons.Personal
        item.habit.name.contains("gym", ignoreCase = true) || item.habit.name.contains("chạy", ignoreCase = true) || item.habit.name.contains("tập", ignoreCase = true) -> AppIcons.Strength
        item.habit.name.contains("read", ignoreCase = true) || item.habit.name.contains("study", ignoreCase = true) || item.habit.name.contains("học", ignoreCase = true) -> AppIcons.Study
        else -> AppIcons.Goal
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (item.completedToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: Icon box, Habit Name + Cue, Streak Count & Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rounded Square Icon Container (Image 5 Right)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = habitIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            text = item.habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        item.habit.cue?.let { cue ->
                            Text(
                                text = "Cue: $cue",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val freqLabel = when (item.habit.frequencyType) {
                            "SPECIFIC_DAYS" -> {
                                val days = item.habit.targetDays.split(",").mapNotNull { it.trim().toIntOrNull() }
                                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                                days.mapNotNull { if (it in 1..7) names[it - 1] else null }.joinToString(", ")
                            }
                            "WEEKLY_TARGET" -> "${item.habit.targetCompletionsPerWeek}x / week"
                            else -> "Daily"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Calendar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Coin reward chip (when unchecked), Streak pill & Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!item.completedToday) {
                        CoinRewardChip(
                            amount = CoinRewardEngine.HABIT_COMPLETE,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.padding(end = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.currentStreak > 0) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.currentStreak}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = AppIcons.Streak,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text("day", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    AnimatedCompletionCheck(
                        checked = item.completedToday,
                        onToggle = onToggle,
                        size = 26.dp,
                        checkedColor = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.width(2.dp))

                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                onClick = { showMenu = false; onEdit() },
                                leadingIcon = { Icon(Icons.Default.Edit, null) }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                onClick = { showMenu = false; onDelete() },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Sub-row: 7-day week progress pills M T W T F S S (Image 5 Right)
            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekdays.forEachIndexed { idx, label ->
                    val dayDate = monday.plusDays(idx.toLong())
                    val isCompleted = item.completionDates.contains(dayDate)
                    val isToday = dayDate == today

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            isCompleted -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        border = if (isToday && !isCompleted)
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                        else null,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .height(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isCompleted || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCompleted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernHabitEmptyState(onAddHabit: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EffortMascot(
                stageNumber = 1,
                mood = MascotMood.HAPPY,
                size = 84.dp,
                interactive = true,
                showSpeechBubbleOnTap = false
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Build Daily Routines",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Add recurring habits with flexible weekday schedules that respect rest days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .height(44.dp)
                    .bounceClick { onAddHabit() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Create First Habit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitDialog(
    title: String,
    initialName: String,
    initialCue: String,
    initialFrequencyType: String = "DAILY",
    initialTargetDays: String = "",
    initialTargetPerWeek: Int = 7,
    onDismiss: () -> Unit,
    onConfirm: (name: String, cue: String, targetPerWeek: Int, frequencyType: String, targetDays: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var cue by remember { mutableStateOf(initialCue) }
    var frequencyType by remember { mutableStateOf(initialFrequencyType) }
    var targetDaysSet by remember {
        mutableStateOf(
            if (initialTargetDays.isNotBlank()) {
                initialTargetDays.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            } else {
                setOf(1, 2, 3, 4, 5) // Default weekdays
            }
        )
    }
    var targetPerWeek by remember { mutableIntStateOf(initialTargetPerWeek.coerceIn(1, 7)) }
    var nameError by remember { mutableStateOf(false) }

    val daysOfWeekLabels = listOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false },
                    label = { Text("Habit Name") },
                    placeholder = { Text("e.g., Drink water, Meditate") },
                    isError = nameError,
                    supportingText = { if (nameError) Text("Name cannot be empty") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    label = { Text("Cue / Context (Optional)") },
                    placeholder = { Text("e.g., Right after morning coffee") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Frequency",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Frequency Type Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val freqOptions = listOf(
                        "DAILY" to "Daily",
                        "SPECIFIC_DAYS" to "Specific Days",
                        "WEEKLY_TARGET" to "X / Week"
                    )
                    freqOptions.forEach { (typeKey, label) ->
                        val isSelected = frequencyType == typeKey
                        Surface(
                            onClick = { frequencyType = typeKey },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Sub-selectors based on Frequency Type
                when (frequencyType) {
                    "SPECIFIC_DAYS" -> {
                        Text(
                            text = "Select active days:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            daysOfWeekLabels.forEach { (dayNum, dayLabel) ->
                                val isDaySelected = targetDaysSet.contains(dayNum)
                                Surface(
                                    onClick = {
                                        targetDaysSet = if (isDaySelected) {
                                            if (targetDaysSet.size > 1) targetDaysSet - dayNum else targetDaysSet
                                        } else {
                                            targetDaysSet + dayNum
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (isDaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dayLabel.take(1),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDaySelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "WEEKLY_TARGET" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Target times per week:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (targetPerWeek > 1) targetPerWeek-- }) {
                                    Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "$targetPerWeek times",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { if (targetPerWeek < 7) targetPerWeek++ }) {
                                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "Active all 7 days of the week.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        val computedDays = if (frequencyType == "SPECIFIC_DAYS") {
                            targetDaysSet.sorted().joinToString(",")
                        } else ""
                        val computedTarget = when (frequencyType) {
                            "DAILY" -> 7
                            "SPECIFIC_DAYS" -> targetDaysSet.size
                            else -> targetPerWeek
                        }
                        onConfirm(name.trim(), cue.trim(), computedTarget, frequencyType, computedDays)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
