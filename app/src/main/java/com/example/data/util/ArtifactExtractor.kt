package com.example.data.util

import com.example.data.local.ArtifactEntity
import com.example.domain.model.ArtifactKind
import java.util.UUID

/**
 * Extracts code, HTML, and structured document blocks from assistant replies into editable Artifacts.
 */
object ArtifactExtractor {
    private val fenceRegex = Regex("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)```")

    fun extract(sessionId: Long?, markdown: String): List<ArtifactEntity> {
        val list = mutableListOf<ArtifactEntity>()
        fenceRegex.findAll(markdown).forEachIndexed { idx, match ->
            val lang = match.groupValues[1].trim().lowercase()
            val body = match.groupValues[2].trimEnd()
            if (body.lines().size < 4 && body.length < 80) return@forEachIndexed
            val kind = when {
                lang == "html" || lang == "htm" -> ArtifactKind.HTML
                lang == "md" || lang == "markdown" -> ArtifactKind.MARKDOWN
                lang.isNotEmpty() -> ArtifactKind.CODE
                else -> ArtifactKind.DOCUMENT
            }
            val title = when (kind) {
                ArtifactKind.HTML -> "صفحة HTML #${idx + 1}"
                ArtifactKind.MARKDOWN -> "مستند Markdown #${idx + 1}"
                ArtifactKind.CODE -> "كود ${lang.uppercase()} #${idx + 1}"
                ArtifactKind.DOCUMENT -> "مستند #${idx + 1}"
            }
            list.add(
                ArtifactEntity(
                    sessionId = sessionId,
                    title = title,
                    kind = kind.id,
                    language = lang,
                    content = body,
                    version = 1,
                    groupId = UUID.randomUUID().toString(),
                )
            )
        }
        return list
    }
}
