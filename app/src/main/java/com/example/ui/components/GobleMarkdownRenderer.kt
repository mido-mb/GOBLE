package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import kotlinx.coroutines.delay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGobleColors

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val language: String, val content: String) : MdBlock
    data class MathBlock(val formula: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun GobleMarkdownText(
    markdown: String,
    fontScale: Float = 1.0f,
    highlightQuery: String = "",
    onCopied: (String) -> Unit = {},
    onOpenArtifact: ((title: String, language: String, content: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val uriHandler = LocalUriHandler.current
    val highlightColor = LocalGobleColors.current.highlightMatch

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = buildInlineStyled(block.text, highlightQuery, highlightColor, MaterialTheme.colorScheme.primary),
                        style = style.copy(fontSize = style.fontSize * fontScale, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is MdBlock.Paragraph -> {
                    val linkMatch = Regex("\\[([^\\]]+)]\\((https?://[^)]+)\\)").find(block.text)
                    val styled = buildInlineStyled(block.text, highlightQuery, highlightColor, MaterialTheme.colorScheme.primary)
                    Text(
                        text = styled,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp * fontScale,
                            lineHeight = 25.sp * fontScale,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = if (linkMatch != null) {
                            Modifier.clickable {
                                runCatching { uriHandler.openUri(linkMatch.groupValues[2]) }
                            }
                        } else Modifier,
                    )
                }
                is MdBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp * fontScale),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = buildInlineStyled(block.text, highlightQuery, highlightColor, MaterialTheme.colorScheme.primary),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp * fontScale,
                                lineHeight = 24.sp * fontScale,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLow,
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = 22.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = buildInlineStyled(block.text, highlightQuery, highlightColor, MaterialTheme.colorScheme.primary),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp * fontScale,
                                fontStyle = FontStyle.Italic,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.Code -> {
                    GobleCodeBlockCard(
                        language = block.language,
                        code = block.content,
                        onCopied = { onCopied("تم نسخ الكود") },
                        onOpenCanvas = onOpenArtifact?.let { opener ->
                            { opener("كود ${block.language.uppercase()}", block.language, block.content) }
                        },
                    )
                }
                is MdBlock.MathBlock -> {
                    GobleMathCard(formula = block.formula)
                }
                is MdBlock.Table -> {
                    GobleMarkdownTable(headers = block.headers, rows = block.rows, fontScale = fontScale)
                }
                MdBlock.Divider -> {
                    HorizontalDivider(
                        color = LocalGobleColors.current.cardBorder,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GobleCodeBlockCard(
    language: String,
    code: String,
    onCopied: () -> Unit,
    onOpenCanvas: (() -> Unit)? = null,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(true) }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec(),
        label = "code_chevron_rot",
    )

    LaunchedEffect(copied) {
        if (copied) {
            delay(GobleMotion.COPY_RESET_MS)
            copied = false
        }
    }

    // Code blocks ALWAYS render Left-To-Right and collapse/expand smoothly
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.codeBg,
            border = BorderStroke(1.dp, tokens.codeBorder),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = if (motion.isNone) tween(0) else GobleMotion.springSpec<androidx.compose.ui.unit.IntSize>(),
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.codeHeader)
                        .clickable {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            expanded = !expanded
                        }
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "طي الكود" else "فتح الكود",
                            tint = tokens.codeText.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = chevronRot },
                        )
                        Text(
                            text = language.ifBlank { "code" }.uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = tokens.codeText.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Row {
                        if (onOpenCanvas != null) {
                            IconButton(
                                onClick = {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onOpenCanvas()
                                },
                                modifier = Modifier
                                    .goblePressScale()
                                    .testTag("open_code_artifact"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = stringResource(R.string.nav_artifacts),
                                    tint = tokens.codeText.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                clipboard.setText(AnnotatedString(code))
                                copied = true
                                onCopied()
                            },
                            modifier = Modifier
                                .goblePressScale()
                                .testTag("copy_code_button"),
                        ) {
                            AnimatedContent(
                                targetState = copied,
                                transitionSpec = {
                                    fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) togetherWith
                                        fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS)))
                                },
                                label = "copy_icon",
                            ) { isCopied ->
                                if (isCopied) {
                                    AnimatedCheckmark(tint = tokens.success, size = 18.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.action_copy_code),
                                        tint = tokens.codeText.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) + expandVertically(),
                    exit = fadeOut(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) + shrinkVertically(),
                ) {
                    SelectionContainer {
                        Text(
                            text = highlightCode(code, tokens.codeComment, tokens.codeString, tokens.codeKeyword),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = tokens.codeText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GobleMathCard(formula: String) {
    val colors = LocalGobleColors.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = formula,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun GobleMarkdownTable(
    headers: List<String>,
    rows: List<List<String>>,
    fontScale: Float,
) {
    val colors = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
                headers.forEach { h ->
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp * fontScale,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 200.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
            rows.forEachIndexed { idx, row ->
                if (idx > 0) HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.background(
                        if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
                        else Color.Transparent
                    )
                ) {
                    headers.indices.forEach { c ->
                        Text(
                            text = row.getOrNull(c).orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp * fontScale),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .widthIn(min = 96.dp, max = 200.dp)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.lines()
    val result = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                val buf = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    buf.appendLine(lines[i])
                    i++
                }
                result.add(MdBlock.Code(lang, buf.toString().trimEnd()))
            }
            trimmed.startsWith("$$") -> {
                val single = trimmed.removePrefix("$$")
                if (single.endsWith("$$") && single.length > 2) {
                    result.add(MdBlock.MathBlock(single.removeSuffix("$$").trim()))
                } else {
                    val buf = StringBuilder(single)
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        buf.append("\n").append(lines[i])
                        i++
                    }
                    if (i < lines.size) buf.append("\n").append(lines[i].trim().removeSuffix("$$"))
                    result.add(MdBlock.MathBlock(buf.toString().trim()))
                }
            }
            trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().contains("---") -> {
                val headers = splitTableRow(trimmed)
                i += 2 // skip separator row
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows.add(splitTableRow(lines[i].trim()))
                    i++
                }
                result.add(MdBlock.Table(headers, rows))
                continue
            }
            trimmed == "---" || trimmed == "***" -> result.add(MdBlock.Divider)
            trimmed.startsWith("### ") -> result.add(MdBlock.Heading(3, trimmed.removePrefix("### ")))
            trimmed.startsWith("## ") -> result.add(MdBlock.Heading(2, trimmed.removePrefix("## ")))
            trimmed.startsWith("# ") -> result.add(MdBlock.Heading(1, trimmed.removePrefix("# ")))
            trimmed.startsWith("> ") -> result.add(MdBlock.Quote(trimmed.removePrefix("> ")))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> result.add(MdBlock.Bullet(trimmed.drop(2)))
            Regex("^\\d+\\.\\s+").containsMatchIn(trimmed) -> {
                result.add(MdBlock.Paragraph(trimmed))
            }
            trimmed.isEmpty() -> {}
            else -> result.add(MdBlock.Paragraph(line))
        }
        i++
    }
    return result
}

private fun splitTableRow(row: String): List<String> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

private fun buildInlineStyled(
    text: String,
    highlightQuery: String,
    highlightBg: Color,
    accent: Color,
): AnnotatedString = buildAnnotatedString {
    val clean = text
        .replace(Regex("\\[([^\\]]+)]\\((https?://[^)]+)\\)"), "$1")
        .replace("**", "")
    append(clean)

    // Bold tokens from original
    Regex("\\*\\*(.+?)\\*\\*").findAll(text).forEach { m ->
        val token = m.groupValues[1]
        val start = clean.indexOf(token)
        if (start >= 0) {
            addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + token.length)
        }
    }
    // Inline code tokens
    Regex("`([^`]+)`").findAll(clean).forEach { m ->
        addStyle(
            SpanStyle(
                fontFamily = JetBrainsMonoFontFamily,
                color = accent,
                fontSize = 13.sp,
            ),
            m.range.first,
            m.range.last + 1,
        )
    }
    // Underline links
    Regex("\\[([^\\]]+)]\\((https?://[^)]+)\\)").findAll(text).forEach { m ->
        val label = m.groupValues[1]
        val start = clean.indexOf(label)
        if (start >= 0) {
            addStyle(
                SpanStyle(color = accent, textDecoration = TextDecoration.Underline),
                start,
                start + label.length,
            )
        }
    }
    // In-chat search match highlight
    if (highlightQuery.isNotBlank()) {
        var idx = clean.indexOf(highlightQuery, ignoreCase = true)
        while (idx >= 0) {
            addStyle(SpanStyle(background = highlightBg), idx, idx + highlightQuery.length)
            idx = clean.indexOf(highlightQuery, idx + highlightQuery.length, ignoreCase = true)
        }
    }
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when", "for", "while",
    "import", "package", "private", "public", "suspend", "data", "sealed", "override", "true", "false", "null",
    "def", "from", "async", "await", "const", "let", "function", "export", "try", "catch", "new", "this",
)

private fun highlightCode(
    code: String,
    commentColor: Color,
    stringColor: Color,
    keywordColor: Color,
): AnnotatedString = buildAnnotatedString {
    append(code)
    Regex("//.*|#.*").findAll(code).forEach { m ->
        addStyle(SpanStyle(color = commentColor), m.range.first, m.range.last + 1)
    }
    Regex("\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'").findAll(code).forEach { m ->
        addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
    }
    Regex("\\b[a-zA-Z_][a-zA-Z0-9_]*\\b").findAll(code).forEach { m ->
        if (m.value in codeKeywords) {
            addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
        }
    }
}
