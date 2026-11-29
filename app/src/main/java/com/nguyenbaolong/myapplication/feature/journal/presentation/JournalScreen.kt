package com.nguyenbaolong.myapplication.feature.journal.presentation

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.R
import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.core.utils.getCategoryColor
import com.nguyenbaolong.myapplication.core.utils.getCategoryDarkBg
import com.nguyenbaolong.myapplication.core.utils.getCategoryName
import com.nguyenbaolong.myapplication.core.utils.getCategoryIcon
import com.nguyenbaolong.myapplication.core.i18n.toSpeechLocaleTag
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.feature.focus.presentation.FocusSprintSheet
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.journal.data.local.InputType
import com.nguyenbaolong.myapplication.feature.settings.EnergyLevel
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.ui.theme.LocalAppLanguage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.feature.task.presentation.TimeOfDaySelector
import com.nguyenbaolong.myapplication.ui.theme.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    settingsManager: SettingsManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val allLogDates by viewModel.allLogDates.collectAsStateWithLifecycle()
    val effortEcho by viewModel.effortEchoLog.collectAsStateWithLifecycle()
    val appSettings by (settingsManager?.settings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })
    val energyMap = appSettings?.logEnergyMap ?: emptyMap()

    var textInput by remember { mutableStateOf("") }
    var editingLog by remember { mutableStateOf<ActivityLogEntity?>(null) }
    var showFocusSheet by remember { mutableStateOf(false) }
    var echoDismissed by remember { mutableStateOf(false) }

    val voiceManager = remember { VoiceInputManager(context) }
    val voiceState by voiceManager.voiceState.collectAsStateWithLifecycle()
    val activeLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val speechLocaleTag = toSpeechLocaleTag(activeLanguage)

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.destroy()
        }
    }

    // Google Voice / System Speech Activity Result Launcher
    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                viewModel.processVoiceInput(spoken, selectedDate)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                systemSpeechLauncher.launch(
                    voiceManager.createSpeechIntent(
                        languageTag = speechLocaleTag,
                        prompt = strings.voicePrompt
                    )
                )
            } catch (e: Exception) {
                voiceManager.startListening(
                    languageTag = speechLocaleTag,
                    prompt = strings.voicePrompt,
                    onAutoFallback = {
                        try {
                            systemSpeechLauncher.launch(
                                voiceManager.createSpeechIntent(
                                    languageTag = speechLocaleTag,
                                    prompt = strings.voicePrompt
                                )
                            )
                        } catch (_: Exception) {}
                    }
                )
            }
        }
    }

    val triggerVoiceInput = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            // Prioritize launching the system Google Voice recognizer directly
            // which works 100% reliably on Xiaomi / MIUI / HyperOS / Samsung / Pixel
            try {
                systemSpeechLauncher.launch(
                    voiceManager.createSpeechIntent(
                        languageTag = speechLocaleTag,
                        prompt = strings.voicePrompt
                    )
                )
            } catch (e: Exception) {
                voiceManager.startListening(
                    languageTag = speechLocaleTag,
                    prompt = strings.voicePrompt,
                    onAutoFallback = {
                        try {
                            systemSpeechLauncher.launch(
                                voiceManager.createSpeechIntent(
                                    languageTag = speechLocaleTag,
                                    prompt = strings.voicePrompt
                                )
                            )
                        } catch (_: Exception) {}
                    }
                )
            }
        }
    }

    // Handle in-app speech recognizer success if triggered
    LaunchedEffect(voiceState) {
        if (voiceState is VoiceState.Success) {
            val text = (voiceState as VoiceState.Success).text
            if (text.isNotBlank()) {
                viewModel.processVoiceInput(text, selectedDate)
                voiceManager.resetState()
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // 1. 7-Day Mini Calendar Strip with Activity Dots
            SevenDayCalendarStrip(
                selectedDate = selectedDate,
                logDates = allLogDates,
                onSelectDate = { viewModel.setDate(it) },
                onPreviousWeek = { viewModel.setDate(selectedDate.minusWeeks(1)) },
                onNextWeek = { viewModel.setDate(selectedDate.plusWeeks(1)) },
                onToday = { viewModel.setDate(LocalDate.now()) }
            )

            // 1b. Slim Dismissible Effort Echo (7-day or 30-day Flashback)
            AnimatedVisibility(visible = effortEcho != null && !echoDismissed) {
                effortEcho?.let { (daysAgo, echoLog) ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Sparkle,
                                contentDescription = null,
                                tint = MascotOrange,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            val durLabel = echoLog.durationMinutes?.let { " (${it}m)" } ?: ""
                            Text(
                                text = "${strings.daysAgoFormat(daysAgo)}: ${echoLog.detectedAction}$durLabel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { echoDismissed = true },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss flashback",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Input Bar with Direct Voice Trigger
            ModernInputBar(
                textInput = textInput,
                onTextChange = { textInput = it },
                onSubmit = {
                    if (textInput.isNotBlank()) {
                        viewModel.processTextInput(textInput, selectedDate)
                        textInput = ""
                    }
                },
                onMicClick = { triggerVoiceInput() }
            )

            // 2a. Live Animated Voice Waveform while listening
            AnimatedVisibility(visible = voiceState is VoiceState.Listening) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVoiceWaveform(isActive = true)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.voiceListening,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2b. Compact Start Focus Pill (zero wordy hint text)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.bounceClick { showFocusSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Reminder,
                            contentDescription = strings.startFocus,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.startFocus,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Journal Timeline Entries Grouped by Time of Day (Image 5 Left)
            when (val s = uiState) {
                is JournalUiState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp, color = MaterialTheme.colorScheme.primary)
                }

                is JournalUiState.Success -> {
                    if (s.logs.isEmpty()) {
                        // Scrollable Empty State to avoid any vertical text clipping ("gạch nửa chữ")
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 80.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            ModernJournalEmptyState(
                                onSampleClick = { sampleText ->
                                    viewModel.processVoiceInput(sampleText, selectedDate)
                                },
                                onMicClick = { triggerVoiceInput() }
                            )
                        }
                    } else {
                        // Group logs by TimeOfDay (Morning, Afternoon, Evening, Other)
                        val morningLogs = s.logs.filter { it.timeOfDay == TimeOfDay.MORNING }
                        val afternoonLogs = s.logs.filter { it.timeOfDay == TimeOfDay.AFTERNOON }
                        val eveningLogs = s.logs.filter { it.timeOfDay == TimeOfDay.EVENING }
                        val otherLogs = s.logs.filter { it.timeOfDay == null }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            if (morningLogs.isNotEmpty()) {
                                item(key = "journal_header_morning") {
                                    SectionHeader(title = strings.morning.uppercase(), count = morningLogs.size)
                                }
                                items(morningLogs, key = { it.id }) { log ->
                                    ModernJournalCard(
                                        log = log,
                                        energyLevel = energyMap[log.id],
                                        onEdit = { editingLog = log },
                                        onDelete = {
                                            viewModel.deleteLog(log)
                                            settingsManager?.setLogEnergy(log.id, null)
                                        }
                                    )
                                }
                            }

                            if (afternoonLogs.isNotEmpty()) {
                                item(key = "journal_header_afternoon") {
                                    SectionHeader(title = strings.afternoon.uppercase(), count = afternoonLogs.size)
                                }
                                items(afternoonLogs, key = { it.id }) { log ->
                                    ModernJournalCard(
                                        log = log,
                                        energyLevel = energyMap[log.id],
                                        onEdit = { editingLog = log },
                                        onDelete = {
                                            viewModel.deleteLog(log)
                                            settingsManager?.setLogEnergy(log.id, null)
                                        }
                                    )
                                }
                            }

                            if (eveningLogs.isNotEmpty()) {
                                item(key = "journal_header_evening") {
                                    SectionHeader(title = strings.evening.uppercase(), count = eveningLogs.size)
                                }
                                items(eveningLogs, key = { it.id }) { log ->
                                    ModernJournalCard(
                                        log = log,
                                        energyLevel = energyMap[log.id],
                                        onEdit = { editingLog = log },
                                        onDelete = {
                                            viewModel.deleteLog(log)
                                            settingsManager?.setLogEnergy(log.id, null)
                                        }
                                    )
                                }
                            }

                            if (otherLogs.isNotEmpty()) {
                                item(key = "journal_header_other") {
                                    SectionHeader(title = strings.other.uppercase(), count = otherLogs.size)
                                }
                                items(otherLogs, key = { it.id }) { log ->
                                    ModernJournalCard(
                                        log = log,
                                        energyLevel = energyMap[log.id],
                                        onEdit = { editingLog = log },
                                        onDelete = {
                                            viewModel.deleteLog(log)
                                            settingsManager?.setLogEnergy(log.id, null)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Screen with optional Energy Pulse tagging
    pendingConfirmation?.let { (nlpResult, inputType) ->
        ConfirmationDialog(
            nlpResult = nlpResult,
            inputType = inputType,
            onDismiss = { viewModel.clearPendingConfirmation() },
            onConfirm = { confirmedLog, energyLevel ->
                viewModel.saveConfirmedLog(confirmedLog) { insertedId ->
                    if (energyLevel != null) {
                        settingsManager?.setLogEnergy(insertedId, energyLevel)
                    }
                    settingsManager?.awardCoinsOnce(
                        rewardKey = CoinRewardEngine.journalRewardKey(insertedId),
                        amount = CoinRewardEngine.JOURNAL_LOG_SAVED,
                        reason = strings.coinJournalSaved
                    )
                }
            },
            onReRecordVoice = {
                viewModel.clearPendingConfirmation()
                triggerVoiceInput()
            }
        )
    }

    // Edit Log Dialog (preserves activityDate and updates optional Energy Pulse)
    editingLog?.let { log ->
        EditLogDialog(
            log = log,
            initialEnergy = energyMap[log.id],
            onDismiss = { editingLog = null },
            onConfirm = { updated, updatedEnergy ->
                viewModel.updateLog(updated)
                settingsManager?.setLogEnergy(updated.id, updatedEnergy)
                editingLog = null
            }
        )
    }

    if (showFocusSheet) {
        FocusSprintSheet(
            journalViewModel = viewModel,
            settingsManager = settingsManager,
            onDismiss = { showFocusSheet = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$title • $count ${if (count == 1) "ENTRY" else "ENTRIES"}",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Editorial 7-day mini calendar strip with subtle dots under dates that have logs,
 * week navigation arrows, and Today jump. Strictly preserves [selectedDate].
 */
@Composable
private fun SevenDayCalendarStrip(
    selectedDate: LocalDate,
    logDates: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onToday: () -> Unit
) {
    val today = LocalDate.now()
    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousWeek, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous Week",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onToday() }
                ) {
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selectedDate != today) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onNextWeek, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Week",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (i in 0 until 7) {
                    val date = weekStart.plusDays(i.toLong())
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val hasLogs = logDates.contains(date)

                    Surface(
                        onClick = { onSelectDate(date) },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onSurface
                            isToday -> MaterialTheme.colorScheme.surfaceVariant
                            else -> Color.Transparent
                        },
                        border = if (isToday && !isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = dayLetters[i],
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isSelected) MaterialTheme.colorScheme.surface.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${date.dayOfMonth}",
                                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    !hasLogs -> Color.Transparent
                                    isSelected -> MascotOrange
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(4.dp)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernInputBar(
    textInput: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onMicClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        "What did you do today...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            if (textInput.isNotBlank()) {
                IconButton(
                    onClick = onSubmit,
                    modifier = Modifier
                        .size(38.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            // Glowing Violet Mic Button (Image 5 Left)
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = "Voice Input",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Modern Journal Card matching Image 5 Left:
 * ● Title
 * "Quote / description in italics"
 * [ Category Badge ]
 * Duration   Time   [voice]    Edit / Delete
 */
@Composable
private fun ModernJournalCard(
    log: ActivityLogEntity,
    energyLevel: EnergyLevel? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Title Row with Bullet Point
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = getCategoryColor(log.category),
                        modifier = Modifier.size(8.dp)
                    ) {}
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = log.detectedAction,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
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

            // Quote / raw transcribed input in italics (Image 5 Left)
            if (log.rawInput.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "\"${log.rawInput}\"",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))

            // Category Pill Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = getCategoryDarkBg(log.category),
                    border = BorderStroke(1.dp, getCategoryColor(log.category).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = getCategoryIcon(log.category),
                            contentDescription = null,
                            tint = getCategoryColor(log.category),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = getCategoryName(log.category),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = getCategoryColor(log.category)
                        )
                    }
                }

                // Metadata Row: Duration, Time, Voice Tag
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    log.durationMinutes?.let { mins ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Reminder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "$mins min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    log.timeOfDay?.let { tod ->
                        val (todIcon, todLabel) = when (tod) {
                            TimeOfDay.MORNING -> AppIcons.Morning to "Morning"
                            TimeOfDay.AFTERNOON -> AppIcons.Afternoon to "Afternoon"
                            TimeOfDay.EVENING -> AppIcons.Evening to "Evening"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = todIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = todLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (energyLevel != null) {
                        val (eIcon, eColor) = when (energyLevel) {
                            EnergyLevel.HIGH -> AppIcons.Bolt to ProgressHigh
                            EnergyLevel.STEADY -> AppIcons.Done to AiIndigo
                            EnergyLevel.LOW -> AppIcons.Evening to ProgressMid
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = eColor.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = eIcon,
                                    contentDescription = null,
                                    tint = eColor,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = energyLevel.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = eColor
                                )
                            }
                        }
                    }

                    if (log.inputType == InputType.VOICE) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "voice",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact, modern empty state that will NEVER be clipped by bottom navigation.
 */
@Composable
private fun ModernJournalEmptyState(
    onSampleClick: (String) -> Unit,
    onMicClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EffortMascot(
                stageNumber = 1,
                mood = MascotMood.IDLE,
                size = 80.dp,
                interactive = true,
                showSpeechBubbleOnTap = false
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = strings.journalInputHint,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = strings.quickExamplesLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(8.dp))

            val sampleIcons = listOf(AppIcons.Study, AppIcons.Fitness, AppIcons.Work)
            val samples = strings.quickExamples.mapIndexed { idx, text ->
                sampleIcons.getOrElse(idx) { AppIcons.Sparkle } to text
            }

            samples.forEach { (icon, sampleText) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .bounceClick { onSampleClick(sampleText) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = sampleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Edit dialog with fixed TimeOfDaySelector and optional Energy Pulse tagging.
 */
@Composable
private fun EditLogDialog(
    log: ActivityLogEntity,
    initialEnergy: EnergyLevel? = null,
    onDismiss: () -> Unit,
    onConfirm: (ActivityLogEntity, EnergyLevel?) -> Unit
) {
    var action by remember { mutableStateOf(log.detectedAction) }
    var category by remember { mutableStateOf(log.category) }
    var durationText by remember { mutableStateOf(log.durationMinutes?.toString() ?: "") }
    var timeOfDay by remember { mutableStateOf(log.timeOfDay) }
    var selectedEnergy by remember { mutableStateOf(initialEnergy) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Activity", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = action,
                    onValueChange = { action = it },
                    label = { Text("Action") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                val categories = listOf(
                    ActivityCategory.STUDY to "Study",
                    ActivityCategory.FITNESS to "Fitness",
                    ActivityCategory.WORK to "Work",
                    ActivityCategory.PERSONAL to "Personal",
                    ActivityCategory.OTHER to "Other"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.take(3).forEach { (cat, label) ->
                        val isSelected = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = getCategoryIcon(cat),
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Time of Day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                // NO VERTICAL OVERFLOW & NO TRUNCATION OF AFTERNOON
                TimeOfDaySelector(
                    selectedTimeOfDay = timeOfDay,
                    onSelect = { timeOfDay = it }
                )

                Text("Energy Pulse (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                EnergyPulseSelector(
                    selectedEnergy = selectedEnergy,
                    onSelect = { selectedEnergy = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val duration = durationText.toIntOrNull()?.takeIf { it > 0 }
                    onConfirm(
                        log.copy(
                            detectedAction = action.trim(),
                            category = category,
                            durationMinutes = duration,
                            timeOfDay = timeOfDay
                        ),
                        selectedEnergy
                    )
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
