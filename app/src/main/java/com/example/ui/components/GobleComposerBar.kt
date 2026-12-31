package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.text.style.TextAlign
import com.example.data.local.AssistantEntity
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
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
    onOpenLiveVoice: () -> Unit = {},
    onSend: () -> Unit,
    onStop: () -> Unit,
    assistants: List<AssistantEntity> = emptyList(),
    activeAssistantId: Long? = null,
    onSendToAssistant: (Long) -> Unit = { onSend() },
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
    var isHoldingAttachFromPlus by remember { mutableStateOf(false) }
    var attachButtonPressed by remember { mutableStateOf(false) }
    var attachActiveIndex by remember { mutableIntStateOf(-1) }
    var attachBubbleVisible by remember { mutableStateOf(false) }
    val attachPopupRelOffset = remember { FloatArray(2) }
    val attachPopupPlaced = remember { booleanArrayOf(false) }
    val attachMenuWidthRef = remember { FloatArray(1) }
    val popupProgress = remember { Animatable(0f) }

    fun closeAttachMenu(afterClose: (() -> Unit)? = null) {
        attachBubbleVisible = false
        attachActiveIndex = -1
        isHoldingAttachFromPlus = false
        attachPopupPlaced[0] = false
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
                    border = BorderStroke(1.dp, tokens.glassBorderBrush()),
                    shadowElevation = if (tokens.liquidGlass) 8.dp else 0.dp,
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

            // Response style pill chip matching reference design above composer bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 4.dp),
                horizontalArrangement = Arrangement.Start,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surface.copy(alpha = if (tokens.isDark) 0.78f else 0.90f),
                    border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .goblePressScale()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            onCycleStyle()
                        }
                        .testTag("composer_response_style_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "أسلوب الرد: ${responseStyle.labelAr}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Main Floating Composer Box (28dp pill radius, glowing border on focus, smooth animateContentSize)
            val composerBorderBrush = if (!isFocused && !isListening && tokens.liquidGlass) {
                tokens.glassBorderBrush()
            } else {
                Brush.linearGradient(listOf(borderColor, borderColor))
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (tokens.liquidGlass) tokens.surface else tokens.surface.copy(alpha = if (tokens.isDark) 0.88f else 0.96f),
                border = BorderStroke(borderWidth, composerBorderBrush),
                shadowElevation = if (tokens.liquidGlass) 10.dp else 4.dp,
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
                        val attachItems = listOf(
                            AttachMenuEntry(Icons.Rounded.PhotoCamera, "كاميرا فورية", "attach_popup_camera") {
                                closeAttachMenu { onPickCamera() }
                            },
                            AttachMenuEntry(Icons.Rounded.Image, "صورة", "attach_popup_photo") {
                                closeAttachMenu { onPickPhoto() }
                            },
                            AttachMenuEntry(Icons.Rounded.Videocam, "فيديو", "attach_popup_video") {
                                closeAttachMenu { onPickVideo() }
                            },
                            AttachMenuEntry(Icons.Rounded.PictureAsPdf, "ملف PDF", "attach_popup_pdf") {
                                closeAttachMenu { onPickPdf() }
                            },
                            AttachMenuEntry(Icons.Rounded.InsertDriveFile, "ملف", "attach_popup_file") {
                                closeAttachMenu { onPickFile() }
                            },
                        )
                        val currentAttachItems by rememberUpdatedState(attachItems)
                        val currentAttachMenuOpen by rememberUpdatedState(attachMenuOpen)
                        val attachItemHeightPx = remember(density) { with(density) { 50.dp.toPx() } }
                        val attachMenuPadPx = remember(density) { with(density) { 6.dp.toPx() } }
                        val attachGapPx = remember(density) { with(density) { 10.dp.toPx() } }
                        val attachCancelMarginPx = remember(density) { with(density) { 56.dp.toPx() } }
                        val attachTouchSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
                        val plusScale by animateFloatAsState(
                            targetValue = if (attachButtonPressed || isHoldingAttachFromPlus) 0.90f else 1f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                            label = "plus_hold_scale",
                        )

                        Box {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .graphicsLayer {
                                        scaleX = plusScale
                                        scaleY = plusScale
                                    }
                                    .pointerInput(isRtl) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            attachButtonPressed = true
                                            val startX = down.position.x
                                            val startY = down.position.y
                                            var releasedEarly = false
                                            val holdTimeout = minOf(viewConfiguration.longPressTimeoutMillis, 280L)

                                            withTimeoutOrNull(holdTimeout) {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                                    if (change == null || !change.pressed) {
                                                        releasedEarly = true
                                                        return@withTimeoutOrNull true
                                                    }
                                                    if (hypot(
                                                            (change.position.x - startX).toDouble(),
                                                            (change.position.y - startY).toDouble(),
                                                        ) > attachTouchSlopPx
                                                    ) {
                                                        return@withTimeoutOrNull false
                                                    }
                                                }
                                            }

                                            if (releasedEarly) {
                                                attachButtonPressed = false
                                                feedback.perform(GobleFeedbackEvent.TAP)
                                                toggleAttachMenu()
                                                return@awaitEachGesture
                                            }

                                            // Long-press or upward drag started -> open menu & track finger continuously!
                                            isHoldingAttachFromPlus = true
                                            if (!currentAttachMenuOpen) {
                                                openAttachMenu()
                                            }
                                            feedback.perform(GobleFeedbackEvent.TAP)

                                            var lastIdx = -1
                                            var everEnteredOption = false

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                                if (change == null || !change.pressed) {
                                                    val finalIdx = attachActiveIndex
                                                    attachBubbleVisible = false
                                                    attachActiveIndex = -1
                                                    attachButtonPressed = false
                                                    isHoldingAttachFromPlus = false
                                                    if (finalIdx in currentAttachItems.indices) {
                                                        feedback.perform(GobleFeedbackEvent.TAP)
                                                        currentAttachItems[finalIdx].onClick()
                                                    } else if (everEnteredOption) {
                                                        closeAttachMenu()
                                                    }
                                                    break
                                                }
                                                change.consume()
                                                val list = currentAttachItems
                                                val totalHeightPx = attachItemHeightPx * list.size
                                                val relTopPx = if (attachPopupPlaced[0]) {
                                                    attachPopupRelOffset[1]
                                                } else {
                                                    -(attachGapPx + attachMenuPadPx * 2f + totalHeightPx)
                                                }
                                                val localY = change.position.y - (relTopPx + attachMenuPadPx)
                                                val outHoriz = if (attachPopupPlaced[0] && attachMenuWidthRef[0] > 0f) {
                                                    val localX = change.position.x - (attachPopupRelOffset[0] + attachMenuPadPx)
                                                    localX < -attachCancelMarginPx || localX > attachMenuWidthRef[0] + attachCancelMarginPx
                                                } else {
                                                    false
                                                }
                                                val outVert = localY < -attachCancelMarginPx || localY > totalHeightPx + attachCancelMarginPx
                                                val nextIdx = if (!outHoriz && !outVert && localY in 0f..totalHeightPx) {
                                                    (localY / attachItemHeightPx).toInt().coerceIn(0, list.lastIndex)
                                                } else {
                                                    -1
                                                }
                                                if (nextIdx >= 0) {
                                                    everEnteredOption = true
                                                }
                                                if (nextIdx != lastIdx) {
                                                    lastIdx = nextIdx
                                                    attachActiveIndex = nextIdx
                                                    attachBubbleVisible = nextIdx >= 0
                                                    if (nextIdx >= 0) {
                                                        feedback.perform(GobleFeedbackEvent.TAP)
                                                    }
                                                }
                                            }
                                        }
                                    }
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
                                        onPlaced = { relLeft, relTop ->
                                            attachPopupRelOffset[0] = relLeft
                                            attachPopupRelOffset[1] = relTop
                                            attachPopupPlaced[0] = true
                                        },
                                    )
                                }
                                Popup(
                                    popupPositionProvider = positionProvider,
                                    onDismissRequest = { if (!isHoldingAttachFromPlus) closeAttachMenu() },
                                    properties = PopupProperties(focusable = !isHoldingAttachFromPlus),
                                ) {
                                    val p = popupProgress.value
                                    val risePx = with(density) { 16.dp.toPx() }
                                    val pivotX = if (isRtl) 0.88f else 0.12f
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (tokens.liquidGlass) tokens.surface.copy(alpha = 0.78f) else tokens.surface,
                                        border = BorderStroke(1.dp, tokens.glassBorderBrush()),
                                        shadowElevation = (if (tokens.liquidGlass) 16f else 12f * p.coerceIn(0f, 1f)).dp,
                                        modifier = Modifier
                                            .widthIn(min = 204.dp, max = 248.dp)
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
                                        SlidingBubbleAttachMenu(
                                            items = attachItems,
                                            progress = p,
                                            activeIndex = attachActiveIndex,
                                            bubbleVisible = attachBubbleVisible,
                                            onActiveChange = { idx, visible ->
                                                attachActiveIndex = idx
                                                attachBubbleVisible = visible
                                            },
                                            onMenuWidthMeasured = { attachMenuWidthRef[0] = it },
                                        )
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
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
                                        FilledIconButton(
                                            onClick = {
                                                feedback.perform(GobleFeedbackEvent.SEND)
                                                onOpenLiveVoice()
                                            },
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = if (tokens.liquidGlass) tokens.accent.copy(alpha = 0.9f) else tokens.textPrimary,
                                                contentColor = if (tokens.liquidGlass) tokens.onAccent else tokens.background,
                                            ),
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .goblePressScale()
                                                .testTag("composer_live_voice_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = stringResource(R.string.voice_live_mode),
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer { rotationZ = rot.value },
                                            )
                                        }
                                    }
                                }
                                ComposerActionState.SEND -> {
                                    SendWithAssistantFan(
                                        assistants = assistants.take(MAX_CUSTOM_ASSISTANTS),
                                        activeAssistantId = activeAssistantId,
                                        iconRotation = rot.value,
                                        onSend = {
                                            feedback.perform(GobleFeedbackEvent.SEND)
                                            onSend()
                                        },
                                        onSendToAssistant = { aid ->
                                            feedback.perform(GobleFeedbackEvent.SEND)
                                            onSendToAssistant(aid)
                                        },
                                    )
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
    private val onPlaced: (relLeftPx: Float, relTopPx: Float) -> Unit = { _, _ -> },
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
        onPlaced((x - anchorBounds.left).toFloat(), (y - anchorBounds.top).toFloat())
        return IntOffset(x, y)
    }
}

private data class AttachMenuEntry(
    val icon: ImageVector,
    val label: String,
    val tag: String,
    val onClick: () -> Unit,
)

@Composable
private fun SlidingBubbleAttachMenu(
    items: List<AttachMenuEntry>,
    progress: Float,
    activeIndex: Int,
    bubbleVisible: Boolean,
    onActiveChange: (index: Int, visible: Boolean) -> Unit,
    onMenuWidthMeasured: (Float) -> Unit = {},
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val itemHeight = 50.dp
    val itemHeightPx = remember(density) { with(density) { itemHeight.toPx() } }
    val cancelMarginPx = remember(density) { with(density) { 44.dp.toPx() } }
    val touchSlopPx = remember(density) { with(density) { 10.dp.toPx() } }

    var containerWidthPx by remember { mutableFloatStateOf(0f) }

    val clampedTargetIndex = activeIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val bubbleOffsetY by animateDpAsState(
        targetValue = itemHeight * clampedTargetIndex,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "attach_bubble_offset",
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (bubbleVisible && activeIndex >= 0) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "attach_bubble_alpha",
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (bubbleVisible && activeIndex >= 0) 1.02f else 0.86f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "attach_bubble_scale",
    )

    val bubbleFillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (tokens.isDark) 0.18f else 0.72f),
            tokens.accentSoft.copy(alpha = if (tokens.isDark) 0.92f else 0.88f),
        ),
    )
    val bubbleBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (tokens.isDark) 0.42f else 0.95f),
            tokens.accent.copy(alpha = 0.62f),
        ),
    )

    val currentItems by rememberUpdatedState(items)
    val currentOnActiveChange by rememberUpdatedState(onActiveChange)

    Box(
        modifier = Modifier
            .padding(6.dp)
            .onSizeChanged {
                containerWidthPx = it.width.toFloat()
                onMenuWidthMeasured(it.width.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val list = currentItems
                    if (list.isEmpty()) return@awaitEachGesture
                    val totalHeightPx = itemHeightPx * list.size
                    fun indexForY(y: Float): Int {
                        if (y < 0f || y > totalHeightPx) return -1
                        return (y / itemHeightPx).toInt().coerceIn(0, list.lastIndex)
                    }

                    val initialIdx = indexForY(down.position.y)
                    if (initialIdx < 0) return@awaitEachGesture

                    val startX = down.position.x
                    val startY = down.position.y
                    var releasedEarly = false
                    var lastIdx = initialIdx

                    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                releasedEarly = true
                                return@withTimeoutOrNull true
                            }
                            if (abs(change.position.y - startY) > touchSlopPx || abs(change.position.x - startX) > touchSlopPx) {
                                return@withTimeoutOrNull false
                            }
                        }
                    }

                    if (releasedEarly) {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        currentItems.getOrNull(initialIdx)?.onClick()
                        return@awaitEachGesture
                    }

                    // Long-press timeout elapsed or user began sliding -> launch liquid bubble!
                    currentOnActiveChange(initialIdx, true)
                    feedback.perform(GobleFeedbackEvent.TAP)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            val finalIdx = lastIdx
                            currentOnActiveChange(-1, false)
                            if (finalIdx in currentItems.indices) {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                currentItems[finalIdx].onClick()
                            }
                            break
                        }
                        change.consume()
                        val px = change.position.x
                        val py = change.position.y
                        val outOfBounds = px < -cancelMarginPx ||
                            px > containerWidthPx + cancelMarginPx ||
                            py < -cancelMarginPx ||
                            py > totalHeightPx + cancelMarginPx
                        val nextIdx = if (outOfBounds) -1 else indexForY(py)
                        if (nextIdx != lastIdx) {
                            lastIdx = nextIdx
                            currentOnActiveChange(nextIdx, nextIdx >= 0)
                            if (nextIdx >= 0) {
                                feedback.perform(GobleFeedbackEvent.TAP)
                            }
                        }
                    }
                }
            },
    ) {
        // Gliding Liquid Bubble highlight behind the hovered item
        if (bubbleAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .offset(y = bubbleOffsetY)
                    .fillMaxWidth()
                    .height(itemHeight)
                    .graphicsLayer {
                        alpha = bubbleAlpha
                        scaleX = bubbleScale
                        scaleY = bubbleScale * 1.04f
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(bubbleFillBrush)
                    .border(
                        width = 1.25.dp,
                        brush = bubbleBorderBrush,
                        shape = RoundedCornerShape(15.dp),
                    ),
            )
        }

        Column {
            items.forEachIndexed { idx, item ->
                val isSelected = bubbleVisible && activeIndex == idx
                val staggerIndex = (items.lastIndex - idx)
                val start = staggerIndex * 0.08f
                val localP = ((progress - start) / (1f - start).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val itemScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.045f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "attach_item_scale_$idx",
                )
                val nudgePx = with(density) { (if (isSelected) (if (isRtl) -4.dp else 4.dp) else 0.dp).toPx() }
                val animatedNudge by animateFloatAsState(
                    targetValue = nudgePx,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "attach_item_nudge_$idx",
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) tokens.accent else tokens.textPrimary,
                    animationSpec = tween(durationMillis = 120),
                    label = "attach_item_color_$idx",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                ) {
                    Row(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = localP
                                translationY = (1f - localP) * 14f
                                translationX = animatedNudge
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .padding(horizontal = 14.dp)
                            .testTag(item.tag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                        )
                    }

                    if (idx < items.lastIndex) {
                        val hideDivider = bubbleVisible && (activeIndex == idx || activeIndex == idx + 1)
                        HorizontalDivider(
                            color = tokens.border.copy(alpha = if (hideDivider) 0f else 0.45f * progress.coerceIn(0f, 1f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

private const val ASSISTANT_FAN_RADIUS_DP = 114f
private const val ASSISTANT_AVATAR_SIZE_DP = 52f

private fun assistantFanAngleDeg(
    index: Int,
    count: Int,
    isRtl: Boolean,
): Float {
    val rtlDeg = when {
        count <= 1 -> -90f
        count == 2 -> if (index == 0) -90f else -40f
        count == 3 -> when (index) {
            0 -> -90f
            1 -> -54f
            else -> -18f
        }
        else -> {
            val fraction = index.toFloat() / (count - 1).toFloat()
            -90f + fraction * 72f
        }
    }
    return if (isRtl) rtlDeg else (-180f - rtlDeg)
}

private fun assistantFanOffsetDp(
    index: Int,
    count: Int,
    isRtl: Boolean,
    radiusDp: Float = ASSISTANT_FAN_RADIUS_DP,
): Pair<Float, Float> {
    val rad = Math.toRadians(assistantFanAngleDeg(index, count, isRtl).toDouble())
    return (radiusDp * cos(rad)).toFloat() to (radiusDp * sin(rad)).toFloat()
}

private fun angleDiffDeg(a: Float, b: Float): Float {
    var diff = (a - b) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return abs(diff)
}

private class AssistantFanPopupPositionProvider(
    private val anchorWidthPx: Int,
    private val anchorHeightPx: Int,
    private val originOffsetFromPopupLeftPx: Int,
    private val originOffsetFromPopupTopPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val anchorCenterX = anchorBounds.left + anchorWidthPx / 2
        val anchorCenterY = anchorBounds.top + anchorHeightPx / 2
        return IntOffset(
            x = anchorCenterX - originOffsetFromPopupLeftPx,
            y = anchorCenterY - originOffsetFromPopupTopPx,
        )
    }
}

@Composable
private fun SendWithAssistantFan(
    assistants: List<AssistantEntity>,
    activeAssistantId: Long?,
    iconRotation: Float,
    onSend: () -> Unit,
    onSendToAssistant: (Long) -> Unit,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val currentAssistants by rememberUpdatedState(assistants)
    val currentOnSend by rememberUpdatedState(onSend)
    val currentOnSendToAssistant by rememberUpdatedState(onSendToAssistant)

    var sendWidthPx by remember { mutableIntStateOf(with(density) { 48.dp.roundToPx() }) }
    var sendHeightPx by remember { mutableIntStateOf(with(density) { 48.dp.roundToPx() }) }
    var fanOpen by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var hoveredIdx by remember { mutableIntStateOf(-1) }

    val sendScale by animateFloatAsState(
        targetValue = when {
            fanOpen -> 0.88f
            isPressed -> 0.91f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "send_hold_scale",
    )

    val touchSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
    val minActiveDistPx = remember(density) { with(density) { 32.dp.toPx() } }
    val maxActiveDistPx = remember(density) { with(density) { 210.dp.toPx() } }
    val directHitRadiusPx = remember(density) { with(density) { 64.dp.toPx() } }
    val radiusPx = remember(density) { with(density) { ASSISTANT_FAN_RADIUS_DP.dp.toPx() } }

    fun findTargetAssistantIndex(
        relX: Float,
        relY: Float,
        listSize: Int,
    ): Int {
        if (listSize <= 0) return -1
        val dist = hypot(relX.toDouble(), relY.toDouble()).toFloat()
        if (dist < minActiveDistPx || dist > maxActiveDistPx) return -1

        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        for (idx in 0 until listSize) {
            val (dxDp, dyDp) = assistantFanOffsetDp(idx, listSize, isRtl)
            val cx = with(density) { dxDp.dp.toPx() }
            val cy = with(density) { dyDp.dp.toPx() }
            val d = hypot((relX - cx).toDouble(), (relY - cy).toDouble()).toFloat()
            if (d <= directHitRadiusPx && d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        if (bestIdx >= 0) return bestIdx

        // Corridor angular match so dragging toward an assistant feels effortless
        val fingerAngleDeg = (atan2(relY.toDouble(), relX.toDouble()) * (180.0 / PI)).toFloat()
        var bestAngleDiff = 28f
        for (idx in 0 until listSize) {
            val targetAngle = assistantFanAngleDeg(idx, listSize, isRtl)
            val diff = angleDiffDeg(fingerAngleDeg, targetAngle)
            if (diff < bestAngleDiff) {
                bestAngleDiff = diff
                bestIdx = idx
            }
        }
        return bestIdx
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .onSizeChanged {
                sendWidthPx = it.width
                sendHeightPx = it.height
            }
            .pointerInput(isRtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    val startX = down.position.x
                    val startY = down.position.y
                    var releasedEarly = false
                    var lastHovered = -1
                    val holdTimeout = minOf(viewConfiguration.longPressTimeoutMillis, 340L)

                    withTimeoutOrNull(holdTimeout) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                releasedEarly = true
                                return@withTimeoutOrNull true
                            }
                            if (hypot(
                                    (change.position.x - startX).toDouble(),
                                    (change.position.y - startY).toDouble(),
                                ) > touchSlopPx
                            ) {
                                if (currentAssistants.isNotEmpty()) {
                                    return@withTimeoutOrNull false
                                }
                            }
                        }
                    }

                    if (releasedEarly) {
                        isPressed = false
                        currentOnSend()
                        return@awaitEachGesture
                    }

                    val list = currentAssistants
                    if (list.isEmpty()) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                        }
                        isPressed = false
                        currentOnSend()
                        return@awaitEachGesture
                    }

                    // Launch circular radial assistant menu while finger stays down!
                    fanOpen = true
                    val centerX = sendWidthPx / 2f
                    val centerY = sendHeightPx / 2f
                    hoveredIdx = -1
                    feedback.perform(GobleFeedbackEvent.TAP)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            val finalIdx = if (change != null) {
                                val fromRelease = findTargetAssistantIndex(
                                    relX = change.position.x - centerX,
                                    relY = change.position.y - centerY,
                                    listSize = list.size,
                                )
                                if (fromRelease >= 0) fromRelease else hoveredIdx
                            } else {
                                hoveredIdx
                            }
                            fanOpen = false
                            isPressed = false
                            hoveredIdx = -1
                            if (finalIdx in list.indices) {
                                currentOnSendToAssistant(list[finalIdx].id)
                            }
                            break
                        }
                        change.consume()
                        val bestIdx = findTargetAssistantIndex(
                            relX = change.position.x - centerX,
                            relY = change.position.y - centerY,
                            listSize = list.size,
                        )
                        if (bestIdx != lastHovered) {
                            lastHovered = bestIdx
                            hoveredIdx = bestIdx
                            if (bestIdx >= 0) {
                                feedback.perform(GobleFeedbackEvent.TAP)
                            }
                        }
                    }
                }
            }
            .testTag("composer_send_button"),
    ) {
        val activeAssistant = remember(assistants, activeAssistantId) {
            assistants.firstOrNull { it.id == activeAssistantId }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = sendScale
                    scaleY = sendScale
                }
                .clip(CircleShape)
                .background(if (fanOpen) tokens.textPrimary else tokens.accent)
                .border(
                    width = if (fanOpen) 2.dp else 0.dp,
                    color = if (fanOpen) tokens.accent.copy(alpha = 0.8f) else Color.Transparent,
                    shape = CircleShape,
                ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.action_send),
                tint = if (fanOpen) tokens.background else tokens.onAccent,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = iconRotation },
            )
            // Subtle dot hint when user has assistants ready for hold-to-send
            if (assistants.isNotEmpty() && !fanOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (activeAssistant != null) tokens.success else tokens.onAccent.copy(alpha = 0.85f)),
                )
            }
        }

        if (fanOpen && assistants.isNotEmpty()) {
            val popupW = 248.dp
            val popupH = 246.dp
            // Origin (exact Send button center) in absolute LTR popup coordinates
            val originXFromLeft = if (isRtl) 56.dp else (popupW - 56.dp)
            val originYFromTop = 204.dp
            val provider = remember(density, sendWidthPx, sendHeightPx, isRtl) {
                AssistantFanPopupPositionProvider(
                    anchorWidthPx = sendWidthPx,
                    anchorHeightPx = sendHeightPx,
                    originOffsetFromPopupLeftPx = with(density) { originXFromLeft.roundToPx() },
                    originOffsetFromPopupTopPx = with(density) { originYFromTop.roundToPx() },
                )
            }

            Popup(
                popupPositionProvider = provider,
                properties = PopupProperties(focusable = false, clippingEnabled = false),
            ) {
                // Force LTR inside the Popup so every absolute offset matches pointerInput coordinates 1:1
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val originXPx = remember(density, originXFromLeft) { with(density) { originXFromLeft.toPx() } }
                    val originYPx = remember(density, originYFromTop) { with(density) { originYFromTop.toPx() } }
                    val arcTrackColor = tokens.border.copy(alpha = 0.55f)
                    val accentColor = tokens.accent

                    val bubbleTargetOffset = if (hoveredIdx in assistants.indices) {
                        val (dxDp, dyDp) = assistantFanOffsetDp(hoveredIdx, assistants.size, isRtl)
                        Offset(
                            x = originXPx + with(density) { dxDp.dp.toPx() },
                            y = originYPx + with(density) { dyDp.dp.toPx() },
                        )
                    } else {
                        Offset(originXPx, originYPx)
                    }
                    val glidingBubblePos by animateOffsetAsState(
                        targetValue = bubbleTargetOffset,
                        animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium),
                        label = "radial_gliding_bubble_pos",
                    )
                    val glidingBubbleAlpha by animateFloatAsState(
                        targetValue = if (hoveredIdx in assistants.indices) 1f else 0f,
                        animationSpec = tween(durationMillis = 140),
                        label = "radial_gliding_bubble_alpha",
                    )

                    val hoveredAssistant = assistants.getOrNull(hoveredIdx)

                    Box(
                        modifier = Modifier
                            .size(width = popupW, height = popupH)
                            .testTag("send_assistant_fan_popup"),
                    ) {
                        // Circular arc guide track + active ray + gliding selection bubble
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val origin = Offset(originXPx, originYPx)
                            if (assistants.size >= 2) {
                                val firstDeg = assistantFanAngleDeg(0, assistants.size, isRtl)
                                val lastDeg = assistantFanAngleDeg(assistants.lastIndex, assistants.size, isRtl)
                                val startDeg = minOf(firstDeg, lastDeg)
                                val sweepDeg = abs(lastDeg - firstDeg)
                                drawArc(
                                    color = arcTrackColor,
                                    startAngle = startDeg,
                                    sweepAngle = sweepDeg,
                                    useCenter = false,
                                    topLeft = Offset(originXPx - radiusPx, originYPx - radiusPx),
                                    size = androidx.compose.ui.geometry.Size(radiusPx * 2f, radiusPx * 2f),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                                    ),
                                )
                            }
                            // Active guide ray connecting Send button to hovered bubble
                            if (glidingBubbleAlpha > 0.02f) {
                                drawLine(
                                    color = accentColor.copy(alpha = 0.45f * glidingBubbleAlpha),
                                    start = origin,
                                    end = glidingBubblePos,
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                // Liquid glowing highlight halo gliding behind hovered assistant bubble
                                val outerR = 38.dp.toPx()
                                val innerR = 33.dp.toPx()
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.34f * glidingBubbleAlpha),
                                            accentColor.copy(alpha = 0.08f * glidingBubbleAlpha),
                                            Color.Transparent,
                                        ),
                                        center = glidingBubblePos,
                                        radius = outerR * 1.35f,
                                    ),
                                    radius = outerR * 1.35f,
                                    center = glidingBubblePos,
                                )
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.22f * glidingBubbleAlpha),
                                    radius = innerR,
                                    center = glidingBubblePos,
                                )
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.85f * glidingBubbleAlpha),
                                    radius = innerR,
                                    center = glidingBubblePos,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }

                        // Floating hint / active assistant pill centered cleanly above the circular arc
                        CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (hoveredAssistant != null) tokens.accent else tokens.surface.copy(alpha = 0.94f),
                                    border = if (hoveredAssistant != null) {
                                        BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                                    } else {
                                        BorderStroke(1.dp, tokens.border.copy(alpha = 0.85f))
                                    },
                                    shadowElevation = 8.dp,
                                ) {
                                    Text(
                                        text = hoveredAssistant?.let { "إرسال إلى ${it.name}" } ?: "اسحب نحو المساعد ثم ارفع إصبعك",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hoveredAssistant != null) tokens.onAccent else tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        // Assistant avatar bubbles positioned precisely on the circular arc around the Send button
                        assistants.forEachIndexed { idx, assistant ->
                            val isHovered = idx == hoveredIdx
                            val (dxDp, dyDp) = assistantFanOffsetDp(idx, assistants.size, isRtl)
                            val openAnim = remember(assistant.id) { Animatable(0f) }
                            LaunchedEffect(assistant.id) {
                                kotlinx.coroutines.delay(idx * 36L)
                                openAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = 0.62f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                            val openProgress = openAnim.value
                            val bubbleScale by animateFloatAsState(
                                targetValue = if (isHovered) 1.24f else 1f,
                                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                                label = "fan_scale_$idx",
                            )
                            val avatarHalf = (ASSISTANT_AVATAR_SIZE_DP / 2f).dp
                            val centerX = originXFromLeft + (dxDp * openProgress).dp
                            val centerY = originYFromTop + (dyDp * openProgress).dp

                            // Avatar strictly centered at (centerX, centerY)
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                shadowElevation = if (isHovered) 14.dp else 6.dp,
                                modifier = Modifier
                                    .absoluteOffset {
                                        IntOffset(
                                            x = (centerX - avatarHalf).roundToPx(),
                                            y = (centerY - avatarHalf).roundToPx(),
                                        )
                                    }
                                    .size(ASSISTANT_AVATAR_SIZE_DP.dp)
                                    .graphicsLayer {
                                        alpha = openProgress.coerceIn(0f, 1f)
                                        val s = (0.35f + 0.65f * openProgress) * bubbleScale
                                        scaleX = s
                                        scaleY = s
                                    },
                            ) {
                                AssistantAvatar(
                                    assistant = assistant,
                                    size = ASSISTANT_AVATAR_SIZE_DP.dp,
                                    borderWidth = if (isHovered) 3.dp else 2.dp,
                                    borderColor = if (isHovered) tokens.accent else Color.White.copy(alpha = 0.90f),
                                    isActive = isHovered,
                                )
                            }

                            // Compact name pill anchored just below the avatar without shifting avatar center
                            val labelW = 76.dp
                            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .absoluteOffset {
                                            IntOffset(
                                                x = (centerX - labelW / 2f).roundToPx(),
                                                y = (centerY + avatarHalf + 5.dp).roundToPx(),
                                            )
                                        }
                                        .size(width = labelW, height = 22.dp)
                                        .graphicsLayer {
                                            alpha = openProgress.coerceIn(0f, 1f)
                                        },
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isHovered) tokens.accent else tokens.surface.copy(alpha = 0.92f),
                                        border = BorderStroke(
                                            width = 0.75.dp,
                                            color = if (isHovered) Color.White.copy(alpha = 0.6f) else tokens.border.copy(alpha = 0.6f),
                                        ),
                                    ) {
                                        Text(
                                            text = assistant.name.take(10),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isHovered) tokens.onAccent else tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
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



