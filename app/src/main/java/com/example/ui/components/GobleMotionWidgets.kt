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
    size: Dp = 220.dp,
) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()

    val phase: Float
    val fastPhase: Float
    val breathe: Float
    if (loopsActive) {
        val infinite = rememberInfiniteTransition(label = "voice_orb")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        VoiceOrbState.SPEAKING -> 2_200
                        VoiceOrbState.THINKING -> 1_400
                        VoiceOrbState.LISTENING -> 2_800
                        VoiceOrbState.IDLE -> 5_200
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_phase",
        )
        val fp by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        VoiceOrbState.SPEAKING -> 950
                        VoiceOrbState.LISTENING -> 1_200
                        VoiceOrbState.THINKING -> 1_000
                        VoiceOrbState.IDLE -> 3_400
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_fast_phase",
        )
        val b by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        VoiceOrbState.SPEAKING -> 520
                        VoiceOrbState.THINKING -> 820
                        else -> 1_600
                    },
                    easing = EaseInOutSine,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_breathe",
        )
        phase = p
        fastPhase = fp
        breathe = b
    } else {
        phase = 0f
        fastPhase = 0f
        breathe = 0.5f
    }

    val safeAmp = amplitude.coerceIn(0f, 1f)
    val accent = tokens.accent
    val highlight = if (tokens.isDark) tokens.textPrimary else tokens.onAccent
    val glowSecondary = if (tokens.isDark) tokens.accent.copy(alpha = 0.55f) else tokens.accent.copy(alpha = 0.45f)

    fun buildBlobPath(
        center: Offset,
        radius: Float,
        lobesA: Float,
        lobesB: Float,
        ampA: Float,
        ampB: Float,
        rotA: Float,
        rotB: Float,
    ): Path {
        val path = Path()
        val steps = 72
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * (2f * PI).toFloat()
            val d = sin(a * lobesA + rotA) * ampA + cos(a * lobesB - rotB) * ampB
            val r = radius + d
            val x = center.x + cos(a) * r
            val y = center.y + sin(a) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val minDim = this.size.minDimension
        val baseR = minDim * 0.27f

        // 1. Wide ambient aurora halo
        val haloScale = when (state) {
            VoiceOrbState.SPEAKING -> 1.82f + breathe * 0.16f + 0.08f * sin(fastPhase)
            VoiceOrbState.LISTENING -> 1.65f + safeAmp * 0.45f
            VoiceOrbState.THINKING -> 1.56f + breathe * 0.12f
            VoiceOrbState.IDLE -> 1.50f + breathe * 0.10f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = when (state) {
                        VoiceOrbState.SPEAKING -> 0.42f
                        VoiceOrbState.LISTENING -> 0.34f + safeAmp * 0.16f
                        else -> 0.24f
                    }),
                    accent.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = center,
                radius = baseR * haloScale,
            ),
            radius = baseR * haloScale,
            center = center,
        )

        // 2. State-specific energetic outer rings / orbital arcs
        when (state) {
            VoiceOrbState.SPEAKING -> {
                // Rhythmic expanding voice sonar rings
                repeat(3) { i ->
                    val frac = ((phase / (2f * PI).toFloat()) + i / 3f) % 1f
                    drawCircle(
                        color = accent.copy(alpha = (1f - frac) * 0.42f),
                        radius = baseR * (1.02f + frac * 0.88f),
                        center = center,
                        style = Stroke(width = (2.8f - frac * 1.4f).dp.toPx()),
                    )
                }
                // Orbiting luminous energy particles responding to speech cadence
                val orbitCount = 6
                repeat(orbitCount) { i ->
                    val angle = fastPhase + (i * 2f * PI.toFloat() / orbitCount)
                    val orbDist = baseR * (1.36f + 0.12f * sin(phase * 2f + i))
                    val px = center.x + cos(angle) * orbDist
                    val py = center.y + sin(angle) * orbDist
                    drawCircle(
                        color = highlight.copy(alpha = 0.35f + 0.35f * breathe),
                        radius = (3.2f + 1.8f * sin(fastPhase + i)).dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
            VoiceOrbState.THINKING -> {
                val arcR = baseR * 1.44f
                val deg = (phase * 180f / PI).toFloat()
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, accent, highlight.copy(alpha = 0.85f), Color.Transparent),
                        center = center,
                    ),
                    startAngle = deg,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR, center.y - arcR),
                    size = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round),
                )
                val innerArcR = baseR * 1.24f
                drawArc(
                    color = accent.copy(alpha = 0.52f),
                    startAngle = -deg * 1.2f + 140f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerArcR, center.y - innerArcR),
                    size = androidx.compose.ui.geometry.Size(innerArcR * 2f, innerArcR * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            VoiceOrbState.LISTENING -> {
                // Responsive acoustic ring scaling directly with mic loudness
                val ringR = baseR * (1.28f + safeAmp * 0.42f + breathe * 0.04f)
                drawCircle(
                    color = accent.copy(alpha = 0.28f + safeAmp * 0.28f),
                    radius = ringR,
                    center = center,
                    style = Stroke(width = (1.8f + safeAmp * 2.5f).dp.toPx()),
                )
            }
            VoiceOrbState.IDLE -> {
                drawCircle(
                    color = accent.copy(alpha = 0.16f + breathe * 0.06f),
                    radius = baseR * (1.32f + breathe * 0.06f),
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }

        // 3. Multi-layered morphing liquid plasma core (3 opposing harmonic contours)
        val motionGain = when (state) {
            VoiceOrbState.SPEAKING -> 1.0f + breathe * 0.35f
            VoiceOrbState.LISTENING -> 0.55f + safeAmp * 1.15f
            VoiceOrbState.THINKING -> 0.48f
            VoiceOrbState.IDLE -> 0.26f
        }
        val dynamicScale = when (state) {
            VoiceOrbState.SPEAKING -> 1.02f + breathe * 0.12f + 0.04f * sin(fastPhase * 2f)
            VoiceOrbState.LISTENING -> 0.98f + safeAmp * 0.22f
            VoiceOrbState.THINKING -> 0.92f + breathe * 0.06f
            VoiceOrbState.IDLE -> 0.96f + breathe * 0.05f
        }

        // Back plasma layer
        val backPath = buildBlobPath(
            center = center,
            radius = baseR * dynamicScale * 1.08f,
            lobesA = 3f,
            lobesB = 5f,
            ampA = minDim * 0.032f * motionGain,
            ampB = minDim * 0.020f * motionGain,
            rotA = phase,
            rotB = fastPhase * 0.8f,
        )
        drawPath(
            path = backPath,
            brush = Brush.radialGradient(
                colors = listOf(glowSecondary, accent.copy(alpha = 0.22f)),
                center = Offset(center.x + cos(phase) * baseR * 0.25f, center.y + sin(phase) * baseR * 0.25f),
                radius = baseR * 1.35f,
            ),
        )

        // Mid vibrant organic layer
        val midPath = buildBlobPath(
            center = center,
            radius = baseR * dynamicScale * 0.98f,
            lobesA = 4f,
            lobesB = 3f,
            ampA = minDim * 0.028f * motionGain,
            ampB = minDim * 0.018f * motionGain,
            rotA = -phase * 1.3f,
            rotB = fastPhase * 1.1f,
        )
        drawPath(
            path = midPath,
            brush = Brush.radialGradient(
                colors = listOf(highlight.copy(alpha = 0.35f), accent.copy(alpha = 0.92f), accent.copy(alpha = 0.65f)),
                center = Offset(center.x - cos(phase) * baseR * 0.22f, center.y - sin(phase) * baseR * 0.22f),
                radius = baseR * 1.25f,
            ),
        )

        // Inner shimmering luminous core
        val innerR = baseR * dynamicScale * 0.72f
        val innerOffset = Offset(
            center.x + cos(fastPhase) * baseR * 0.14f,
            center.y + sin(phase) * baseR * 0.14f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    highlight.copy(alpha = if (state == VoiceOrbState.SPEAKING) 0.78f else 0.45f),
                    accent.copy(alpha = 0.65f),
                    Color.Transparent,
                ),
                center = innerOffset,
                radius = innerR * 1.35f,
            ),
            radius = innerR * 1.15f,
            center = center,
        )

        // Live horizontal sound-wave filament across the center when speaking or listening
        if (state == VoiceOrbState.SPEAKING || state == VoiceOrbState.LISTENING) {
            val waveWidth = baseR * 1.32f
            val waveAmp = baseR * when (state) {
                VoiceOrbState.SPEAKING -> 0.18f + 0.12f * breathe
                else -> 0.08f + safeAmp * 0.24f
            }
            val wavePath = Path()
            val samples = 44
            for (i in 0..samples) {
                val t = i.toFloat() / samples
                val x = center.x - waveWidth / 2f + t * waveWidth
                val envelope = sin(t * PI).toFloat()
                val y = center.y +
                    sin(t * 14f + fastPhase * 2f) * waveAmp * envelope +
                    cos(t * 7f - phase * 2f) * (waveAmp * 0.35f) * envelope
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = highlight.copy(alpha = 0.9f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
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
