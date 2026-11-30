package com.nguyenbaolong.myapplication.feature.quickmove.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.AnimatedRollingNumber
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.FullScreenConfettiOverlay
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.journal.data.local.InputType
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.quickmove.domain.QuickMoveCategory
import com.nguyenbaolong.myapplication.feature.quickmove.domain.QuickMoveDifficulty
import com.nguyenbaolong.myapplication.feature.quickmove.domain.QuickMoveEngine
import com.nguyenbaolong.myapplication.feature.quickmove.domain.QuickMoveExercise
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.today.presentation.getCompanionStage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoral
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.QuickMoveCoralSoft
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime

private enum class QuickMoveStep {
    ROULETTE,
    TIMER,
    VICTORY
}

/**
 * Interactive 3-step Quick Move ModalBottomSheet:
 * 1. Roulette & Shuffle: Category filters + rapid 4-card haptic shuffle + form cues
 * 2. Guided Live Timer: Effy WORKOUT mascot + circular countdown ring + 3-2-1 pulse + controls
 * 3. Victory: Confetti + +15 XP + explicit user-confirmed "Log to Effort Journal (FITNESS)"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickMoveSheet(
    journalViewModel: JournalViewModel?,
    settingsManager: SettingsManager?,
    onDismiss: () -> Unit,
    onMoveCompleted: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reduceMotion = LocalReduceMotion.current
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })

    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    val companionXp = appSettings?.companionXp ?: 0
    val startOfDayHour = appSettings?.startOfDayHour ?: 5
    val stage = remember(companionXp) { getCompanionStage(companionXp) }

    var step by remember { mutableStateOf(QuickMoveStep.ROULETTE) }
    var selectedCategory by remember { mutableStateOf(QuickMoveCategory.ALL) }
    val recentIds = remember { mutableStateListOf<String>() }
    var currentExercise by remember {
        val initial = QuickMoveEngine.pickRandomExercise(QuickMoveCategory.ALL)
        recentIds.add(initial.id)
        mutableStateOf(initial)
    }
    var isShuffling by remember { mutableStateOf(false) }
    var shuffleJob by remember { mutableStateOf<Job?>(null) }

    // Timer state
    var totalSeconds by remember { mutableIntStateOf(currentExercise.durationSeconds) }
    var remainingSeconds by remember { mutableIntStateOf(currentExercise.durationSeconds) }
    var isPaused by remember { mutableStateOf(false) }

    // Victory state guards (prevent double XP awards or duplicate journal inserts)
    var rewardGranted by remember { mutableStateOf(false) }
    var isLoggedToJournal by remember { mutableStateOf(false) }
    var sheetConfettiTrigger by remember { mutableIntStateOf(0) }

    fun pushRecentId(id: String) {
        recentIds.add(id)
        while (recentIds.size > 3) {
            recentIds.removeAt(0)
        }
    }

    fun triggerShuffle(targetCategory: QuickMoveCategory = selectedCategory) {
        shuffleJob?.cancel()
        if (reduceMotion) {
            val next = QuickMoveEngine.pickRandomExercise(targetCategory, recentIds)
            currentExercise = next
            pushRecentId(next.id)
            soundEffects.play(SoundEffect.ROULETTE_TICK)
            return
        }
        shuffleJob = scope.launch {
            isShuffling = true
            val pool = QuickMoveEngine.exercisesFor(targetCategory)
            repeat(3) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                soundEffects.play(SoundEffect.ROULETTE_TICK)
                currentExercise = pool.filterNot { it.id == currentExercise.id }
                    .randomOrNull() ?: pool.first()
                delay(105L)
            }
            val finalPick = QuickMoveEngine.pickRandomExercise(targetCategory, recentIds)
            currentExercise = finalPick
            pushRecentId(finalPick.id)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            soundEffects.play(SoundEffect.SOFT_TAP)
            isShuffling = false
        }
    }

    fun startTimerForCurrent() {
        shuffleJob?.cancel()
        isShuffling = false
        totalSeconds = currentExercise.durationSeconds
        remainingSeconds = currentExercise.durationSeconds
        isPaused = false
        rewardGranted = false
        isLoggedToJournal = false
        step = QuickMoveStep.TIMER
    }

    // Award XP & fire confetti exactly once upon reaching VICTORY
    LaunchedEffect(step) {
        if (step == QuickMoveStep.VICTORY && !rewardGranted) {
            rewardGranted = true
            val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = startOfDayHour)
            settingsManager?.recordQuickMoveCompleted(
                effectiveDate = effectiveDate,
                xpReward = currentExercise.xpReward
            )
            settingsManager?.awardCoins(
                amount = CoinRewardEngine.QUICK_MOVE_COMPLETE,
                reason = strings.coinQuickMove
            )
            soundEffects.play(SoundEffect.CELEBRATION)
            sheetConfettiTrigger++
            onMoveCompleted()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(7.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Fitness,
                                    contentDescription = null,
                                    tint = QuickMoveCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.quickMoveHeader,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val displayExercise = remember(currentExercise, isVi) {
                    QuickMoveEngine.localizedExercise(currentExercise, isVi)
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    },
                    label = "quickMoveStepContent"
                ) { activeStep ->
                    when (activeStep) {
                        QuickMoveStep.ROULETTE -> RouletteStepContent(
                            selectedCategory = selectedCategory,
                            exercise = displayExercise,
                            isShuffling = isShuffling,
                            isDarkTheme = isDarkTheme,
                            onSelectCategory = { newCat ->
                                selectedCategory = newCat
                                shuffleJob?.cancel()
                                isShuffling = false
                                val next = QuickMoveEngine.pickRandomExercise(newCat, recentIds)
                                currentExercise = next
                                pushRecentId(next.id)
                            },
                            onShuffle = { triggerShuffle(selectedCategory) },
                            onStart = { startTimerForCurrent() }
                        )

                        QuickMoveStep.TIMER -> TimerStepContent(
                            exercise = displayExercise,
                            stageNumber = stage.stageNumber,
                            totalSeconds = totalSeconds,
                            remainingSeconds = remainingSeconds,
                            isPaused = isPaused,
                            onTick = {
                                if (remainingSeconds > 0) {
                                    remainingSeconds -= 1
                                    if (remainingSeconds in 1..3) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        soundEffects.play(SoundEffect.TIMER_COUNTDOWN)
                                    }
                                    if (remainingSeconds == 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        step = QuickMoveStep.VICTORY
                                    }
                                }
                            },
                            onTogglePause = { isPaused = !isPaused },
                            onAdd15Seconds = {
                                remainingSeconds += 15
                                totalSeconds += 15
                            },
                            onDoneEarly = { step = QuickMoveStep.VICTORY }
                        )

                        QuickMoveStep.VICTORY -> VictoryStepContent(
                            exercise = displayExercise,
                            stageNumber = stage.stageNumber,
                            isLoggedToJournal = isLoggedToJournal,
                            canLogToJournal = journalViewModel != null,
                            isDarkTheme = isDarkTheme,
                            onConfirmLogToJournal = {
                                if (!isLoggedToJournal && journalViewModel != null) {
                                    val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = startOfDayHour)
                                    val currentHour = LocalTime.now().hour
                                    val timeOfDay = when (currentHour) {
                                        in 5..11 -> TimeOfDay.MORNING
                                        in 12..17 -> TimeOfDay.AFTERNOON
                                        else -> TimeOfDay.EVENING
                                    }
                                    val durationMins = maxOf(1, currentExercise.durationSeconds / 60)
                                    journalViewModel.saveConfirmedLog(
                                        ActivityLogEntity(
                                            rawInput = "Quick Move: ${currentExercise.title} (${currentExercise.targetRepsLabel})",
                                            inputType = InputType.TEXT,
                                            detectedAction = currentExercise.title,
                                            category = ActivityCategory.FITNESS,
                                            durationMinutes = durationMins,
                                            activityDate = effectiveDate,
                                            timeOfDay = timeOfDay,
                                            activityTimestamp = null,
                                            loggedAt = Instant.now()
                                        )
                                    )
                                    isLoggedToJournal = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onRollAnother = {
                                rewardGranted = false
                                isLoggedToJournal = false
                                step = QuickMoveStep.ROULETTE
                                triggerShuffle(selectedCategory)
                            },
                            onDone = onDismiss
                        )
                    }
                }
            }

            // Celebratory Confetti Overlay inside the modal sheet
            FullScreenConfettiOverlay(
                triggerKey = sheetConfettiTrigger,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun RouletteStepContent(
    selectedCategory: QuickMoveCategory,
    exercise: QuickMoveExercise,
    isShuffling: Boolean,
    isDarkTheme: Boolean,
    onSelectCategory: (QuickMoveCategory) -> Unit,
    onShuffle: () -> Unit,
    onStart: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val strings = LocalAppStrings.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI

    Column(modifier = Modifier.fillMaxWidth()) {
        // Horizontal Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickMoveCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = QuickMoveEngine.localizedCategory(category, isVi),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Animated Exercise Card
        AnimatedContent(
            targetState = exercise,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                } else {
                    (slideInVertically(tween(170, easing = FastOutSlowInEasing)) { it / 5 } +
                        fadeIn(tween(150)) +
                        scaleIn(tween(170), initialScale = 0.96f))
                        .togetherWith(
                            slideOutVertically(tween(120)) { -it / 5 } + fadeOut(tween(100))
                        )
                }
            },
            label = "rouletteExerciseCard"
        ) { current ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Metadata Pills Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft
                            ) {
                                Text(
                                    text = current.targetRepsLabel,
                                    style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                    fontWeight = FontWeight.Bold,
                                    color = QuickMoveCoral,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            val diffColor = when (current.difficulty) {
                                QuickMoveDifficulty.EASY -> ProgressHigh
                                QuickMoveDifficulty.MODERATE -> ProgressMid
                                QuickMoveDifficulty.BRISK -> QuickMoveCoral
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = diffColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = current.difficulty.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = diffColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // XP Reward Badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${current.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = current.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(14.dp))

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

                    Spacer(Modifier.height(12.dp))

                    // Crisp Form Cues
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        current.instructions.forEachIndexed { index, cue ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = cue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Primary CTA: Start Move
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .bounceClick(enabled = !isShuffling) { onStart() }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.startMove,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Secondary CTA: Shuffle Another
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .bounceClick(enabled = !isShuffling) { onShuffle() }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.Habits,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isShuffling) "..." else strings.spinAgain,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TimerStepContent(
    exercise: QuickMoveExercise,
    stageNumber: Int,
    totalSeconds: Int,
    remainingSeconds: Int,
    isPaused: Boolean,
    onTick: () -> Unit,
    onTogglePause: () -> Unit,
    onAdd15Seconds: () -> Unit,
    onDoneEarly: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current

    // 1-second live countdown loop
    LaunchedEffect(isPaused, remainingSeconds) {
        if (!isPaused && remainingSeconds > 0) {
            delay(1000L)
            onTick()
        }
    }

    // Gentle pulse on final 3-2-1 countdown
    val ringScale = remember { Animatable(1f) }
    LaunchedEffect(remainingSeconds, reduceMotion) {
        if (!reduceMotion && remainingSeconds in 1..3) {
            ringScale.snapTo(1.06f)
            ringScale.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
    }

    val targetProgress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedSweep by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = if (reduceMotion) 120 else 450, easing = FastOutSlowInEasing),
        label = "quickMoveTimerSweep"
    )

    val ringColor by animateColorAsState(
        targetValue = if (remainingSeconds <= 5) ProgressHigh else QuickMoveCoral,
        animationSpec = tween(300),
        label = "quickMoveRingColor"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mins = (remainingSeconds.coerceAtLeast(0)) / 60
    val secs = (remainingSeconds.coerceAtLeast(0)) % 60

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Energetic WORKOUT Mascot cheering you on
        EffortMascot(
            stageNumber = stageNumber,
            mood = if (isPaused) MascotMood.IDLE else MascotMood.WORKOUT,
            size = 86.dp,
            interactive = false,
            showSpeechBubbleOnTap = false
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = exercise.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = exercise.instructions.firstOrNull().orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(Modifier.height(18.dp))

        // Large Smooth Circular Countdown Ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(164.dp)
                .graphicsLayer {
                    scaleX = ringScale.value
                    scaleY = ringScale.value
                }
        ) {
            Canvas(modifier = Modifier.size(156.dp)) {
                val strokePx = 10.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (animatedSweep > 0.005f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = animatedSweep * 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedRollingNumber(
                        value = mins,
                        prefix = if (mins < 10) "0" else "",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp).withTabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AnimatedRollingNumber(
                        value = secs,
                        prefix = if (secs < 10) "0" else "",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        color = ringColor
                    )
                }
                Text(
                    text = if (isPaused) "Paused" else exercise.targetRepsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Controls Row: Pause/Resume | +15s | Done Early
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .bounceClick { onTogglePause() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isPaused) "Resume" else "Pause",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .width(74.dp)
                    .height(46.dp)
                    .bounceClick { onAdd15Seconds() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+15s",
                        style = MaterialTheme.typography.labelLarge.withTabularNumbers(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ProgressHigh,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .bounceClick { onDoneEarly() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Done Early",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun VictoryStepContent(
    exercise: QuickMoveExercise,
    stageNumber: Int,
    isLoggedToJournal: Boolean,
    canLogToJournal: Boolean,
    isDarkTheme: Boolean,
    onConfirmLogToJournal: () -> Unit,
    onRollAnother: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EffortMascot(
            stageNumber = stageNumber,
            mood = MascotMood.CHEERING,
            size = 96.dp,
            interactive = true,
            showSpeechBubbleOnTap = false
        )

        Spacer(Modifier.height(10.dp))

        // +15 XP Earned Pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isDarkTheme) QuickMoveCoralDarkSoft else QuickMoveCoralSoft,
            border = BorderStroke(1.dp, MascotOrange.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.Celebrate,
                    contentDescription = null,
                    tint = MascotOrange,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "+${exercise.xpReward} XP Earned",
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                    fontWeight = FontWeight.Bold,
                    color = MascotOrange
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Awesome Move!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "You completed ${exercise.title} (${exercise.targetRepsLabel}).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        // Explicit User-Confirmed Effort Journal Save Button (requirements.md Section 2.5)
        if (canLogToJournal) {
            if (isLoggedToJournal) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ProgressHigh.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ProgressHigh.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Done,
                            contentDescription = null,
                            tint = ProgressHigh,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Logged to Effort Journal (FITNESS)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ProgressHigh
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .bounceClick { onConfirmLogToJournal() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Journal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Log to Effort Journal (FITNESS)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Secondary Actions Row: Roll Another | Done
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .bounceClick { onRollAnother() }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Habits,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Roll Another",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .bounceClick { onDone() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
