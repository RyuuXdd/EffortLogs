package com.nguyenbaolong.myapplication.feature.planner.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildAiPlanPromptUseCase
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachSheet
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachViewModel
import com.nguyenbaolong.myapplication.feature.focus.presentation.FocusSprintSheet
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitScreen
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModel
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskScreen
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModel
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings

/**
 * Editorial Planner Screen providing a clean 2-row header (Focus & AI Plan quick pills +
 * full-width segmented switcher between Daily Schedule and Core Habits).
 */
@Composable
fun PlannerScreen(
    taskViewModel: TaskViewModel,
    habitViewModel: HabitViewModel,
    journalViewModel: JournalViewModel? = null,
    settingsManager: SettingsManager? = null,
    aiCoachViewModel: AiCoachViewModel? = null,
    buildAiPlanPromptUseCase: BuildAiPlanPromptUseCase? = null,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showAiCoachSheet by remember { mutableStateOf(false) }
    var showFocusSheet by remember { mutableStateOf(false) }
    var pendingCoachPlan by remember { mutableStateOf<ProposalPlan?>(null) }
    val strings = LocalAppStrings.current

    // Update tab if initialTab changes externally
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Row 1: Editorial Header + Crisp Focus & AI Plan Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.plannerTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (aiCoachViewModel != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(36.dp)
                            .bounceClick { showAiCoachSheet = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Chat,
                                contentDescription = strings.aiCoachTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(36.dp)
                        .bounceClick { showFocusSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Reminder,
                            contentDescription = strings.focus,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.focus,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .height(36.dp)
                        .bounceClick { showAiSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Sparkle,
                            contentDescription = strings.aiPlan,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.aiPlan,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 2: Full-width Clean Segmented Selector (zero text cramping on 360dp screens)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp)
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    AppIcons.Schedule to strings.dailySchedule,
                    AppIcons.Habits to strings.coreHabits
                )
                tabs.forEachIndexed { index, (icon, title) ->
                    val isSelected = selectedTab == index
                    Surface(
                        onClick = { selectedTab = index },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Active Segment Screen
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> TaskScreen(viewModel = taskViewModel, settingsManager = settingsManager)
                1 -> HabitScreen(viewModel = habitViewModel, settingsManager = settingsManager)
            }
        }

        if (showAiSheet) {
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
                    showAiSheet = false
                }
            )
        }

        if (showAiCoachSheet && aiCoachViewModel != null) {
            AiCoachSheet(
                viewModel = aiCoachViewModel,
                onTurnIntoPlan = { plan ->
                    pendingCoachPlan = plan
                    showAiCoachSheet = false
                    showAiSheet = true
                },
                onDismiss = { showAiCoachSheet = false }
            )
        }

        if (showFocusSheet) {
            FocusSprintSheet(
                journalViewModel = journalViewModel,
                settingsManager = settingsManager,
                onDismiss = { showFocusSheet = false }
            )
        }
    }
}
