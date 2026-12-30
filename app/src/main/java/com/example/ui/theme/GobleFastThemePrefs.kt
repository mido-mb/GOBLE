package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.domain.model.AccentPreset
import com.example.domain.model.GoblePreferences
import com.example.domain.model.ThemeMode

/**
 * Synchronous SharedPreferences mirror for theme mode, accent preset, and custom hex.
 * Ensures Frame 0 of the splash animation renders the exact user-selected theme color
 * before DataStore emits asynchronously, and safely syncs the launcher icon alias on stop.
 */
object GobleFastThemePrefs {
    private const val PREFS_NAME = "goble_fast_theme"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_ID = "accent_id"
    private const val KEY_CUSTOM_HEX = "custom_hex"
    private const val KEY_APPLIED_ICON_ID = "applied_launcher_icon_id"

    private val ICON_ALIAS_MAP: Map<AccentPreset, String> = mapOf(
        AccentPreset.ORANGE to "com.example.LauncherIconOrange",
        AccentPreset.VIOLET to "com.example.LauncherIconViolet",
        AccentPreset.INDIGO to "com.example.LauncherIconIndigo",
        AccentPreset.LAVENDER to "com.example.LauncherIconLavender",
        AccentPreset.BLUE to "com.example.LauncherIconBlue",
        AccentPreset.SKY to "com.example.LauncherIconSky",
        AccentPreset.CYAN to "com.example.LauncherIconCyan",
        AccentPreset.TEAL to "com.example.LauncherIconTeal",
        AccentPreset.EMERALD to "com.example.LauncherIconEmerald",
        AccentPreset.GREEN to "com.example.LauncherIconGreen",
        AccentPreset.LIME to "com.example.LauncherIconLime",
        AccentPreset.GOLD to "com.example.LauncherIconGold",
        AccentPreset.AMBER to "com.example.LauncherIconAmber",
        AccentPreset.CORAL to "com.example.LauncherIconCoral",
        AccentPreset.CRIMSON to "com.example.LauncherIconCrimson",
        AccentPreset.ROSE to "com.example.LauncherIconRose",
        AccentPreset.FUCHSIA to "com.example.LauncherIconFuchsia",
        AccentPreset.SLATE to "com.example.LauncherIconSlate",
    )

    data class Snapshot(
        val themeMode: ThemeMode,
        val accentPreset: AccentPreset,
        val customAccentHex: String,
    ) {
        fun applyTo(prefs: GoblePreferences): GoblePreferences = prefs.copy(
            themeMode = themeMode,
            accentPreset = accentPreset,
            customAccentHex = customAccentHex,
        )
    }

    fun read(context: Context): Snapshot {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = ThemeMode.fromId(sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.id))
        val accent = AccentPreset.fromId(sp.getString(KEY_ACCENT_ID, AccentPreset.ORANGE.id))
        val custom = sp.getString(KEY_CUSTOM_HEX, "#FE6217").orEmpty().ifBlank { "#FE6217" }
        return Snapshot(mode, accent, custom)
    }

    fun saveThemeMode(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.id)
            .apply()
    }

    fun saveAccent(context: Context, preset: AccentPreset, customHex: String? = null) {
        val ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACCENT_ID, preset.id)
        if (!customHex.isNullOrBlank()) {
            ed.putString(KEY_CUSTOM_HEX, customHex.trim())
        }
        ed.apply()
    }

    fun resolveIconPreset(preset: AccentPreset): AccentPreset {
        return if (preset == AccentPreset.CUSTOM) AccentPreset.ORANGE else preset
    }

    /**
     * Switches the home-screen launcher icon alias to match the user's selected accent preset.
     * Safe to invoke from Activity.onStop() so active UI never flickers or gets killed mid-tap.
     */
    fun syncLauncherIconIfNeeded(context: Context) {
        runCatching {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val desired = resolveIconPreset(AccentPreset.fromId(sp.getString(KEY_ACCENT_ID, AccentPreset.ORANGE.id)))
            val appliedId = sp.getString(KEY_APPLIED_ICON_ID, AccentPreset.ORANGE.id)
            if (appliedId == desired.id) return

            val pm = context.packageManager
            val desiredClass = ICON_ALIAS_MAP[desired] ?: return
            val desiredComponent = ComponentName(context.packageName, desiredClass)

            // Enable target FIRST so the app always has an active launcher entry
            pm.setComponentEnabledSetting(
                desiredComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )

            // Disable all other aliases
            ICON_ALIAS_MAP.forEach { (preset, className) ->
                if (preset != desired) {
                    val comp = ComponentName(context.packageName, className)
                    if (pm.getComponentEnabledSetting(comp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            comp,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP,
                        )
                    }
                }
            }

            sp.edit().putString(KEY_APPLIED_ICON_ID, desired.id).apply()
        }
    }
}
