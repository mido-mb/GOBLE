package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.roundToInt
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
    onSelectStyle: (ResponseStyle) -> Unit = { onCycleStyle() },
    showResponseStyleChip: Boolean = true,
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
    var styleSliderOpen by remember { mutableStateOf(false) }
    LaunchedEffect(showResponseStyleChip) {
        if (!showResponseStyleChip) styleSliderOpen = false
    }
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

            // Response style pill chip — visible before the conversation starts, hides once active
            val activeStyleColor = responseStyleColor(responseStyle)
            val isExtraStyle = responseStyle == ResponseStyle.EXTRA
            val chipBorderColor by animateColorAsState(
                targetValue = if (styleSliderOpen || isExtraStyle) {
                    activeStyleColor.copy(alpha = if (isExtraStyle) 0.90f else 0.72f)
                } else {
                    tokens.border.copy(alpha = 0.72f)
                },
                animationSpec = tween(motion.scaleDuration(220)),
                label = "style_chip_border",
            )
            AnimatedVisibility(
                visible = showResponseStyleChip,
                enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) + expandVertically(),
                exit = fadeOut(tween(motion.scaleDuration(180))) + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isExtraStyle) {
                                activeStyleColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                            } else {
                                tokens.surface.copy(alpha = if (tokens.isDark) 0.78f else 0.90f)
                            },
                            border = BorderStroke(if (isExtraStyle || styleSliderOpen) 1.25.dp else 1.dp, chipBorderColor),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .goblePressScale()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    styleSliderOpen = !styleSliderOpen
                                }
                                .testTag("composer_response_style_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isExtraStyle) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFF6A00),
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(activeStyleColor),
                                    )
                                }
                                Text(
                                    text = "أسلوب الرد: ${responseStyle.labelEn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isExtraStyle) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isExtraStyle) {
                                        if (tokens.isDark) Color(0xFFFFB27A) else Color(0xFFD62800)
                                    } else {
                                        tokens.textPrimary
                                    },
                                    maxLines = 1,
                                )
                            }
                        }

                        ResponseStyleSliderPopup(
                            expanded = styleSliderOpen,
                            selectedStyle = responseStyle,
                            onSelectStyle = onSelectStyle,
                            onDismiss = { styleSliderOpen = false },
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

private fun responseStyleColor(style: ResponseStyle): Color = when (style) {
    ResponseStyle.CONCISE -> Color(0xFF3B82F6)   // Blue (Low)
    ResponseStyle.BALANCED -> Color(0xFF22C55E)  // Green (Medium)
    ResponseStyle.DETAILED -> Color(0xFFEAB308)  // Yellow (High)
    ResponseStyle.ULTRA -> Color(0xFFD91E63)     // Red-Violet (Ultra)
    ResponseStyle.EXTRA -> Color(0xFFFF2400)     // Blazing Fire Red (Extra)
}

private class StyleSliderPopupPositionProvider(
    private val gapPx: Int,
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val rawX = if (layoutDirection == LayoutDirection.Rtl) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val x = rawX.coerceIn(marginPx, maxX)
        val yAbove = anchorBounds.top - popupContentSize.height - gapPx
        val y = if (yAbove >= marginPx) {
            yAbove
        } else {
            (anchorBounds.bottom + gapPx).coerceAtMost(
                (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
            )
        }
        return IntOffset(x, y)
    }
}

private data class FlameEmber(
    val xFrac: Float,
    val speed: Float,
    val phase: Float,
    val radiusDp: Float,
    val swayAmpDp: Float,
    val trailFactor: Float,
    val driftX: Float,
)

private data class FlamePlumeSpec(
    val xFrac: Float,
    val heightDp: Float,
    val baseWidthDp: Float,
    val freqMul: Float,
    val phaseOffset: Float,
    val leanBias: Float,
)

private val EXTRA_FLAME_PLUMES = listOf(
    FlamePlumeSpec(0.04f, 24f, 22f, 1.5f, 0.3f, 0.14f),
    FlamePlumeSpec(0.11f, 32f, 26f, 1.3f, 1.4f, 0.08f),
    FlamePlumeSpec(0.18f, 36f, 28f, 1.6f, 2.7f, -0.06f),
    FlamePlumeSpec(0.25f, 30f, 24f, 1.9f, 0.8f, 0.10f),
    FlamePlumeSpec(0.32f, 40f, 30f, 1.4f, 3.5f, -0.08f),
    FlamePlumeSpec(0.40f, 36f, 28f, 1.7f, 1.9f, 0.07f),
    FlamePlumeSpec(0.48f, 44f, 32f, 1.2f, 4.4f, -0.05f),
    FlamePlumeSpec(0.56f, 38f, 28f, 1.8f, 0.6f, 0.11f),
    FlamePlumeSpec(0.64f, 42f, 30f, 1.5f, 2.2f, -0.09f),
    FlamePlumeSpec(0.72f, 35f, 28f, 2.0f, 5.1f, 0.06f),
    FlamePlumeSpec(0.79f, 46f, 32f, 1.3f, 1.2f, -0.07f),
    FlamePlumeSpec(0.86f, 42f, 30f, 1.6f, 3.8f, 0.09f),
    FlamePlumeSpec(0.92f, 36f, 26f, 1.4f, 2.9f, -0.10f),
    FlamePlumeSpec(0.97f, 26f, 22f, 1.8f, 4.7f, -0.14f),
)

private val EXTRA_FLAME_EMBERS = listOf(
    FlameEmber(0.05f, 1.05f, 0.08f, 1.3f, 4.5f, 2.0f, 2f),
    FlameEmber(0.11f, 1.28f, 0.42f, 1.5f, 5.2f, 2.3f, -2f),
    FlameEmber(0.16f, 0.96f, 0.74f, 1.2f, 4.8f, 2.1f, 3f),
    FlameEmber(0.22f, 1.40f, 0.19f, 1.7f, 6.0f, 2.6f, -3f),
    FlameEmber(0.28f, 1.12f, 0.61f, 1.3f, 5.4f, 2.2f, 2f),
    FlameEmber(0.34f, 1.50f, 0.35f, 1.5f, 6.4f, 2.9f, -2f),
    FlameEmber(0.39f, 1.02f, 0.88f, 1.8f, 4.6f, 2.3f, 3f),
    FlameEmber(0.45f, 1.34f, 0.12f, 1.2f, 5.8f, 2.5f, -3f),
    FlameEmber(0.50f, 1.18f, 0.53f, 1.9f, 5.0f, 2.4f, 2f),
    FlameEmber(0.55f, 1.46f, 0.79f, 1.4f, 6.6f, 3.0f, -4f),
    FlameEmber(0.61f, 1.08f, 0.27f, 1.6f, 5.2f, 2.2f, 3f),
    FlameEmber(0.66f, 1.38f, 0.66f, 1.1f, 6.1f, 2.7f, -2f),
    FlameEmber(0.71f, 1.15f, 0.04f, 1.8f, 4.9f, 2.4f, 4f),
    FlameEmber(0.76f, 1.52f, 0.49f, 1.3f, 6.8f, 3.1f, -3f),
    FlameEmber(0.81f, 1.04f, 0.91f, 1.7f, 5.3f, 2.3f, 2f),
    FlameEmber(0.86f, 1.32f, 0.31f, 1.4f, 6.2f, 2.8f, -4f),
    FlameEmber(0.90f, 1.22f, 0.69f, 1.6f, 5.6f, 2.5f, 3f),
    FlameEmber(0.94f, 1.44f, 0.16f, 1.2f, 5.9f, 2.9f, -2f),
    FlameEmber(0.97f, 1.10f, 0.57f, 1.4f, 4.4f, 2.1f, -3f),
    FlameEmber(0.26f, 0.92f, 0.83f, 1.5f, 4.5f, 2.0f, 1f),
    FlameEmber(0.47f, 1.60f, 0.41f, 1.0f, 6.3f, 3.0f, -2f),
    FlameEmber(0.68f, 1.66f, 0.11f, 1.1f, 6.7f, 3.2f, 2f),
    FlameEmber(0.84f, 1.58f, 0.62f, 1.0f, 6.0f, 3.0f, -3f),
    FlameEmber(0.14f, 1.36f, 0.95f, 1.1f, 5.5f, 2.6f, 2f),
)

private fun buildOrganicFlamePath(
    cx: Float,
    baseY: Float,
    height: Float,
    halfWidth: Float,
    sway1: Float,
    sway2: Float,
    pinch: Float,
    lean: Float,
    outPath: Path,
) {
    val tipX = cx + sway1 * 0.95f + sway2 * 0.55f + lean * height * 0.26f
    val tipY = baseY - height
    val waistY = baseY - height * 0.46f
    val waistHalfW = halfWidth * (0.42f + 0.14f * pinch)
    val shoulderY = baseY - height * 0.20f

    outPath.reset()
    outPath.moveTo(cx - halfWidth, baseY)
    // Left billowing belly curling inward into a swirling waist
    outPath.cubicTo(
        cx - halfWidth * 1.18f + sway2 * 0.12f,
        shoulderY + height * 0.08f,
        cx - waistHalfW * 1.10f + sway1 * 0.32f,
        waistY + height * 0.16f,
        cx - waistHalfW * 0.68f + sway1 * 0.55f + lean * height * 0.08f,
        waistY,
    )
    // Left upper flame licking organically up to the darting tip
    outPath.cubicTo(
        cx - waistHalfW * 0.20f + sway1 * 0.72f + sway2 * 0.20f,
        baseY - height * 0.74f,
        tipX - halfWidth * 0.18f - sway2 * 0.28f,
        baseY - height * 0.88f,
        tipX,
        tipY,
    )
    // Right upper flame curling smoothly down into the right waist
    outPath.cubicTo(
        tipX + halfWidth * 0.22f + sway2 * 0.32f,
        baseY - height * 0.85f,
        cx + waistHalfW * 0.55f + sway1 * 0.66f - sway2 * 0.18f,
        baseY - height * 0.68f,
        cx + waistHalfW * 0.78f + sway1 * 0.48f + lean * height * 0.09f,
        waistY,
    )
    // Right billowing belly sweeping wide down into the base
    outPath.cubicTo(
        cx + waistHalfW * 1.16f + sway1 * 0.26f,
        waistY + height * 0.17f,
        cx + halfWidth * 1.16f - sway2 * 0.10f,
        shoulderY + height * 0.06f,
        cx + halfWidth,
        baseY,
    )
    outPath.close()
}

/**
 * Floating ChatGPT-style 5-level response effort slider popup:
 * Low (Blue) -> Medium (Green) -> High (Yellow) -> Ultra (Red-Violet) -> Extra (Blazing Fire).
 */
@Composable
private fun ResponseStyleSliderPopup(
    expanded: Boolean,
    selectedStyle: ResponseStyle,
    onSelectStyle: (ResponseStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val density = LocalDensity.current

    var showPopup by remember { mutableStateOf(expanded) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(expanded) {
        if (expanded) {
            showPopup = true
            anim.animateTo(
                targetValue = 1f,
                animationSpec = if (motion.isNone) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow)
                },
            )
        } else if (showPopup) {
            anim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = motion.scaleDuration(160),
                    easing = FastOutLinearInEasing,
                ),
            )
            showPopup = false
        }
    }

    if (!showPopup) return

    val positionProvider = remember(density) {
        StyleSliderPopupPositionProvider(
            gapPx = with(density) { 10.dp.roundToPx() },
            marginPx = with(density) { 14.dp.roundToPx() },
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val p = anim.value
        val styles = remember { ResponseStyle.entries }
        val maxIndex = (styles.size - 1).coerceAtLeast(1)
        val selectedIndex = styles.indexOf(selectedStyle).coerceIn(0, maxIndex)
        val isExtra = selectedStyle == ResponseStyle.EXTRA

        var isDragging by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat() / maxIndex) }

        val targetFraction = if (isDragging) dragFraction else selectedIndex.toFloat() / maxIndex
        val animatedFraction by animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = when {
                isDragging || motion.isNone -> tween(0)
                selectedIndex >= 2 -> spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                else -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            },
            label = "style_slider_fraction",
        )

        val activeColor by animateColorAsState(
            targetValue = responseStyleColor(selectedStyle),
            animationSpec = tween(220),
            label = "style_slider_active_color",
        )

        // Fire awakens progressively while pulling hard toward Extra, then erupts at Extra
        val dragFirePreGlow = if (isDragging && !isExtra) {
            ((dragFraction - 0.64f) / 0.28f).coerceIn(0f, 0.58f)
        } else {
            0f
        }
        val fireAlpha by animateFloatAsState(
            targetValue = if (isExtra) 1f else dragFirePreGlow,
            animationSpec = tween(if (isDragging) 90 else 280, easing = FastOutSlowInEasing),
            label = "style_slider_fire_alpha",
        )

        val infinite = rememberInfiniteTransition(label = "style_fire_loop")
        // Long cycle so harmonics feel truly organic and never noticeably loop
        val fireTime by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "fire_time",
        )
        val firePhase = (fireTime * 2.5f) % 1f
        val firePulse by infinite.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "fire_pulse",
        )
        val flameWorkPath = remember { Path() }

        val currentOnSelect by rememberUpdatedState(onSelectStyle)
        val currentSelectedIndex by rememberUpdatedState(selectedIndex)
        val liftPx = with(density) { 12.dp.toPx() }

        val borderBrush = if (fireAlpha > 0.02f) {
            val shift = firePhase * 2f * PI.toFloat()
            val c1 = Color(0xFFD32F2F).copy(alpha = (0.65f + 0.35f * sin(shift)).coerceIn(0f, 1f) * fireAlpha + (1f - fireAlpha) * 0.85f)
            val c2 = Color(0xFFF4511E).copy(alpha = (0.70f + 0.30f * cos(shift)).coerceIn(0f, 1f) * fireAlpha + (1f - fireAlpha) * 0.85f)
            val c3 = Color(0xFFFF5722).copy(alpha = (0.65f + 0.35f * sin(shift + 1.8f)).coerceIn(0f, 1f) * fireAlpha + (1f - fireAlpha) * 0.85f)
            Brush.linearGradient(listOf(c1, c2, c3, c1))
        } else {
            Brush.linearGradient(
                listOf(
                    tokens.border.copy(alpha = 0.88f),
                    tokens.border.copy(alpha = 0.88f),
                ),
            )
        }

        Box(
            modifier = Modifier
                .graphicsLayer {
                    val clamped = p.coerceIn(0f, 1.06f)
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.88f + 0.12f * clamped
                    scaleX = s
                    scaleY = s
                    translationY = (1f - clamped) * liftPx
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .testTag("response_style_slider_popup"),
        ) {
            // Outer deep ember glow aura when Extra is active (no yellow haze)
            if (fireAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .graphicsLayer {
                            alpha = fireAlpha * 0.42f * firePulse.coerceIn(0.85f, 1.15f)
                            scaleX = 1.015f
                            scaleY = 1.05f
                        }
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFB71C1C).copy(alpha = 0.58f),
                                    Color(0xFFE64A19).copy(alpha = 0.72f),
                                    Color(0xFFD84315).copy(alpha = 0.62f),
                                ),
                            ),
                        ),
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = tokens.surface.copy(alpha = if (tokens.isDark) 0.95f else 0.98f),
                border = BorderStroke(if (isExtra) 1.6.dp else 1.dp, borderBrush),
                shadowElevation = if (isExtra) 22.dp else 16.dp,
                modifier = Modifier.width(308.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Header row: active level title + fiery badge when Extra
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Response effort",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = activeColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = activeColor.copy(alpha = if (isExtra) 0.85f else 0.45f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isExtra) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color(0xFFFF6A00),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .graphicsLayer {
                                                    val s = 0.92f + 0.16f * (firePulse - 0.85f) / 0.30f
                                                    scaleX = s
                                                    scaleY = s
                                                },
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(activeColor),
                                        )
                                    }
                                    Text(
                                        text = selectedStyle.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExtra) {
                                            if (tokens.isDark) Color(0xFFFFC16B) else Color(0xFFD62800)
                                        } else {
                                            activeColor
                                        },
                                    )
                                }
                            }
                        }

                        // Interactive slider track with realistic multi-layered combustion fire on Extra
                        var trackWidthPx by remember { mutableFloatStateOf(1f) }
                        val thumbRadiusDp = 13.dp
                        val trackHeightDp = 16.dp
                        val sliderAreaHeightDp = 72.dp
                        val trackCenterFrac = 0.74f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(sliderAreaHeightDp)
                                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                                .pointerInput(styles) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val pad = with(density) { thumbRadiusDp.toPx() }
                                        val grabThreshold = with(density) { 28.dp.toPx() }
                                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                        val currentThumbFrac = currentSelectedIndex.toFloat() / maxIndex
                                        val thumbCenterX = pad + usable * currentThumbFrac
                                        var prevX = down.position.x
                                        var lastTensionTickFrac = currentThumbFrac

                                        fun commitFraction(frac: Float) {
                                            dragFraction = frac
                                            val idx = (frac * maxIndex).roundToInt().coerceIn(0, maxIndex)
                                            if (idx != currentSelectedIndex) {
                                                val eventType = if (idx >= maxIndex - 1 && idx > currentSelectedIndex) {
                                                    GobleFeedbackEvent.LONG_PRESS
                                                } else {
                                                    GobleFeedbackEvent.TAP
                                                }
                                                feedback.perform(eventType)
                                                currentOnSelect(styles[idx])
                                            }
                                        }

                                        isDragging = true
                                        down.consume()

                                        // Near the thumb: drag smoothly with heavy progressive resistance right away.
                                        // Far from the thumb: tap-to-jump directly, then apply resistance on further drag.
                                        if (abs(down.position.x - thumbCenterX) <= grabThreshold) {
                                            dragFraction = currentThumbFrac
                                        } else {
                                            val tapFrac = ((down.position.x - pad) / usable).coerceIn(0f, 1f)
                                            lastTensionTickFrac = tapFrac
                                            commitFraction(tapFrac)
                                        }

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            change.consume()
                                            val dx = change.position.x - prevX
                                            prevX = change.position.x
                                            if (dx == 0f) continue

                                            // Gentle progressive magnetic drag resistance approaching Ultra & Extra
                                            val resistance = if (dx > 0f) {
                                                when {
                                                    dragFraction < 0.25f -> 1.00f  // Low -> Medium: effortless
                                                    dragFraction < 0.50f -> 0.90f  // Medium -> High: light weight
                                                    dragFraction < 0.75f -> 0.68f  // High -> Ultra: moderate resistance
                                                    else -> 0.48f                  // Ultra -> Extra: smooth firm pull
                                                }
                                            } else {
                                                0.96f // Pulling back down stays smooth and responsive
                                            }

                                            val nextFrac = (dragFraction + (dx / usable) * resistance).coerceIn(0f, 1f)
                                            if (dx > 0f && nextFrac > 0.54f && abs(nextFrac - lastTensionTickFrac) >= 0.065f) {
                                                lastTensionTickFrac = nextFrac
                                                feedback.perform(GobleFeedbackEvent.TAP)
                                            }
                                            commitFraction(nextFrac)
                                        }
                                        isDragging = false
                                    }
                                }
                                .testTag("response_style_slider_track"),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val padPx = thumbRadiusDp.toPx()
                                val trackH = trackHeightDp.toPx()
                                val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
                                val trackCenterY = size.height * trackCenterFrac
                                val trackTop = trackCenterY - trackH / 2f
                                val thumbX = padPx + usableW * animatedFraction.coerceIn(0f, 1f)
                                val corner = CornerRadius(trackH / 2f, trackH / 2f)
                                val tRad = fireTime * 2f * PI.toFloat()
                                val fireBlend = if (tokens.isDark) BlendMode.Plus else BlendMode.SrcOver
                                val organicFlicker = (
                                    0.50f * sin(tRad * 5f) +
                                        0.30f * sin(tRad * 9f + 1.4f) +
                                        0.20f * cos(tRad * 13f + 0.7f)
                                    ) * 0.5f + 0.5f

                                // Inactive base track
                                drawRoundRect(
                                    color = if (tokens.isDark) {
                                        Color.White.copy(alpha = 0.13f)
                                    } else {
                                        Color.Black.copy(alpha = 0.10f)
                                    },
                                    topLeft = Offset(padPx - 6.dp.toPx(), trackTop),
                                    size = Size(usableW + 12.dp.toPx(), trackH),
                                    cornerRadius = corner,
                                )

                                // Warm cozy hearth firelight glow spanning the entire track
                                if (fireAlpha > 0.02f) {
                                    val glowCenterX = padPx + usableW * 0.50f
                                    drawOval(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFF5722).copy(alpha = (0.30f + 0.10f * organicFlicker) * fireAlpha),
                                                Color(0xFFD84315).copy(alpha = (0.24f + 0.08f * organicFlicker) * fireAlpha),
                                                Color(0xFF8E1B08).copy(alpha = 0.10f * fireAlpha),
                                                Color.Transparent,
                                            ),
                                            center = Offset(glowCenterX, trackTop - 6.dp.toPx()),
                                            radius = usableW * 0.62f,
                                        ),
                                        topLeft = Offset(padPx - 14.dp.toPx(), trackTop - 52.dp.toPx()),
                                        size = Size(usableW + 28.dp.toPx(), 84.dp.toPx()),
                                        blendMode = fireBlend,
                                    )

                                    // Warm rising heat haze & soft hearth wisps across the whole track
                                    for (s in 0 until 7) {
                                        val life = (fireTime * (0.65f + s * 0.09f) + s * 0.15f) % 1f
                                        val sx = padPx + usableW * (0.08f + s * 0.14f) + sin(tRad * 2f + s * 1.9f) * 8.dp.toPx()
                                        val sy = trackTop - 18.dp.toPx() - life * 38.dp.toPx()
                                        val sAlpha = (1f - life) * (life * 3f).coerceAtMost(1f) * 0.08f * fireAlpha
                                        drawCircle(
                                            color = Color(0xFFFF8A65).copy(alpha = sAlpha),
                                            radius = (12f + life * 16f).dp.toPx(),
                                            center = Offset(sx, sy),
                                        )
                                    }

                                    // Layer 1 (BACK): Wide warm terracotta-amber billowing flames across full track
                                    EXTRA_FLAME_PLUMES.forEach { plume ->
                                        val cx = padPx + usableW * plume.xFrac
                                        val w1 = sin(tRad * 2.5f * plume.freqMul + plume.phaseOffset)
                                        val w2 = cos(tRad * 4.2f * plume.freqMul + plume.phaseOffset * 1.7f)
                                        val hPulse = 0.80f + 0.24f * (0.6f * w1 + 0.4f * w2 + 1f) * 0.5f
                                        val flameH = plume.heightDp.dp.toPx() * hPulse * fireAlpha
                                        val halfW = (plume.baseWidthDp * 0.54f * (0.90f + 0.14f * w2)).dp.toPx()
                                        val sway1 = w1 * 6.5.dp.toPx()
                                        val sway2 = w2 * 4.0.dp.toPx()

                                        buildOrganicFlamePath(
                                            cx = cx,
                                            baseY = trackCenterY + 2.dp.toPx(),
                                            height = flameH,
                                            halfWidth = halfW,
                                            sway1 = sway1,
                                            sway2 = sway2,
                                            pinch = w1 * 0.5f + 0.5f,
                                            lean = plume.leanBias,
                                            outPath = flameWorkPath,
                                        )
                                        drawPath(
                                            path = flameWorkPath,
                                            brush = Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Transparent,
                                                    0.20f to Color(0xFFFF8A65).copy(alpha = (if (tokens.isDark) 0.28f else 0.42f) * fireAlpha),
                                                    0.55f to Color(0xFFF4511E).copy(alpha = (if (tokens.isDark) 0.58f else 0.74f) * fireAlpha),
                                                    0.86f to Color(0xFFD84315).copy(alpha = (if (tokens.isDark) 0.72f else 0.84f) * fireAlpha),
                                                    1.00f to Color(0xFFFF9800).copy(alpha = 0.50f * fireAlpha),
                                                ),
                                                startY = trackCenterY + 2.dp.toPx() - flameH,
                                                endY = trackCenterY + 2.dp.toPx(),
                                            ),
                                            blendMode = if (tokens.isDark) BlendMode.Screen else BlendMode.SrcOver,
                                        )
                                    }
                                }

                                // Active filled track gradient (exact ordered colors)
                                val fillLeft = padPx - 6.dp.toPx()
                                val fillRight = (thumbX + 4.dp.toPx()).coerceAtLeast(fillLeft + trackH)
                                val fillBrush = if (fireAlpha > 0.35f) {
                                    val shift = firePhase * usableW * 0.40f
                                    Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color(0xFF3B82F6),   // Low: Blue
                                            0.22f to Color(0xFF22C55E),   // Medium: Green
                                            0.44f to Color(0xFFEAB308),   // High: Yellow
                                            0.64f to Color(0xFFD91E63),   // Ultra: Red-Violet
                                            0.78f to Color(0xFFD84315),   // Extra: Deep Fire Red
                                            0.90f to Color(0xFFF4511E),   // Rich Ember Orange-Red
                                            1.00f to Color(0xFFFF5722),   // Warm Ember Red-Orange
                                        ),
                                        startX = fillLeft - (shift * 0.12f),
                                        endX = padPx + usableW + (sin(tRad * 3f) * 14.dp.toPx()),
                                    )
                                } else {
                                    val maxIdxColorStops = listOf(
                                        Color(0xFF3B82F6), // Low: Blue
                                        Color(0xFF22C55E), // Medium: Green
                                        Color(0xFFEAB308), // High: Yellow
                                        Color(0xFFD91E63), // Ultra: Red-Violet
                                        Color(0xFFFF2400), // Extra: Fire Red
                                    )
                                    val gradColors = when (selectedIndex) {
                                        0 -> listOf(maxIdxColorStops[0], maxIdxColorStops[0])
                                        1 -> listOf(maxIdxColorStops[0], maxIdxColorStops[1])
                                        2 -> listOf(maxIdxColorStops[0], maxIdxColorStops[1], maxIdxColorStops[2])
                                        3 -> listOf(maxIdxColorStops[0], maxIdxColorStops[1], Color(0xFFA21CAF), maxIdxColorStops[3])
                                        else -> listOf(
                                            maxIdxColorStops[0],
                                            maxIdxColorStops[1],
                                            maxIdxColorStops[2],
                                            maxIdxColorStops[3],
                                            Color(0xFFFF2400),
                                            Color(0xFFFF6A00),
                                        )
                                    }
                                    Brush.horizontalGradient(
                                        colors = gradColors,
                                        startX = fillLeft,
                                        endX = fillRight.coerceAtLeast(fillLeft + 1f),
                                    )
                                }

                                drawRoundRect(
                                    brush = fillBrush,
                                    topLeft = Offset(fillLeft, trackTop),
                                    size = Size((fillRight - fillLeft).coerceAtLeast(trackH), trackH),
                                    cornerRadius = corner,
                                )

                                // Layer 2 (MID) + Layer 3 (CORE) + Detached warm wisps + Golden embers across full track
                                if (fireAlpha > 0.02f) {
                                    // Mid-layer warm honey-amber tongues spanning the full width
                                    EXTRA_FLAME_PLUMES.forEachIndexed { idx, plume ->
                                        val cx = padPx + usableW * plume.xFrac + (if (idx % 2 == 0) -1.5f else 1.5f).dp.toPx()
                                        val w1 = sin(tRad * 3.2f * plume.freqMul + plume.phaseOffset + 0.9f)
                                        val w2 = cos(tRad * 5.0f * plume.freqMul + plume.phaseOffset * 1.3f)
                                        val hPulse = 0.74f + 0.30f * (0.55f * w1 + 0.45f * w2 + 1f) * 0.5f
                                        val flameH = plume.heightDp.dp.toPx() * 0.74f * hPulse * fireAlpha
                                        val halfW = (plume.baseWidthDp * 0.36f * (0.86f + 0.16f * w1)).dp.toPx()

                                        buildOrganicFlamePath(
                                            cx = cx,
                                            baseY = trackTop + 5.dp.toPx(),
                                            height = flameH,
                                            halfWidth = halfW,
                                            sway1 = w1 * 5.2.dp.toPx(),
                                            sway2 = w2 * 3.4.dp.toPx(),
                                            pinch = w2 * 0.5f + 0.5f,
                                            lean = plume.leanBias * -0.75f,
                                            outPath = flameWorkPath,
                                        )
                                        drawPath(
                                            path = flameWorkPath,
                                            brush = Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Transparent,
                                                    0.22f to Color(0xFFFF7043).copy(alpha = (if (tokens.isDark) 0.34f else 0.50f) * fireAlpha),
                                                    0.56f to Color(0xFFF4511E).copy(alpha = (if (tokens.isDark) 0.68f else 0.82f) * fireAlpha),
                                                    0.88f to Color(0xFFD84315).copy(alpha = (if (tokens.isDark) 0.76f else 0.88f) * fireAlpha),
                                                    1.00f to Color(0xFFFF5722).copy(alpha = 0.48f * fireAlpha),
                                                ),
                                                startY = trackTop + 5.dp.toPx() - flameH,
                                                endY = trackTop + 5.dp.toPx(),
                                            ),
                                            blendMode = fireBlend,
                                        )

                                        // Soft warm ember inner core along the entire burning track (no yellow cast)
                                        val coreH = flameH * (0.46f + 0.08f * sin(tRad * 6f + idx))
                                        val coreHalfW = halfW * 0.60f
                                        buildOrganicFlamePath(
                                            cx = cx,
                                            baseY = trackTop + 6.dp.toPx(),
                                            height = coreH,
                                            halfWidth = coreHalfW,
                                            sway1 = w2 * 2.8.dp.toPx(),
                                            sway2 = w1 * 1.8.dp.toPx(),
                                            pinch = w1 * 0.5f + 0.5f,
                                            lean = plume.leanBias * 0.35f,
                                            outPath = flameWorkPath,
                                        )
                                        drawPath(
                                            path = flameWorkPath,
                                            brush = Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Transparent,
                                                    0.30f to Color(0xFFFF8A65).copy(alpha = (if (tokens.isDark) 0.46f else 0.66f) * fireAlpha),
                                                    0.78f to Color(0xFFFFAB91).copy(alpha = (if (tokens.isDark) 0.74f else 0.82f) * fireAlpha),
                                                    1.00f to Color(0xFFFFE0D6).copy(alpha = (if (tokens.isDark) 0.60f else 0.52f) * fireAlpha),
                                                ),
                                                startY = trackTop + 6.dp.toPx() - coreH,
                                                endY = trackTop + 6.dp.toPx(),
                                            ),
                                            blendMode = fireBlend,
                                        )
                                    }

                                    // Detached pinched-off warm flame wisps rising gently along the whole track
                                    for (i in 0 until 9) {
                                        val life = (fireTime * (1.15f + (i % 3) * 0.30f) + i * 0.115f) % 1f
                                        val wx = padPx + usableW * (0.07f + i * 0.107f) +
                                            sin(tRad * 2.8f + i * 2.1f + life * 4f) * 6.dp.toPx()
                                        val wy = trackTop - 16.dp.toPx() - life * 34.dp.toPx()
                                        val wScale = (1f - life * 0.72f).coerceAtLeast(0.16f)
                                        val wAlpha = (1f - life) * (life * 4f).coerceAtMost(1f) * fireAlpha
                                        buildOrganicFlamePath(
                                            cx = wx,
                                            baseY = wy + 6.dp.toPx() * wScale,
                                            height = 14.dp.toPx() * wScale,
                                            halfWidth = 4.2.dp.toPx() * wScale,
                                            sway1 = sin(tRad * 4.5f + i) * 3.dp.toPx(),
                                            sway2 = cos(tRad * 6.5f + i) * 1.8.dp.toPx(),
                                            pinch = 0.5f,
                                            lean = if (i % 2 == 0) 0.28f else -0.28f,
                                            outPath = flameWorkPath,
                                        )
                                        drawPath(
                                            path = flameWorkPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFFFF8A65).copy(alpha = 0.78f * wAlpha),
                                                    Color(0xFFE64A19).copy(alpha = 0.60f * wAlpha),
                                                    Color.Transparent,
                                                ),
                                                startY = wy - 8.dp.toPx() * wScale,
                                                endY = wy + 6.dp.toPx() * wScale,
                                            ),
                                            blendMode = fireBlend,
                                        )
                                    }

                                    // Warm red-orange glowing embers drifting across the entire bar
                                    EXTRA_FLAME_EMBERS.forEach { ember ->
                                        val life = (fireTime * ember.speed * 1.4f + ember.phase) % 1f
                                        val risePx = life * 50.dp.toPx()
                                        val swayPx = sin((life * 3f * PI.toFloat()) + ember.phase * 10f) * ember.swayAmpDp.dp.toPx()
                                        val ex = padPx + usableW * ember.xFrac + swayPx + life * ember.driftX.dp.toPx()
                                        val ey = trackTop - risePx
                                        val emberAlpha = ((1f - life) * (life * 5f).coerceAtMost(1f)).coerceIn(0f, 1f) * fireAlpha
                                        val emberColor = when {
                                            life < 0.28f -> Color(0xFFFFCCBC)
                                            life < 0.58f -> Color(0xFFFF7043)
                                            life < 0.82f -> Color(0xFFE64A19)
                                            else -> Color(0xFFB71C1C)
                                        }
                                        val radPx = ember.radiusDp.dp.toPx() * (1f - life * 0.48f)

                                        drawCircle(
                                            color = emberColor.copy(alpha = emberAlpha * 0.42f),
                                            radius = radPx * 2.6f,
                                            center = Offset(ex, ey),
                                            blendMode = fireBlend,
                                        )
                                        drawLine(
                                            color = emberColor.copy(alpha = emberAlpha * 0.55f),
                                            start = Offset(ex, ey),
                                            end = Offset(ex - ember.driftX.dp.toPx() * 0.20f, ey + radPx * ember.trailFactor * 1.5f),
                                            strokeWidth = (radPx * 1.15f).coerceAtLeast(1f),
                                            cap = StrokeCap.Round,
                                            blendMode = fireBlend,
                                        )
                                        drawCircle(
                                            color = if (life < 0.40f) Color(0xFFFFE0D6).copy(alpha = emberAlpha) else emberColor.copy(alpha = emberAlpha),
                                            radius = radPx,
                                            center = Offset(ex, ey),
                                        )
                                    }

                                    // Warm ember rim sheen across the entire burning top edge (no yellow)
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFFD84315).copy(alpha = 0.52f * fireAlpha),
                                                Color(0xFFFF7043).copy(alpha = (0.68f + 0.22f * organicFlicker) * fireAlpha),
                                                Color(0xFFFF8A65).copy(alpha = (0.62f + 0.20f * organicFlicker) * fireAlpha),
                                                Color(0xFFFF7043).copy(alpha = (0.68f + 0.22f * organicFlicker) * fireAlpha),
                                                Color(0xFFD84315).copy(alpha = 0.52f * fireAlpha),
                                            ),
                                            startX = padPx - 2.dp.toPx(),
                                            endX = padPx + usableW + 2.dp.toPx(),
                                        ),
                                        start = Offset(padPx - 2.dp.toPx(), trackTop + 1.5.dp.toPx()),
                                        end = Offset(padPx + usableW + 2.dp.toPx(), trackTop + 1.5.dp.toPx()),
                                        strokeWidth = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        blendMode = fireBlend,
                                    )
                                }

                                // 5 evenly spaced stop dots
                                for (i in 0..maxIndex) {
                                    val dotX = padPx + usableW * (i.toFloat() / maxIndex)
                                    val passed = i <= selectedIndex
                                    drawCircle(
                                        color = if (passed) {
                                            Color.White.copy(alpha = 0.85f)
                                        } else {
                                            if (tokens.isDark) Color.White.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.25f)
                                        },
                                        radius = 2.6.dp.toPx(),
                                        center = Offset(dotX, trackCenterY),
                                    )
                                }

                                // Realistic heat-shimmer firelight halo behind thumb on Extra
                                if (fireAlpha > 0.02f) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFF7043).copy(alpha = (0.62f + 0.18f * organicFlicker) * fireAlpha),
                                                Color(0xFFE64A19).copy(alpha = (0.44f + 0.14f * organicFlicker) * fireAlpha),
                                                Color(0xFFB71C1C).copy(alpha = 0.22f * fireAlpha),
                                                Color.Transparent,
                                            ),
                                            center = Offset(thumbX, trackCenterY),
                                            radius = (thumbRadiusDp.toPx() + 18.dp.toPx()) * (0.94f + 0.12f * organicFlicker),
                                        ),
                                        radius = (thumbRadiusDp.toPx() + 18.dp.toPx()) * (0.94f + 0.12f * organicFlicker),
                                        center = Offset(thumbX, trackCenterY),
                                        blendMode = fireBlend,
                                    )
                                } else {
                                    drawCircle(
                                        color = activeColor.copy(alpha = 0.24f),
                                        radius = thumbRadiusDp.toPx() + 5.dp.toPx(),
                                        center = Offset(thumbX, trackCenterY),
                                    )
                                }
                            }

                            // Circular thumb with white rim (or animated flame icon on Extra)
                            val thumbSizeDp = thumbRadiusDp * 2f
                            val trackCenterYDp = sliderAreaHeightDp * trackCenterFrac
                            val padPx = with(density) { thumbRadiusDp.toPx() }
                            val usableW = (trackWidthPx - padPx * 2f).coerceAtLeast(1f)
                            val thumbCenterXPx = padPx + usableW * animatedFraction.coerceIn(0f, 1f)
                            val thumbScale by animateFloatAsState(
                                targetValue = when {
                                    isDragging && dragFraction > 0.72f -> 1.22f
                                    isDragging -> 1.15f
                                    isExtra -> 1.08f
                                    else -> 1.0f
                                },
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                label = "style_thumb_scale",
                            )
                            val tensionAmount = if (isDragging && dragFraction > 0.56f && !isExtra) {
                                ((dragFraction - 0.56f) / 0.30f).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val tremorPx = with(density) {
                                (sin(fireTime * 2f * PI.toFloat() * 34f) * 1.15f * tensionAmount).dp.toPx()
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isExtra) Color(0xFFD84315) else Color.White,
                                border = BorderStroke(
                                    width = if (isExtra) 2.5.dp else 3.dp,
                                    color = if (isExtra) Color(0xFFFF7043) else activeColor,
                                ),
                                shadowElevation = if (isExtra) 10.dp else 5.dp,
                                modifier = Modifier
                                    .absoluteOffset {
                                        IntOffset(
                                            x = (thumbCenterXPx + tremorPx - thumbRadiusDp.toPx()).roundToInt(),
                                            y = (trackCenterYDp.toPx() - thumbRadiusDp.toPx()).roundToInt(),
                                        )
                                    }
                                    .size(thumbSizeDp)
                                    .graphicsLayer {
                                        scaleX = thumbScale
                                        scaleY = thumbScale
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isExtra) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color(0xFFFFF8E1),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer {
                                                    val wobble = sin(firePhase * 4f * PI.toFloat())
                                                    rotationZ = wobble * 6f
                                                },
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(activeColor),
                                        )
                                    }
                                }
                            }
                        }

                        // 5 tappable English labels underneath the track
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            styles.forEach { style ->
                                val isSelected = style == selectedStyle
                                val labelColor = responseStyleColor(style)
                                val extraStyle = style == ResponseStyle.EXTRA
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            onSelectStyle(style)
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("response_style_option_${style.labelEn.lowercase(Locale.ROOT)}"),
                                ) {
                                    Text(
                                        text = style.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSelected && extraStyle -> if (tokens.isDark) Color(0xFFFFB266) else Color(0xFFD62800)
                                            isSelected -> labelColor
                                            else -> tokens.textSecondary.copy(alpha = 0.78f)
                                        },
                                        maxLines = 1,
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
