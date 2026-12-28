package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.rememberLoopsActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Self-drawing checkmark Canvas animation (used when copying message or code block).
 */
@Composable
fun AnimatedCheckmark(
    tint: Color,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val motion = LocalGobleMotion.current
    val progress = remember { Animatable(if (motion.isNone) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!motion.isNone) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(motion.scaleDuration(GobleMotion.COPY_CHECK_MS), easing = FastOutSlowInEasing),
            )
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val fullPath = Path().apply {
            moveTo(w * 0.20f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        val measure = PathMeasure()
        measure.setPath(fullPath, false)
        val seg = Path()
        measure.getSegment(0f, measure.length * progress.value, seg, true)
        drawPath(
            path = seg,
            color = tint,
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Subtle shimmer text for "يفكر..." while waiting for first token.
 */
@Composable
fun ShimmerText(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()

    if (!loopsActive) {
        Text(
            text = text,
            style = style,
            color = tokens.textSecondary,
            modifier = modifier,
        )
        return
    }

    val infinite = rememberInfiniteTransition(label = "shimmer_text")
    val shift by infinite.animateFloat(
        initialValue = -120f,
        targetValue = 280f,
        animationSpec = infiniteRepeatable(
            animation = tween(GobleMotion.SHIMMER_CYCLE_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )

    val brush = Brush.linearGradient(
        colors = listOf(tokens.textSecondary, tokens.textPrimary, tokens.accent, tokens.textSecondary),
        start = Offset(shift - 80f, 0f),
        end = Offset(shift + 80f, 0f),
    )
    Text(
        text = text,
        style = style.copy(brush = brush),
        modifier = modifier,
    )
}

/**
 * Like button with spring bounce and tiny Canvas particle burst on activation.
 */
@Composable
fun LikeBurstButton(
    liked: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    var burstCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(burstCount) {
        if (burstCount > 0 && !motion.isNone) {
            launch {
                scale.snapTo(0.75f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.45f,
                        stiffness = GobleMotion.SPRING_STIFFNESS,
                    ),
                )
            }
            if (motion.allowParticles) {
                burst.snapTo(0f)
                burst.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(GobleMotion.LIKE_BURST_MS, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (motion.allowParticles && burst.value > 0f && burst.value < 1f) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val p = burst.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.48f
                val count = 6
                repeat(count) { i ->
                    val angle = (i * (360f / count) - 90f) * PI / 180.0
                    val r = 6f + p * maxR
                    val pos = Offset(
                        center.x + (cos(angle) * r).toFloat(),
                        center.y + (sin(angle) * r).toFloat(),
                    )
                    drawCircle(
                        color = tokens.accent.copy(alpha = alpha),
                        radius = (3.4f * (1f - p * 0.5f)).dp.toPx(),
                        center = pos,
                    )
                }
            }
        }

        IconButton(
            onClick = {
                if (!liked) burstCount++
                onClick()
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.ThumbUp,
                contentDescription = contentDescription,
                tint = if (liked) tokens.accent else tokens.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

/**
 * Regenerate icon button that rotates smoothly 360° when clicked.
 */
@Composable
fun RotatingRegenerateButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    IconButton(
        onClick = {
            if (!motion.isNone) {
                scope.launch {
                    val start = rotation.value
                    rotation.animateTo(
                        targetValue = start + 360f,
                        animationSpec = tween(motion.scaleDuration(GobleMotion.REGEN_SPIN_MS), easing = FastOutSlowInEasing),
                    )
                }
            }
            onClick()
        },
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = contentDescription,
            tint = tokens.textSecondary,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer { rotationZ = rotation.value },
        )
    }
}

/**
 * Voice mode undulating orb reacting directly to microphone RMS amplitude when listening,
 * orbital pulse when thinking, and rhythmic breathing rings when speaking.
 */
enum class VoiceOrbState { IDLE, LISTENING, THINKING, SPEAKING }

@Composable
fun GobleVoiceOrb(
    state: VoiceOrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()

    val phase: Float
    val breathe: Float
    if (loopsActive) {
        val infinite = rememberInfiniteTransition(label = "voice_orb")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(if (state == VoiceOrbState.THINKING) 1_600 else 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_phase",
        )
        val b by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_100, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_breathe",
        )
        phase = p
        breathe = b
    } else {
        phase = 0f
        breathe = 0.5f
    }

    val safeAmp = amplitude.coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val baseR = this.size.minDimension * 0.28f

        when (state) {
            VoiceOrbState.IDLE -> {
                drawCircle(
                    color = tokens.accentSoft,
                    radius = baseR * (1.28f + breathe * 0.08f),
                    center = center,
                )
                drawCircle(
                    color = tokens.accent.copy(alpha = 0.25f),
                    radius = baseR,
                    center = center,
                )
            }
            VoiceOrbState.LISTENING -> {
                val boost = safeAmp * 0.35f + 0.05f * sin(phase * 2f)
                drawCircle(
                    color = tokens.accent.copy(alpha = 0.14f + safeAmp * 0.10f),
                    radius = baseR * (1.42f + boost * 1.15f),
                    center = center,
                )
                // Undulating organic contour reacting to mic loudness
                val wavePath = Path()
                val steps = 48
                for (i in 0..steps) {
                    val a = (i.toFloat() / steps) * (2f * PI).toFloat()
                    val ripple = sin(a * 5f + phase * 3f) * (3f + safeAmp * 11f) +
                        cos(a * 3f - phase * 2f) * (2f + safeAmp * 7f)
                    val r = baseR * (1.0f + safeAmp * 0.24f) + ripple
                    val x = center.x + cos(a) * r
                    val y = center.y + sin(a) * r
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                wavePath.close()
                drawPath(
                    path = wavePath,
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.accent, tokens.accent.copy(alpha = 0.55f)),
                        center = center,
                        radius = baseR * 1.6f,
                    ),
                )
            }
            VoiceOrbState.THINKING -> {
                drawCircle(
                    color = tokens.accentSoft,
                    radius = baseR * 1.18f,
                    center = center,
                )
                // Rotating dual orbital arcs
                val arcR = baseR * 1.38f
                val deg = (phase * 180f / PI).toFloat()
                drawArc(
                    color = tokens.accent,
                    startAngle = deg,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR, center.y - arcR),
                    size = androidx.compose.ui.geometry.Size(arcR * 2, arcR * 2),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = tokens.accent.copy(alpha = 0.45f),
                    startAngle = deg + 180f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR * 0.78f, center.y - arcR * 0.78f),
                    size = androidx.compose.ui.geometry.Size(arcR * 1.56f, arcR * 1.56f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            VoiceOrbState.SPEAKING -> {
                // Rhythmic concentric breathing rings
                repeat(3) { i ->
                    val frac = ((phase / (2f * PI).toFloat()) + i / 3f) % 1f
                    drawCircle(
                        color = tokens.accent.copy(alpha = (1f - frac) * 0.35f),
                        radius = baseR * (0.95f + frac * 0.85f),
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
                drawCircle(
                    color = tokens.accent,
                    radius = baseR * (0.88f + breathe * 0.14f),
                    center = center,
                )
            }
        }
    }
}

/**
 * Expanding circular reveal overlay drawn over the app when toggling light/dark/AMOLED theme.
 */
@Composable
fun ThemeRevealOverlay(
    revealColor: Color,
    origin: Offset,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    if (progress <= 0f || progress >= 1f) return
    Canvas(modifier = modifier) {
        val maxRadius = kotlin.math.hypot(
            maxOf(origin.x, size.width - origin.x),
            maxOf(origin.y, size.height - origin.y),
        )
        drawCircle(
            color = revealColor.copy(alpha = (1f - progress * 0.92f).coerceIn(0f, 1f)),
            radius = maxRadius * progress,
            center = origin,
        )
    }
}
