package com.example.domain.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class ThemeMode(val id: String, val labelAr: String) {
    SYSTEM("system", "تلقائي"),
    LIGHT("light", "فاتح"),
    DARK("dark", "داكن"),
    AMOLED("amoled", "أسود AMOLED");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class MotionMode(val id: String, val labelAr: String) {
    FULL("full", "كاملة"),
    REDUCED("reduced", "مخففة"),
    NONE("none", "بلا");

    companion object {
        fun fromId(id: String?): MotionMode = entries.firstOrNull { it.id == id } ?: FULL
    }
}

enum class AccentPreset(
    val id: String,
    val labelAr: String,
    val lightHex: String,
    val darkHex: String,
    val lightOnHex: String = "#FFFFFF",
    val darkOnHex: String = "#17172B",
) {
    ORANGE("orange", "برتقالي GOBLE", "#FE6217", "#FF8547", "#FFFFFF", "#2B0E00"),
    VIOLET("violet", "بنفسجي", "#5B5BD6", "#9D9DF2", "#FFFFFF", "#17172B"),
    INDIGO("indigo", "نيلي", "#4338CA", "#818CF8", "#FFFFFF", "#111033"),
    LAVENDER("lavender", "لافندر", "#7C3AED", "#C084FC", "#FFFFFF", "#240A3D"),
    BLUE("blue", "أزرق ملكي", "#2563EB", "#7EB0FF", "#FFFFFF", "#0F1D3A"),
    SKY("sky", "سماوي", "#0284C7", "#38BDF8", "#FFFFFF", "#062133"),
    CYAN("cyan", "أزرق جليدي", "#0891B2", "#22D3EE", "#FFFFFF", "#05252E"),
    TEAL("teal", "فيروزي", "#0F766E", "#5EEAD4", "#FFFFFF", "#072A27"),
    EMERALD("emerald", "زمردي", "#059669", "#34D399", "#FFFFFF", "#04261B"),
    GREEN("green", "أخضر", "#2B7A4B", "#78D19A", "#FFFFFF", "#0D2918"),
    LIME("lime", "ليموني", "#4D7C0F", "#A3E635", "#FFFFFF", "#172604"),
    GOLD("gold", "ذهبي", "#B45309", "#FBBF24", "#FFFFFF", "#2D1803"),
    AMBER("amber", "كهرماني", "#D97706", "#F2B86B", "#FFFFFF", "#2D1803"),
    CORAL("coral", "مرجاني", "#E14949", "#FF8A80", "#FFFFFF", "#330B0B"),
    CRIMSON("crimson", "قرمزي", "#BE123C", "#FB7185", "#FFFFFF", "#330714"),
    ROSE("rose", "وردي", "#BE3B6E", "#F595BA", "#FFFFFF", "#330E1D"),
    FUCHSIA("fuchsia", "فوشيا", "#A21CAF", "#E879F9", "#FFFFFF", "#2B0730"),
    SLATE("slate", "رمادي أنيق", "#475569", "#94A3B8", "#FFFFFF", "#0F172A"),
    CUSTOM("custom", "مخصص", "#FE6217", "#FF8547", "#FFFFFF", "#2B0E00");

    companion object {
        fun fromId(id: String?): AccentPreset = entries.firstOrNull { it.id == id } ?: ORANGE
    }
}

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

fun contrastRatio(fg: Color, bg: Color): Double {
    val l1 = relativeLuminance(fg)
    val l2 = relativeLuminance(bg)
    val hi = max(l1, l2)
    val lo = min(l1, l2)
    return (hi + 0.05) / (lo + 0.05)
}

fun bestOnColor(accent: Color): Color {
    val white = Color(0xFFFFFFFF)
    val dark = Color(0xFF17172B)
    return if (contrastRatio(white, accent) >= contrastRatio(dark, accent)) white else dark
}

enum class ResponseStyle(val id: String, val labelAr: String, val systemHint: String) {
    CONCISE("concise", "مختصر", "أجب بإيجاز ووضوح مباشر دون إطالة."),
    BALANCED("balanced", "متوازن", "أجب بتوازن بين الوضوح والتفصيل المفيد."),
    DETAILED("detailed", "مفصل", "قدّم شرحاً مفصلاً ومنظماً مع أمثلة عملية.");

    companion object {
        fun fromId(id: String?): ResponseStyle = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

@Immutable
data class GobleModelOption(
    val id: String,
    val labelAr: String,
    val descAr: String,
)

val AVAILABLE_MODEL_OPTIONS = listOf(
    GobleModelOption("gemini-3.5-flash-lite", "GOBLE سريع", "استجابة سريعة ومتوازنة للاستخدام اليومي"),
    GobleModelOption("gemini-2.5-pro", "GOBLE متعمق", "تحليل أعمق للبرمجة والمسائل المعقدة"),
    GobleModelOption("gemini-3.5-flash-lite-lite", "GOBLE خفيف", "أقل استهلاك وأسرع رد للأسئلة القصيرة"),
    GobleModelOption("goble-offline", "GOBLE OFFLINE", "نموذج محلي بدون إنترنت — حمّله أولاً من الأدوات"),
)

enum class ServerStatus {
    NOT_CONFIGURED,
    CONFIGURED_IDLE,
    CHECKING,
    ONLINE,
    KEY_MISSING,
    UNAUTHORIZED,
    UNREACHABLE,
}

enum class ArtifactKind(val id: String, val labelAr: String, val extension: String) {
    CODE("code", "كود", "txt"),
    HTML("html", "صفحة HTML", "html"),
    MARKDOWN("markdown", "مستند Markdown", "md"),
    DOCUMENT("document", "مستند", "txt");

    companion object {
        fun fromId(id: String): ArtifactKind = entries.firstOrNull { it.id == id } ?: CODE
    }
}

enum class AttachmentKind(val id: String, val labelAr: String) {
    IMAGE("image", "صورة"),
    VIDEO("video", "فيديو"),
    PDF("pdf", "ملف PDF"),
    TEXT("text", "ملف نصي"),
    SPREADSHEET("spreadsheet", "جدول بيانات"),
}

@Immutable
data class PendingAttachment(
    val id: String,
    val kind: AttachmentKind,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val previewBitmap: Bitmap? = null,
    val extractedText: String? = null,
    val imageBase64: String? = null,
    val pageCount: Int? = null,
    val localPath: String? = null,
)

@Immutable
data class GoblePreferences(
    val userName: String = "",
    val serverUrl: String = "https://goble.mido11mb.workers.dev",
    val modelName: String = "gemini-3.5-flash-lite",
    val hasActivationToken: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.ORANGE,
    val customAccentHex: String = "#FE6217",
    val responseStyle: ResponseStyle = ResponseStyle.BALANCED,
    val fontScale: Float = 1.0f,
    val biometricEnabled: Boolean = false,
    val memoryEnabled: Boolean = true,
    val remainingQuota: Int? = null,
    val lastDraft: String = "",
    val webSearchEnabled: Boolean = false,
    val demoModeEnabled: Boolean = false,
    val motionMode: MotionMode = MotionMode.FULL,
    val ambientEffectsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = false,
    val homeBackgroundUri: String = "",
    val chatBackgroundUri: String = "",
    val chatBackgroundIsVideo: Boolean = false,
) {
    val isServerConfigured: Boolean
        get() = serverUrl.trim().isNotEmpty()
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data object Connecting : GenerationState
    data class Streaming(val sessionId: Long, val partialText: String) : GenerationState
    data class Error(val message: String, val canRetry: Boolean = true, val isOffline: Boolean = false) : GenerationState
}

@Immutable
data class PromptSuggestion(
    val title: String,
    val prompt: String,
)

val DEFAULT_HOME_SUGGESTIONS = listOf(
    PromptSuggestion(
        title = "اشرح مفهوماً",
        prompt = "اشرح لي مبدأ عمل الحوسبة السحابية بأسلوب مبسط مع مثال يومي.",
    ),
    PromptSuggestion(
        title = "اكتب كوداً",
        prompt = "اكتب دالة Kotlin نظيفة للتحقق من صحة البريد الإلكتروني مع مثال استخدام.",
    ),
    PromptSuggestion(
        title = "قارن بخطة",
        prompt = "أعد جدول مقارنة بين العمل الحر والعمل الوظيفي من حيث المرونة والاستقرار.",
    ),
    PromptSuggestion(
        title = "لخّص نصاً",
        prompt = "لخّص لي أهم خطوات تنظيم يوم عمل هادئ في 5 نقاط واضحة.",
    ),
)

@Immutable
data class SlashCommand(
    val trigger: String,
    val title: String,
    val prefix: String,
)

val BUILT_IN_SLASH_COMMANDS = listOf(
    SlashCommand("/لخص", "تلخيص سريع", "لخّص النص التالي في نقاط واضحة:\n"),
    SlashCommand("/اشرح", "شرح مبسط", "اشرح لي بأسلوب مبسط وخطوات متدرجة:\n"),
    SlashCommand("/كود", "كتابة كود", "اكتب كوداً نظيفاً ومنظماً مع تعليقات مختصرة لـ:\n"),
    SlashCommand("/ترجم", "ترجمة دقيقة", "ترجم النص التالي ترجمة طبيعية مع الحفاظ على المعنى:\n"),
    SlashCommand("/نقاط", "قائمة منظمة", "حوّل الفكرة التالية إلى قائمة نقاط عملية:\n"),
    SlashCommand("/اختبار", "اختبار قصير", "أنشئ 3 أسئلة اختبار مع إجاباتها الصحيحة حول:\n"),
    SlashCommand("/مراجعة", "تحسين وصياغة", "راجع وحسّن صياغة النص التالي ليكون أوضح وأكثر هدوءاً:\n"),
    SlashCommand("/جدول", "تنسيق كجدول", "اعرض المعلومات التالية في جدول Markdown منظم:\n"),
)

@Immutable
data class SpreadsheetColumnStat(
    val columnName: String,
    val count: Int,
    val sum: Double,
    val average: Double,
    val min: Double,
    val max: Double,
    val median: Double,
)

@Immutable
data class SpreadsheetAnalysis(
    val fileName: String,
    val headers: List<String>,
    val rowCount: Int,
    val previewRows: List<List<String>>,
    val numericStats: List<SpreadsheetColumnStat>,
    val chartLabels: List<String>,
    val chartValues: List<Double>,
    val chartColumnName: String,
)

@Immutable
data class ResearchStep(
    val index: Int,
    val question: String,
    val completed: Boolean = false,
)

enum class ChatSection {
    PINNED, TODAY, YESTERDAY, EARLIER
}

@Immutable
data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minVersionCode: Int,
    val updateUrl: String,
    val releaseNotes: String,
    val currentVersionCode: Int,
    val currentVersionName: String,
) {
    val isUpdateAvailable: Boolean
        get() = latestVersionCode > currentVersionCode && updateUrl.startsWith("https://")

    val isForceUpdate: Boolean
        get() = isUpdateAvailable && currentVersionCode < minVersionCode
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersionName: String) : UpdateCheckState
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckState
    data object NotConfigured : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

