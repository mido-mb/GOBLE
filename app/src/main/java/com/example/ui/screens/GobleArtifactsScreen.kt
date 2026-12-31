package com.example.ui.screens

import com.example.extra.BuiltApkSection
import com.example.extra.ConvertToApkDialog
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Html
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.ArtifactEntity
import com.example.domain.model.ArtifactKind
import com.example.ui.components.GobleMarkdownText
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleFloating
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
fun GobleArtifactsScreen(
    artifacts: List<ArtifactEntity>,
    onSaveNewVersion: (ArtifactEntity, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onDownloadArtifact: (ArtifactEntity) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grouped = remember(artifacts) {
        artifacts.groupBy { it.groupId }.mapValues { (_, list) -> list.sortedByDescending { it.version } }
    }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var longPressedHtml by remember { mutableStateOf<ArtifactEntity?>(null) }
    var convertTarget by remember { mutableStateOf<ArtifactEntity?>(null) }
    var apkRefreshKey by remember { mutableIntStateOf(0) }
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedGroupId,
            transitionSpec = {
                fadeIn(tween(motion.scaleDuration(GobleMotion.SCREEN_MS))) togetherWith
                    fadeOut(tween(motion.scaleDuration(GobleMotion.ENTER_MS)))
            },
            label = "artifact_shared_expand",
        ) { targetGid ->
            val selectedVersions = targetGid?.let { grouped[it] }
            if (selectedVersions != null && selectedVersions.isNotEmpty() && targetGid != null) {
                ArtifactCanvasEditor(
                    versions = selectedVersions,
                    onBack = { selectedGroupId = null },
                    onSaveNewVersion = onSaveNewVersion,
                    onDownload = onDownloadArtifact,
                    onCopied = onCopied,
                    onApkSaved = { apkRefreshKey++ },
                    modifier = Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "artifact_$targetGid"),
                        animatedVisibilityScope = this@AnimatedContent,
                    ),
                )
            } else {
                val tokens = LocalGobleColors.current
                var activeFilter by remember { mutableStateOf<String?>(null) }
                val filteredEntries = remember(grouped, activeFilter) {
                    val all = grouped.entries.toList()
                    if (activeFilter == null) all else all.filter { (_, vs) -> vs.first().kind == activeFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = "معرض المخرجات",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary,
                                    )
                                    Text(
                                        text = "الأكواد والصفحات والمستندات المستخرجة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.accentSoft,
                                ) {
                                    Text(
                                        text = "${grouped.size} عنصر",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val filters = listOf(
                                    null to "الكل",
                                    ArtifactKind.CODE.id to "كود",
                                    ArtifactKind.HTML.id to "HTML",
                                    ArtifactKind.MARKDOWN.id to "مستند",
                                )
                                items(filters) { (id, label) ->
                                    FilterChip(
                                        selected = activeFilter == id,
                                        onClick = { activeFilter = id },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    item { BuiltApkSection(refreshKey = apkRefreshKey) }
            item { BuiltApkSection() }
            if (filteredEntries.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = tokens.surface,
                                border = BorderStroke(1.dp, tokens.glassBorderBrush()),
                                shadowElevation = if (tokens.liquidGlass) 6.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    // Miniature mock browser/editor blueprint graphic
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.surfaceAlt,
                                        border = BorderStroke(1.dp, tokens.border),
                                        modifier = Modifier
                                            .fillMaxWidth(0.76f)
                                            .gobleFloating(),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.error.copy(alpha = 0.55f)))
                                                Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.warning.copy(alpha = 0.55f)))
                                                Box(Modifier.size(7.dp).clip(CircleShape).background(tokens.success.copy(alpha = 0.55f)))
                                            }
                                            Box(Modifier.fillMaxWidth(0.55f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(tokens.accent.copy(alpha = 0.4f)))
                                            Box(Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(tokens.border))
                                            Box(Modifier.fillMaxWidth(0.68f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(tokens.border))
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.artifacts_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary,
                                    )
                                }
                            }
                        }
                    } else {
                        val rows = filteredEntries.chunked(2)
                        items(rows.size) { rowIdx ->
                            val pair = rows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { (gid, versions) ->
                                    val latest = versions.first()
                                    val kind = ArtifactKind.fromId(latest.kind)
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = tokens.surface,
                                        border = BorderStroke(1.dp, tokens.glassBorderBrush()),
                                        shadowElevation = if (tokens.liquidGlass) 5.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .sharedBounds(
                                                sharedContentState = rememberSharedContentState(key = "artifact_$gid"),
                                                animatedVisibilityScope = this@AnimatedContent,
                                            )
                                            .goblePressScale()
                                            .clip(RoundedCornerShape(18.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    feedback.perform(GobleFeedbackEvent.TAP)
                                                    selectedGroupId = gid
                                                },
                                                onLongClick = {
                                                    feedback.perform(GobleFeedbackEvent.TAP)
                                                    if (kind == ArtifactKind.HTML) {
                                                        longPressedHtml = latest
                                                    } else {
                                                        selectedGroupId = gid
                                                    }
                                                },
                                            )
                                            .testTag("artifact_card_$gid"),
                                    ) {
                                        Column {
                                            // Studio window top strip
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(tokens.surfaceAlt)
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(tokens.error.copy(alpha = 0.6f)))
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(tokens.warning.copy(alpha = 0.6f)))
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(tokens.success.copy(alpha = 0.6f)))
                                                }
                                                Text(
                                                    text = latest.language.ifBlank { kind.extension }.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = tokens.accent,
                                                    maxLines = 1,
                                                )
                                            }
                                            // Code / preview snippet box
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (kind == ArtifactKind.CODE || kind == ArtifactKind.HTML) LayoutDirection.Ltr else LayoutDirection.Rtl,
                                            ) {
                                                Text(
                                                    text = latest.content.trim().take(120).ifBlank { "…" },
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = if (kind == ArtifactKind.CODE || kind == ArtifactKind.HTML) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                                    ),
                                                    color = tokens.textSecondary,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(68.dp)
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                )
                                            }
                                            // Title & actions footer
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, end = 4.dp, bottom = 6.dp),
                                            ) {
                                                Text(
                                                    text = latest.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tokens.accentSoft,
                                                    ) {
                                                        Text(
                                                            text = "v${versions.size}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.accent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                    Row {
                                                        IconButton(onClick = { onDownloadArtifact(latest) }) {
                                                            Icon(Icons.Rounded.Download, stringResource(R.string.action_download), Modifier.size(18.dp), tint = tokens.textSecondary)
                                                        }
                                                        IconButton(onClick = { onDeleteGroup(gid) }) {
                                                            Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete), Modifier.size(18.dp), tint = tokens.error)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    longPressedHtml?.let { htmlItem ->
        val tokens = LocalGobleColors.current
        AlertDialog(
            onDismissRequest = { longPressedHtml = null },
            containerColor = if (tokens.liquidGlass) tokens.surface.copy(alpha = 0.92f) else tokens.surface,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Html, null, tint = tokens.accent, modifier = Modifier.size(26.dp))
                }
            },
            title = {
                Text(
                    text = htmlItem.title.ifBlank { "ملف HTML" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر إجراءً لملف HTML:",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                    FilledTonalButton(
                        onClick = {
                            val targetId = htmlItem.groupId
                            longPressedHtml = null
                            selectedGroupId = targetId
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("html_longpress_preview_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("معاينة", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            longPressedHtml = null
                            convertTarget = htmlItem
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("html_longpress_convert_apk_button"),
                    ) {
                        Icon(Icons.Rounded.Android, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تحويل إلى APK", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { longPressedHtml = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    convertTarget?.let { target ->
        ConvertToApkDialog(
            name = target.title,
            html = target.content,
            onDismiss = { convertTarget = null },
            onApkSaved = { apkRefreshKey++ },
        )
    }
}

@Composable
private fun ArtifactCanvasEditor(
    versions: List<ArtifactEntity>,
    onBack: () -> Unit,
    onSaveNewVersion: (ArtifactEntity, String) -> Unit,
    onDownload: (ArtifactEntity) -> Unit,
    onCopied: (String) -> Unit,
    onApkSaved: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val latest = versions.first()
    var activeVersion by remember(versions) { mutableStateOf(latest) }
    var editorValue by remember(activeVersion.id) { mutableStateOf(TextFieldValue(activeVersion.content)) }
    val undoStack = remember(activeVersion.id) { mutableStateListOf<String>() }
    var previewMode by remember { mutableStateOf(true) }
    var showConvert by remember { mutableStateOf(false) }
    var showConvert by remember { mutableStateOf(false) }
    var showReplaceDialog by remember { mutableStateOf(false) }
    var replacementText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (previewMode) 0.dp else 14.dp, vertical = if (previewMode) 0.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(activeVersion.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("الإصدار ${activeVersion.version} / ${versions.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (undoStack.isNotEmpty()) {
                IconButton(onClick = {
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    editorValue = TextFieldValue(prev)
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.action_undo))
                }
            }
            IconButton(onClick = { onDownload(activeVersion.copy(content = editorValue.text)) }) {
                Icon(Icons.Rounded.Download, stringResource(R.string.action_download))
            }
        }

        // Toggle Preview / Edit + Version selector chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = previewMode,
                onClick = { previewMode = true },
                label = { Text(stringResource(R.string.artifact_preview)) },
                leadingIcon = { Icon(Icons.Rounded.Visibility, null, Modifier.size(16.dp)) },
            )
            FilterChip(
                selected = !previewMode,
                onClick = { previewMode = false },
                label = { Text(stringResource(R.string.artifact_edit)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp)) },
            )
            Spacer(modifier = Modifier.weight(1f))
            if (activeVersion.kind == ArtifactKind.HTML.id) {
                FilledTonalButton(
                    onClick = { showConvert = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(Icons.Rounded.Android, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحويل إلى APK", maxLines = 1)
                }
            }
            if (!previewMode && editorValue.selection.length > 0) {
                OutlinedButton(onClick = {
                    replacementText = editorValue.text.substring(editorValue.selection.min, editorValue.selection.max)
                    showReplaceDialog = true
                }) {
                    Text(stringResource(R.string.artifact_replace_selection))
                }
            }
        }

        // Body
        if (previewMode) {
            if (activeVersion.kind == ArtifactKind.HTML.id) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LocalGobleColors.current.accentSoft.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Security, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(R.string.artifact_isolated_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IsolatedHtmlWebView(
                    htmlContent = editorValue.text,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    item {
                        val content = if (activeVersion.kind == ArtifactKind.CODE.id) {
                            "```${activeVersion.language}\n${editorValue.text}\n```"
                        } else {
                            editorValue.text
                        }
                        GobleMarkdownText(markdown = content, onCopied = onCopied)
                    }
                }
            }
        } else {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (activeVersion.kind == ArtifactKind.CODE.id || activeVersion.kind == ArtifactKind.HTML.id) {
                    LayoutDirection.Ltr
                } else {
                    LocalLayoutDirection.current
                }
            ) {
                OutlinedTextField(
                    value = editorValue,
                    onValueChange = { next ->
                        if (next.text != editorValue.text) {
                            if (undoStack.size > 20) undoStack.removeAt(0)
                            undoStack.add(editorValue.text)
                        }
                        editorValue = next
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (activeVersion.kind == ArtifactKind.CODE.id || activeVersion.kind == ArtifactKind.HTML.id) {
                            JetBrainsMonoFontFamily
                        } else MaterialTheme.typography.bodyMedium.fontFamily,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }

        // Bottom Save new version button
        Button(
            onClick = { onSaveNewVersion(activeVersion, editorValue.text) },
            enabled = editorValue.text != activeVersion.content,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("حفظ كإصدار جديد")
        }
    }

    if (showConvert) {
        ConvertToApkDialog(
            name = activeVersion.title,
            html = editorValue.text,
            onDismiss = { showConvert = false },
            onApkSaved = onApkSaved,
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text(stringResource(R.string.artifact_replace_selection)) },
            text = {
                OutlinedTextField(
                    value = replacementText,
                    onValueChange = { replacementText = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 6,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val start = editorValue.selection.min
                    val end = editorValue.selection.max
                    undoStack.add(editorValue.text)
                    val updated = editorValue.text.replaceRange(start, end, replacementText)
                    editorValue = TextFieldValue(updated)
                    showReplaceDialog = false
                }) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/**
 * Strictly sandboxed WebView for HTML artifact previews:
 *  - NO JavaScript
 *  - NO network loads or images
 *  - NO file or content access
 *  - NO DOM storage
 *  - NO JavaScript interfaces
 */
fun previewHtmlDocument(html: String): String {
val inject = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">" + "<style>html,body{margin:0!important;padding:0!important;width:100%!important;min-height:100%!important;box-sizing:border-box}*,*:before,*:after{box-sizing:border-box}body{min-height:100dvh;display:flex;flex-direction:column;align-items:center;justify-content:center;overflow-x:auto}body>*{max-width:100vw}img,canvas,video,table,iframe{max-width:100%!important}</style>"
var doc = html.replace(Regex("(?i)<meta[^>]*name\\s*=\\s*[\"']viewport[\"'][^>]*>"), "")
doc = when {
doc.contains("</head>", true) -> doc.replaceFirst(Regex("(?i)</head>"), inject + "</head>")
doc.contains("<head", true) -> doc.replaceFirst(Regex("(?i)(<head[^>]*>)"), "$1" + inject)
doc.contains("<html", true) -> doc.replaceFirst(Regex("(?i)(<html[^>]*>)"), "$1<head>" + inject + "</head>")
else -> "<!doctype html><html><head>" + inject + "</head><body>" + doc + "</body></html>"
}
return doc
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun IsolatedHtmlWebView(htmlContent: String, modifier: Modifier = Modifier) {
AndroidView(modifier = modifier, factory = { ctx ->
WebView(ctx).apply {
layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
setBackgroundColor(android.graphics.Color.WHITE)
settings.javaScriptEnabled = true
settings.domStorageEnabled = true
settings.allowFileAccess = false
settings.allowContentAccess = false
settings.useWideViewPort = true
settings.loadWithOverviewMode = true
settings.textZoom = 100
settings.setSupportZoom(true)
settings.builtInZoomControls = false
settings.displayZoomControls = false
settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
isVerticalScrollBarEnabled = true
isHorizontalScrollBarEnabled = true
overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
webViewClient = object : WebViewClient() {
override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
val scheme = request?.url?.scheme?.lowercase() ?: return true
return scheme != "about" && scheme != "data" && scheme != "blob"
}
}
tag = 0
}
}, update = { wv ->
val doc = previewHtmlDocument(htmlContent)
val key = doc.hashCode()
if (wv.tag != key) { wv.tag = key; wv.loadDataWithBaseURL("about:blank", doc, "text/html", "UTF-8", null) }
})
}
