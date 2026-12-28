package com.example.data.util

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.domain.model.SpreadsheetAnalysis
import com.example.domain.model.SpreadsheetColumnStat
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.min

/**
 * Pure Kotlin CSV & XLSX parser and statistics calculator.
 * All numeric computations are executed locally in Kotlin — never guessed by an LLM.
 */
object SpreadsheetAnalyzer {

    fun analyzeUri(context: Context, uri: Uri, fileName: String): Result<SpreadsheetAnalysis> = runCatching {
        val stream = context.contentResolver.openInputStream(uri) ?: error("تعذر فتح الملف")
        stream.use { input ->
            val rows = if (fileName.lowercase().endsWith(".xlsx")) {
                parseXlsx(input)
            } else {
                parseCsv(input.bufferedReader(Charsets.UTF_8).readText())
            }
            buildAnalysis(fileName, rows)
        }
    }

    fun parseCsv(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < content.length && content[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    private fun parseXlsx(input: InputStream): List<List<String>> {
        var sharedStringsXml: ByteArray? = null
        var firstSheetXml: ByteArray? = null
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> sharedStringsXml = zip.readBytes()
                    "xl/worksheets/sheet1.xml" -> firstSheetXml = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val sheetBytes = firstSheetXml ?: error("تعذر العثور على الورقة الأولى داخل ملف Excel")
        val sharedStrings = sharedStringsXml?.let { parseSharedStrings(it) } ?: emptyList()
        return parseSheetXml(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> sb.clear()
                    "t" -> inT = true
                }
                XmlPullParser.TEXT -> if (inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> list.add(sb.toString())
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inValue = false
        val valueBuilder = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        valueBuilder.clear()
                    }
                    "v", "t" -> inValue = true
                }
                XmlPullParser.TEXT -> if (inValue) valueBuilder.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> inValue = false
                    "c" -> {
                        val raw = valueBuilder.toString().trim()
                        val resolved = if (cellType == "s") {
                            sharedStrings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty()
                        } else {
                            raw
                        }
                        currentRow.add(resolved)
                    }
                    "row" -> if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
                }
            }
            event = parser.next()
        }
        return rows
    }

    fun buildAnalysis(fileName: String, rows: List<List<String>>): SpreadsheetAnalysis {
        if (rows.isEmpty()) error("الملف فارغ")
        val headers = rows.first()
        val dataRows = rows.drop(1)
        val colCount = headers.size

        val stats = mutableListOf<SpreadsheetColumnStat>()
        var chartColumnIndex = -1

        for (c in 0 until colCount) {
            val nums = dataRows.mapNotNull { row ->
                row.getOrNull(c)?.replace(",", "")?.toDoubleOrNull()
            }
            if (nums.size >= 2) {
                if (chartColumnIndex == -1) chartColumnIndex = c
                val sorted = nums.sorted()
                val mid = sorted.size / 2
                val median = if (sorted.size % 2 == 0) {
                    (sorted[mid - 1] + sorted[mid]) / 2.0
                } else {
                    sorted[mid]
                }
                val sum = nums.sum()
                stats.add(
                    SpreadsheetColumnStat(
                        columnName = headers[c].ifBlank { "عمود ${c + 1}" },
                        count = nums.size,
                        sum = sum,
                        average = sum / nums.size,
                        min = sorted.first(),
                        max = sorted.last(),
                        median = median,
                    )
                )
            }
        }

        val labelCol = if (chartColumnIndex == 0) -1 else 0
        val sampleCount = min(10, dataRows.size)
        val chartLabels = if (chartColumnIndex >= 0) {
            dataRows.take(sampleCount).mapIndexed { idx, row ->
                if (labelCol >= 0) row.getOrNull(labelCol)?.take(10).orEmpty().ifBlank { "#${idx + 1}" }
                else "#${idx + 1}"
            }
        } else emptyList()

        val chartValues = if (chartColumnIndex >= 0) {
            dataRows.take(sampleCount).map { row ->
                row.getOrNull(chartColumnIndex)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            }
        } else emptyList()

        return SpreadsheetAnalysis(
            fileName = fileName,
            headers = headers,
            rowCount = dataRows.size,
            previewRows = dataRows.take(6),
            numericStats = stats,
            chartLabels = chartLabels,
            chartValues = chartValues,
            chartColumnName = if (chartColumnIndex >= 0) headers[chartColumnIndex] else "",
        )
    }

    fun formatSummaryForPrompt(analysis: SpreadsheetAnalysis): String = buildString {
        appendLine("تحليل ملف البيانات \"${analysis.fileName}\" (${analysis.rowCount} صف):")
        appendLine("الأعمدة: ${analysis.headers.joinToString(", ")}")
        analysis.numericStats.forEach { s ->
            appendLine(
                String.format(
                    Locale.US,
                    "- %s: عدد=%d | مجموع=%.2f | متوسط=%.2f | أدنى=%.2f | أعلى=%.2f | وسيط=%.2f",
                    s.columnName, s.count, s.sum, s.average, s.min, s.max, s.median,
                )
            )
        }
    }
}
