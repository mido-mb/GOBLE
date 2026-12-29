package com.example.ui.screens
import com.example.extra.OfflineModelCard
import com.example.extra.GoogleAccountCard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ReminderEntity
import com.example.domain.model.ResearchStep
import com.example.domain.model.SpreadsheetAnalysis
import com.example.ui.components.GobleMarkdownText
import com.example.ui.components.GobleVoiceOrb
import com.example.ui.components.VoiceOrbState
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.goblePressScale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GobleToolsScreen(
    reminders: List<ReminderEntity>,
    spreadsheetAnalysis: SpreadsheetAnalysis?,
    researchPlan: List<ResearchStep>,
    researchReport: String,
    isRunningResearch: Boolean,
    isListeningVoice: Boolean,
    isSpeakingVoice: Boolean,
    isThinkingVoice: Boolean = false,
    voiceAmplitude: Float = 0f,
    partialTranscript: String,
    onStartLiveVoice: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onLaunchPrompt: (String) -> Unit,
    onPickSpreadsheet: () -> Unit,
    onAddReminder: (title: String, minutes: Int) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onBuildResearchPlan: (topic: String, maxSteps: Int) -> Unit,
    onApproveResearch: (topic: String) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { OfflineModelCard() }
            item { GoogleAccountCard() }
            item {
            val tokens = LocalGobleColors.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .gobleEnter(key = "tools_header"),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    stringResource(R.string.tools_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                )
                Text(
                    "مركز الأدوات الذكية السريعة",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
        }

        // Featured Hero Banner: Live Voice
        item {
            val tokens = LocalGobleColors.current
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = tokens.accentSoft,
                border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .gobleEnter(key = "tools_voice_hero")
                    .goblePressScale()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { activeTool = "voice" },
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.accent,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = tokens.onAccent, modifier = Modifier.size(28.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            stringResource(R.string.tool_live_voice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                        Text(
                            stringResource(R.string.tool_live_voice_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = tokens.surface,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 2-Column Bento Tile Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoToolTile(
                        icon = Icons.Rounded.School,
                        title = stringResource(R.string.tool_study),
                        subtitle = stringResource(R.string.tool_study_desc),
                        modifier = Modifier.weight(1f),
                    ) { activeTool = "study" }
                    BentoToolTile(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.tool_research),
                        subtitle = stringResource(R.string.tool_research_desc),
                        modifier = Modifier.weight(1f),
                    ) { activeTool = "research" }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoToolTile(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.tool_reminders),
                        subtitle = stringResource(R.string.tool_reminders_desc),
                        badge = if (reminders.isNotEmpty()) "${reminders.size}" else null,
                        modifier = Modifier.weight(1f),
                    ) { activeTool = "reminders" }
                    BentoToolTile(
                        icon = Icons.Rounded.TableChart,
                        title = stringResource(R.string.tool_spreadsheet),
                        subtitle = stringResource(R.string.tool_spreadsheet_desc),
                        modifier = Modifier.weight(1f),
                    ) { activeTool = "sheet" }
                }
                BentoToolWideTile(
                    icon = Icons.Rounded.Translate,
                    title = stringResource(R.string.tool_translate),
                    subtitle = stringResource(R.string.tool_translate_desc),
                ) { activeTool = "translate" }
            }
        }

        // Inline Live Spreadsheet Analysis Card (real calculations + Compose Canvas Bar Chart!)
        if (spreadsheetAnalysis != null) {
            item {
                SpreadsheetReportCard(analysis = spreadsheetAnalysis, onPickAnother = onPickSpreadsheet)
            }
        }
    }

    when (activeTool) {
        "voice" -> {
            AlertDialog(
                onDismissRequest = {
                    onStopLiveVoice()
                    activeTool = null
                },
                title = { Text(stringResource(R.string.tool_live_voice)) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val orbState = when {
                            isListeningVoice -> VoiceOrbState.LISTENING
                            isThinkingVoice -> VoiceOrbState.THINKING
                            isSpeakingVoice -> VoiceOrbState.SPEAKING
                            else -> VoiceOrbState.IDLE
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(136.dp)
                                .goblePressScale()
                                .clip(CircleShape)
                                .clickable {
                                    if (isListeningVoice || isSpeakingVoice) onStopLiveVoice()
                                    else onStartLiveVoice()
                                },
                        ) {
                            GobleVoiceOrb(
                                state = orbState,
                                amplitude = voiceAmplitude,
                                size = 136.dp,
                            )
                            Icon(
                                imageVector = if (isListeningVoice || isSpeakingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.voice_dictate),
                                tint = if (orbState == VoiceOrbState.LISTENING || orbState == VoiceOrbState.SPEAKING) {
                                    LocalGobleColors.current.onAccent
                                } else {
                                    LocalGobleColors.current.accent
                                },
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Text(
                            text = when {
                                isListeningVoice -> partialTranscript.ifBlank { stringResource(R.string.voice_listening) }
                                isThinkingVoice -> "يفكر…"
                                isSpeakingVoice -> "GOBLE يتحدث… اضغط للمقاطعة والتحدث"
                                else -> "اضغط على الكرة الصوتية للتحدث مباشرة مع GOBLE"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { onStopLiveVoice(); activeTool = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                },
            )
        }

        "study" -> {
            var topic by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { activeTool = null },
                title = { Text(stringResource(R.string.tool_study)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("ماذا تريد أن تدرس؟") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (topic.isNotBlank()) {
                                    onLaunchPrompt("اشرح لي موضوع \"$topic\" بشكل متدرج من الأساسيات إلى التطبيق مع مثال عملي.")
                                    activeTool = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("شرح متدرج") }
                        OutlinedButton(
                            onClick = {
                                if (topic.isNotBlank()) {
                                    onLaunchPrompt("أنشئ اختباراً من 5 أسئلة حول \"$topic\" مع الإجابات النموذجية في النهاية.")
                                    activeTool = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("اختبار سريع") }
                        OutlinedButton(
                            onClick = {
                                if (topic.isNotBlank()) {
                                    onLaunchPrompt("أنشئ 6 بطاقات مراجعة (سؤال / جواب) لموضوع \"$topic\".")
                                    activeTool = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("بطاقات مراجعة") }
                    }
                },
                confirmButton = { TextButton(onClick = { activeTool = null }) { Text(stringResource(R.string.action_close)) } },
            )
        }

        "research" -> {
            var topic by remember { mutableStateOf("") }
            var maxSteps by remember { mutableFloatStateOf(3f) }
            AlertDialog(
                onDismissRequest = { activeTool = null },
                title = { Text(stringResource(R.string.tool_research)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("موضوع البحث") }, modifier = Modifier.fillMaxWidth())
                        Text("الحد الأقصى للطلبات: ${maxSteps.toInt()}", style = MaterialTheme.typography.labelLarge)
                        Slider(value = maxSteps, onValueChange = { maxSteps = it }, valueRange = 2f..5f, steps = 2)
                        OutlinedButton(
                            onClick = { onBuildResearchPlan(topic, maxSteps.toInt()) },
                            enabled = topic.isNotBlank() && !isRunningResearch,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("اعرض الخطة أولاً") }
                        if (researchPlan.isNotEmpty()) {
                            HorizontalDivider()
                            researchPlan.forEach { step ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (step.completed) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp), tint = LocalGobleColors.current.success)
                                    Text("${step.index}. ${step.question}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Button(
                                onClick = { onApproveResearch(topic) },
                                enabled = !isRunningResearch,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (isRunningResearch) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("موافق — نفّذ البحث (${researchPlan.size} طلبات)")
                            }
                        }
                        if (researchReport.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                LazyColumn(modifier = Modifier.height(160.dp).padding(10.dp)) {
                                    item { GobleMarkdownText(researchReport, onCopied = onCopied) }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeTool = null }) { Text(stringResource(R.string.action_close)) } },
            )
        }

        "reminders" -> {
            var title by remember { mutableStateOf("") }
            var mins by remember { mutableStateOf("15") }
            val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
            AlertDialog(
                onDismissRequest = { activeTool = null },
                title = { Text(stringResource(R.string.tool_reminders)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان التذكير") }, singleLine = true)
                        OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("بعد كم دقيقة؟") }, singleLine = true)
                        Button(
                            onClick = {
                                onAddReminder(title, mins.toIntOrNull() ?: 15)
                                title = ""
                            },
                            enabled = title.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("حفظ التذكير محلياً") }
                        HorizontalDivider()
                        LazyColumn(modifier = Modifier.height(160.dp)) {
                            items(reminders, key = { it.id }) { rem ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(checked = rem.isDone, onCheckedChange = { onToggleReminder(rem) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rem.title, style = MaterialTheme.typography.bodySmall)
                                        Text(fmt.format(Date(rem.triggerAtMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteReminder(rem) }) {
                                        Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeTool = null }) { Text(stringResource(R.string.action_close)) } },
            )
        }

        "sheet" -> {
            onPickSpreadsheet()
            activeTool = null
        }

        "translate" -> {
            var srcText by remember { mutableStateOf("") }
            var targetLang by remember { mutableStateOf("الإنجليزية") }
            AlertDialog(
                onDismissRequest = { activeTool = null },
                title = { Text(stringResource(R.string.tool_translate)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("الإنجليزية", "العربية", "الفرنسية").forEach { lang ->
                                FilterChip(selected = targetLang == lang, onClick = { targetLang = lang }, label = { Text(lang) })
                            }
                        }
                        OutlinedTextField(value = srcText, onValueChange = { srcText = it }, label = { Text("النص المراد ترجمته") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (srcText.isNotBlank()) {
                            onLaunchPrompt("ترجم النص التالي إلى اللغة $targetLang بدقة وطبيعية:\n$srcText")
                            activeTool = null
                        }
                    }) { Text(stringResource(R.string.action_send)) }
                },
                dismissButton = { TextButton(onClick = { activeTool = null }) { Text(stringResource(R.string.action_cancel)) } },
            )
        }
    }
}

@Composable
private fun BentoToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .heightIn(min = 148.dp)
            .goblePressScale()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surfaceAlt,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                    }
                }
                if (badge != null) {
                    Surface(shape = CircleShape, color = tokens.accentSoft) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 2)
            }
        }
    }
}

@Composable
private fun BentoToolWideTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .goblePressScale()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceAlt,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SpreadsheetReportCard(
    analysis: SpreadsheetAnalysis,
    onPickAnother: () -> Unit,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalGobleColors.current.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(analysis.fileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${analysis.rowCount} صف • ${analysis.headers.size} أعمدة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onPickAnother) { Text("ملف آخر") }
            }

            analysis.numericStats.forEach { stat ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stat.columnName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = String.format(
                                Locale.US,
                                "المجموع: %.2f • المتوسط: %.2f • الوسيط: %.2f",
                                stat.sum, stat.average, stat.median,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = String.format(Locale.US, "الأدنى: %.2f • الأعلى: %.2f", stat.min, stat.max),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (analysis.chartValues.isNotEmpty()) {
                Text("رسم بياني: ${analysis.chartColumnName}", style = MaterialTheme.typography.labelMedium)
                val maxVal = (analysis.chartValues.maxOrNull() ?: 1.0).coerceAtLeast(0.0001)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(top = 6.dp),
                ) {
                    val count = analysis.chartValues.size
                    val slotW = size.width / count.coerceAtLeast(1)
                    val barW = slotW * 0.58f
                    analysis.chartValues.forEachIndexed { idx, v ->
                        val h = ((v / maxVal).toFloat().coerceIn(0f, 1f)) * (size.height - 10f)
                        val x = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                    }
                }
            }
        }
    }
}
