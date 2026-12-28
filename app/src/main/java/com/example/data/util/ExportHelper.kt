package com.example.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.ArtifactEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SessionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream

object ExportHelper {

    fun formatSessionMarkdown(title: String, messages: List<MessageEntity>): String = buildString {
        appendLine("# $title")
        appendLine()
        messages.forEach { msg ->
            val speaker = if (msg.role == "user") "**أنت**" else "**GOBLE**"
            appendLine("### $speaker")
            if (!msg.attachmentName.isNullOrBlank()) {
                appendLine("> مرفق: ${msg.attachmentName}")
            }
            appendLine(msg.content)
            appendLine()
            appendLine("---")
            appendLine()
        }
    }

    fun writeSessionPdf(outputStream: OutputStream, title: String, messages: List<MessageEntity>) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40
        val usableWidth = pageWidth - margin * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 27, 24)
            textSize = 18f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 40, 35)
            textSize = 11.5f
        }
        val speakerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(184, 93, 59)
            textSize = 12f
            isFakeBoldText = true
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin.toFloat()

        fun newPage() {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = margin.toFloat()
        }

        fun drawWrapped(text: String, paint: TextPaint) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, usableWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()
            if (y + layout.height > pageHeight - margin) {
                newPage()
            }
            canvas.save()
            canvas.translate(margin.toFloat(), y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        drawWrapped("GOBLE — $title", titlePaint)
        messages.forEach { msg ->
            val label = if (msg.role == "user") "أنت:" else "GOBLE:"
            drawWrapped(label, speakerPaint)
            drawWrapped(msg.content.ifBlank { "—" }, bodyPaint)
            y += 6f
        }

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    fun exportAllDataJson(
        sessions: List<SessionEntity>,
        messages: List<MessageEntity>,
        artifacts: List<ArtifactEntity>,
        projects: List<ProjectEntity>,
        memories: List<MemoryEntity>,
    ): String {
        val root = JSONObject()
        root.put("app", "GOBLE")
        root.put("exportedAt", System.currentTimeMillis())

        val sArr = JSONArray()
        sessions.forEach {
            sArr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("isPinned", it.isPinned)
                    .put("updatedAt", it.updatedAt)
            )
        }
        root.put("sessions", sArr)

        val mArr = JSONArray()
        messages.forEach {
            mArr.put(
                JSONObject()
                    .put("sessionId", it.sessionId)
                    .put("role", it.role)
                    .put("content", it.content)
                    .put("isSaved", it.isSaved)
                    .put("createdAt", it.createdAt)
            )
        }
        root.put("messages", mArr)

        val aArr = JSONArray()
        artifacts.forEach {
            aArr.put(
                JSONObject()
                    .put("title", it.title)
                    .put("kind", it.kind)
                    .put("language", it.language)
                    .put("version", it.version)
                    .put("content", it.content)
            )
        }
        root.put("artifacts", aArr)

        val pArr = JSONArray()
        projects.forEach {
            pArr.put(
                JSONObject()
                    .put("name", it.name)
                    .put("instructions", it.instructions)
            )
        }
        root.put("projects", pArr)

        val memArr = JSONArray()
        memories.forEach {
            memArr.put(JSONObject().put("content", it.content))
        }
        root.put("memories", memArr)

        return root.toString(2)
    }

    fun writeTextToUri(context: Context, uri: Uri, text: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("تعذر فتح مسار الحفظ")
    }

    fun shareText(context: Context, text: String, title: String = "مشاركة من GOBLE") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
