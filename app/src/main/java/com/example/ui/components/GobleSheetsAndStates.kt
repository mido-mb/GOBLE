package com.example.ui.components

import androidx.compose.ui.draw.alpha

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.domain.model.AVAILABLE_MODEL_OPTIONS
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleFloating
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberLoopsActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsBottomSheet(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onPhoto: () -> Unit,
    onPdf: () -> Unit,
    onTextFile: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = tokens.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = tokens.border) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "إرفاق محتوى",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetGridAction(Icons.Outlined.PhotoCamera, "كاميرا", Modifier.weight(1f)) {
                    onDismiss(); onCamera()
                }
                SheetGridAction(Icons.Outlined.Image, "صورة", Modifier.weight(1f)) {
                    onDismiss(); onPhoto()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetGridAction(Icons.Outlined.PictureAsPdf, "PDF", Modifier.weight(1f)) {
                    onDismiss(); onPdf()
                }
                SheetGridAction(Icons.Outlined.Description, "ملف نصي", Modifier.weight(1f)) {
                    onDismiss(); onTextFile()
                }
            }
        }
    }
}

@Composable
private fun SheetGridAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surfaceAlt,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .heightIn(min = 76.dp)
            .goblePressScale()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectorBottomSheet(
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit,
    activeAssistantName: String? = null,
    activeAssistantEmoji: String? = null,
) {
    val tokens = LocalGobleColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = tokens.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = tokens.border) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "اختر النموذج",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            if (activeAssistantName != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = tokens.accentSoft, border = BorderStroke(1.5.dp, tokens.accent), modifier = Modifier.fillMaxWidth().clickable { onDismiss() }) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = tokens.accentSoft, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(text = activeAssistantEmoji?.takeIf { it.isNotBlank() } ?: activeAssistantName.take(1), style = MaterialTheme.typography.titleMedium) }
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = activeAssistantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.accent)
                            Text(text = "مساعد نشط — اختر نموذجاً للرجوع للوضع العادي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(text = "✓", color = tokens.accent, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            AVAILABLE_MODEL_OPTIONS.forEach { option ->
            val selected = activeAssistantName == null && option.id == selectedModelId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) tokens.accentSoft else tokens.surfaceAlt,
                    border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectModel(option.id)
                                onDismiss()
                            },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.labelAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                            )
                            Text(
                                text = option.descAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private class CenteredBelowAnchorPositionProvider(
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
        val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val x = centeredX.coerceIn(marginPx, maxX)
        val y = (anchorBounds.bottom + gapPx).coerceAtMost(
            (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
        )
        return IntOffset(x, y)
    }
}

/**
 * Floating dropdown menu anchored directly underneath the top bar model pill,
 * styled to match the rounded translucent dark card design with filled check circle,
 * featuring smooth spring entrance, staggered row reveal, and smooth exit animation.
 */
@Composable
fun ModelSelectorDropdown(
    expanded: Boolean,
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit,
    activeAssistantName: String? = null,
) {
    val tokens = LocalGobleColors.current
    val density = LocalDensity.current
    var showPopup by remember { mutableStateOf(expanded) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(expanded) {
        if (expanded) {
            showPopup = true
            anim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else if (showPopup) {
            anim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 175,
                    easing = FastOutLinearInEasing,
                ),
            )
            showPopup = false
        }
    }

    if (!showPopup) return

    val positionProvider = remember(density) {
        CenteredBelowAnchorPositionProvider(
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
        val dropPx = with(density) { 12.dp.toPx() }
        val rowSlidePx = with(density) { 8.dp.toPx() }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tokens.surface.copy(alpha = (if (tokens.isDark) 0.94f else 0.97f) * p.coerceIn(0f, 1f)),
            border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.85f * p.coerceIn(0f, 1f))),
            shadowElevation = (16f * p.coerceIn(0f, 1f)).dp,
            modifier = Modifier
                .width(228.dp)
                .graphicsLayer {
                    val clamped = p.coerceIn(0f, 1.06f)
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.88f + 0.12f * clamped
                    scaleX = s
                    scaleY = s
                    translationY = (1f - clamped) * -dropPx
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .testTag("model_selector_dropdown"),
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (activeAssistantName != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.accentSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = activeAssistantName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accent,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "مساعد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier.size(18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                AVAILABLE_MODEL_OPTIONS.forEachIndexed { idx, option ->
                    val selected = activeAssistantName == null && option.id == selectedModelId
                    val delayStart = idx * 0.10f
                    val itemP = ((p - delayStart) / (1f - delayStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) tokens.surfaceAlt else androidx.compose.ui.graphics.Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .graphicsLayer {
                                alpha = itemP
                                translationY = (1f - itemP) * -rowSlidePx
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectModel(option.id)
                                onDismiss()
                            }
                            .testTag("model_option_${option.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = option.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) tokens.textPrimary else tokens.textPrimary.copy(alpha = 0.90f),
                                    maxLines = 1,
                                )
                                Text(
                                    text = option.descAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) tokens.accent else tokens.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier.size(18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(18.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageOptionsBottomSheet(
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = tokens.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = tokens.border) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetListItem(Icons.Outlined.ContentCopy, "نسخ الرد") { onDismiss(); onCopy() }
            HorizontalDivider(color = tokens.border)
            SheetListItem(Icons.AutoMirrored.Rounded.VolumeUp, "قراءة صوتية") { onDismiss(); onSpeak() }
            HorizontalDivider(color = tokens.border)
            SheetListItem(Icons.Outlined.BookmarkBorder, "حفظ في المفضلة") { onDismiss(); onSave() }
            HorizontalDivider(color = tokens.border)
            SheetListItem(Icons.Outlined.Share, "مشاركة") { onDismiss(); onShare() }
            HorizontalDivider(color = tokens.border)
            SheetListItem(Icons.Outlined.Refresh, "إعادة التوليد") { onDismiss(); onRegenerate() }
        }
    }
}

@Composable
private fun SheetListItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = tokens.textPrimary, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
    }
}

// Reusable Design System States: Empty, Skeleton Loading, Error, Offline

@Composable
fun GobleSkeletonLoadingState(modifier: Modifier = Modifier) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()
    val brush = if (!loopsActive) {
        Brush.linearGradient(listOf(tokens.surfaceAlt, tokens.surfaceAlt))
    } else {
        val t = rememberInfiniteTransition(label = "skeleton_shimmer")
        val shift by t.animateFloat(
            initialValue = -200f,
            targetValue = 700f,
            animationSpec = infiniteRepeatable(
                tween(GobleMotion.SHIMMER_CYCLE_MS, easing = androidx.compose.animation.core.LinearEasing),
                RepeatMode.Restart,
            ),
            label = "skeleton_shift",
        )
        Brush.linearGradient(
            colors = listOf(tokens.surfaceAlt, tokens.border.copy(alpha = 0.8f), tokens.surfaceAlt),
            start = Offset(shift - 180f, 0f),
            end = Offset(shift + 180f, 0f),
        )
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush),
        )
    }
}

@Composable
fun GobleStatusCard(
    title: String,
    subtitle: String,
    isOffline: Boolean = false,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val tint = when {
        isError -> tokens.error
        isOffline -> tokens.warning
        else -> tokens.textSecondary
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, if (isError) tokens.error.copy(alpha = 0.35f) else tokens.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.12f),
                modifier = Modifier
                    .size(44.dp)
                    .then(if (!isError && !isOffline) Modifier.gobleFloating() else Modifier),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
