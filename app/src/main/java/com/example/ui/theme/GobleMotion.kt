package com.example.ui.theme

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.domain.model.MotionMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single source of truth for all GOBLE motion timings, springs, and physics.
 * No scattered animation magic numbers inside screens.
 */
object GobleMotion {
    const val PRESS_MS = 120
    const val PRESS_SCALE = 0.96f
    const val ENTER_MS = 220
    val ENTER_OFFSET: Dp = 12.dp
    const val SCREEN_MS = 300
    const val SHEET_MS = 350
    const val TRANSITION_MS = 250
    const val STAGGER_MS = 60L
    const val SPRING_DAMPING = 0.8f
    const val SPRING_STIFFNESS = 400f
    const val THEME_REVEAL_MS = 450
    const val SPLASH_DRAW_MS = 920
    const val SPLASH_HOLD_MS = 380L
    const val AMBIENT_CYCLE_MS = 14_000
    const val SHIMMER_CYCLE_MS = 1_300
    const val THINK_SPIN_MS = 1_400
    const val THINK_PULSE_MS = 950
    const val FLOAT_CYCLE_MS = 2_600
    const val CARET_BLINK_MS = 520
    const val SHAKE_MS = 380
    const val COPY_CHECK_MS = 320
    const val COPY_RESET_MS = 1_800L
    const val REGEN_SPIN_MS = 460
    const val LIKE_BURST_MS = 550
    const val ATTACH_ROTATE_DEG = 45f
    const val DRAWER_BG_SCALE = 0.955f
    const val DRAWER_BG_CORNER_DP = 24f

    fun <T> springSpec(
        dampingRatio: Float = SPRING_DAMPING,
        stiffness: Float = SPRING_STIFFNESS,
    ): FiniteAnimationSpec<T> = spring(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
    )

    fun pressFloatSpec(config: GobleMotionConfig): AnimationSpec<Float> =
        if (config.isNone) tween(0) else tween(config.scaleDuration(PRESS_MS), easing = FastOutSlowInEasing)

    fun enterFloatSpec(config: GobleMotionConfig): AnimationSpec<Float> =
        if (config.isNone) tween(0) else tween(config.scaleDuration(ENTER_MS), easing = FastOutSlowInEasing)

    fun screenTween(config: GobleMotionConfig): AnimationSpec<Float> =
        if (config.isNone) tween(0) else tween(config.scaleDuration(SCREEN_MS), easing = FastOutSlowInEasing)

    fun sheetTween(config: GobleMotionConfig): AnimationSpec<Float> =
        if (config.isNone) tween(0) else tween(config.scaleDuration(SHEET_MS), easing = FastOutSlowInEasing)
}

@Immutable
data class GobleMotionConfig(
    val userMode: MotionMode = MotionMode.FULL,
    val systemReduceMotion: Boolean = false,
    val powerSaveMode: Boolean = false,
    val ambientPrefEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = false,
) {
    val effectiveMode: MotionMode
        get() = when {
            userMode == MotionMode.NONE || systemReduceMotion -> MotionMode.NONE
            userMode == MotionMode.REDUCED || powerSaveMode -> MotionMode.REDUCED
            else -> MotionMode.FULL
        }

    val isNone: Boolean get() = effectiveMode == MotionMode.NONE
    val isReduced: Boolean get() = effectiveMode == MotionMode.REDUCED
    val isFull: Boolean get() = effectiveMode == MotionMode.FULL

    val allowLooping: Boolean get() = effectiveMode == MotionMode.FULL
    val allowParticles: Boolean get() = effectiveMode == MotionMode.FULL
    val allowStagger: Boolean get() = effectiveMode != MotionMode.NONE
    val allowAmbient: Boolean get() = ambientPrefEnabled && effectiveMode == MotionMode.FULL
    val allowDrawerParallax: Boolean get() = effectiveMode != MotionMode.NONE
    val allowThemeReveal: Boolean get() = effectiveMode != MotionMode.NONE

    fun scaleDuration(ms: Int): Int = when (effectiveMode) {
        MotionMode.FULL -> ms
        MotionMode.REDUCED -> (ms * 0.6f).toInt().coerceAtLeast(60)
        MotionMode.NONE -> 0
    }

    fun staggerDelay(index: Int): Long = when (effectiveMode) {
        MotionMode.FULL -> index * GobleMotion.STAGGER_MS
        MotionMode.REDUCED -> index * (GobleMotion.STAGGER_MS / 2)
        MotionMode.NONE -> 0L
    }
}

val LocalGobleMotion = staticCompositionLocalOf { GobleMotionConfig() }

fun readSystemReduceMotion(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    scale == 0f
}.getOrDefault(false)

fun readPowerSaveMode(context: Context): Boolean = runCatching {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    pm?.isPowerSaveMode == true
}.getOrDefault(false)

/**
 * Returns true only when lifecycle is RESUMED and motion config allows looping animations.
 * Keeps mid-range devices (e.g., Realme C71) cool and battery-friendly when offscreen/backgrounded.
 */
@Composable
fun rememberLoopsActive(): Boolean {
    val motion = LocalGobleMotion.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return motion.allowLooping && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
}

/**
 * Tactile press scale (120ms -> 0.96f) executed purely on graphicsLayer to avoid recomposition.
 * Safe to combine alongside clickable/IconButton since it observes pointer state without consuming clicks.
 */
fun Modifier.goblePressScale(
    enabled: Boolean = true,
    targetScale: Float = GobleMotion.PRESS_SCALE,
): Modifier = composed {
    val motion = LocalGobleMotion.current
    if (!enabled || motion.isNone) return@composed this
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = GobleMotion.pressFloatSpec(motion),
        label = "goble_press_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * Soft fade + upward 12dp entrance with optional stagger delay.
 * Uses graphicsLayer lambdas so parent/child layouts don't recompose per frame.
 */
fun Modifier.gobleEnter(
    key: Any = Unit,
    delayMs: Long = 0L,
    offsetY: Dp = GobleMotion.ENTER_OFFSET,
): Modifier = composed {
    val motion = LocalGobleMotion.current
    if (motion.isNone) return@composed this
    val density = LocalDensity.current
    val startOffsetPx = remember(density, offsetY) { with(density) { offsetY.toPx() } }
    val progress = remember(key) { Animatable(0f) }

    LaunchedEffect(key, motion.effectiveMode) {
        if (delayMs > 0L) kotlinx.coroutines.delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motion.scaleDuration(GobleMotion.ENTER_MS),
                easing = FastOutSlowInEasing,
            ),
        )
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * startOffsetPx
    }
}

/**
 * Gentle floating drift for empty-state icons. Pauses automatically when backgrounded or in power-save/reduced/none.
 */
fun Modifier.gobleFloating(
    amplitude: Dp = 5.dp,
): Modifier = composed {
    val loopsActive = rememberLoopsActive()
    if (!loopsActive) return@composed this
    val density = LocalDensity.current
    val ampPx = remember(density, amplitude) { with(density) { amplitude.toPx() } }
    val infinite = rememberInfiniteTransition(label = "goble_float")
    val shift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(GobleMotion.FLOAT_CYCLE_MS, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "goble_float_y",
    )
    this.graphicsLayer {
        translationY = shift * ampPx
    }
}

/**
 * Subtle horizontal shake triggered whenever [trigger] increments to a non-zero value (e.g. error state).
 */
fun Modifier.gobleShake(
    trigger: Int,
    distance: Dp = 8.dp,
): Modifier = composed {
    val motion = LocalGobleMotion.current
    if (motion.isNone) return@composed this
    val density = LocalDensity.current
    val distPx = remember(density, distance) { with(density) { distance.toPx() } }
    val offset = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            offset.snapTo(0f)
            val stepMs = motion.scaleDuration(GobleMotion.SHAKE_MS / 6).coerceAtLeast(30)
            listOf(-1f, 0.85f, -0.6f, 0.35f, -0.15f, 0f).forEach { factor ->
                offset.animateTo(
                    targetValue = distPx * factor,
                    animationSpec = tween(stepMs, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    this.graphicsLayer {
        translationX = offset.value
    }
}

/**
 * Lightweight GPU radial gradient background that drifts slowly when ambient effects are enabled.
 * Zero live blur — safe and smooth on mid-range GPUs (e.g. Realme C71).
 */
fun Modifier.gobleAmbientBackground(
    accentColor: Color,
    isDark: Boolean,
    enabled: Boolean,
): Modifier = composed {
    val loopsActive = rememberLoopsActive()
    if (!enabled) return@composed this

    val phase = if (loopsActive) {
        val infinite = rememberInfiniteTransition(label = "goble_ambient")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(GobleMotion.AMBIENT_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambient_phase",
        )
        p
    } else {
        0.7f
    }

    val isGlass = LocalGobleColors.current.liquidGlass
    val primaryAlpha = when {
        isGlass && isDark -> 0.22f
        isGlass -> 0.16f
        isDark -> 0.11f
        else -> 0.08f
    }
    val secondaryAlpha = when {
        isGlass && isDark -> 0.14f
        isGlass -> 0.10f
        isDark -> 0.06f
        else -> 0.045f
    }

    this.drawBehind {
        val cx1 = size.width * (0.28f + 0.14f * cos(phase))
        val cy1 = size.height * (0.20f + 0.09f * sin(phase))
        val cx2 = size.width * (0.76f + 0.12f * sin(phase * 0.8f))
        val cy2 = size.height * (0.62f + 0.08f * cos(phase * 0.8f))
        val radius1 = size.maxDimension * 0.58f
        val radius2 = size.maxDimension * 0.50f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = primaryAlpha), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = radius1,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = secondaryAlpha), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = radius2,
            ),
        )
    }
}
