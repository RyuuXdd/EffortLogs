package com.nguyenbaolong.myapplication.feature.planner.presentation

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiPlanStreamState
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildAiPlanPromptUseCase
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModel
import com.nguyenbaolong.myapplication.feature.planner.domain.PlannerAiEngine
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalItem
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModel
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Interactive AI Assistant for Task & Habit Planning.
 * Streams proposals progressively from [BuildAiPlanPromptUseCase] (LocalChat AI server)
 * when available and enabled, with instant mid-stream cancellation to offline [PlannerAiEngine].
 */
@Composable
fun AiProposalSheet(
    taskViewModel: TaskViewModel,
    habitViewModel: HabitViewModel,
    buildAiPlanPromptUseCase: BuildAiPlanPromptUseCase? = null,
    initialPlan: ProposalPlan? = null,
    initialFromServer: Boolean = false,
    onOpenAiCoach: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val appLanguage = LocalAppLanguage.current
    val reduceMotion = LocalReduceMotion.current
    val langCode = if (appLanguage == AppLanguage.VI) "vi" else "en"
    val scope = rememberCoroutineScope()

    var promptInput by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf("") }
    var currentProposal by remember(initialPlan) {
        mutableStateOf(
            initialPlan ?: PlannerAiEngine.generatePlan("Study 30 mins every day this week")
        )
    }
    var itemsList by remember(initialPlan) { mutableStateOf(currentProposal.items) }
    var isGenerating by remember { mutableStateOf(false) }
    var isFromServer by remember(initialPlan, initialFromServer) {
        mutableStateOf(initialPlan != null && initialFromServer)
    }
    var fallbackErrorKind by remember { mutableStateOf<AiErrorKind?>(null) }
    var generateJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { generateJob?.cancel() }
    }

    val stopAndUseOffline: () -> Unit = {
        generateJob?.cancel()
        generateJob = null
        isGenerating = false
        val fallbackQuery = activeQuery.ifBlank { promptInput.trim() }.ifBlank { "Study" }
        val offlinePlan = PlannerAiEngine.generatePlan(fallbackQuery)
        currentProposal = offlinePlan
        itemsList = offlinePlan.items
        isFromServer = false
        fallbackErrorKind = null
    }

    val triggerGenerate: (String) -> Unit = { query ->
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            activeQuery = trimmed
            if (buildAiPlanPromptUseCase == null) {
                val plan = PlannerAiEngine.generatePlan(trimmed)
                currentProposal = plan
                itemsList = plan.items
                isFromServer = false
                fallbackErrorKind = null
            } else {
                generateJob?.cancel()
                generateJob = scope.launch {
                    buildAiPlanPromptUseCase
                        .generateStream(goalPrompt = trimmed, languageCode = langCode)
                        .collect { state ->
                            when (state) {
                                is AiPlanStreamState.Loading -> {
                                    isGenerating = true
                                    isFromServer = true
                                    fallbackErrorKind = null
                                    currentProposal = ProposalPlan(
                                        goalSummary = trimmed.replaceFirstChar { it.uppercase() },
                                        items = emptyList()
                                    )
                                    itemsList = emptyList()
                                }
                                is AiPlanStreamState.Partial -> {
                                    isGenerating = true
                                    isFromServer = state.isFromServer
                                    currentProposal = ProposalPlan(
                                        goalSummary = state.goalSummary,
                                        items = state.items
                                    )
                                    itemsList = state.items
                                }
                                is AiPlanStreamState.Completed -> {
                                    currentProposal = state.result.plan
                                    itemsList = state.result.plan.items
                                    isFromServer = state.result.isFromServer
                                    fallbackErrorKind = state.result.fallbackReason
                                    isGenerating = false
                                    if (state.result.isFromServer && state.result.plan.items.isNotEmpty()) {
                                        soundEffects.play(SoundEffect.AI_READY)
                                    }
                                }
                            }
                        }
                }
            }
        }
    }

    val quickIcons = listOf(
        AppIcons.Fitness,
        AppIcons.Study,
        AppIcons.Personal,
        AppIcons.Work
    )
    val quickPills = strings.aiQuickIdeas.mapIndexed { idx, (label, prompt) ->
        Triple(quickIcons.getOrElse(idx) { AppIcons.Sparkle }, label, prompt)
    }

    Dialog(
        onDismissRequest = {
            generateJob?.cancel()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.AiBot,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.aiPlannerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenAiCoach != null) {
                            Surface(
                                onClick = {
                                    generateJob?.cancel()
                                    onDismiss()
                                    onOpenAiCoach()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Chat,
                                        contentDescription = strings.aiCoachTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.aiCoachTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                        }

                        IconButton(onClick = {
                            generateJob?.cancel()
                            onDismiss()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Input Box
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = {
                        Text(
                            text = strings.aiPromptPlaceholder,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(
                            enabled = !isGenerating && promptInput.isNotBlank(),
                            onClick = { triggerGenerate(promptInput) }
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.aiGenerating, fontWeight = FontWeight.Bold)
                            } else {
                                Text(strings.aiGenerate, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )

                // Live Streaming Progress Bar + Stop / Use Fast Offline Pill
                AnimatedVisibility(visible = isGenerating) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                onClick = stopAndUseOffline,
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = strings.aiStopAndOffline,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 2x2 Localized Quick Idea Pills
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickPills.chunked(2).forEach { rowPills ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowPills.forEach { (icon, label, prompt) ->
                                Surface(
                                    onClick = {
                                        promptInput = prompt
                                        triggerGenerate(prompt)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Proposal Plan Card Header
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.aiProposalPlanLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isFromServer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = if (isFromServer) strings.aiSourceServer else strings.aiSourceOffline,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFromServer) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = currentProposal.goalSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isFromServer && fallbackErrorKind != null && fallbackErrorKind != AiErrorKind.DISABLED) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.aiFallbackNotice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        val selectedCount = itemsList.count { it.isSelected }
                        Text(
                            text = strings.aiSelectedCountFormat(selectedCount, itemsList.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Interactive Proposal List (animates smoothly as items stream in)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (reduceMotion) Modifier else Modifier.animateContentSize())
                ) {
                    itemsList.forEachIndexed { idx, item ->
                        key(item.id) {
                            var visible by remember { mutableStateOf(reduceMotion) }
                            LaunchedEffect(Unit) { visible = true }

                            AnimatedVisibility(
                                visible = visible,
                                enter = if (reduceMotion) fadeIn() else fadeIn() + expandVertically()
                            ) {
                                InteractiveProposalItemRow(
                                    item = item,
                                    onToggleSelect = {
                                        itemsList = itemsList.toMutableList().also { list ->
                                            list[idx] = item.copy(isSelected = !item.isSelected)
                                        }
                                    },
                                    onCycleTimeOfDay = {
                                        if (!item.isHabit) {
                                            soundEffects.play(SoundEffect.SOFT_TAP, volumeScale = 0.7f)
                                            itemsList = itemsList.toMutableList().also { list ->
                                                list[idx] = item.copy(timeOfDay = nextTimeOfDay(item.timeOfDay))
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Action Buttons
                val checkedCount = itemsList.count { it.isSelected }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            generateJob?.cancel()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.cancel, maxLines = 1)
                    }

                    Button(
                        enabled = checkedCount > 0 && !isGenerating,
                        onClick = {
                            val selected = itemsList.filter { it.isSelected }
                            if (selected.isEmpty()) return@Button

                            var addedTasks = 0
                            var addedHabits = 0
                            selected.forEach { item ->
                                if (item.isHabit) {
                                    habitViewModel.addHabit(
                                        name = item.title,
                                        cue = null,
                                        targetPerWeek = item.targetCompletionsPerWeek,
                                        frequencyType = item.frequencyType,
                                        targetDays = item.targetDays
                                    )
                                    addedHabits++
                                } else {
                                    taskViewModel.addTask(
                                        title = item.title,
                                        timeOfDay = item.timeOfDay
                                    )
                                    addedTasks++
                                }
                            }

                            soundEffects.play(SoundEffect.TASK_COMPLETE)
                            Toast.makeText(
                                context,
                                strings.aiAddedToastFormat(addedTasks, addedHabits),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.8f)
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = strings.addSelectedFormat(checkedCount),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveProposalItemRow(
    item: ProposalItem,
    onToggleSelect: () -> Unit,
    onCycleTimeOfDay: () -> Unit
) {
    val strings = LocalAppStrings.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (item.isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            1.dp,
            if (item.isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )

            Spacer(Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (item.isHabit) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.isHabit) AppIcons.Habits else AppIcons.Schedule,
                                contentDescription = null,
                                tint = if (item.isHabit) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (item.isHabit) strings.aiItemTypeHabit else strings.aiItemTypeTask,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (item.isHabit) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val (scheduleIcon, scheduleText) = when {
                        item.isHabit && item.frequencyType == "SPECIFIC_DAYS" ->
                            AppIcons.Calendar to formatSpecificDaysLabel(
                                targetDays = item.targetDays,
                                dayLabels = strings.aiDayShortLabels,
                                fallback = strings.aiDailyLabel
                            )
                        item.isHabit -> AppIcons.Calendar to strings.aiDailyLabel
                        item.timeOfDay == TimeOfDay.MORNING -> AppIcons.Morning to strings.morning
                        item.timeOfDay == TimeOfDay.AFTERNOON -> AppIcons.Afternoon to strings.afternoon
                        item.timeOfDay == TimeOfDay.EVENING -> AppIcons.Evening to strings.evening
                        else -> AppIcons.PushPin to strings.anyTime
                    }

                    if (!item.isHabit) {
                        // Tappable badge to cycle Morning -> Afternoon -> Evening -> Any Time
                        Surface(
                            onClick = onCycleTimeOfDay,
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = scheduleIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = scheduleText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = scheduleIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = scheduleText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun nextTimeOfDay(current: TimeOfDay?): TimeOfDay? = when (current) {
    TimeOfDay.MORNING -> TimeOfDay.AFTERNOON
    TimeOfDay.AFTERNOON -> TimeOfDay.EVENING
    TimeOfDay.EVENING -> null
    null -> TimeOfDay.MORNING
}

private fun formatSpecificDaysLabel(
    targetDays: String,
    dayLabels: List<String>,
    fallback: String
): String {
    val parsed = targetDays.split(",")
        .mapNotNull { token ->
            val dayIndex = token.trim().toIntOrNull()?.minus(1)
            if (dayIndex != null && dayIndex in dayLabels.indices) dayLabels[dayIndex] else null
        }
    return if (parsed.isEmpty()) fallback else parsed.joinToString(", ")
}
