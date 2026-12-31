package com.example.domain.action

import com.example.domain.model.AccentPreset
import com.example.domain.model.MotionMode
import com.example.domain.model.ResponseStyle
import com.example.domain.model.ThemeMode
import com.example.domain.model.parseHexColorOrNull

/**
 * Allowlisted actions the AI (or fast local intent detection) may perform inside GOBLE.
 * Strictly validated so arbitrary intents, commands, or URLs can never be executed.
 */
sealed interface GobleAppAction {
    data class SetTheme(val mode: ThemeMode) : GobleAppAction
    data class SetAccent(val preset: AccentPreset) : GobleAppAction
    data class SetCustomAccent(val hex: String) : GobleAppAction
    data class SetResponseStyle(val style: ResponseStyle) : GobleAppAction
    data class SetFontScale(val scale: Float) : GobleAppAction
    data class SetMotionMode(val mode: MotionMode) : GobleAppAction
    data class SetModel(val modelId: String) : GobleAppAction
    data class ToggleMemory(val enabled: Boolean) : GobleAppAction
    data class ToggleWebSearch(val enabled: Boolean) : GobleAppAction
    data class ToggleBiometric(val enabled: Boolean) : GobleAppAction
    data class ToggleAmbient(val enabled: Boolean) : GobleAppAction
    data class ToggleSound(val enabled: Boolean) : GobleAppAction
    data class SetUserName(val name: String) : GobleAppAction
    data class Navigate(val route: String) : GobleAppAction
    data class StartNewChat(val temporary: Boolean) : GobleAppAction
    data class AddMemory(val content: String) : GobleAppAction
    data class AddReminder(val title: String, val minutes: Int) : GobleAppAction
    data object CheckForUpdate : GobleAppAction
    data object OpenCamera : GobleAppAction
    data object OpenVoice : GobleAppAction
}

/**
 * UI-level navigation/hardware events forwarded from GobleViewModel to GobleApp.
 */
sealed interface GobleUiAction {
    data class Navigate(val route: String) : GobleUiAction
    data object OpenCamera : GobleUiAction
    data object OpenVoice : GobleUiAction
}

object GobleAppController {
    private val ACTION_TAG_REGEX = Regex("""\[\[ACTION:([a-z_]+)(?:\|([^\]]*))?]]""", RegexOption.IGNORE_CASE)
    private val INCOMPLETE_TAG_REGEX = Regex("""\[\[ACTION:[^\]]*$""", RegexOption.IGNORE_CASE)
    private val HEX_REGEX = Regex("""#([0-9A-Fa-f]{6})\b""")
    private val REMINDER_MIN_AR = Regex("""(?:ذكرني|ذكّرني)\s+(?:بعد|خلال)\s+(\d+)\s*(?:دقيق[ةه]|دقائق|د)\s*(?:بـ|ب|أن|ان)?\s*(.+)""")
    private val REMINDER_HOUR_AR = Regex("""(?:ذكرني|ذكّرني)\s+(?:بعد|خلال)\s+(\d+)\s*(?:ساع[ةه]|ساعات)\s*(?:بـ|ب|أن|ان)?\s*(.+)""")
    private val REMINDER_EN = Regex("""remind me in (\d+)\s*(min|minute|minutes|hour|hours|hr|hrs)\s+(?:to\s+)?(.+)""", RegexOption.IGNORE_CASE)
    private val MEMORY_AR = Regex("""^(?:تذكر|تذكّر|احفظ في الذاكرة|سجل في الذاكرة)\s+(?:أنني|اني|أن|ان|هذا)?\s*(.+)""")
    private val MEMORY_EN = Regex("""^remember(?:\s+that)?\s+(.+)""", RegexOption.IGNORE_CASE)
    private val NAME_AR = Regex("""(?:سمّني|سمني|اسمي هو|غيّر اسمي إلى|غير اسمي الى|غير اسمي ل|اجعل اسمي)\s+(.{1,24})""")

    private val ALLOWED_ROUTES = setOf(
        "home", "chat", "artifacts", "projects", "assistants", "memory", "saved", "tools", "settings"
    )

    private val MODEL_ALIAS_MAP = mapOf(
        "fast" to "gemini-3.5-flash-lite",
        "lit" to "gemini-3.5-flash-lite",
        "goble lit" to "gemini-3.5-flash-lite",
        "سريع" to "gemini-3.5-flash-lite",
        "deep" to "gemini-2.5-pro",
        "x" to "gemini-2.5-pro",
        "goble x" to "gemini-2.5-pro",
        "متعمق" to "gemini-2.5-pro",
        "pro" to "gemini-2.5-pro",
        "light" to "gemini-3.5-flash-lite-lite",
        "y" to "gemini-3.5-flash-lite-lite",
        "goble y" to "gemini-3.5-flash-lite-lite",
        "خفيف" to "gemini-3.5-flash-lite-lite",
    )

    /**
     * Concise instructions embedded in the system prompt so the LLM can emit safe app-control tags.
     */
    fun systemPromptActionSpec(): String = """
يمكنك التحكم المباشر في تطبيق GOBLE عندما يطلب منك المستخدم تفعيل ميزة أو تغيير إعداد أو الانتقال لقسم.
أضف وسماً واحداً أو أكثر في نهاية ردك بهذا الشكل الدقيق (سيُخفى الوسم تلقائياً عن المستخدم ويُنفّذ فوراً):
[[ACTION:set_theme|system|light|dark|amoled]]
[[ACTION:set_accent|orange|violet|indigo|lavender|blue|sky|cyan|teal|emerald|green|lime|gold|amber|coral|crimson|rose|fuchsia|slate]]
[[ACTION:set_custom_accent|#RRGGBB]]
[[ACTION:set_style|concise|balanced|detailed]]
[[ACTION:set_font_scale|0.85..1.35]]
[[ACTION:set_motion|full|reduced|none]]
[[ACTION:set_model|fast|deep|light]]
[[ACTION:toggle_memory|on|off]]
[[ACTION:toggle_web_search|on|off]]
[[ACTION:toggle_biometric|on|off]]
[[ACTION:toggle_ambient|on|off]]
[[ACTION:toggle_sound|on|off]]
[[ACTION:set_user_name|الاسم]]
[[ACTION:navigate|home|chat|artifacts|projects|assistants|memory|saved|tools|settings]]
[[ACTION:new_chat|normal|temporary]]
[[ACTION:add_memory|المعلومة]]
[[ACTION:add_reminder|العنوان|عدد_الدقائق]]
[[ACTION:check_update]]
[[ACTION:open_camera]]
[[ACTION:open_voice]]
استخدم هذه الوسوم فقط عندما يطلب المستخدم فعلياً تنفيذ التغيير أو الفتح، وأكد له ذلك بجملة قصيرة لطيفة.
""".trimIndent()

    /**
     * Strips complete and partial [[ACTION:...]] tags so raw markers never flash during streaming.
     */
    fun stripActionTagsForDisplay(text: String): String {
        return text
            .replace(ACTION_TAG_REGEX, "")
            .replace(INCOMPLETE_TAG_REGEX, "")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trimEnd()
    }

    /**
     * Extracts all valid allowlisted actions from a completed AI response and returns the clean text.
     */
    fun extractAndStripActionTags(text: String): Pair<String, List<GobleAppAction>> {
        val actions = mutableListOf<GobleAppAction>()
        ACTION_TAG_REGEX.findAll(text).forEach { match ->
            val key = match.groupValues[1].lowercase().trim()
            val rawArg = match.groupValues.getOrNull(2).orEmpty().trim()
            parseTag(key, rawArg)?.let { actions.add(it) }
        }
        val clean = stripActionTagsForDisplay(text).trim()
        return clean to actions
    }

    private fun parseTag(key: String, rawArg: String): GobleAppAction? {
        val parts = if (rawArg.isEmpty()) emptyList() else rawArg.split("|").map { it.trim() }
        val arg0 = parts.firstOrNull().orEmpty().lowercase()
        return when (key) {
            "set_theme" -> ThemeMode.entries.firstOrNull { it.id == arg0 }?.let { GobleAppAction.SetTheme(it) }
            "set_accent" -> AccentPreset.entries.firstOrNull { it.id == arg0 && it != AccentPreset.CUSTOM }?.let { GobleAppAction.SetAccent(it) }
            "set_custom_accent" -> {
                val hex = parts.firstOrNull().orEmpty()
                if (parseHexColorOrNull(hex) != null) GobleAppAction.SetCustomAccent(if (hex.startsWith("#")) hex else "#$hex") else null
            }
            "set_style" -> ResponseStyle.entries.firstOrNull { it.id == arg0 }?.let { GobleAppAction.SetResponseStyle(it) }
            "set_font_scale" -> arg0.toFloatOrNull()?.let { GobleAppAction.SetFontScale(it.coerceIn(0.85f, 1.35f)) }
            "set_motion" -> MotionMode.entries.firstOrNull { it.id == arg0 }?.let { GobleAppAction.SetMotionMode(it) }
            "set_model" -> MODEL_ALIAS_MAP[arg0]?.let { GobleAppAction.SetModel(it) }
            "toggle_memory" -> parseOnOff(arg0)?.let { GobleAppAction.ToggleMemory(it) }
            "toggle_web_search" -> parseOnOff(arg0)?.let { GobleAppAction.ToggleWebSearch(it) }
            "toggle_biometric" -> parseOnOff(arg0)?.let { GobleAppAction.ToggleBiometric(it) }
            "toggle_ambient" -> parseOnOff(arg0)?.let { GobleAppAction.ToggleAmbient(it) }
            "toggle_sound" -> parseOnOff(arg0)?.let { GobleAppAction.ToggleSound(it) }
            "set_user_name" -> parts.firstOrNull()?.take(32)?.takeIf { it.isNotBlank() }?.let { GobleAppAction.SetUserName(it) }
            "navigate" -> if (arg0 in ALLOWED_ROUTES) GobleAppAction.Navigate(arg0) else null
            "new_chat" -> GobleAppAction.StartNewChat(temporary = arg0 == "temporary" || arg0 == "temp" || arg0 == "مؤقتة")
            "add_memory" -> rawArg.take(240).takeIf { it.isNotBlank() }?.let { GobleAppAction.AddMemory(it) }
            "add_reminder" -> {
                if (parts.size >= 2) {
                    val title = parts[0].take(120)
                    val mins = parts[1].toIntOrNull()?.coerceIn(1, 10_080)
                    if (title.isNotBlank() && mins != null) GobleAppAction.AddReminder(title, mins) else null
                } else null
            }
            "check_update" -> GobleAppAction.CheckForUpdate
            "open_camera" -> GobleAppAction.OpenCamera
            "open_voice" -> GobleAppAction.OpenVoice
            else -> null
        }
    }

    private fun parseOnOff(v: String): Boolean? = when (v) {
        "on", "true", "1", "enable", "enabled", "تشغيل", "تفعيل" -> true
        "off", "false", "0", "disable", "disabled", "إيقاف", "تعطيل" -> false
        else -> null
    }

    /**
     * Fast local Arabic/English intent parser so app-control requests work instantly
     * even offline, in demo mode, or before the streaming LLM finishes.
     */
    fun parseLocalIntents(rawPrompt: String): List<GobleAppAction> {
        val text = rawPrompt.trim()
        if (text.length < 4 || text.length > 220) return emptyList()
        val norm = text.lowercase()
            .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
            .replace("ة", "ه").replace("ى", "ي")

        // Skip pure informational questions
        if ((norm.startsWith("ما هو") || norm.startsWith("ما هي") || norm.startsWith("كيف يعمل") ||
                norm.startsWith("what is") || norm.startsWith("explain")) && !norm.contains("تحديث")
        ) {
            return emptyList()
        }

        val actions = mutableListOf<GobleAppAction>()

        // Explicit reminders
        REMINDER_MIN_AR.find(text)?.let {
            val mins = it.groupValues[1].toIntOrNull()?.coerceIn(1, 10_080)
            val title = it.groupValues[2].trim()
            if (mins != null && title.isNotBlank()) actions.add(GobleAppAction.AddReminder(title, mins))
        } ?: REMINDER_HOUR_AR.find(text)?.let {
            val hrs = it.groupValues[1].toIntOrNull()?.coerceIn(1, 168)
            val title = it.groupValues[2].trim()
            if (hrs != null && title.isNotBlank()) actions.add(GobleAppAction.AddReminder(title, hrs * 60))
        } ?: REMINDER_EN.find(text)?.let {
            val num = it.groupValues[1].toIntOrNull()
            val unit = it.groupValues[2].lowercase()
            val title = it.groupValues[3].trim()
            if (num != null && title.isNotBlank()) {
                val mins = if (unit.startsWith("h")) num * 60 else num
                actions.add(GobleAppAction.AddReminder(title, mins.coerceIn(1, 10_080)))
            }
        }

        // Explicit memory saving
        MEMORY_AR.find(text)?.let {
            val content = it.groupValues[1].trim()
            if (content.length >= 3) actions.add(GobleAppAction.AddMemory(content))
        } ?: MEMORY_EN.find(text)?.let {
            val content = it.groupValues[1].trim()
            if (content.length >= 3) actions.add(GobleAppAction.AddMemory(content))
        }

        // User name
        NAME_AR.find(text)?.let {
            val name = it.groupValues[1].trim()
            if (name.isNotBlank()) actions.add(GobleAppAction.SetUserName(name))
        }

        val hasActionVerb = containsAny(
            norm,
            "غير", "حول", "بدل", "خلي", "اجعل", "فعل", "شغل", "ضع", "اوقف", "اطفئ", "اطفي",
            "عطل", "الغي", "وقف", "افتح", "روح", "اذهب", "انتقل", "كبر", "صغر", "رجع", "اعد",
            "change", "switch", "set", "turn on", "turn off", "enable", "disable", "open", "go to",
            "bigger", "smaller", "make", "activate", "deactivate", "toggle",
        )
        val hasEnable = containsAny(norm, "فعل", "شغل", "فتح", "enable", "turn on", "activate", "اريد تفعيل")
        val hasDisable = containsAny(norm, "اوقف", "اطفئ", "اطفي", "عطل", "الغي", "وقف", "بدون", "disable", "turn off", "stop", "deactivate")

        // Theme mode
        if (hasActionVerb || containsAny(norm, "الوضع الليلي", "الوضع الداكن", "الوضع الفاتح", "وضع amoled", "اموليد", "دارك مود", "لايت مود")) {
            when {
                containsAny(norm, "amoled", "اموليد", "اسود بالكامل", "اسود خالص") -> actions.add(GobleAppAction.SetTheme(ThemeMode.AMOLED))
                containsAny(norm, "داكن", "ليلي", "مظلم", "دارك", "dark") -> actions.add(GobleAppAction.SetTheme(ThemeMode.DARK))
                containsAny(norm, "فاتح", "نهاري", "مضيء", "لايت", "light") -> actions.add(GobleAppAction.SetTheme(ThemeMode.LIGHT))
                containsAny(norm, "ثيم تلقائي", "وضع تلقائي", "النظام", "system theme") -> actions.add(GobleAppAction.SetTheme(ThemeMode.SYSTEM))
            }
        }

        // Accent colors (supports all 18 presets + explicit hex)
        if (hasActionVerb || containsAny(norm, "لون التطبيق", "لون الثيم", "لون التمييز")) {
            val hexMatch = HEX_REGEX.find(text)
            if (hexMatch != null) {
                actions.add(GobleAppAction.SetCustomAccent(hexMatch.value))
            } else {
                val colorMatch: AccentPreset? = when {
                    containsAny(norm, "برتقالي", "اورنج", "orange") -> AccentPreset.ORANGE
                    containsAny(norm, "نيلي", "indigo") -> AccentPreset.INDIGO
                    containsAny(norm, "لافندر", "خزامي", "lavender") -> AccentPreset.LAVENDER
                    containsAny(norm, "بنفسجي", "موف", "violet", "purple") -> AccentPreset.VIOLET
                    containsAny(norm, "سماوي", "sky") -> AccentPreset.SKY
                    containsAny(norm, "جليدي", "سماوي فاتح", "cyan") -> AccentPreset.CYAN
                    containsAny(norm, "ازرق", "زرق", "blue") -> AccentPreset.BLUE
                    containsAny(norm, "فيروزي", "تركوازي", "teal") -> AccentPreset.TEAL
                    containsAny(norm, "زمردي", "emerald") -> AccentPreset.EMERALD
                    containsAny(norm, "ليموني", "lime") -> AccentPreset.LIME
                    containsAny(norm, "اخضر", "green") -> AccentPreset.GREEN
                    containsAny(norm, "ذهبي", "gold") -> AccentPreset.GOLD
                    containsAny(norm, "كهرماني", "amber") -> AccentPreset.AMBER
                    containsAny(norm, "مرجاني", "coral") -> AccentPreset.CORAL
                    containsAny(norm, "قرمزي", "احمر", "crimson", "red") -> AccentPreset.CRIMSON
                    containsAny(norm, "فوشيا", "ماجنتا", "fuchsia") -> AccentPreset.FUCHSIA
                    containsAny(norm, "وردي", "زهري", "بينك", "rose", "pink") -> AccentPreset.ROSE
                    containsAny(norm, "رمادي", "سلفر", "رصاصي", "slate") -> AccentPreset.SLATE
                    else -> null
                }
                if (colorMatch != null && (containsAny(norm, "لون", "ثيم", "تمييز", "color", "accent", "theme") || actions.isEmpty())) {
                    actions.add(GobleAppAction.SetAccent(colorMatch))
                }
            }
        }

        // Font scale
        when {
            containsAny(norm, "كبر الخط", "خط اكبر", "زياده حجم الخط", "bigger font", "larger font", "increase font") ->
                actions.add(GobleAppAction.SetFontScale(1.18f))
            containsAny(norm, "صغر الخط", "خط اصغر", "تقليل حجم الخط", "smaller font", "decrease font") ->
                actions.add(GobleAppAction.SetFontScale(0.90f))
            containsAny(norm, "الخط الطبيعي", "خط عادي", "حجم الخط الافتراضي", "reset font", "default font") ->
                actions.add(GobleAppAction.SetFontScale(1.0f))
        }

        // Motion mode
        if (containsAny(norm, "حركه", "انيميشن", "motion", "animation")) {
            when {
                hasDisable -> actions.add(GobleAppAction.SetMotionMode(MotionMode.NONE))
                containsAny(norm, "خفف", "مخفف", "بسيط", "reduc") -> actions.add(GobleAppAction.SetMotionMode(MotionMode.REDUCED))
                hasEnable || containsAny(norm, "كامل", "full") -> actions.add(GobleAppAction.SetMotionMode(MotionMode.FULL))
            }
        }

        // Response style
        if (containsAny(norm, "اسلوب الرد", "طريقه الرد", "ردود", "style")) {
            when {
                containsAny(norm, "مختصر", "قصير", "concise", "short") -> actions.add(GobleAppAction.SetResponseStyle(ResponseStyle.CONCISE))
                containsAny(norm, "مفصل", "طويل", "detailed") -> actions.add(GobleAppAction.SetResponseStyle(ResponseStyle.DETAILED))
                containsAny(norm, "متوازن", "عادي", "balanced") -> actions.add(GobleAppAction.SetResponseStyle(ResponseStyle.BALANCED))
            }
        }

        // Feature toggles
        if (containsAny(norm, "بحث في الويب", "البحث المباشر", "البحث بالانترنت", "web search", "بحث الويب")) {
            if (hasDisable) actions.add(GobleAppAction.ToggleWebSearch(false))
            else if (hasEnable) actions.add(GobleAppAction.ToggleWebSearch(true))
        }
        if (containsAny(norm, "الذاكره", "memory") && !norm.contains("احفظ في الذاكره") && !norm.contains("افتح الذاكره")) {
            if (hasDisable) actions.add(GobleAppAction.ToggleMemory(false))
            else if (hasEnable) actions.add(GobleAppAction.ToggleMemory(true))
        }
        if (containsAny(norm, "البصمه", "قفل التطبيق", "قفل بالبصمه", "biometric", "app lock")) {
            if (hasDisable) actions.add(GobleAppAction.ToggleBiometric(false))
            else if (hasEnable) actions.add(GobleAppAction.ToggleBiometric(true))
        }
        if (containsAny(norm, "التاثيرات المحيطيه", "الاضاءه المحيطيه", "ambient")) {
            if (hasDisable) actions.add(GobleAppAction.ToggleAmbient(false))
            else if (hasEnable) actions.add(GobleAppAction.ToggleAmbient(true))
        }
        if (containsAny(norm, "المؤثرات الصوتيه", "اصوات الواجهه", "sound effects")) {
            if (hasDisable) actions.add(GobleAppAction.ToggleSound(false))
            else if (hasEnable) actions.add(GobleAppAction.ToggleSound(true))
        }

        // Model selection
        if (hasActionVerb && containsAny(norm, "نموذج", "موديل", "الذكاء", "وضع", "model")) {
            when {
                containsAny(norm, "متعمق", "عميق", "برو", "pro", "deep", "goble x") -> actions.add(GobleAppAction.SetModel("gemini-2.5-pro"))
                containsAny(norm, "خفيف", "light", "goble y") -> actions.add(GobleAppAction.SetModel("gemini-3.5-flash-lite-lite"))
                containsAny(norm, "سريع", "fast", "lit", "goble lit") -> actions.add(GobleAppAction.SetModel("gemini-3.5-flash-lite"))
            }
        }

        // Direct actions & navigation
        if (containsAny(norm, "تحقق من التحديث", "ابحث عن تحديث", "هل يوجد تحديث", "check for update", "check update")) {
            actions.add(GobleAppAction.CheckForUpdate)
        }
        if (containsAny(norm, "افتح الكاميرا", "صور بالكاميرا", "شغل الكاميرا", "open camera")) {
            actions.add(GobleAppAction.OpenCamera)
        }
        if (containsAny(norm, "افتح الصوت", "محادثه صوتيه", "دردشه صوتيه", "شغل الصوت", "open voice", "voice mode")) {
            actions.add(GobleAppAction.OpenVoice)
        }
        if (containsAny(norm, "محادثه مؤقته", "دردشه مؤقته", "temporary chat")) {
            actions.add(GobleAppAction.StartNewChat(temporary = true))
        } else if (containsAny(norm, "ابدا محادثه جديده", "محادثه جديده", "دردشه جديده", "new chat")) {
            actions.add(GobleAppAction.StartNewChat(temporary = false))
        }

        if (containsAny(norm, "افتح", "اذهب", "انتقل", "روح", "open", "go to")) {
            val route = when {
                containsAny(norm, "اعدادات", "الضبط", "settings") -> "settings"
                containsAny(norm, "مخرجات", "artifacts") -> "artifacts"
                containsAny(norm, "مشاريع", "projects") -> "projects"
                containsAny(norm, "مساعدين", "مساعدون", "assistants") -> "assistants"
                containsAny(norm, "ذاكره", "memory") -> "memory"
                containsAny(norm, "محفوظات", "saved") -> "saved"
                containsAny(norm, "ادوات", "tools") -> "tools"
                containsAny(norm, "رئيسيه", "home") -> "home"
                else -> null
            }
            if (route != null) actions.add(GobleAppAction.Navigate(route))
        }

        return actions.distinct()
    }

    fun describeActionsAr(actions: List<GobleAppAction>): String {
        if (actions.isEmpty()) return ""
        return actions.joinToString(" • ") { action ->
            when (action) {
                is GobleAppAction.SetTheme -> "تم تغيير الوضع إلى ${action.mode.labelAr}"
                is GobleAppAction.SetAccent -> "تم تغيير اللون إلى ${action.preset.labelAr}"
                is GobleAppAction.SetCustomAccent -> "تم تطبيق اللون ${action.hex}"
                is GobleAppAction.SetResponseStyle -> "أسلوب الرد: ${action.style.labelAr}"
                is GobleAppAction.SetFontScale -> "حجم الخط: ${(action.scale * 100).toInt()}%"
                is GobleAppAction.SetMotionMode -> "الحركة: ${action.mode.labelAr}"
                is GobleAppAction.SetModel -> "تم تبديل النموذج"
                is GobleAppAction.ToggleMemory -> if (action.enabled) "تم تفعيل الذاكرة" else "تم إيقاف الذاكرة"
                is GobleAppAction.ToggleWebSearch -> if (action.enabled) "تم تفعيل البحث في الويب" else "تم إيقاف البحث في الويب"
                is GobleAppAction.ToggleBiometric -> if (action.enabled) "تم تفعيل قفل البصمة" else "تم إيقاف قفل البصمة"
                is GobleAppAction.ToggleAmbient -> if (action.enabled) "تم تفعيل الإضاءة المحيطية" else "تم إيقاف الإضاءة المحيطية"
                is GobleAppAction.ToggleSound -> if (action.enabled) "تم تفعيل المؤثرات الصوتية" else "تم إيقاف المؤثرات الصوتية"
                is GobleAppAction.SetUserName -> "تم تحديث الاسم إلى ${action.name}"
                is GobleAppAction.Navigate -> "تم الانتقال إلى ${routeLabelAr(action.route)}"
                is GobleAppAction.StartNewChat -> if (action.temporary) "تم فتح محادثة مؤقتة" else "تم فتح محادثة جديدة"
                is GobleAppAction.AddMemory -> "تم الحفظ في الذاكرة"
                is GobleAppAction.AddReminder -> "تم ضبط تذكير بعد ${action.minutes} د"
                GobleAppAction.CheckForUpdate -> "جارٍ التحقق من التحديثات"
                GobleAppAction.OpenCamera -> "جارٍ فتح الكاميرا"
                GobleAppAction.OpenVoice -> "جارٍ فتح المحادثة الصوتية"
            }
        }
    }

    private fun routeLabelAr(route: String): String = when (route) {
        "home" -> "الرئيسية"
        "chat" -> "المحادثة"
        "artifacts" -> "المخرجات"
        "projects" -> "المشاريع"
        "assistants" -> "المساعدين"
        "memory" -> "الذاكرة"
        "saved" -> "المحفوظات"
        "tools" -> "الأدوات"
        "settings" -> "الإعدادات"
        else -> route
    }

    private fun containsAny(text: String, vararg terms: String): Boolean = terms.any { text.contains(it) }
}
