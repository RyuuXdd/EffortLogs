package com.nguyenbaolong.myapplication.feature.task.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.ui.AnimatedCompletionCheck
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.CoinRewardChip
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.ShimmerProgressBar
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.task.data.local.TaskEntity
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.progressColorFor
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers

@Composable
fun TaskScreen(
    viewModel: TaskViewModel,
    settingsManager: SettingsManager? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })
    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = appSettings?.startOfDayHour ?: 5)
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val hasTasks = (state as? TaskUiState.Success)?.tasks?.isNotEmpty() == true

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            when (val s = state) {
                is TaskUiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                }

                is TaskUiState.Success -> {
                    val tasks = s.tasks

                    ModernProgressCard(tasks = tasks)
                    Spacer(modifier = Modifier.height(14.dp))

                    if (tasks.isEmpty()) {
                        ModernEmptyState(onAddTask = { showAddSheet = true })
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            val grouped = tasks.groupBy { it.timeOfDay }
                            val periods = listOf(
                                Triple(TimeOfDay.MORNING, strings.morning, AppIcons.Morning),
                                Triple(TimeOfDay.AFTERNOON, strings.afternoon, AppIcons.Afternoon),
                                Triple(TimeOfDay.EVENING, strings.evening, AppIcons.Evening)
                            )

                            periods.forEach { (tod, label, icon) ->
                                val group = grouped[tod]
                                if (!group.isNullOrEmpty()) {
                                    item(key = "header_${tod.name}") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    items(group, key = { it.id }) { task ->
                                        ModernTaskCard(
                                            task = task,
                                            isDarkTheme = isDarkTheme,
                                            onToggle = {
                                                val willComplete = !task.isCompleted
                                                viewModel.toggleComplete(task)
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
                                            },
                                            onEdit = { editingTask = task },
                                            onDelete = { viewModel.deleteTask(task) }
                                        )
                                    }
                                }
                            }

                            val unscheduled = grouped[null]
                            if (!unscheduled.isNullOrEmpty()) {
                                item(key = "header_anytime") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.PushPin,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Any Time",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                items(unscheduled, key = { it.id }) { task ->
                                    ModernTaskCard(
                                        task = task,
                                        isDarkTheme = isDarkTheme,
                                        onToggle = {
                                            val willComplete = !task.isCompleted
                                            viewModel.toggleComplete(task)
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
                                        },
                                        onEdit = { editingTask = task },
                                        onDelete = { viewModel.deleteTask(task) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hide FAB when empty-state card already provides "+ Add First Task"
        if (hasTasks) {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    }

    if (showAddSheet) {
        AddTaskBottomSheet(
            onDismiss = { showAddSheet = false },
            onConfirm = { title, timeOfDay ->
                viewModel.addTask(title, timeOfDay)
                showAddSheet = false
            }
        )
    }

    editingTask?.let { task ->
        EditTaskDialog(
            task = task,
            onDismiss = { editingTask = null },
            onConfirm = { newTitle, newTimeOfDay ->
                viewModel.updateTask(task, newTitle, newTimeOfDay)
                editingTask = null
            }
        )
    }
}

@Composable
private fun ModernProgressCard(tasks: List<TaskEntity>) {
    val total = tasks.size
    val completed = tasks.count { it.isCompleted }
    val progress = if (total > 0) completed.toFloat() / total else 0f
    val percentage = (progress * 100).toInt()
    val accentColor = if (total == 0) MaterialTheme.colorScheme.primary else progressColorFor(percentage)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (total == 0) "No tasks yet today" else "$completed of $total completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$percentage%",
                        style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ShimmerProgressBar(
                progress = progress,
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                height = 7.dp
            )
        }
    }
}

@Composable
private fun ModernTaskCard(
    task: TaskEntity,
    isDarkTheme: Boolean = false,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (task.isCompleted)
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else
            MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (task.isCompleted)
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            else
                MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedCompletionCheck(
                checked = task.isCompleted,
                onToggle = onToggle,
                size = 24.dp,
                checkedColor = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = task.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                color = if (task.isCompleted)
                    MaterialTheme.colorScheme.onSurfaceVariant
                else
                    MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!task.isCompleted) {
                Spacer(modifier = Modifier.width(6.dp))
                CoinRewardChip(
                    amount = CoinRewardEngine.TASK_COMPLETE,
                    isDarkTheme = isDarkTheme
                )
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Task Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            showMenu = false
                            onEdit()
                        },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernEmptyState(onAddTask: () -> Unit) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EffortMascot(
                stageNumber = 1,
                mood = MascotMood.IDLE,
                size = 84.dp,
                interactive = true,
                showSpeechBubbleOnTap = false
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.noTasksYetTapPlus,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .height(44.dp)
                    .bounceClick { onAddTask() }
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
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.addFirstTask,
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
fun TimeOfDaySelector(
    selectedTimeOfDay: TimeOfDay?,
    onSelect: (TimeOfDay?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val options = listOf(
        Triple(TimeOfDay.MORNING, strings.morning, AppIcons.Morning),
        Triple(TimeOfDay.AFTERNOON, strings.afternoon, AppIcons.Afternoon),
        Triple(TimeOfDay.EVENING, strings.evening, AppIcons.Evening)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (tod, label, icon) ->
            val isSelected = selectedTimeOfDay == tod
            Surface(
                onClick = { onSelect(if (isSelected) null else tod) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = if (isSelected)
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

/**
 * Smooth Editorial ModalBottomSheet replacing the rigid New Task AlertDialog,
 * featuring clean Time-of-Day chips and optional Quick Duration chips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTaskBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (String, TimeOfDay?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedTimeOfDay by remember { mutableStateOf<TimeOfDay?>(null) }
    var selectedDurationMinutes by remember { mutableStateOf<Int?>(null) }
    var titleError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New Task",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = { Text("What needs to get done?") },
                placeholder = { Text("e.g., Read chapter 3") },
                isError = titleError,
                supportingText = { if (titleError) Text("Title cannot be empty") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Time of day (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TimeOfDaySelector(
                    selectedTimeOfDay = selectedTimeOfDay,
                    onSelect = { selectedTimeOfDay = it }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick duration estimate (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val durations = listOf(15, 30, 45, 60)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durations.forEach { mins ->
                        val isSelected = selectedDurationMinutes == mins
                        Surface(
                            onClick = { selectedDurationMinutes = if (isSelected) null else mins },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bounceClick {
                        val cleaned = title.trim()
                        if (cleaned.isBlank()) {
                            titleError = true
                            return@bounceClick
                        }
                        val finalTitle = selectedDurationMinutes?.let { "$cleaned (${it}m)" } ?: cleaned
                        onConfirm(finalTitle, selectedTimeOfDay)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Add to Schedule",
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
private fun EditTaskDialog(
    task: TaskEntity,
    onDismiss: () -> Unit,
    onConfirm: (String, TimeOfDay?) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var selectedTimeOfDay by remember { mutableStateOf(task.timeOfDay) }
    var titleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Task", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text("Task title") },
                    isError = titleError,
                    supportingText = { if (titleError) Text("Title cannot be empty") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Time of day (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                TimeOfDaySelector(
                    selectedTimeOfDay = selectedTimeOfDay,
                    onSelect = { selectedTimeOfDay = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) { titleError = true; return@Button }
                    onConfirm(title.trim(), selectedTimeOfDay)
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
