package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.domain.model.AttachmentKind
import com.example.domain.model.BUILT_IN_SLASH_COMMANDS
import com.example.domain.model.PendingAttachment
import com.example.domain.model.ResponseStyle
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import kotlinx.coroutines.launch
import java.util.Locale

private enum class ComposerActionState { MIC, SEND, STOP }

/**
 * Floating 26dp composer box with:
 *  - Accent glow border on focus
 *  - Smooth animateContentSize height growth
 *  - "+" rotating 45° with a compact floating attachment panel right above it
 *  - Attachment chip spring pop-in / shrink-out
 *  - Mic -> Send -> Stop morph with rotation + scale
 */
@Composable
fun GobleComposerBar(
    text: String,
    hint: String,
    responseStyle: ResponseStyle,
    onCycleStyle: () -> Unit,
    onTextChange: (String) -> Unit,
    attachment: PendingAttachment?,
    isGenerating: Boolean,
    isListening: Boolean,
    onPickCamera: () -> Unit = {},
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onToggleVoice: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val canSend = text.isNotBlank() || attachment != null
    var isFocused by remember { mutableStateOf(false) }
    var attachMenuOpen by remember { mutableStateOf(false) }
    var showAttachPopup by remember { mutableStateOf(false) }
    val popupProgress = remember { Animatable(0f) }

    fun closeAttachMenu(afterClose: (() -> Unit)? = null) {
        if (!attachMenuOpen && !showAttachPopup) {
            afterClose?.invoke()
            return
        }
        attachMenuOpen = false
        if (motion.isNone) {
            showAttachPopup = false
            afterClose?.invoke()
            return
        }
        scope.launch {
            popupProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = motion.scaleDuration(190),
                    easing = FastOutLinearInEasing,
                ),
            )
            showAttachPopup = false
            afterClose?.invoke()
        }
    }

    fun openAttachMenu() {
        attachMenuOpen = true
        showAttachPopup = true
        if (motion.isNone) {
            scope.launch { popupProgress.snapTo(1f) }
        } else {
            scope.launch {
                popupProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = GobleMotion.springSpec(),
                )
            }
        }
    }

    fun toggleAttachMenu() {
        if (attachMenuOpen) closeAttachMenu() else openAttachMenu()
    }

    val actionState = when {
        isGenerating -> ComposerActionState.STOP
        canSend -> ComposerActionState.SEND
        else -> ComposerActionState.MIC
    }

    val slashMatches = remember(text) {
        if (text.startsWith("/") && !text.contains(" ") && !text.contains("\n")) {
            BUILT_IN_SLASH_COMMANDS.filter { it.trigger.startsWith(text) }
        } else emptyList()
    }

    // Animated border glow & thickness on focus or listening
    val borderTargetColor = when {
        isListening -> tokens.accent
        isFocused -> tokens.accent.copy(alpha = 0.72f)
        else -> tokens.border
    }
    val borderColor by animateColorAsState(
        targetValue = borderTargetColor,
        animationSpec = tween(motion.scaleDuration(GobleMotion.ENTER_MS), easing = FastOutSlowInEasing),
        label = "composer_border_color",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused || isListening) 1.5.dp else 1.dp,
        animationSpec = tween(motion.scaleDuration(GobleMotion.ENTER_MS), easing = FastOutSlowInEasing),
        label = "composer_border_width",
    )
    val attachRotation by animateFloatAsState(
        targetValue = if (attachMenuOpen) GobleMotion.ATTACH_ROTATE_DEG else 0f,
        animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec(),
        label = "attach_rotate",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
        ) {
            AnimatedVisibility(
                visible = slashMatches.isNotEmpty(),
                enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) + expandVertically(),
                exit = fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    Column(modifier = Modifier.heightIn(max = 220.dp)) {
                        slashMatches.forEachIndexed { idx, cmd ->
                            if (idx > 0) HorizontalDivider(color = tokens.border)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        feedback.perform(GobleFeedbackEvent.TAP)
                                        onTextChange(cmd.prefix)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(cmd.trigger, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tokens.accent)
                                Text(cmd.title, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            // Main Floating Composer Box (26dp radius, glowing border on focus, smooth animateContentSize)
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = tokens.surface.copy(alpha = 0.96f),
                border = BorderStroke(borderWidth, borderColor),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec<androidx.compose.ui.unit.IntSize>(),
                    ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    // Pending attachment preview chip (springs in & shrinks out)
                    AnimatedVisibility(
                        visible = attachment != null,
                        enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) +
                            scaleIn(
                                initialScale = 0.85f,
                                animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec<Float>(),
                            ) + expandVertically(),
                        exit = fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) +
                            scaleOut(targetScale = 0.82f) + shrinkVertically(),
                    ) {
                        if (attachment != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (attachment.previewBitmap != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    ) {
                                        Image(
                                            bitmap = attachment.previewBitmap.asImageBitmap(),
                                            contentDescription = attachment.fileName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                        if (attachment.kind == AttachmentKind.VIDEO) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = tokens.surface.copy(alpha = 0.82f),
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(22.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = tokens.textPrimary,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = tokens.accentSoft,
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when (attachment.kind) {
                                                    AttachmentKind.VIDEO -> Icons.Rounded.Videocam
                                                    AttachmentKind.PDF -> Icons.Rounded.PictureAsPdf
                                                    AttachmentKind.SPREADSHEET -> Icons.Rounded.TableChart
                                                    else -> Icons.Rounded.Description
                                                },
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attachment.fileName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sizeLabel = if (attachment.sizeBytes >= 1024L * 1024L) {
                                        String.format(Locale.US, "%.1f MB", attachment.sizeBytes / (1024f * 1024f))
                                    } else {
                                        String.format(Locale.US, "%.0f KB", attachment.sizeBytes / 1024f)
                                    }
                                    Text(
                                        text = if (attachment.pageCount != null) "$sizeLabel • ${attachment.pageCount} ص" else sizeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        feedback.perform(GobleFeedbackEvent.DELETE)
                                        onRemoveAttachment()
                                    },
                                    modifier = Modifier.goblePressScale(),
                                ) {
                                    Icon(Icons.Rounded.Close, stringResource(R.string.cd_remove_attachment), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Single-row composer: "+" (with floating panel above) | Text input | Mic -> Send -> Stop morph
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            IconButton(
                                onClick = {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    toggleAttachMenu()
                                },
                                modifier = Modifier
                                    .goblePressScale()
                                    .testTag("composer_attach_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_attach),
                                    tint = if (attachMenuOpen) tokens.accent else tokens.textPrimary,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer { rotationZ = attachRotation },
                                )
                            }

                            if (showAttachPopup) {
                                val positionProvider = remember(density) {
                                    AboveStartPopupPositionProvider(
                                        gapPx = with(density) { 10.dp.roundToPx() },
                                        marginPx = with(density) { 12.dp.roundToPx() },
                                    )
                                }
                                Popup(
                                    popupPositionProvider = positionProvider,
                                    onDismissRequest = { closeAttachMenu() },
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    val p = popupProgress.value
                                    val risePx = with(density) { 16.dp.toPx() }
                                    val pivotX = if (isRtl) 0.88f else 0.12f
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = tokens.surface,
                                        border = BorderStroke(1.dp, tokens.border),
                                        shadowElevation = (12f * p.coerceIn(0f, 1f)).dp,
                                        modifier = Modifier
                                            .widthIn(min = 180.dp, max = 236.dp)
                                            .graphicsLayer {
                                                val clamped = p.coerceIn(0f, 1.08f)
                                                alpha = p.coerceIn(0f, 1f)
                                                val s = 0.56f + 0.44f * clamped
                                                scaleX = s
                                                scaleY = s
                                                translationY = (1f - p) * risePx
                                                transformOrigin = TransformOrigin(pivotX, 1f)
                                            }
                                            .testTag("composer_attach_popup"),
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            AttachPopupItem(
                                                icon = Icons.Rounded.PhotoCamera,
                                                label = "كاميرا فورية",
                                                tag = "attach_popup_camera",
                                                progress = p,
                                                staggerIndex = 4,
                                                onClick = { closeAttachMenu { onPickCamera() } },
                                            )
                                            HorizontalDivider(
                                                color = tokens.border.copy(alpha = 0.55f * p.coerceIn(0f, 1f)),
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            )
                                            AttachPopupItem(
                                                icon = Icons.Rounded.Image,
                                                label = "صورة",
                                                tag = "attach_popup_photo",
                                                progress = p,
                                                staggerIndex = 3,
                                                onClick = { closeAttachMenu { onPickPhoto() } },
                                            )
                                            HorizontalDivider(
                                                color = tokens.border.copy(alpha = 0.55f * p.coerceIn(0f, 1f)),
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            )
                                            AttachPopupItem(
                                                icon = Icons.Rounded.Videocam,
                                                label = "فيديو",
                                                tag = "attach_popup_video",
                                                progress = p,
                                                staggerIndex = 2,
                                                onClick = { closeAttachMenu { onPickVideo() } },
                                            )
                                            HorizontalDivider(
                                                color = tokens.border.copy(alpha = 0.55f * p.coerceIn(0f, 1f)),
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            )
                                            AttachPopupItem(
                                                icon = Icons.Rounded.PictureAsPdf,
                                                label = "ملف PDF",
                                                tag = "attach_popup_pdf",
                                                progress = p,
                                                staggerIndex = 1,
                                                onClick = { closeAttachMenu { onPickPdf() } },
                                            )
                                            HorizontalDivider(
                                                color = tokens.border.copy(alpha = 0.55f * p.coerceIn(0f, 1f)),
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            )
                                            AttachPopupItem(
                                                icon = Icons.Rounded.InsertDriveFile,
                                                label = "ملف",
                                                tag = "attach_popup_file",
                                                progress = p,
                                                staggerIndex = 0,
                                                onClick = { closeAttachMenu { onPickFile() } },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TextField(
                            value = text,
                            onValueChange = onTextChange,
                            placeholder = {
                                Text(
                                    text = if (isListening) stringResource(R.string.voice_listening) else hint,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (!isGenerating && canSend) {
                                        feedback.perform(GobleFeedbackEvent.SEND)
                                        onSend()
                                    }
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isFocused = it.isFocused }
                                .testTag("composer_text_field"),
                        )

                        val duration = motion.scaleDuration(GobleMotion.ENTER_MS)
                        AnimatedContent(
                            targetState = actionState,
                            transitionSpec = {
                                (fadeIn(tween(duration)) + scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec<Float>(),
                                )) togetherWith (fadeOut(tween(duration / 2)) + scaleOut(targetScale = 0.65f))
                            },
                            label = "composer_action_morph",
                        ) { state ->
                            val rot = remember(state) { androidx.compose.animation.core.Animatable(if (motion.isNone) 0f else -28f) }
                            androidx.compose.runtime.LaunchedEffect(state) {
                                if (!motion.isNone) {
                                    rot.animateTo(0f, animationSpec = GobleMotion.springSpec())
                                }
                            }
                            when (state) {
                                ComposerActionState.MIC -> {
                                    IconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            onToggleVoice()
                                        },
                                        modifier = Modifier
                                            .goblePressScale()
                                            .testTag("composer_voice_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = stringResource(R.string.voice_dictate),
                                            tint = if (isListening) tokens.accent else tokens.textPrimary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer { rotationZ = rot.value },
                                        )
                                    }
                                }
                                ComposerActionState.SEND -> {
                                    FilledIconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.SEND)
                                            onSend()
                                        },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = tokens.accent,
                                            contentColor = tokens.onAccent,
                                        ),
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .goblePressScale()
                                            .testTag("composer_send_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = stringResource(R.string.action_send),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { rotationZ = rot.value },
                                        )
                                    }
                                }
                                ComposerActionState.STOP -> {
                                    FilledIconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            onStop()
                                        },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = tokens.textPrimary,
                                            contentColor = tokens.background,
                                        ),
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .goblePressScale()
                                            .testTag("composer_stop_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = stringResource(R.string.action_stop),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { rotationZ = rot.value },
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
}

private class AboveStartPopupPositionProvider(
    private val gapPx: Int,
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val desiredX = if (layoutDirection == LayoutDirection.Rtl) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val x = desiredX.coerceIn(marginPx, maxX)
        val aboveY = anchorBounds.top - popupContentSize.height - gapPx
        val y = if (aboveY >= marginPx) {
            aboveY
        } else {
            (anchorBounds.bottom + gapPx).coerceAtMost(
                (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
            )
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun AttachPopupItem(
    icon: ImageVector,
    label: String,
    tag: String,
    progress: Float,
    staggerIndex: Int,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val start = staggerIndex * 0.08f
    val localP = ((progress - start) / (1f - start).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                alpha = localP
                translationY = (1f - localP) * 14f
            }
            .goblePressScale()
            .clickable {
                feedback.perform(GobleFeedbackEvent.TAP)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tokens.textPrimary,
            maxLines = 1,
        )
    }
}

