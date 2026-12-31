package com.example.ui.components

import com.example.extra.OfflineModelManager
import androidx.compose.ui.draw.alpha

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
            val offlineReady = OfflineModelManager.isReady()
            AVAILABLE_MODEL_OPTIONS.forEach { option ->
            val selected = activeAssistantName == null && option.id == selectedModelId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) tokens.accentSoft else tokens.surfaceAlt,
                    border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(if (option.id == "goble-offline" && !offlineReady) 0.45f else 1f)
                            .clickable(enabled = !(option.id == "goble-offline" && !offlineReady)) {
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
                                text = if (option.id == "goble-offline" && !offlineReady) "حمّل النموذج من الأدوات أولاً" else option.descAr,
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
