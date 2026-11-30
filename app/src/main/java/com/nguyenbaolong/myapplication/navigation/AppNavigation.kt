package com.nguyenbaolong.myapplication.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.di.AppContainer
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.CoinRewardNotificationHost
import com.nguyenbaolong.myapplication.core.ui.NavDockIcon
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachViewModel
import com.nguyenbaolong.myapplication.feature.ai.presentation.AiCoachViewModelFactory
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModel
import com.nguyenbaolong.myapplication.feature.habit.presentation.HabitViewModelFactory
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalScreen
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModelFactory
import com.nguyenbaolong.myapplication.feature.onboarding.presentation.OnboardingScreen
import com.nguyenbaolong.myapplication.feature.planner.presentation.PlannerScreen
import com.nguyenbaolong.myapplication.feature.profile.presentation.ProfileScreen
import com.nguyenbaolong.myapplication.feature.profile.presentation.ProfileViewModel
import com.nguyenbaolong.myapplication.feature.profile.presentation.ProfileViewModelFactory
import com.nguyenbaolong.myapplication.feature.stats.presentation.StatsScreen
import com.nguyenbaolong.myapplication.feature.stats.presentation.StatsViewModel
import com.nguyenbaolong.myapplication.feature.stats.presentation.StatsViewModelFactory
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModel
import com.nguyenbaolong.myapplication.feature.task.presentation.TaskViewModelFactory
import com.nguyenbaolong.myapplication.feature.today.presentation.TodayScreen
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Today : Screen("today", "Today", Icons.Default.Home)
    data object Planner : Screen("planner", "Planner", AppIcons.Schedule)
    data object Journal : Screen("journal", "Journal", AppIcons.Journal)
    data object Progress : Screen("progress", "Stats", AppIcons.Trend)
    data object Profile : Screen("profile", "Settings", AppIcons.Settings)
}

val bottomNavItems = listOf(
    Screen.Today,
    Screen.Planner,
    Screen.Journal,
    Screen.Progress,
    Screen.Profile
)

@Composable
fun AppNavigation(
    container: AppContainer,
    startWithVoice: Boolean = false
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val reduceMotion = LocalReduceMotion.current

    val taskViewModel: TaskViewModel = viewModel(factory = TaskViewModelFactory(container.taskRepository))
    val habitViewModel: HabitViewModel = viewModel(factory = HabitViewModelFactory(container.habitRepository))
    val journalViewModel: JournalViewModel = viewModel(factory = JournalViewModelFactory(container.journalRepository))
    val statsViewModel: StatsViewModel = viewModel(
        factory = StatsViewModelFactory(
            container.taskRepository,
            container.habitRepository,
            container.journalRepository,
            container.settingsManager
        )
    )
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModelFactory(
            container.taskRepository,
            container.habitRepository,
            container.journalRepository,
            container.settingsManager,
            container.aiRepository
        )
    )
    val aiCoachViewModel: AiCoachViewModel = viewModel(
        factory = AiCoachViewModelFactory(
            aiRepository = container.aiRepository,
            settingsManager = container.settingsManager,
            contextProvider = { container.buildDailyAiContextUseCase() }
        )
    )

    val appSettings by container.settingsManager.settings.collectAsStateWithLifecycle()
    var forceShowOnboarding by remember { mutableStateOf(false) }

    if (!appSettings.hasSeenOnboarding || forceShowOnboarding) {
        OnboardingScreen(
            onFinish = {
                container.settingsManager.setOnboardingCompleted(true)
                forceShowOnboarding = false
            }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    FloatingBottomNavDock(
                        items = bottomNavItems,
                        currentRoute = currentRoute,
                        onSelect = { screen ->
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = if (startWithVoice) Screen.Journal.route else Screen.Today.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    if (reduceMotion) {
                        fadeIn(tween(140))
                    } else {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 20 }
                    }
                },
                exitTransition = {
                    fadeOut(tween(if (reduceMotion) 120 else 160))
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(tween(140))
                    } else {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 20 }
                    }
                },
                popExitTransition = {
                    fadeOut(tween(if (reduceMotion) 120 else 160))
                }
            ) {
                composable(Screen.Today.route) {
                    TodayScreen(
                        taskViewModel = taskViewModel,
                        habitViewModel = habitViewModel,
                        journalViewModel = journalViewModel,
                        settingsManager = container.settingsManager,
                        aiCoachViewModel = aiCoachViewModel,
                        buildAiPlanPromptUseCase = container.buildAiPlanPromptUseCase,
                        onNavigateToSchedule = {
                            navController.navigate("planner/0") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToHabits = {
                            navController.navigate("planner/1") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToJournal = {
                            navController.navigate(Screen.Journal.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(
                    route = "planner/{tab}",
                    arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                ) { backStackEntry ->
                    val tab = backStackEntry.arguments?.getInt("tab") ?: 0
                    PlannerScreen(
                        taskViewModel = taskViewModel,
                        habitViewModel = habitViewModel,
                        journalViewModel = journalViewModel,
                        settingsManager = container.settingsManager,
                        aiCoachViewModel = aiCoachViewModel,
                        buildAiPlanPromptUseCase = container.buildAiPlanPromptUseCase,
                        initialTab = tab
                    )
                }
                composable(Screen.Planner.route) {
                    PlannerScreen(
                        taskViewModel = taskViewModel,
                        habitViewModel = habitViewModel,
                        journalViewModel = journalViewModel,
                        settingsManager = container.settingsManager,
                        aiCoachViewModel = aiCoachViewModel,
                        buildAiPlanPromptUseCase = container.buildAiPlanPromptUseCase,
                        initialTab = 0
                    )
                }
                composable(Screen.Journal.route) {
                    JournalScreen(
                        viewModel = journalViewModel,
                        settingsManager = container.settingsManager
                    )
                }
                composable(Screen.Progress.route) {
                    StatsScreen(viewModel = statsViewModel)
                }
                composable(Screen.Profile.route) {
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onReplayOnboarding = { forceShowOnboarding = true }
                    )
                }
            }
            }

            // Global non-blocking Effort Coin reward banner
            CoinRewardNotificationHost(
                coinRewards = container.settingsManager.coinRewards,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * Cozy Illustrated Bottom Navigation Dock with custom multi-tone flat-vector icons,
 * soft active pill highlight, haptic feedback, and strict single-line labels.
 */
@Composable
private fun FloatingBottomNavDock(
    items: List<Screen>,
    currentRoute: String?,
    onSelect: (Screen) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current

    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { screen ->
                val isSelected = currentRoute == screen.route ||
                    (screen == Screen.Planner && currentRoute?.startsWith("planner") == true)

                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
                    label = "navPillColor"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
                    label = "navLabelColor"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
                    label = "navIconScale"
                )

                val localizedLabel = when (screen) {
                    Screen.Today -> strings.navToday
                    Screen.Planner -> strings.navPlanner
                    Screen.Journal -> strings.navJournal
                    Screen.Progress -> strings.navStats
                    Screen.Profile -> strings.navSettings
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundEffects.play(SoundEffect.SOFT_TAP, volumeScale = 0.75f)
                                onSelect(screen)
                            }
                        }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                ) {
                    NavDockIcon(
                        route = screen.route,
                        isSelected = isSelected,
                        size = 24.dp,
                        modifier = Modifier.scale(iconScale)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = localizedLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
