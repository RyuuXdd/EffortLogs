package com.nguyenbaolong.myapplication.feature.profile.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatServerConfig
import com.nguyenbaolong.myapplication.feature.ai.presentation.localizedAiError
import com.nguyenbaolong.myapplication.feature.settings.AppThemeMode
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressLow
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import kotlin.math.abs
import java.util.Locale

/**
 * User-First Editorial Settings & Profile Screen:
 * 1. Top: App Preferences (Start of Day Hour 00:00–23:00, Display Theme, Speech Language,
 *    Reduce Animations toggle, Replay App Guide)
 * 2. Middle: About & Privacy (clean expandable section) + Offline Reminders
 * 3. Bottom: Storage & Data Management (SQLite DB, STT Model, Export JSON/CSV, 2-Step Wipe)
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onReplayOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current

    var showStep1Dialog by remember { mutableStateOf(false) }
    var showStep2Dialog by remember { mutableStateOf(false) }
    var showStartHourDialog by remember { mutableStateOf(false) }
    var isAboutPrivacyExpanded by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.settingsHeader,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // ── 1. TOP SECTION: APP PREFERENCES ──────────────────────────────
            SettingsSectionLabel(strings.sectionPreferences)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Instant Language Selector (Tiếng Việt | English | System)
                    Column {
                        SettingsRowLeading(
                            icon = AppIcons.Language,
                            title = strings.languageTitle,
                            subtitle = strings.languageSubtitle
                        )

                        Spacer(Modifier.height(10.dp))

                        val languages = listOf(
                            AppLanguage.VI to strings.langVietnamese,
                            AppLanguage.EN to strings.langEnglish,
                            AppLanguage.SYSTEM to strings.langSystem
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            languages.forEach { (lang, label) ->
                                val isSelected = state.settings.appLanguage == lang
                                Surface(
                                    onClick = { viewModel.setAppLanguage(lang) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Start of Day Hour (00:00 - 23:00)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStartHourDialog = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Reminder,
                            title = strings.startOfDayTitle,
                            subtitle = strings.startOfDaySubtitle,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = DateUtils.formatHour24(state.settings.startOfDayHour),
                                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Display Theme (Light / Dark / System)
                    Column {
                        SettingsRowLeading(
                            icon = AppIcons.Theme,
                            title = strings.displayThemeTitle,
                            subtitle = strings.displayThemeSubtitle
                        )

                        Spacer(Modifier.height(10.dp))

                        val modes = listOf(
                            Triple(AppThemeMode.LIGHT, strings.themeLight, AppIcons.Afternoon),
                            Triple(AppThemeMode.DARK, strings.themeDark, AppIcons.Evening),
                            Triple(AppThemeMode.SYSTEM, strings.themeSystem, AppIcons.SystemTheme)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            modes.forEach { (mode, label, icon) ->
                                val isSelected = state.settings.themeMode == mode
                                Surface(
                                    onClick = { viewModel.setThemeMode(mode) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Speech Recognition Language
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Language,
                            title = strings.speechLanguageTitle,
                            subtitle = strings.speechLanguageSubtitle,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Reduce Animations Accessibility Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Sparkle,
                            title = strings.reduceAnimationsTitle,
                            subtitle = strings.reduceAnimationsSubtitle,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.settings.reduceMotion,
                            onCheckedChange = { viewModel.setReduceMotion(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Sound Effects Toggle & 3-Level Crisp Volume Selector
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsRowLeading(
                                icon = AppIcons.Sound,
                                title = strings.soundEffectsTitle,
                                subtitle = strings.soundEffectsSubtitle,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = state.settings.soundEffectsEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.setSoundEffectsEnabled(enabled)
                                    if (enabled) {
                                        soundEffects.play(SoundEffect.TASK_COMPLETE)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        AnimatedVisibility(visible = state.settings.soundEffectsEnabled) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(Modifier.height(10.dp))
                                val volumeLevels = listOf(
                                    SettingsManager.SOUND_VOLUME_SOFT to strings.soundLevelSoft,
                                    SettingsManager.SOUND_VOLUME_BALANCED to strings.soundLevelBalanced,
                                    SettingsManager.SOUND_VOLUME_CRISP to strings.soundLevelCrisp
                                )
                                val activeLevel = volumeLevels.minByOrNull { (vol, _) ->
                                    abs(state.settings.soundEffectsVolume - vol)
                                }?.first ?: SettingsManager.SOUND_VOLUME_BALANCED

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    volumeLevels.forEach { (vol, label) ->
                                        val isSelected = activeLevel == vol
                                        Surface(
                                            onClick = {
                                                viewModel.setSoundEffectsVolume(vol)
                                                soundEffects.play(SoundEffect.COIN_EARN)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                                            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 14.dp)
                    )

                    // Replay App Guide / Tutorial
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick { onReplayOnboarding() },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Guide,
                            title = strings.replayGuideTitle,
                            subtitle = strings.replayGuideSubtitle,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = strings.replayAction,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // ── 1b. AI ASSISTANT PREFERENCES (End-User Friendly) ─────────────
            SettingsSectionLabel(strings.sectionAiAssistant)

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
                        SettingsRowLeading(
                            icon = AppIcons.AiBot,
                            title = strings.aiEnableTitle,
                            subtitle = strings.aiEnableSubtitle,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.settings.aiServerEnabled,
                            onCheckedChange = { viewModel.setAiServerEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Privacy,
                            title = strings.aiShareContextTitle,
                            subtitle = strings.aiShareContextSubtitle,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.settings.aiShareContextEnabled,
                            onCheckedChange = { viewModel.setAiShareContextEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    // Local AI Server URL (for physical devices over LAN / tunnel)
                    val defaultUrl = LocalChatServerConfig.BASE_URL.trim().trimEnd('/')
                    val effectiveSavedUrl = state.settings.aiServerBaseUrl.trim().trimEnd('/').ifEmpty { defaultUrl }
                    var serverUrlDraft by remember(effectiveSavedUrl) { mutableStateOf(effectiveSavedUrl) }
                    val normalizedDraft = serverUrlDraft.trim().trimEnd('/')
                    val hasUnsavedUrl = normalizedDraft != effectiveSavedUrl
                    val isCustomUrlActive = state.settings.aiServerBaseUrl.isNotBlank() || normalizedDraft != defaultUrl

                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowLeading(
                            icon = AppIcons.Sparkle,
                            title = strings.aiServerUrlTitle,
                            subtitle = strings.aiServerUrlSubtitle
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = serverUrlDraft,
                            onValueChange = { serverUrlDraft = it },
                            placeholder = {
                                Text(
                                    text = strings.aiServerUrlHint,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (hasUnsavedUrl) {
                                    TextButton(
                                        onClick = { viewModel.setAiServerBaseUrl(serverUrlDraft) }
                                    ) {
                                        Text(
                                            text = strings.save,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isTesting = state.aiConnectionTestState is AiConnectionTestState.Testing
                            Surface(
                                onClick = {
                                    if (!isTesting && state.settings.aiServerEnabled) {
                                        viewModel.testAiConnection(pendingUrl = serverUrlDraft)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (state.settings.aiServerEnabled) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (isTesting) strings.aiChecking else strings.aiTestConnection,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.settings.aiServerEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            if (isCustomUrlActive) {
                                Surface(
                                    onClick = {
                                        serverUrlDraft = defaultUrl
                                        viewModel.resetAiServerBaseUrl()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = strings.aiResetDefaultUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        when (val testState = state.aiConnectionTestState) {
                            AiConnectionTestState.Idle -> Unit
                            AiConnectionTestState.Testing -> Unit
                            AiConnectionTestState.Success -> {
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(ProgressHigh, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.aiConnectionOk,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ProgressHigh
                                    )
                                }
                            }
                            is AiConnectionTestState.Error -> {
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(ProgressLow, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = localizedAiError(
                                            kind = testState.kind,
                                            retryAfterSeconds = null,
                                            strings = strings
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ProgressLow
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. MIDDLE SECTION: ABOUT & PRIVACY (Expandable) + REMINDERS ──
            SettingsSectionLabel(strings.sectionAboutPrivacy)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isAboutPrivacyExpanded = !isAboutPrivacyExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Privacy,
                            title = strings.privacyBadge,
                            subtitle = "",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isAboutPrivacyExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand Privacy Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = isAboutPrivacyExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            PrivacyDetailItem(
                                icon = AppIcons.Privacy,
                                title = "Local SQLite Sandbox",
                                desc = "All tasks, habits, streaks, and effort logs stay inside Android's private app storage. No remote servers or accounts."
                            )
                            PrivacyDetailItem(
                                icon = AppIcons.Mic,
                                title = "Private Voice Processing",
                                desc = "Prefers on-device speech recognition and never persists raw audio or logs personal transcripts to Logcat."
                            )
                            PrivacyDetailItem(
                                icon = AppIcons.Block,
                                title = "Zero Telemetry & Opt-In AI Assistant",
                                desc = "Core data stays offline in SQLite with zero analytics. AI requests are only sent when you chat or generate an AI plan, and sharing today's tasks/habits is off by default."
                            )
                        }
                    }
                }
            }

            SettingsSectionLabel("LOCAL REMINDERS")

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
                        SettingsRowLeading(
                            icon = AppIcons.Notification,
                            title = "Daily Task Reminder",
                            subtitle = "On-device notification at 08:00 AM",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.settings.taskReminderEnabled,
                            onCheckedChange = { viewModel.setReminderEnabled("task", it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsRowLeading(
                            icon = AppIcons.Habits,
                            title = "Habit Check Reminder",
                            subtitle = "Gentle nudge at 12:30 PM & 08:00 PM",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.settings.habitReminderEnabled,
                            onCheckedChange = { viewModel.setReminderEnabled("habit", it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // ── 3. BOTTOM SECTION: STORAGE & DATA MANAGEMENT ─────────────────
            SettingsSectionLabel("STORAGE & DATA MANAGEMENT")

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Compact Storage Info Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val estKb = ((state.taskCount * 2) + (state.habitCount * 4) + (state.activityCount * 5) + 40)
                        val dbMb = String.format(Locale.US, "%.1f MB", estKb / 1024.0 + 1.2)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "SQLite Database",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$dbMb / 50 MB",
                                    style = MaterialTheme.typography.titleSmall.withTabularNumbers(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "On-Device STT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Offline Ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    // Subtle Export JSON / CSV Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .bounceClick { viewModel.exportData(context, "json") }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.exportJson,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .bounceClick { viewModel.exportData(context, "csv") }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.exportCsv,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Subtle Secondary 2-Step Wipe Action
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ProgressLow.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ProgressLow.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .bounceClick { showStep1Dialog = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.WipeData,
                                contentDescription = null,
                                tint = ProgressLow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.wipeAllData,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ProgressLow
                            )
                        }
                    }
                }
            }
        }
    }

    // Step 1 Wipe Dialog
    if (showStep1Dialog) {
        AlertDialog(
            onDismissRequest = { showStep1Dialog = false },
            title = { Text("Confirm Data Wipe (Step 1/2)", fontWeight = FontWeight.Bold) },
            text = { Text("All task history, habits, and effort logs will be permanently deleted from this device. Are you sure you want to proceed?") },
            confirmButton = {
                Button(
                    onClick = {
                        showStep1Dialog = false
                        showStep2Dialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStep1Dialog = false }) { Text("Cancel") }
            }
        )
    }

    // Step 2 Wipe Dialog
    if (showStep2Dialog) {
        AlertDialog(
            onDismissRequest = { showStep2Dialog = false },
            title = { Text("Final Warning (Step 2/2)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("This action cannot be undone. Tap 'Erase All Data' to permanently wipe all stored data.") },
            confirmButton = {
                Button(
                    onClick = {
                        showStep2Dialog = false
                        viewModel.wipeData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Erase All Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStep2Dialog = false }) { Text("Cancel") }
            }
        )
    }

    // Start Hour Dialog (Full 24-hour range: 00:00 to 23:00)
    if (showStartHourDialog) {
        AlertDialog(
            onDismissRequest = { showStartHourDialog = false },
            title = { Text("Select Start of Day Hour", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items((0..23).toList(), key = { it }) { h ->
                        val isSelected = state.settings.startOfDayHour == h
                        Surface(
                            onClick = {
                                viewModel.setStartOfDayHour(h)
                                showStartHourDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateUtils.formatHour(h),
                                    style = MaterialTheme.typography.bodyMedium.withTabularNumbers(),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Done,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showStartHourDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun SettingsRowLeading(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PrivacyDetailItem(icon: ImageVector, title: String, desc: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}
