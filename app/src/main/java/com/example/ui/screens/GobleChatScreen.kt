package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.AssistantEntity
import com.example.data.local.MessageEntity
import com.example.data.util.ExportHelper
import com.example.domain.model.GenerationState
import com.example.domain.model.GoblePreferences
import com.example.domain.model.PendingAttachment
import com.example.ui.components.AnimatedCheckmark
import com.example.ui.components.GobleComposerBar
import com.example.ui.components.GobleLogoMark
import com.example.ui.components.GobleMarkdownText
import com.example.ui.components.GobleStatusCard
import com.example.ui.components.GobleThinkingLogo
import com.example.ui.components.LikeBurstButton
import com.example.ui.components.RotatingRegenerateButton
import com.example.ui.components.ServerNotConfiguredBanner
import com.example.ui.components.ShimmerText
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.gobleShake
import com.example.ui.theme.rememberGobleFeedback
import com.example.ui.theme.rememberLoopsActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GobleChatScreen(
    messages: List<MessageEntity>,
    preferences: GoblePreferences,
    isTemporary: Boolean,
    draftText: String,
    inChatSearch: String,
    showSearchBar: Boolean,
    pendingAttachment: PendingAttachment?,
    generationState: GenerationState,
    isListening: Boolean,
    speakingMessageId: Long?,
    onScrolledChange: (Boolean) -> Unit,
    onCloseSearch: () -> Unit,
    onInChatSearchChange: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onCycleStyle: () -> Unit,
    onPickCamera: () -> Unit = {},
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onToggleVoice: () -> Unit,
    onOpenLiveVoice: () -> Unit = {},
    onSend: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onContinueTruncated: () -> Unit,
    onRegenerate: () -> Unit,
    onEditMessage: (MessageEntity, String) -> Unit,
    onToggleSave: (MessageEntity) -> Unit,
    onFeedback: (MessageEntity, Int) -> Unit,
    onSpeakToggle: (MessageEntity) -> Unit,
    onOpenMessageOptions: (MessageEntity) -> Unit,
    onCopied: (String) -> Unit,
    onOpenArtifact: (title: String, language: String, content: String) -> Unit,
    onOpenSettings: () -> Unit,
    assistants: List<AssistantEntity> = emptyList(),
    activeAssistantId: Long? = null,
    onSendToAssistant: (Long) -> Unit = { onSend() },
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var editingMsg by remember { mutableStateOf<MessageEntity?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var errorShakeTrigger by remember { mutableIntStateOf(0) }

    val isGenerating = generationState is GenerationState.Connecting || generationState is GenerationState.Streaming
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrolledChange(isScrolled) }

    val showScrollDown by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible < total - 1
        }
    }

    LaunchedEffect(generationState) {
        if (generationState is GenerationState.Error) {
            errorShakeTrigger++
            feedback.perform(GobleFeedbackEvent.ERROR)
        }
    }

    LaunchedEffect(messages.size, (generationState as? GenerationState.Streaming)?.partialText?.length) {
        if (messages.isNotEmpty() || generationState is GenerationState.Streaming) {
            val target = (messages.size + if (generationState !is GenerationState.Idle) 1 else 0).coerceAtLeast(1) - 1
            if (generationState is GenerationState.Streaming) {
                if (!showScrollDown) listState.scrollToItem(target)
            } else {
                listState.animateScrollToItem(target)
            }
        }
    }

    val hasCustomBg = preferences.chatBackgroundUri.isNotBlank()
    Box(modifier = modifier.fillMaxSize()) {
        if (hasCustomBg) {
            GobleMediaBackground(
                uriString = preferences.chatBackgroundUri,
                isVideo = preferences.chatBackgroundIsVideo,
                modifier = Modifier.matchParentSize().zIndex(-1f),
            )
        }
        Column(modifier = Modifier.fillMaxSize().zIndex(1f)) {
        // Temporary chat pill
        AnimatedVisibility(visible = isTemporary) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.surfaceAlt,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.chat_temp_badge), style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                }
            }
        }

        // In-chat search bar
        AnimatedVisibility(visible = showSearchBar) {
            OutlinedTextField(
                value = inChatSearch,
                onValueChange = onInChatSearchChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.chat_search_in_hint)) },
                trailingIcon = {
                    IconButton(onClick = {
                        onInChatSearchChange("")
                        onCloseSearch()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        if (!preferences.demoModeEnabled && !preferences.isServerConfigured) {
            ServerNotConfiguredBanner(
                onOpenSettings = onOpenSettings,
                compact = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                    if (msg.role == "user") {
                        UserChatBubble(
                            message = msg,
                            fontScale = preferences.fontScale,
                            hasCustomBg = hasCustomBg,
                            onEdit = {
                                editingMsg = msg
                                editDraft = msg.content
                            },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .gobleEnter(key = "msg_${msg.id}", offsetY = 20.dp),
                        )
                    } else {
                        val isLastAssistant = index == messages.lastIndex
                        AssistantChatMessage(
                            message = msg,
                            fontScale = preferences.fontScale,
                            hasCustomBg = hasCustomBg,
                            highlightQuery = inChatSearch,
                            isSpeaking = speakingMessageId == msg.id,
                            showActions = !(isLastAssistant && isGenerating),
                            showRegenerate = isLastAssistant && !isGenerating,
                            onCopy = {
                                clipboard.setText(AnnotatedString(msg.content))
                                onCopied("تم النسخ")
                            },
                            onShare = { ExportHelper.shareText(context, msg.content) },
                            onSave = { onToggleSave(msg) },
                            onSpeak = { onSpeakToggle(msg) },
                            onFeedback = { fb -> onFeedback(msg, fb) },
                            onRegenerate = onRegenerate,
                            onContinue = onContinueTruncated,
                            onMoreOptions = { onOpenMessageOptions(msg) },
                            onCopiedCode = onCopied,
                            onOpenArtifact = onOpenArtifact,
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                }

                when (generationState) {
                    GenerationState.Connecting -> {
                        item(key = "connecting") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp)
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                    .gobleEnter(key = "thinking_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GobleThinkingLogo(size = 26.dp)
                                ShimmerText(
                                    text = "يفكر…",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    is GenerationState.Streaming -> {
                        item(key = "streaming") {
                            StreamingAssistantMessage(
                                partialText = generationState.partialText,
                                fontScale = preferences.fontScale,
                                hasCustomBg = hasCustomBg,
                                onCopied = onCopied,
                                modifier = Modifier.widthIn(max = 720.dp),
                            )
                        }
                    }
                    is GenerationState.Error -> {
                        item(key = "error") {
                            GobleStatusCard(
                                title = if (generationState.isOffline) "لا يوجد اتصال بالإنترنت" else "حدث خطأ أثناء التوليد",
                                subtitle = generationState.message,
                                isOffline = generationState.isOffline,
                                isError = !generationState.isOffline,
                                actionLabel = if (generationState.canRetry) stringResource(R.string.action_retry) else null,
                                onAction = if (generationState.canRetry) onRetry else null,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .gobleShake(trigger = errorShakeTrigger),
                            )
                        }
                    }
                    GenerationState.Idle -> {}
                }
            }

            // Scroll-to-bottom floating button (scale + fade)
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollDown,
                enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) + scaleIn(initialScale = 0.72f),
                exit = fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) + scaleOut(targetScale = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        scope.launch {
                            val total = listState.layoutInfo.totalItemsCount
                            if (total > 0) listState.animateScrollToItem(total - 1)
                        }
                    },
                    shape = CircleShape,
                    containerColor = tokens.surface,
                    contentColor = tokens.textPrimary,
                    modifier = Modifier
                        .size(40.dp)
                        .goblePressScale()
                        .testTag("chat_scroll_bottom"),
                ) {
                    Icon(Icons.Rounded.ArrowDownward, "النزول لآخر رسالة", Modifier.size(18.dp))
                }
            }
        }

        GobleComposerBar(
            text = draftText,
            hint = stringResource(R.string.home_prompt_hint),
            responseStyle = preferences.responseStyle,
            onCycleStyle = onCycleStyle,
            onTextChange = onDraftChange,
            attachment = pendingAttachment,
            isGenerating = isGenerating,
            isListening = isListening,
            onPickCamera = onPickCamera,
            onPickPhoto = onPickPhoto,
            onPickVideo = onPickVideo,
            onPickPdf = onPickPdf,
            onPickFile = onPickFile,
            onRemoveAttachment = onRemoveAttachment,
            onToggleVoice = onToggleVoice,
            onOpenLiveVoice = onOpenLiveVoice,
            onSend = onSend,
            onStop = onStop,
            assistants = assistants,
            activeAssistantId = activeAssistantId,
            onSendToAssistant = onSendToAssistant,
        )
    }
    }

    if (editingMsg != null) {
        val target = editingMsg!!
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text(stringResource(R.string.dialog_edit_message)) },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 6,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEditMessage(target, editDraft)
                        editingMsg = null
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMsg = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun UserChatBubble(
    message: MessageEntity,
    fontScale: Float,
    hasCustomBg: Boolean = false,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (hasCustomBg) tokens.surfaceAlt.copy(alpha = 0.92f) else tokens.surfaceAlt,
            border = if (hasCustomBg) BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)) else null,
            modifier = Modifier.fillMaxWidth(0.85f).widthIn(max = 540.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!message.attachmentName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Description, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Text(message.attachmentName, style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp * fontScale,
                        lineHeight = 27.sp * fontScale,
                    ),
                    color = tokens.textPrimary,
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = if (hasCustomBg) tokens.surface.copy(alpha = 0.85f) else androidx.compose.ui.graphics.Color.Transparent,
            modifier = if (hasCustomBg) Modifier.padding(top = 4.dp) else Modifier,
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .goblePressScale()
                    .testTag("edit_user_msg"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun StreamingAssistantMessage(
    partialText: String,
    fontScale: Float,
    hasCustomBg: Boolean = false,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()
    val caretAlpha = if (loopsActive) {
        val infinite = rememberInfiniteTransition(label = "caret")
        val a by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0.1f,
            animationSpec = infiniteRepeatable(tween(GobleMotion.CARET_BLINK_MS, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "caret_alpha",
        )
        a
    } else 1f

    val inner: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hasCustomBg) Modifier.padding(14.dp) else Modifier),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GobleLogoMark(size = 18.dp)
                Text(
                    text = stringResource(R.string.brand_name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                )
                if (partialText.contains("[رد تجريبي]")) {
                    Surface(shape = RoundedCornerShape(8.dp), color = tokens.surfaceAlt) {
                        Text(
                            text = "رد تجريبي",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            val cleanText = partialText.removePrefix("[رد تجريبي]").trimStart()
            GobleMarkdownText(
                markdown = cleanText,
                fontScale = fontScale,
                onCopied = onCopied,
            )
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(16.dp)
                    .graphicsLayer { alpha = caretAlpha }
                    .background(tokens.accent, RoundedCornerShape(2.dp)),
            )
        }
    }

    if (hasCustomBg) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)),
            modifier = modifier.fillMaxWidth(),
        ) { inner() }
    } else {
        Box(modifier = modifier.fillMaxWidth()) { inner() }
    }
}

@Composable
private fun AssistantChatMessage(
    message: MessageEntity,
    fontScale: Float,
    hasCustomBg: Boolean = false,
    highlightQuery: String,
    isSpeaking: Boolean,
    showActions: Boolean,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onSpeak: () -> Unit,
    onFeedback: (Int) -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onMoreOptions: () -> Unit,
    onCopiedCode: (String) -> Unit,
    onOpenArtifact: (title: String, language: String, content: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val motion = LocalGobleMotion.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(GobleMotion.COPY_RESET_MS)
            copied = false
        }
    }

    val isDemo = message.content.contains("[رد تجريبي]")
    val cleanContent = if (isDemo) message.content.removePrefix("[رد تجريبي]").trimStart() else message.content

    // Bubble-less on default theme; crisp translucent card backing over custom media so text & buttons always stay readable
    val bodyWrapper: @Composable (@Composable () -> Unit) -> Unit = { content ->
        if (hasCustomBg) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tokens.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)),
                modifier = modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) { content() }
            }
        } else {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { content() }
        }
    }

    bodyWrapper {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GobleLogoMark(size = 18.dp)
            Text(
                text = stringResource(R.string.brand_name),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
            )
            if (isDemo) {
                Surface(shape = RoundedCornerShape(8.dp), color = tokens.surfaceAlt) {
                    Text(
                        text = "رد تجريبي",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        GobleMarkdownText(
            markdown = cleanContent,
            fontScale = fontScale,
            highlightQuery = highlightQuery,
            onCopied = onCopiedCode,
            onOpenArtifact = onOpenArtifact,
        )

        if (message.isTruncated) {
            OutlinedButton(
                onClick = onContinue,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .goblePressScale()
                    .testTag("continue_reply_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(stringResource(R.string.action_continue))
            }
        }

        // Small action bar fades + rises in after reply finishes
        AnimatedVisibility(
            visible = showActions,
            enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))),
            exit = fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS))),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        copied = true
                        onCopy()
                    },
                    modifier = Modifier.goblePressScale(),
                ) {
                    AnimatedContent(
                        targetState = copied,
                        transitionSpec = {
                            fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) togetherWith
                                fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS)))
                        },
                        label = "msg_copy_check",
                    ) { isCopied ->
                        if (isCopied) {
                            AnimatedCheckmark(tint = tokens.success, size = 18.dp)
                        } else {
                            Icon(Icons.Rounded.ContentCopy, stringResource(R.string.action_copy), Modifier.size(18.dp), tint = tokens.textSecondary)
                        }
                    }
                }
                IconButton(onClick = { feedback.perform(GobleFeedbackEvent.TAP); onSpeak() }, modifier = Modifier.goblePressScale()) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(if (isSpeaking) R.string.action_stop_speak else R.string.action_speak),
                        tint = if (isSpeaking) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                LikeBurstButton(
                    liked = message.feedback == 1,
                    contentDescription = stringResource(R.string.action_like),
                    onClick = {
                        feedback.perform(GobleFeedbackEvent.LIKE)
                        onFeedback(1)
                    },
                )
                IconButton(onClick = { feedback.perform(GobleFeedbackEvent.TAP); onFeedback(-1) }, modifier = Modifier.goblePressScale()) {
                    Icon(
                        Icons.Rounded.ThumbDown,
                        stringResource(R.string.action_dislike),
                        Modifier.size(17.dp),
                        tint = if (message.feedback == -1) tokens.error else tokens.textSecondary,
                    )
                }
                IconButton(onClick = { feedback.perform(GobleFeedbackEvent.TAP); onSave() }, modifier = Modifier.goblePressScale()) {
                    Icon(
                        imageVector = if (message.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(R.string.action_save_msg),
                        tint = if (message.isSaved) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { feedback.perform(GobleFeedbackEvent.TAP); onShare() }, modifier = Modifier.goblePressScale()) {
                    Icon(Icons.Rounded.Share, stringResource(R.string.action_share), Modifier.size(18.dp), tint = tokens.textSecondary)
                }
                if (showRegenerate) {
                    RotatingRegenerateButton(
                        contentDescription = stringResource(R.string.action_regenerate),
                        onClick = {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            onRegenerate()
                        },
                    )
                }
                IconButton(onClick = { feedback.perform(GobleFeedbackEvent.TAP); onMoreOptions() }, modifier = Modifier.goblePressScale()) {
                    Icon(Icons.Rounded.MoreHoriz, stringResource(R.string.cd_more_options), Modifier.size(18.dp), tint = tokens.textSecondary)
                }
            }
        }
    }
}
