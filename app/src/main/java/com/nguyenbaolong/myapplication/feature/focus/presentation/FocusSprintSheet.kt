package com.nguyenbaolong.myapplication.feature.focus.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.nguyenbaolong.myapplication.core.utils.getCategoryColor
import com.nguyenbaolong.myapplication.core.utils.getCategoryName
import com.nguyenbaolong.myapplication.feature.focus.domain.BreathingPhase
import com.nguyenbaolong.myapplication.feature.focus.domain.FocusMode
import com.nguyenbaolong.myapplication.feature.focus.domain.FocusSprintUtils
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.journal.data.local.InputType
import com.nguyenbaolong.myapplication.feature.journal.presentation.JournalViewModel
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.today.presentation.getCompanionStage
import com.nguyenbaolong.myapplication.ui.theme.AiIndigo
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoDarkSoft
import com.nguyenbaolong.myapplication.ui.theme.AiIndigoSoft
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalReduceMotion
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalTime

private enum class SprintStage {
    SETUP,
    RUNNING,
    REVIEW
}

private enum class BreathingStage {
    READY,
    RUNNING,
    COMPLETED
}

/**
 * Interactive 2-mode Focus ModalBottomSheet:
 * - Mode A: Focus Sprint Timer (10/15/25/45m) with distraction-free concentric ring,
 *   Effy focus companion, +20 XP reward, and editable "Review & Save to Journal" confirmation.
 * - Mode B: 1-Minute Box Breathing (4-4-4-4) with layered Compose Canvas orb,
 *   haptic phase transitions, +10 XP reward, and optional 1-tap PERSONAL Effort Journal log.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSprintSheet(
    journalViewModel: JournalViewModel?,
    settingsManager: SettingsManager?,
    initialMode: FocusMode = FocusMode.SPRINT,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })

    val isDarkTheme = when (appSettings?.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    val companionXp = appSettings?.companionXp ?: 0
    val startOfDayHour = appSettings?.startOfDayHour ?: 5
    val companionStage = remember(companionXp) { getCompanionStage(companionXp) }

    var activeMode by remember { mutableStateOf(initialMode) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    // ── Mode A: Focus Sprint State ────────────────────────────────────────────
    var sprintStage by remember { mutableStateOf(SprintStage.SETUP) }
    var focusLabel by remember { mutableStateOf("Deep Study") }
    var selectedCategory by remember { mutableStateOf(ActivityCategory.STUDY) }
    var selectedDurationMinutes by remember { mutableIntStateOf(25) }
    var sprintTotalSeconds by remember { mutableIntStateOf(25 * 60) }
    var sprintRemainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var sprintElapsedSeconds by remember { mutableIntStateOf(0) }
    var sprintPaused by remember { mutableStateOf(false) }
    var sprintRewardGranted by remember { mutableStateOf(false) }
    var sprintSavedToJournal by remember { mutableStateOf(false) }

    // Editable fields inside Review & Save confirmation
    var reviewTitle by remember { mutableStateOf("Deep Study") }
    var reviewCategory by remember { mutableStateOf(ActivityCategory.STUDY) }
    var reviewMinutes by remember { mutableIntStateOf(25) }

    // ── Mode B: Box Breathing State ───────────────────────────────────────────
    var breathingStage by remember { mutableStateOf(BreathingStage.READY) }
    var breathingCycle by remember { mutableIntStateOf(1) }
    var breathingPhase by remember { mutableStateOf(BreathingPhase.INHALE) }
    var breathingPaused by remember { mutableStateOf(false) }
    var breathingRewardGranted by remember { mutableStateOf(false) }
    var breathingSavedToJournal by remember { mutableStateOf(false) }

    val isAnySessionActive =
        sprintStage == SprintStage.RUNNING || breathingStage == BreathingStage.RUNNING

    fun enterSprintReview(completedNaturally: Boolean) {
        val elapsed = if (completedNaturally) sprintTotalSeconds else sprintElapsedSeconds
        if (!completedNaturally && elapsed < FocusSprintUtils.MIN_REWARD_ELAPSED_SECONDS) {
            // Cancelled right after starting: return cleanly to setup with zero XP awarded
            sprintStage = SprintStage.SETUP
            sprintElapsedSeconds = 0
            return
        }
        reviewTitle = focusLabel.trim().ifEmpty { "Deep Focus Session" }
        reviewCategory = selectedCategory
        reviewMinutes = FocusSprintUtils.elapsedSecondsToMinutes(elapsed).coerceAtLeast(1)
        sprintSavedToJournal = false
        sprintStage = SprintStage.REVIEW
        if (!sprintRewardGranted) {
            sprintRewardGranted = true
            settingsManager?.addCompanionXp(FocusSprintUtils.SPRINT_XP_REWARD)
            settingsManager?.awardCoins(
                amount = CoinRewardEngine.FOCUS_SPRINT_COMPLETE,
                reason = strings.coinFocusSprint
            )
            soundEffects.play(SoundEffect.CELEBRATION)
            confettiTrigger++
        }
    }

    fun saveJournalEntry(
        title: String,
        category: ActivityCategory,
        minutes: Int,
        rawPrefix: String
    ) {
        if (journalViewModel == null) return
        val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = startOfDayHour)
        val currentHour = LocalTime.now().hour
        val timeOfDay = when (currentHour) {
            in 5..11 -> TimeOfDay.MORNING
            in 12..17 -> TimeOfDay.AFTERNOON
            else -> TimeOfDay.EVENING
        }
        journalViewModel.saveConfirmedLog(
            ActivityLogEntity(
                rawInput = "$rawPrefix: $title ($minutes mins)",
                inputType = InputType.TEXT,
                detectedAction = title,
                category = category,
                durationMinutes = minutes.coerceAtLeast(1),
                activityDate = effectiveDate,
                timeOfDay = timeOfDay,
                activityTimestamp = null,
                loggedAt = Instant.now()
            )
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDarkTheme) AiIndigoDarkSoft else AiIndigoSoft
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeMode == FocusMode.SPRINT) AppIcons.Reminder else AppIcons.Meditation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (activeMode == FocusMode.SPRINT) strings.focusSprintMode else strings.boxBreathingMode,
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

                Spacer(Modifier.height(12.dp))

                // 2-Mode Segmented Pill (locked gently while a live session runs)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FocusMode.entries.forEach { mode ->
                            val isSelected = activeMode == mode
                            Surface(
                                onClick = {
                                    if (!isAnySessionActive) {
                                        activeMode = mode
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (mode == FocusMode.SPRINT) AppIcons.Reminder else AppIcons.Meditation,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isAnySessionActive) 0.45f else 1f)
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (mode == FocusMode.SPRINT) strings.focusSprintMode else strings.boxBreathingMode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isAnySessionActive) 0.45f else 1f)
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "focusModeSwitch"
                ) { mode ->
                    if (mode == FocusMode.SPRINT) {
                        when (sprintStage) {
                            SprintStage.SETUP -> FocusSprintSetupContent(
                                focusLabel = focusLabel,
                                onFocusLabelChange = { focusLabel = it },
                                selectedCategory = selectedCategory,
                                onSelectCategory = { selectedCategory = it },
                                selectedDurationMinutes = selectedDurationMinutes,
                                onSelectDuration = { selectedDurationMinutes = it },
                                onStart = {
                                    val total = selectedDurationMinutes * 60
                                    sprintTotalSeconds = total
                                    sprintRemainingSeconds = total
                                    sprintElapsedSeconds = 0
                                    sprintPaused = false
                                    sprintRewardGranted = false
                                    sprintSavedToJournal = false
                                    sprintStage = SprintStage.RUNNING
                                }
                            )

                            SprintStage.RUNNING -> FocusSprintRunningContent(
                                focusLabel = focusLabel.trim().ifEmpty { "Deep Focus" },
                                category = selectedCategory,
                                stageNumber = companionStage.stageNumber,
                                totalSeconds = sprintTotalSeconds,
                                remainingSeconds = sprintRemainingSeconds,
                                isPaused = sprintPaused,
                                onTick = {
                                    if (sprintRemainingSeconds > 0) {
                                        sprintRemainingSeconds -= 1
                                        sprintElapsedSeconds += 1
                                        if (sprintRemainingSeconds in 1..3) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            soundEffects.play(SoundEffect.TIMER_COUNTDOWN)
                                        }
                                        if (sprintRemainingSeconds == 0) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            enterSprintReview(completedNaturally = true)
                                        }
                                    }
                                },
                                onTogglePause = { sprintPaused = !sprintPaused },
                                onStop = { enterSprintReview(completedNaturally = false) }
                            )

                            SprintStage.REVIEW -> FocusSprintReviewContent(
                                stageNumber = companionStage.stageNumber,
                                title = reviewTitle,
                                onTitleChange = { reviewTitle = it },
                                category = reviewCategory,
                                onCategoryChange = { reviewCategory = it },
                                minutes = reviewMinutes,
                                onMinutesChange = { reviewMinutes = it.coerceIn(1, 240) },
                                isSaved = sprintSavedToJournal,
                                canSave = journalViewModel != null,
                                onConfirmSave = {
                                    if (!sprintSavedToJournal && journalViewModel != null) {
                                        val cleanTitle = reviewTitle.trim().ifEmpty { "Deep Focus Session" }
                                        saveJournalEntry(
                                            title = cleanTitle,
                                            category = reviewCategory,
                                            minutes = reviewMinutes,
                                            rawPrefix = "Focus Sprint"
                                        )
                                        sprintSavedToJournal = true
                                    }
                                },
                                onNewSprint = {
                                    sprintStage = SprintStage.SETUP
                                    sprintRewardGranted = false
                                    sprintSavedToJournal = false
                                },
                                onDone = onDismiss
                            )
                        }
                    } else {
                        BoxBreathingModeContent(
                            stage = breathingStage,
                            cycle = breathingCycle,
                            phase = breathingPhase,
                            isPaused = breathingPaused,
                            companionStageNumber = companionStage.stageNumber,
                            isSavedToJournal = breathingSavedToJournal,
                            canSaveToJournal = journalViewModel != null,
                            onStart = {
                                breathingCycle = 1
                                breathingPhase = BreathingPhase.INHALE
                                breathingPaused = false
                                breathingRewardGranted = false
                                breathingSavedToJournal = false
                                breathingStage = BreathingStage.RUNNING
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                soundEffects.play(SoundEffect.BREATHE_TRANSITION)
                            },
                            onTogglePause = { breathingPaused = !breathingPaused },
                            onReset = {
                                breathingStage = BreathingStage.READY
                                breathingCycle = 1
                                breathingPhase = BreathingPhase.INHALE
                                breathingPaused = false
                            },
                            onPhaseComplete = {
                                val next = FocusSprintUtils.nextBreathingPhase(breathingPhase)
                                if (next == BreathingPhase.INHALE) {
                                    if (breathingCycle >= FocusSprintUtils.BREATHING_TOTAL_CYCLES) {
                                        breathingStage = BreathingStage.COMPLETED
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        soundEffects.play(SoundEffect.CELEBRATION)
                                        if (!breathingRewardGranted) {
                                            breathingRewardGranted = true
                                            settingsManager?.addCompanionXp(FocusSprintUtils.BREATHING_XP_REWARD)
                                            settingsManager?.awardCoins(
                                                amount = CoinRewardEngine.BOX_BREATHING_COMPLETE,
                                                reason = strings.coinBreathingDone
                                            )
                                            confettiTrigger++
                                        }
                                    } else {
                                        breathingCycle += 1
                                        breathingPhase = next
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        soundEffects.play(SoundEffect.BREATHE_TRANSITION)
                                    }
                                } else {
                                    breathingPhase = next
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    soundEffects.play(SoundEffect.BREATHE_TRANSITION)
                                }
                            },
                            onConfirmLogBreathing = {
                                if (!breathingSavedToJournal && journalViewModel != null) {
                                    saveJournalEntry(
                                        title = "Mindful Box Breathing",
                                        category = ActivityCategory.PERSONAL,
                                        minutes = 1,
                                        rawPrefix = "Box Breathing"
                                    )
                                    breathingSavedToJournal = true
                                }
                            },
                            onDone = onDismiss
                        )
                    }
                }
            }

            FullScreenConfettiOverlay(
                triggerKey = confettiTrigger,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun FocusSprintSetupContent(
    focusLabel: String,
    onFocusLabelChange: (String) -> Unit,
    selectedCategory: ActivityCategory,
    onSelectCategory: (ActivityCategory) -> Unit,
    selectedDurationMinutes: Int,
    onSelectDuration: (Int) -> Unit,
    onStart: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "What are you focusing on?",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = focusLabel,
            onValueChange = onFocusLabelChange,
            placeholder = { Text("e.g. Deep Study, Coding Session, Reading") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        // Quick label suggestion pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FocusSprintUtils.quickFocusSuggestions.forEach { suggestion ->
                val isCurrent = focusLabel.equals(suggestion, ignoreCase = true)
                Surface(
                    onClick = { onFocusLabelChange(suggestion) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Category",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActivityCategory.entries.forEach { cat ->
                val isSelected = selectedCategory == cat
                val catColor = getCategoryColor(cat)
                Surface(
                    onClick = { onSelectCategory(cat) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) catColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) catColor else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = getCategoryName(cat),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Duration",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FocusSprintUtils.presetDurationsMinutes.forEach { mins ->
                val isSelected = selectedDurationMinutes == mins
                Surface(
                    onClick = { onSelectDuration(mins) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelLarge.withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .bounceClick { onStart() }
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
                    text = "Start ${selectedDurationMinutes}m Focus Sprint",
                    style = MaterialTheme.typography.labelLarge.withTabularNumbers(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

@Composable
private fun FocusSprintRunningContent(
    focusLabel: String,
    category: ActivityCategory,
    stageNumber: Int,
    totalSeconds: Int,
    remainingSeconds: Int,
    isPaused: Boolean,
    onTick: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val catColor = getCategoryColor(category)

    LaunchedEffect(isPaused, remainingSeconds) {
        if (!isPaused && remainingSeconds > 0) {
            delay(1000L)
            onTick()
        }
    }

    val progress = if (totalSeconds > 0) {
        ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(if (reduceMotion) 120 else 450, easing = FastOutSlowInEasing),
        label = "focusConcentricRing"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mins = remainingSeconds.coerceAtLeast(0) / 60
    val secs = remainingSeconds.coerceAtLeast(0) % 60

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EffortMascot(
            stageNumber = stageNumber,
            mood = MascotMood.IDLE,
            size = 78.dp,
            interactive = false,
            showSpeechBubbleOnTap = false
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = focusLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isPaused) "Paused — take a breath" else "${getCategoryName(category)} • Stay in flow",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))

        // Calm Concentric Progress Ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp)
        ) {
            Canvas(modifier = Modifier.size(172.dp)) {
                val outerStroke = 10.dp.toPx()
                val innerInset = 18.dp.toPx()

                // Subtle inner concentric guide ring
                drawCircle(
                    color = catColor.copy(alpha = 0.10f),
                    radius = (size.minDimension / 2f) - innerInset,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Outer track
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                )

                // Active progress arc
                if (animatedProgress > 0.005f) {
                    drawArc(
                        color = catColor,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedRollingNumber(
                        value = mins,
                        prefix = if (mins < 10) "0" else "",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp).withTabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AnimatedRollingNumber(
                        value = secs,
                        prefix = if (secs < 10) "0" else "",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                        color = catColor
                    )
                }
                Text(
                    text = "+${FocusSprintUtils.SPRINT_XP_REWARD} XP on finish",
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(22.dp))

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
                    .height(48.dp)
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
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .bounceClick { onStop() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Stop & Review",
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
private fun FocusSprintReviewContent(
    stageNumber: Int,
    title: String,
    onTitleChange: (String) -> Unit,
    category: ActivityCategory,
    onCategoryChange: (ActivityCategory) -> Unit,
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    isSaved: Boolean,
    canSave: Boolean,
    onConfirmSave: () -> Unit,
    onNewSprint: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EffortMascot(
            stageNumber = stageNumber,
            mood = MascotMood.CHEERING,
            size = 86.dp,
            interactive = true,
            showSpeechBubbleOnTap = false
        )

        Spacer(Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.Celebrate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "+${FocusSprintUtils.SPRINT_XP_REWARD} XP Earned",
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Review & Save to Journal",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(14.dp))

        // Editable Confirmation Card (requirements.md Section 2.5 compliant)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Activity") },
                    singleLine = true,
                    enabled = !isSaved,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        val selected = category == cat
                        val catColor = getCategoryColor(cat)
                        Surface(
                            onClick = { if (!isSaved) onCategoryChange(cat) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) catColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (selected) catColor else MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = getCategoryName(cat),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Editable Duration Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Duration",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { if (!isSaved) onMinutesChange(minutes - 1) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("−", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Text(
                            text = "$minutes min",
                            style = MaterialTheme.typography.titleSmall.withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = { if (!isSaved) onMinutesChange(minutes + 1) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (canSave) {
            if (isSaved) {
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
                        Icon(AppIcons.Done, null, tint = ProgressHigh, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Saved to Effort Journal",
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
                        .bounceClick { onConfirmSave() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AppIcons.Journal, null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save to Effort Journal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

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
                    .height(44.dp)
                    .bounceClick { onNewSprint() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "New Sprint",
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
                    .height(44.dp)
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

@Composable
private fun BoxBreathingModeContent(
    stage: BreathingStage,
    cycle: Int,
    phase: BreathingPhase,
    isPaused: Boolean,
    companionStageNumber: Int,
    isSavedToJournal: Boolean,
    canSaveToJournal: Boolean,
    onStart: () -> Unit,
    onTogglePause: () -> Unit,
    onReset: () -> Unit,
    onPhaseComplete: () -> Unit,
    onConfirmLogBreathing: () -> Unit,
    onDone: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val strings = LocalAppStrings.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    val phaseProgress = remember { Animatable(0f) }

    // Smooth 4-second phase animation loop
    LaunchedEffect(stage, cycle, phase, isPaused) {
        if (stage == BreathingStage.RUNNING && !isPaused) {
            val remainingFraction = (1f - phaseProgress.value).coerceIn(0f, 1f)
            val remainingMs = (phase.durationSeconds * 1000L * remainingFraction).toLong().coerceAtLeast(50L)
            phaseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = remainingMs.toInt(), easing = LinearEasing)
            )
            phaseProgress.snapTo(0f)
            onPhaseComplete()
        } else if (stage != BreathingStage.RUNNING) {
            phaseProgress.snapTo(0f)
        }
    }

    val rawOrbScale = if (stage == BreathingStage.RUNNING) {
        FocusSprintUtils.breathingOrbScale(phase, phaseProgress.value)
    } else {
        0.72f
    }
    val effectiveScale = if (reduceMotion) 0.80f + (rawOrbScale - 0.79f) * 0.25f else rawOrbScale
    val phaseSecondsLeft = if (stage == BreathingStage.RUNNING) {
        ((1f - phaseProgress.value) * phase.durationSeconds).toInt().coerceIn(0, phase.durationSeconds) + 1
    } else {
        4
    }.coerceAtMost(phase.durationSeconds)

    val orbBaseColor = when (phase) {
        BreathingPhase.INHALE -> AiIndigo
        BreathingPhase.HOLD_IN -> MascotOrange
        BreathingPhase.EXHALE -> ProgressHigh
        BreathingPhase.HOLD_OUT -> Color(0xFF6366F1)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (stage == BreathingStage.COMPLETED) {
            EffortMascot(
                stageNumber = companionStageNumber,
                mood = MascotMood.HAPPY,
                size = 90.dp,
                interactive = true,
                showSpeechBubbleOnTap = false
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ProgressHigh.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "+${FocusSprintUtils.BREATHING_XP_REWARD} XP Earned",
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                    fontWeight = FontWeight.Bold,
                    color = ProgressHigh,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Mind Reset Complete",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "4 calm cycles of 4-4-4-4 box breathing finished.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            if (canSaveToJournal) {
                if (isSavedToJournal) {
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
                            Icon(AppIcons.Done, null, tint = ProgressHigh, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Logged as Mindful Box Breathing",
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
                            .bounceClick { onConfirmLogBreathing() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.Journal, null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Log to Effort Journal (PERSONAL)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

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
                        .height(44.dp)
                        .bounceClick { onStart() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Breathe Again",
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
                        .height(44.dp)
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
        } else {
            // Ready or Running: Layered Compose Canvas Breathing Orb
            Text(
                text = if (stage == BreathingStage.READY) {
                    if (isVi) "4 chu kỳ • 4s Hít • 4s Giữ • 4s Thở • 4s Giữ"
                    else "4 cycles • 4s Inhale • 4s Hold • 4s Exhale • 4s Hold"
                } else {
                    if (isVi) "Chu kỳ $cycle / ${FocusSprintUtils.BREATHING_TOTAL_CYCLES}"
                    else "Cycle $cycle of ${FocusSprintUtils.BREATHING_TOTAL_CYCLES}"
                },
                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(196.dp)
            ) {
                Canvas(modifier = Modifier.size(190.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension * 0.46f
                    val r = maxR * effectiveScale

                    // 3 soft concentric translucent orb layers
                    drawCircle(
                        color = orbBaseColor.copy(alpha = 0.10f),
                        radius = (r * 1.18f).coerceAtMost(size.minDimension / 2f),
                        center = center
                    )
                    drawCircle(
                        color = orbBaseColor.copy(alpha = 0.20f),
                        radius = r * 1.02f,
                        center = center
                    )
                    drawCircle(
                        color = orbBaseColor.copy(alpha = 0.34f),
                        radius = r * 0.82f,
                        center = center
                    )
                    drawCircle(
                        color = orbBaseColor,
                        radius = r * 0.82f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (stage == BreathingStage.READY) {
                            if (isVi) "Sẵn sàng" else "Ready"
                        } else {
                            FocusSprintUtils.localizedPhaseLabel(phase, isVi)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (stage == BreathingStage.RUNNING) {
                        Spacer(Modifier.height(2.dp))
                        AnimatedRollingNumber(
                            value = phaseSecondsLeft,
                            suffix = "s",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = orbBaseColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (stage == BreathingStage.READY) {
                    if (isVi) "Làm dịu tâm trí trong 1 phút trước khi tập trung."
                    else "Calm your mind in one minute before deep work."
                } else {
                    FocusSprintUtils.localizedPhaseInstruction(phase, isVi)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(22.dp))

            if (stage == BreathingStage.READY) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .bounceClick { onStart() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isVi) "Bắt đầu Thở hộp 1 phút" else "Start 1-Min Box Breathing",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            } else {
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
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .bounceClick { onReset() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
