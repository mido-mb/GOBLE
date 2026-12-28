package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AssistantEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.util.ExportHelper
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.gobleFloating
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// 1. PROJECTS — Workspace Dossiers with Active Context Banner & Accent Spine
// ---------------------------------------------------------------------------
@Composable
fun GobleProjectsScreen(
    projects: List<ProjectEntity>,
    activeProjectId: Long?,
    onSelectProject: (Long?) -> Unit,
    onAddProject: (String, String) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    val activeProject = remember(projects, activeProjectId) { projects.firstOrNull { it.id == activeProjectId } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Active Workspace Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (activeProject != null) tokens.accentSoft else tokens.surfaceAlt,
                border = BorderStroke(
                    1.dp,
                    if (activeProject != null) tokens.accent.copy(alpha = 0.45f) else tokens.border,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .gobleEnter(key = "proj_hero"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeProject != null) tokens.accent else tokens.surface,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (activeProject != null) Icons.Rounded.FolderOpen else Icons.Rounded.Workspaces,
                                    contentDescription = null,
                                    tint = if (activeProject != null) tokens.onAccent else tokens.accent,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeProject != null) "المشروع النشط الآن" else "مساحات العمل والمشاريع",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeProject != null) tokens.accent else tokens.textSecondary,
                            )
                            Text(
                                text = activeProject?.name ?: "${projects.size} ملف مشروع جاهز",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                showCreate = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.goblePressScale(),
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.project_new))
                        }
                        if (activeProject != null) {
                            OutlinedButton(
                                onClick = {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onSelectProject(null)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.goblePressScale(),
                            ) {
                                Text("إلغاء التفعيل")
                            }
                        }
                    }
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                DistinctEmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "لا توجد مشاريع بعد",
                    subtitle = "اجمع تعليماتك وملاحظاتك في ملف مشروع لتوجيه المحادثات بدقة.",
                )
            }
        } else {
            items(projects, key = { it.id }) { project ->
                val active = project.id == activeProjectId
                // Folder Dossier Card with vertical accent spine
                Surface(
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 8.dp),
                    color = tokens.surface,
                    border = BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) tokens.accent else tokens.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp)
                        .animateItem()
                        .goblePressScale()
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 8.dp))
                        .clickable {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            onSelectProject(if (active) null else project.id)
                        },
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Colored spine strip
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .heightIn(min = 86.dp)
                                .background(if (active) tokens.accent else tokens.border),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = if (active) tokens.accent else tokens.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) tokens.accentSoft else tokens.surfaceAlt,
                                ) {
                                    Text(
                                        text = if (active) "نشط" else "تفعيل",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) tokens.accent else tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (project.instructions.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.surfaceAlt,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = project.instructions,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(onClick = { onDeleteProject(project) }) {
                                    Icon(Icons.Rounded.Delete, stringResource(R.string.action_delete), Modifier.size(18.dp), tint = tokens.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(stringResource(R.string.project_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.project_name_hint)) }, singleLine = true)
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(stringResource(R.string.project_instructions_hint)) }, maxLines = 4)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onAddProject(name, instructions)
                        name = ""; instructions = ""
                        showCreate = false
                    }
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

// ---------------------------------------------------------------------------
// 2. ASSISTANTS — 2-Column Persona Studio Cards with Halo Circular Avatars
// ---------------------------------------------------------------------------
private fun assistantIconFor(key: String): ImageVector = when (key) {
    "code" -> Icons.Rounded.Code
    "write" -> Icons.Rounded.Edit
    "art" -> Icons.Rounded.Brush
    "data" -> Icons.Rounded.Insights
    "spark" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.SmartToy
}

@Composable
fun GobleAssistantsScreen(
    assistants: List<AssistantEntity>,
    activeAssistantId: Long?,
    onSelectAssistant: (Long?) -> Unit,
    onAddAssistant: (String, String, String) -> Unit,
    onDeleteAssistant: (AssistantEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("spark") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .gobleEnter(key = "asst_header"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "استوديو المساعدين",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                )
                Text(
                    text = "اختر شخصية مخصصة بأسلوب وتعليمات جاهزة",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        showCreate = true
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.goblePressScale(),
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.assistant_new))
                }
            }
        }

        if (assistants.isEmpty()) {
            item {
                DistinctEmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "لا يوجد مساعدون مخصصون",
                    subtitle = "أنشئ مساعداً للبرمجة أو الكتابة أو التلخيص بنبرة تناسبك تماماً.",
                )
            }
        } else {
            val rows = assistants.chunked(2)
            items(rows.size) { idx ->
                val pair = rows[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { a ->
                        val active = a.id == activeAssistantId
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (active) tokens.accentSoft else tokens.surface,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) tokens.accent else tokens.border),
                            modifier = Modifier
                                .weight(1f)
                                .goblePressScale()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onSelectAssistant(if (active) null else a.id)
                                },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Delete button corner
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(62.dp)
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) tokens.accent else tokens.border,
                                                shape = CircleShape,
                                            )
                                            .padding(5.dp)
                                            .clip(CircleShape)
                                            .background(if (active) tokens.accent else tokens.surfaceAlt),
                                    ) {
                                        Icon(
                                            imageVector = assistantIconFor(a.iconKey),
                                            contentDescription = null,
                                            tint = if (active) tokens.onAccent else tokens.accent,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteAssistant(a) },
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.action_delete), Modifier.size(16.dp), tint = tokens.textSecondary)
                                    }
                                }
                                Text(
                                    text = a.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = a.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.heightIn(min = 34.dp),
                                )
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (active) tokens.accent else tokens.surfaceAlt,
                                ) {
                                    Text(
                                        text = if (active) "مُفعّل ✓" else "تفعيل",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) tokens.onAccent else tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showCreate) {
        val styles = listOf(
            "spark" to "ذكي",
            "code" to "برمجة",
            "write" to "كتابة",
            "art" to "إبداع",
            "data" to "تحليل",
        )
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(stringResource(R.string.assistant_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        styles.forEach { (k, label) ->
                            val selected = iconKey == k
                            Surface(
                                shape = CircleShape,
                                color = if (selected) tokens.accent else tokens.surfaceAlt,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { iconKey = k },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = assistantIconFor(k),
                                        contentDescription = label,
                                        tint = if (selected) tokens.onAccent else tokens.textPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.assistant_name_hint)) }, singleLine = true)
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(stringResource(R.string.assistant_instructions_hint)) }, maxLines = 4)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank() && instructions.isNotBlank()) {
                        onAddAssistant(name, iconKey, instructions)
                        name = ""; instructions = ""
                        showCreate = false
                    }
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

// ---------------------------------------------------------------------------
// 3. MEMORY — Thought Capsule Board / Flowing Tag Cloud
// ---------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GobleMemoryScreen(
    memories: List<MemoryEntity>,
    memoryEnabled: Boolean,
    onAddMemory: (String) -> Unit,
    onUpdateMemory: (MemoryEntity, String) -> Unit,
    onDeleteMemory: (MemoryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    var draft by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<MemoryEntity?>(null) }
    var editDraft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Memory Pulse Header + Integrated Add Pill
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .gobleEnter(key = "mem_header"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = tokens.accentSoft,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Psychology, null, tint = tokens.accent, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column {
                            Text(
                                text = "لوحة الذاكرة",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                            )
                            Text(
                                text = if (memoryEnabled) "مفعّلة • ${memories.size} معلومة محفوظة" else "موقوفة من الإعدادات",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (memoryEnabled) tokens.success else tokens.warning,
                            )
                        }
                    }
                }

                // Rounded composer-like quick add bar
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text(stringResource(R.string.memory_add_hint), maxLines = 1) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    feedback.perform(GobleFeedbackEvent.SEND)
                                    onAddMemory(draft)
                                    draft = ""
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent),
                            modifier = Modifier.goblePressScale(),
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_add))
                        }
                    }
                }
            }
        }

        if (memories.isEmpty()) {
            item {
                DistinctEmptyState(
                    icon = Icons.Rounded.Psychology,
                    title = "ذاكرة فارغة",
                    subtitle = "أضف تفضيلاتك أو أسلوبك المفضل ليظهر هنا كبطاقات تفكير سريعة.",
                )
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.surfaceAlt.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp),
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        memories.forEach { mem ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = tokens.surface,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier
                                    .goblePressScale()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        editing = mem
                                        editDraft = mem.content
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(tokens.accent),
                                    )
                                    Text(
                                        text = mem.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp),
                                    )
                                    IconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.DELETE)
                                            onDeleteMemory(mem)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.action_delete), Modifier.size(16.dp), tint = tokens.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editing != null) {
        val target = editing!!
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.action_edit)) },
            text = { OutlinedTextField(value = editDraft, onValueChange = { editDraft = it }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateMemory(target, editDraft)
                    editing = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

// ---------------------------------------------------------------------------
// 4. SAVED MESSAGES — Editorial Quote Journal with Search & Accent Quote Stripe
// ---------------------------------------------------------------------------
@Composable
fun GobleSavedMessagesScreen(
    savedMessages: List<MessageEntity>,
    onOpenSession: (Long) -> Unit,
    onRemoveSaved: (MessageEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("d MMM", Locale("ar")) }
    val filtered = remember(savedMessages, query) {
        if (query.isBlank()) savedMessages else savedMessages.filter { it.content.contains(query, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .gobleEnter(key = "saved_header"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "دفتر الاقتباسات",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                        Text(
                            text = "الردود التي حفظتها للرجوع إليها",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = tokens.accentSoft,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Bookmark, null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                if (savedMessages.isNotEmpty()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("ابحث داخل المحفوظات…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                DistinctEmptyState(
                    icon = Icons.Rounded.Bookmark,
                    title = if (savedMessages.isEmpty()) "لا توجد محفوظات بعد" else "لا توجد نتائج مطابقة",
                    subtitle = if (savedMessages.isEmpty()) "اضغط على أيقونة الحفظ أسفل أي رد ليظهر هنا كاقتباس منسق." else "جرّب كلمة بحث أخرى.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp)
                        .animateItem()
                        .goblePressScale()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenSession(msg.sessionId) },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Decorative quote mark + accent vertical stripe
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(tokens.accent),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "«",
                                    fontSize = 24.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accent.copy(alpha = 0.7f),
                                )
                                Text(
                                    text = msg.content.removePrefix("[رد تجريبي]").trim(),
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                                    color = tokens.textPrimary,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = dateFmt.format(Date(msg.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.surfaceAlt,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("فتح المحادثة", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(12.dp), tint = tokens.accent)
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { ExportHelper.shareText(context, msg.content) }) {
                                    Icon(Icons.Rounded.Share, stringResource(R.string.action_share), Modifier.size(18.dp), tint = tokens.textSecondary)
                                }
                                IconButton(onClick = { onRemoveSaved(msg) }) {
                                    Icon(Icons.Rounded.BookmarkRemove, stringResource(R.string.action_delete), Modifier.size(18.dp), tint = tokens.error)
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
private fun DistinctEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 700.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = tokens.accentSoft,
                modifier = Modifier
                    .size(56.dp)
                    .gobleFloating(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = tokens.accent, modifier = Modifier.size(26.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
