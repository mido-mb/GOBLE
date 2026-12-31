package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AccentPreset
import com.example.domain.model.MotionMode
import com.example.domain.model.ThemeMode
import com.example.domain.model.bestOnColor
import com.example.domain.model.parseHexColorOrNull

@Immutable
data class GobleColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val codeBg: Color,
    val codeHeader: Color,
    val codeBorder: Color,
    val codeText: Color,
    val codeComment: Color,
    val codeString: Color,
    val codeKeyword: Color,
    val highlightMatch: Color,
    val liquidGlass: Boolean = false,
    val glassHighlight: Color = border,
    val glassLowlight: Color = border,
    // Compatibility aliases so every component reads tokens cleanly
    val cardBorder: Color = border,
    val userBubble: Color = surfaceAlt,
    val composerBg: Color = surface,
    val pillBg: Color = surfaceAlt,
) {
    fun glassBorderBrush(): Brush = if (liquidGlass) {
        Brush.linearGradient(listOf(glassHighlight, glassLowlight, border.copy(alpha = 0.35f)))
    } else {
        Brush.linearGradient(listOf(border, border))
    }

    fun glassSurfaceBrush(): Brush = if (liquidGlass) {
        val topTint = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.52f)
        Brush.verticalGradient(listOf(topTint, surface))
    } else {
        Brush.verticalGradient(listOf(surface, surface))
    }
}

private val DefaultTokens = GobleColors(
    isDark = false,
    isAmoled = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceAlt = LightSurfaceAlt,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    accent = LightDefaultAccent,
    onAccent = LightDefaultOnAccent,
    accentSoft = LightDefaultAccent.copy(alpha = 0.12f),
    success = LightSuccess,
    warning = LightWarning,
    error = LightError,
    codeBg = CodeBlockBg,
    codeHeader = CodeBlockHeader,
    codeBorder = CodeBlockBorder,
    codeText = CodeBlockText,
    codeComment = CodeBlockComment,
    codeString = CodeBlockString,
    codeKeyword = CodeBlockKeyword,
    highlightMatch = HighlightLight,
)

val LocalGobleColors = staticCompositionLocalOf { DefaultTokens }
val LocalReduceMotion = staticCompositionLocalOf { false }

// Shape tokens: buttons 12, cards 16, composer 26, sheets 28dp
val GobleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

fun resolveAccentPair(
    preset: AccentPreset,
    customHex: String,
    isDark: Boolean,
): Pair<Color, Color> {
    if (preset == AccentPreset.CUSTOM) {
        val parsed = parseHexColorOrNull(customHex)
            ?: return if (isDark) DarkDefaultAccent to DarkDefaultOnAccent else LightDefaultAccent to LightDefaultOnAccent
        return parsed to bestOnColor(parsed)
    }
    val hex = if (isDark) preset.darkHex else preset.lightHex
    val onHex = if (isDark) preset.darkOnHex else preset.lightOnHex
    val accent = parseHexColorOrNull(hex) ?: if (isDark) DarkDefaultAccent else LightDefaultAccent
    val onAccent = parseHexColorOrNull(onHex) ?: bestOnColor(accent)
    return accent to onAccent
}

@Composable
fun GobleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.VIOLET,
    customAccentHex: String = "#5B5BD6",
    motionMode: MotionMode = MotionMode.FULL,
    ambientEffectsEnabled: Boolean = true,
    soundEffectsEnabled: Boolean = false,
    liquidGlassEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val (rawAccent, rawOnAccent) = resolveAccentPair(accentPreset, customAccentHex, isDark)
    val context = LocalContext.current
    val systemReduceMotion = remember(context) { readSystemReduceMotion(context) }
    val powerSaveMode = remember(context) { readPowerSaveMode(context) }
    val motionConfig = remember(motionMode, systemReduceMotion, powerSaveMode, ambientEffectsEnabled, soundEffectsEnabled) {
        GobleMotionConfig(
            userMode = motionMode,
            systemReduceMotion = systemReduceMotion,
            powerSaveMode = powerSaveMode,
            ambientPrefEnabled = ambientEffectsEnabled,
            soundEffectsEnabled = soundEffectsEnabled,
        )
    }

    // Smooth accent color transition across the entire app
    val colorSpec = tween<Color>(
        durationMillis = motionConfig.scaleDuration(GobleMotion.SCREEN_MS),
        easing = FastOutSlowInEasing,
    )
    val accent by animateColorAsState(rawAccent, colorSpec, label = "theme_accent")
    val onAccent by animateColorAsState(rawOnAccent, colorSpec, label = "theme_on_accent")

    val targetBg = when {
        isAmoled -> AmoledBackground
        isDark -> DarkBackground
        else -> LightBackground
    }
    val targetSurface = when {
        liquidGlassEnabled && isAmoled -> Color(0xFF141418).copy(alpha = 0.62f)
        liquidGlassEnabled && isDark -> DarkSurface.copy(alpha = 0.60f)
        liquidGlassEnabled -> Color.White.copy(alpha = 0.66f)
        isAmoled -> AmoledSurface
        isDark -> DarkSurface
        else -> LightSurface
    }
    val targetSurfaceAlt = when {
        liquidGlassEnabled && isAmoled -> Color(0xFF1E1E24).copy(alpha = 0.56f)
        liquidGlassEnabled && isDark -> DarkSurfaceAlt.copy(alpha = 0.52f)
        liquidGlassEnabled -> Color.White.copy(alpha = 0.50f)
        isAmoled -> AmoledSurfaceAlt
        isDark -> DarkSurfaceAlt
        else -> LightSurfaceAlt
    }
    val targetBorder = when {
        liquidGlassEnabled && isDark -> Color.White.copy(alpha = 0.22f)
        liquidGlassEnabled -> Color.White.copy(alpha = 0.78f)
        isAmoled -> AmoledBorder
        isDark -> DarkBorder
        else -> LightBorder
    }

    val background by animateColorAsState(targetBg, colorSpec, label = "theme_bg")
    val surface by animateColorAsState(targetSurface, colorSpec, label = "theme_surface")
    val surfaceAlt by animateColorAsState(targetSurfaceAlt, colorSpec, label = "theme_surface_alt")
    val border by animateColorAsState(targetBorder, colorSpec, label = "theme_border")

    val tokens = GobleColors(
        isDark = isDark,
        isAmoled = isAmoled,
        background = background,
        surface = surface,
        surfaceAlt = surfaceAlt,
        border = border,
        textPrimary = if (isDark) DarkTextPrimary else LightTextPrimary,
        textSecondary = if (isDark) DarkTextSecondary else LightTextSecondary,
        accent = accent,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = if (isDark) 0.16f else 0.12f),
        success = if (isDark) DarkSuccess else LightSuccess,
        warning = if (isDark) DarkWarning else LightWarning,
        error = if (isDark) DarkError else LightError,
        codeBg = CodeBlockBg,
        codeHeader = CodeBlockHeader,
        codeBorder = if (isAmoled) AmoledBorder else CodeBlockBorder,
        codeText = CodeBlockText,
        codeComment = CodeBlockComment,
        codeString = CodeBlockString,
        codeKeyword = if (isDark) accent else DarkDefaultAccent,
        highlightMatch = accent.copy(alpha = if (isDark) 0.28f else 0.18f),
        liquidGlass = liquidGlassEnabled,
        glassHighlight = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.92f),
        glassLowlight = if (isDark) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.18f),
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.surfaceAlt,
            onSecondaryContainer = tokens.textPrimary,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceAlt,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.background,
            surfaceContainerLow = tokens.surface,
            surfaceContainer = tokens.surfaceAlt,
            surfaceContainerHigh = tokens.surfaceAlt,
            surfaceContainerHighest = tokens.border,
            outline = tokens.border,
            outlineVariant = tokens.border,
            error = tokens.error,
            onError = tokens.background,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.surfaceAlt,
            onSecondaryContainer = tokens.textPrimary,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceAlt,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.surface,
            surfaceContainerLow = tokens.background,
            surfaceContainer = tokens.surfaceAlt,
            surfaceContainerHigh = tokens.surfaceAlt,
            surfaceContainerHighest = tokens.border,
            outline = tokens.border,
            outlineVariant = tokens.border,
            error = tokens.error,
            onError = Color.White,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalGobleColors provides tokens,
        LocalReduceMotion provides motionConfig.isNone,
        LocalGobleMotion provides motionConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GobleTypography,
            shapes = GobleShapes,
            content = content,
        )
    }
}
