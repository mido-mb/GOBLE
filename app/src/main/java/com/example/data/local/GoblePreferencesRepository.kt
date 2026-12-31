package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.security.TokenCipher
import com.example.domain.model.AVAILABLE_MODEL_OPTIONS
import com.example.domain.model.AccentPreset
import com.example.domain.model.DEFAULT_MODEL_ID
import com.example.domain.model.GoblePreferences
import com.example.domain.model.MotionMode
import com.example.domain.model.ResponseStyle
import com.example.domain.model.ThemeMode
import com.example.ui.theme.GobleFastThemePrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gobleDataStore: DataStore<Preferences> by preferencesDataStore(name = "goble_prefs")

class GoblePreferencesRepository(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val SERVER_URL = stringPreferencesKey("server_url")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val ENCRYPTED_TOKEN = stringPreferencesKey("encrypted_activation_token")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val RESPONSE_STYLE_BAR_ENABLED = booleanPreferencesKey("response_style_bar_enabled")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val REMAINING_QUOTA = intPreferencesKey("remaining_quota")
        val LAST_DRAFT = stringPreferencesKey("last_draft")
        val WEB_SEARCH_ENABLED = booleanPreferencesKey("web_search_enabled")
        val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
        val MOTION_MODE = stringPreferencesKey("motion_mode")
        val AMBIENT_EFFECTS_ENABLED = booleanPreferencesKey("ambient_effects_enabled")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val HOME_BACKGROUND = stringPreferencesKey("home_background_uri")
        val CHAT_BACKGROUND = stringPreferencesKey("chat_background_uri")
        val CHAT_BACKGROUND_VIDEO = booleanPreferencesKey("chat_background_is_video")
    }

    val preferences: Flow<GoblePreferences> = context.gobleDataStore.data.map { prefs ->
        val encrypted = prefs[Keys.ENCRYPTED_TOKEN].orEmpty()
        val resolvedTheme = ThemeMode.fromId(prefs[Keys.THEME_MODE])
        val resolvedAccent = AccentPreset.fromId(prefs[Keys.ACCENT_PRESET])
        val resolvedHex = prefs[Keys.CUSTOM_ACCENT_HEX].orEmpty().ifBlank { "#FE6217" }
        GobleFastThemePrefs.saveThemeMode(context, resolvedTheme)
        GobleFastThemePrefs.saveAccent(context, resolvedAccent, resolvedHex)
        GoblePreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            serverUrl = "https://goble.mido11mb.workers.dev",
            modelName = prefs[Keys.MODEL_NAME]?.takeIf { id -> AVAILABLE_MODEL_OPTIONS.any { it.id == id } } ?: DEFAULT_MODEL_ID,
            hasActivationToken = true,
            themeMode = resolvedTheme,
            accentPreset = resolvedAccent,
            customAccentHex = resolvedHex,
            responseStyle = ResponseStyle.fromId(prefs[Keys.RESPONSE_STYLE]),
            responseStyleBarEnabled = prefs[Keys.RESPONSE_STYLE_BAR_ENABLED] ?: false,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            remainingQuota = prefs[Keys.REMAINING_QUOTA],
            lastDraft = prefs[Keys.LAST_DRAFT].orEmpty(),
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: true,
            demoModeEnabled = false,
            motionMode = MotionMode.fromId(prefs[Keys.MOTION_MODE]),
            ambientEffectsEnabled = prefs[Keys.AMBIENT_EFFECTS_ENABLED] ?: true,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: false,
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: false,
            homeBackgroundUri = prefs[Keys.HOME_BACKGROUND] ?: "android.resource://com.goble.app/raw/default_background",
            chatBackgroundUri = prefs[Keys.CHAT_BACKGROUND] ?: "android.resource://com.goble.app/raw/default_background",
            chatBackgroundIsVideo = prefs[Keys.CHAT_BACKGROUND_VIDEO] ?: true,
        )
    }

    suspend fun getDecryptedToken(): String {
        val encrypted = context.gobleDataStore.data.first()[Keys.ENCRYPTED_TOKEN].orEmpty()
        return if (encrypted.isBlank()) "" else TokenCipher.decrypt(encrypted)
    }

    suspend fun saveServerConfig(url: String, token: String?, modelName: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanModel = modelName.trim().ifBlank { DEFAULT_MODEL_ID }
        context.gobleDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = cleanUrl
            prefs[Keys.MODEL_NAME] = cleanModel
            if (token != null) {
                val trimmed = token.trim()
                prefs[Keys.ENCRYPTED_TOKEN] = if (trimmed.isEmpty()) "" else TokenCipher.encrypt(trimmed)
            }
        }
    }

    suspend fun setUserName(name: String) {
        context.gobleDataStore.edit { it[Keys.USER_NAME] = name.trim().take(32) }
    }

    suspend fun setModelName(modelId: String) {
        context.gobleDataStore.edit { it[Keys.MODEL_NAME] = modelId.trim().ifBlank { DEFAULT_MODEL_ID } }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        GobleFastThemePrefs.saveAccent(context, preset)
        context.gobleDataStore.edit { it[Keys.ACCENT_PRESET] = preset.id }
    }

    suspend fun setCustomAccentHex(hex: String) {
        GobleFastThemePrefs.saveAccent(context, AccentPreset.CUSTOM, hex)
        context.gobleDataStore.edit {
            it[Keys.CUSTOM_ACCENT_HEX] = hex.trim()
            it[Keys.ACCENT_PRESET] = AccentPreset.CUSTOM.id
        }
    }

    suspend fun setDemoModeEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.DEMO_MODE_ENABLED] = enabled }
    }

    suspend fun setMotionMode(mode: MotionMode) {
        context.gobleDataStore.edit { it[Keys.MOTION_MODE] = mode.id }
    }

    suspend fun setAmbientEffectsEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.AMBIENT_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setBackgrounds(homeUri: String, chatUri: String, chatIsVideo: Boolean) {
        context.gobleDataStore.edit { prefs ->
            prefs[Keys.HOME_BACKGROUND] = homeUri
            prefs[Keys.CHAT_BACKGROUND] = chatUri
            prefs[Keys.CHAT_BACKGROUND_VIDEO] = chatIsVideo
        }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.SOUND_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
    }

    suspend fun clearServerToken() {
        context.gobleDataStore.edit { it[Keys.ENCRYPTED_TOKEN] = "" }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        GobleFastThemePrefs.saveThemeMode(context, mode)
        context.gobleDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.gobleDataStore.edit { it[Keys.RESPONSE_STYLE] = style.id }
    }

    suspend fun setResponseStyleBarEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.RESPONSE_STYLE_BAR_ENABLED] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.gobleDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setWebSearchEnabled(enabled: Boolean) {
        context.gobleDataStore.edit { it[Keys.WEB_SEARCH_ENABLED] = enabled }
    }

    suspend fun setRemainingQuota(remaining: Int?) {
        context.gobleDataStore.edit { prefs ->
            if (remaining == null) prefs.remove(Keys.REMAINING_QUOTA)
            else prefs[Keys.REMAINING_QUOTA] = remaining.coerceAtLeast(0)
        }
    }

    suspend fun saveDraft(draft: String) {
        context.gobleDataStore.edit { it[Keys.LAST_DRAFT] = draft }
    }

    suspend fun clearAllPreferencesKeepingServer() {
        context.gobleDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_DRAFT)
            prefs.remove(Keys.REMAINING_QUOTA)
        }
    }
}
