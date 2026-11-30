package com.nguyenbaolong.myapplication.feature.ai.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.audio.SoundEffect
import com.nguyenbaolong.myapplication.core.i18n.AppStrings
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.feature.ai.data.repository.AiRepositoryImpl
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatMessage
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatRole
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildAiPlanPromptUseCase
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.LocalSoundEffects
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressLow
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid

@Composable
fun AiCoachSheet(
    viewModel: AiCoachViewModel,
    onTurnIntoPlan: ((ProposalPlan) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val soundEffects = LocalSoundEffects.current
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var wasStreaming by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshHealth()
    }

    LaunchedEffect(state.isStreaming) {
        if (wasStreaming && !state.isStreaming) {
            val latest = state.messages.lastOrNull()
            if (latest != null && latest.role == AiChatRole.ASSISTANT && !latest.isError && latest.content.isNotBlank()) {
                soundEffects.play(SoundEffect.AI_READY)
            }
        }
        wasStreaming = state.isStreaming
    }

    val lastMessageLength = state.messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(state.messages.size, lastMessageLength) {
        if (state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = {
            viewModel.stopStreaming()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.AiBot,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.aiCoachTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            ServerHealthBadge(
                                state = state,
                                strings = strings,
                                onRefresh = { viewModel.refreshHealth() }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.clearChat() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = strings.aiClearChat,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                viewModel.stopStreaming()
                                onDismiss()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Opt-in Today Context Toggle Row
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Privacy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.aiShareTodayContext,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = state.shareContextEnabled,
                            onCheckedChange = { viewModel.setShareContextEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                // Messages / Empty State
                if (state.messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EffortMascot(
                            stageNumber = 2,
                            mood = MascotMood.HAPPY,
                            size = 76.dp,
                            interactive = false,
                            showSpeechBubbleOnTap = false
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.aiCoachEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.aiCoachEmptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            strings.aiCoachQuickPrompts.forEach { prompt ->
                                Surface(
                                    onClick = { viewModel.sendMessage(prompt) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Sparkle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(state.messages, key = { _, msg -> msg.id }) { idx, msg ->
                            val precedingUserPrompt = remember(idx, state.messages.size) {
                                (idx - 1 downTo 0)
                                    .firstOrNull { state.messages[it].role == AiChatRole.USER }
                                    ?.let { state.messages[it].content }
                            }
                            ChatMessageBubble(
                                message = msg,
                                precedingUserPrompt = precedingUserPrompt,
                                errorKind = if (msg.isError) state.lastErrorKind else null,
                                retryAfterSeconds = if (msg.isError) state.lastRetryAfterSeconds else null,
                                strings = strings,
                                onRetry = { viewModel.retryLastError() },
                                onTurnIntoPlan = if (onTurnIntoPlan != null) {
                                    { plan ->
                                        viewModel.stopStreaming()
                                        onTurnIntoPlan(plan)
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                // Input Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (draft.length > 1600) {
                        Text(
                            text = "${draft.length}/${AiRepositoryImpl.MAX_MSG_CHARS}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (draft.length > AiRepositoryImpl.MAX_MSG_CHARS) ProgressLow else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(bottom = 4.dp, end = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (it.length <= AiRepositoryImpl.MAX_MSG_CHARS) draft = it },
                            placeholder = {
                                Text(
                                    text = strings.aiCoachInputHint,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            maxLines = 4,
                            modifier = Modifier.weight(1f)
                        )

                        if (state.isStreaming) {
                            Surface(
                                onClick = { viewModel.stopStreaming() },
                                shape = CircleShape,
                                color = ProgressLow,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.aiStop,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            val canSend = draft.isNotBlank() && state.serverEnabled
                            Surface(
                                onClick = {
                                    if (canSend) {
                                        val msg = draft
                                        draft = ""
                                        viewModel.sendMessage(msg)
                                    }
                                },
                                shape = CircleShape,
                                color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = strings.aiSend,
                                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun ServerHealthBadge(
    state: AiCoachUiState,
    strings: AppStrings,
    onRefresh: () -> Unit
) {
    val (label, tint) = when {
        !state.serverEnabled -> strings.aiServerDisabled to MaterialTheme.colorScheme.onSurfaceVariant
        state.isCheckingHealth -> strings.aiChecking to ProgressMid
        state.healthStatus?.isHealthy == true -> strings.aiServerOnline to ProgressHigh
        else -> strings.aiServerOffline to ProgressLow
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable(enabled = state.serverEnabled && !state.isCheckingHealth) { onRefresh() }
    ) {
        if (state.isCheckingHealth) {
            CircularProgressIndicator(
                strokeWidth = 1.5.dp,
                color = tint,
                modifier = Modifier.size(10.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(tint, CircleShape)
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = tint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (state.serverEnabled && !state.isCheckingHealth) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = strings.retry,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: AiChatMessage,
    precedingUserPrompt: String?,
    errorKind: AiErrorKind?,
    retryAfterSeconds: Int?,
    strings: AppStrings,
    onRetry: () -> Unit,
    onTurnIntoPlan: ((ProposalPlan) -> Unit)? = null
) {
    val isUser = message.role == AiChatRole.USER
    val parsedMarkdown = remember(message.content, message.isStreaming) {
        if (message.content.isNotEmpty()) {
            MarkdownTextParser.parse(message.content, isStreaming = message.isStreaming)
        } else {
            null
        }
    }
    val actionablePlan = remember(message.id, message.content, message.isStreaming, message.isError, precedingUserPrompt) {
        if (!isUser && !message.isStreaming && !message.isError && message.content.isNotBlank() && onTurnIntoPlan != null) {
            val goalSummary = precedingUserPrompt?.trim()?.take(80).orEmpty().ifBlank { strings.aiCoachPlanTitle }
            BuildAiPlanPromptUseCase.parseProposalPlanFromReply(
                reply = message.content,
                originalGoal = goalSummary
            )
        } else {
            null
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = when {
                isUser -> MaterialTheme.colorScheme.primary
                message.isError -> ProgressLow.copy(alpha = 0.08f)
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            border = when {
                isUser -> null
                message.isError -> BorderStroke(1.dp, ProgressLow.copy(alpha = 0.35f))
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            },
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                if (parsedMarkdown != null) {
                    Text(
                        text = parsedMarkdown,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                } else if (message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.aiGenerating,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (actionablePlan != null && onTurnIntoPlan != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = { onTurnIntoPlan(actionablePlan) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Sparkle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.aiTurnIntoPlan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (message.isError) {
                    if (message.content.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                    }
                    val errorText = localizedAiError(
                        kind = errorKind ?: AiErrorKind.NETWORK_ERROR,
                        retryAfterSeconds = retryAfterSeconds,
                        strings = strings
                    )
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ProgressLow,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = strings.retry,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
