package com.example

import com.example.data.util.ArtifactExtractor
import com.example.data.util.SpreadsheetAnalyzer
import com.example.domain.model.ArtifactKind
import com.example.domain.model.GoblePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GobleUnitTests {

    @Test
    fun preferences_reportsUnconfigured_whenUrlOrTokenMissing() {
        assertFalse(GoblePreferences(serverUrl = "", hasActivationToken = false).isServerConfigured)
        assertFalse(GoblePreferences(serverUrl = "https://example.workers.dev", hasActivationToken = false).isServerConfigured)
        assertFalse(GoblePreferences(serverUrl = "", hasActivationToken = true).isServerConfigured)
        assertTrue(GoblePreferences(serverUrl = "https://example.workers.dev", hasActivationToken = true).isServerConfigured)
    }

    @Test
    fun spreadsheetAnalyzer_parsesCsvAndComputesExactStats() {
        val csv = """
            المنتج,المبيعات
            أ,10
            ب,20
            ج,30
            د,40
        """.trimIndent()
        val rows = SpreadsheetAnalyzer.parseCsv(csv)
        val analysis = SpreadsheetAnalyzer.buildAnalysis("sales.csv", rows)

        assertEquals(4, analysis.rowCount)
        assertEquals(1, analysis.numericStats.size)
        val stat = analysis.numericStats.first()
        assertEquals(4, stat.count)
        assertEquals(100.0, stat.sum, 0.001)
        assertEquals(25.0, stat.average, 0.001)
        assertEquals(10.0, stat.min, 0.001)
        assertEquals(40.0, stat.max, 0.001)
        assertEquals(25.0, stat.median, 0.001)
        assertEquals(4, analysis.chartValues.size)
    }

    @Test
    fun artifactExtractor_detectsHtmlAndKotlinBlocks() {
        val md = """
            إليك مثال HTML:
            ```html
            <!DOCTYPE html>
            <html><body><h1>Hello GOBLE</h1><p>Calm warm assistant UI preview text.</p></body></html>
            ```

            ومثال Kotlin:
            ```kotlin
            fun greet(name: String): String {
                val clean = name.trim()
                return "مرحباً ${'$'}clean"
            }
            ```
        """.trimIndent()

        val artifacts = ArtifactExtractor.extract(sessionId = 7L, markdown = md)
        assertEquals(2, artifacts.size)
        assertEquals(ArtifactKind.HTML.id, artifacts[0].kind)
        assertEquals(ArtifactKind.CODE.id, artifacts[1].kind)
        assertEquals("kotlin", artifacts[1].language)
    }

    @Test
    fun motionConfig_respectsReduceMotionAndPowerSave() {
        val full = com.example.ui.theme.GobleMotionConfig(
            userMode = com.example.domain.model.MotionMode.FULL,
            systemReduceMotion = false,
            powerSaveMode = false,
            ambientPrefEnabled = true,
        )
        assertTrue(full.allowLooping)
        assertTrue(full.allowAmbient)
        assertEquals(120, full.scaleDuration(120))
        assertEquals(120L, full.staggerDelay(2))

        val powerSave = full.copy(powerSaveMode = true)
        assertEquals(com.example.domain.model.MotionMode.REDUCED, powerSave.effectiveMode)
        assertFalse(powerSave.allowLooping)
        assertFalse(powerSave.allowAmbient)
        assertEquals(72, powerSave.scaleDuration(120))

        val sysReduced = full.copy(systemReduceMotion = true)
        assertEquals(com.example.domain.model.MotionMode.NONE, sysReduced.effectiveMode)
        assertTrue(sysReduced.isNone)
        assertEquals(0, sysReduced.scaleDuration(300))
        assertEquals(0L, sysReduced.staggerDelay(3))
    }

    @Test
    fun contrastRatio_checksDefaultAccentAgainstWhite() {
        val accent = com.example.domain.model.parseHexColorOrNull("#5B5BD6")!!
        val white = com.example.domain.model.parseHexColorOrNull("#FFFFFF")!!
        val ratio = com.example.domain.model.contrastRatio(white, accent)
        assertTrue("Expected WCAG AA contrast >= 4.5 for #5B5BD6 vs white, got $ratio", ratio >= 4.5)
    }
}
