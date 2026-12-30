package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.rememberLoopsActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val SplashEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SplashPenEase = CubicBezierEasing(0.32f, 0.0f, 0.18f, 1.0f)

/**
 * GOBLE's signature rounded "G" mark with the smooth wave-tipped horizontal crossbar
 * dynamically colored by the user's selected theme accent.
 *
 * Uses exact mathematically flush anti-aliased Bezier geometry (ZERO clipPath, ZERO overhang)
 * cached inside [drawWithCache] for razor-sharp 60fps rendering at every size.
 */
@Composable
fun GobleLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    drawProgress: Float = 1f,
    bodyColor: Color? = null,
    accentColor: Color? = null,
    withDarkBadge: Boolean = false,
    showPenTip: Boolean = false,
) {
    val tokens = LocalGobleColors.current
    val resolvedBody = bodyColor ?: if (withDarkBadge) Color.White else tokens.textPrimary
    val targetAccent = accentColor ?: tokens.accent
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320, easing = SplashEaseOut),
        label = "goble_logo_accent",
    )

    val clamped = drawProgress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val dim = this.size.minDimension
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f

                val markScale = if (withDarkBadge) 0.72f else 0.90f
                val effectiveDim = dim * markScale
                val strokeWidth = effectiveDim * 0.162f
                val h = strokeWidth / 2f
                val r = effectiveDim * 0.342f
                val outerR = r + h
                val innerR = r - h

                // Upper-right rounded cap center of the G arc
                val startDeg = -40f
                val startRad = Math.toRadians(startDeg.toDouble())
                val startCapX = cx + (r * cos(startRad)).toFloat()
                val startCapY = cy + (r * sin(startRad)).toFloat()

                // Horizontal crossbar geometry: flush with outerR at the right edge
                val barLeftCenterX = cx - effectiveDim * 0.015f
                val barRightX = cx + outerR
                val barTopY = cy - h
                val barBotY = cy + h
                val cornerR = (strokeWidth * 0.34f).coerceAtMost(h * 0.85f)

                // Exact x-coordinate where inner circle intersects y = cy + h so bar closes seamlessly
                val innerJoinX = cx + sqrt((innerR * innerR - h * h).coerceAtLeast(0f))
                val outerArcBottomY = cy + h

                // Exact closed static body path for the crisp crossbar + rounded outer-right corner
                val barShapePath = Path().apply {
                    moveTo(barLeftCenterX, barTopY)
                    lineTo(barRightX - cornerR, barTopY)
                    quadraticTo(barRightX, barTopY, barRightX, barTopY + cornerR)
                    lineTo(barRightX, cy)
                    // Drop cleanly into the right wall of the outer circle stroke (flush overlap)
                    lineTo(barRightX, outerArcBottomY * 0.5f + cy * 0.5f)
                    lineTo(cx + r, outerArcBottomY)
                    lineTo(innerJoinX, barBotY)
                    lineTo(barLeftCenterX, barBotY)
                    arcTo(
                        rect = Rect(
                            left = barLeftCenterX - h,
                            top = barTopY,
                            right = barLeftCenterX + h,
                            bottom = barBotY,
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    close()
                }

                // Exact closed anti-aliased Bezier path for the accent liquid wave tip (ZERO clipPath!)
                val waveTopX = cx + r * 0.50f
                val waveBotX = cx + r * 0.25f
                val waveMidSpan = waveTopX - waveBotX
                val wavePath = Path().apply {
                    moveTo(barLeftCenterX, barTopY)
                    lineTo(waveTopX, barTopY)
                    cubicTo(
                        waveTopX - waveMidSpan * 0.42f, barTopY + h * 0.16f,
                        waveBotX + waveMidSpan * 0.48f, barBotY - h * 0.16f,
                        waveBotX, barBotY,
                    )
                    lineTo(barLeftCenterX, barBotY)
                    arcTo(
                        rect = Rect(
                            left = barLeftCenterX - h,
                            top = barTopY,
                            right = barLeftCenterX + h,
                            bottom = barBotY,
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    close()
                }

                // Arc outline & centerline path for smooth progressive "writing" stroke
                val arcRect = Rect(cx - r, cy - r, cx + r, cy + r)
                val arcPath = Path().apply {
                    arcTo(
                        rect = arcRect,
                        startAngleDegrees = startDeg,
                        sweepAngleDegrees = -320f,
                        forceMoveTo = true,
                    )
                }
                val arcMeasure = PathMeasure().apply { setPath(arcPath, false) }
                val arcLength = arcMeasure.length

                val strokeRound = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val strokeButt = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Butt,
                    join = StrokeJoin.Round,
                )
                val partialArc = Path()

                // Exact rounded bar path used while the pen is gliding across the crossbar
                val animatedBarPath = Path()
                val badgeCorner = CornerRadius(dim * 0.24f, dim * 0.24f)

                // Reusable rounded-cap helper for static crisp arc
                val fullArcSpanRect = Rect(cx - r, cy - r, cx + r, cy + r)

                onDrawBehind {
                    if (withDarkBadge) {
                        drawRoundRect(
                            color = Color(0xFF0D0D0D),
                            cornerRadius = badgeCorner,
                        )
                    }

                    // Smooth phases:
                    // 0.00 -> 0.70 : Main C arc writes smoothly counter-clockwise
                    // 0.62 -> 0.90 : Horizontal crossbar glides smoothly from right to left
                    // 0.74 -> 1.00 : Accent wave tip glides effortlessly into place
                    val arcProg = (clamped / 0.70f).coerceIn(0f, 1f)
                    val barProg = ((clamped - 0.60f) / 0.30f).coerceIn(0f, 1f)
                    val waveProg = ((clamped - 0.74f) / 0.26f).coerceIn(0f, 1f)

                    if (clamped >= 0.999f) {
                        // Static perfected G mark: butt at 0° + round cap at -40° + seamless closed bar & wave
                        drawArc(
                            color = resolvedBody,
                            startAngle = startDeg,
                            sweepAngle = -322f,
                            useCenter = false,
                            topLeft = fullArcSpanRect.topLeft,
                            size = fullArcSpanRect.size,
                            style = strokeButt,
                        )
                        // Exact smooth round cap at upper-right start of G
                        drawCircle(
                            color = resolvedBody,
                            radius = h,
                            center = Offset(startCapX, startCapY),
                        )
                        // Seamless rounded-corner horizontal bar
                        drawPath(path = barShapePath, color = resolvedBody)
                        // Razor-sharp anti-aliased liquid wave accent tip (zero clipPath!)
                        drawPath(path = wavePath, color = animatedAccent)
                    } else {
                        // Animated calligraphic writing pass
                        if (arcProg > 0f && arcLength > 0f) {
                            partialArc.reset()
                            arcMeasure.getSegment(0f, arcLength * arcProg, partialArc, true)
                            drawPath(
                                path = partialArc,
                                color = resolvedBody,
                                style = strokeRound,
                            )
                        }

                        if (barProg > 0f) {
                            val currentLeftX = (cx + r) + (barLeftCenterX - (cx + r)) * barProg
                            val rightCap = cx + r + h
                            animatedBarPath.reset()
                            animatedBarPath.addRoundRect(
                                RoundRect(
                                    left = currentLeftX - h,
                                    top = barTopY,
                                    right = rightCap,
                                    bottom = barBotY,
                                    topLeftCornerRadius = CornerRadius(h, h),
                                    bottomLeftCornerRadius = CornerRadius(h, h),
                                    topRightCornerRadius = CornerRadius(cornerR, cornerR),
                                    bottomRightCornerRadius = CornerRadius(h * 0.6f, h * 0.6f),
                                ),
                            )
                            drawPath(path = animatedBarPath, color = resolvedBody)
                        }

                        if (waveProg > 0f) {
                            // Unfold accent pill smoothly with clean eased opacity & subtle slide (no clipPath!)
                            val easedWave = SplashEaseOut.transform(waveProg)
                            val slideOffset = (1f - easedWave) * (effectiveDim * 0.08f)
                            val currentWaveLeft = barLeftCenterX + slideOffset
                            val currentWaveTopX = currentWaveLeft + (waveTopX - barLeftCenterX) * easedWave
                            val currentWaveBotX = currentWaveLeft + (waveBotX - barLeftCenterX) * easedWave
                            val mid = currentWaveTopX - currentWaveBotX
                            animatedBarPath.reset()
                            animatedBarPath.apply {
                                moveTo(currentWaveLeft, barTopY)
                                lineTo(currentWaveTopX, barTopY)
                                cubicTo(
                                    currentWaveTopX - mid * 0.42f, barTopY + h * 0.16f,
                                    currentWaveBotX + mid * 0.48f, barBotY - h * 0.16f,
                                    currentWaveBotX, barBotY,
                                )
                                lineTo(currentWaveLeft, barBotY)
                                arcTo(
                                    rect = Rect(
                                        left = currentWaveLeft - h,
                                        top = barTopY,
                                        right = currentWaveLeft + h,
                                        bottom = barBotY,
                                    ),
                                    startAngleDegrees = 90f,
                                    sweepAngleDegrees = 180f,
                                    forceMoveTo = false,
                                )
                                close()
                            }
                            drawPath(
                                path = animatedBarPath,
                                color = animatedAccent.copy(alpha = (easedWave * 1.15f).coerceIn(0f, 1f)),
                            )
                        }

                        // Subtle luminous pen-tip spark riding the exact stroke head during writing
                        if (showPenTip && clamped in 0.01f..0.92f) {
                            val tipX: Float
                            val tipY: Float
                            if (arcProg < 1f && arcLength > 0f) {
                                val pos = arcMeasure.getPosition(arcLength * arcProg)
                                tipX = pos.x
                                tipY = pos.y
                            } else {
                                tipX = (cx + r) + (barLeftCenterX - (cx + r)) * barProg
                                tipY = cy
                            }
                            val sparkFade = when {
                                clamped < 0.08f -> clamped / 0.08f
                                clamped > 0.78f -> (1f - (clamped - 0.78f) / 0.14f).coerceIn(0f, 1f)
                                else -> 1f
                            }
                            drawCircle(
                                color = animatedAccent.copy(alpha = 0.40f * sparkFade),
                                radius = h * 1.45f,
                                center = Offset(tipX, tipY),
                            )
                            drawCircle(
                                color = animatedAccent.copy(alpha = 0.95f * sparkFade),
                                radius = h * 0.42f,
                                center = Offset(tipX, tipY),
                            )
                        }
                    }
                }
            },
    )
}

/**
 * 60fps calligraphic "writing" G mark for the boot splash screen.
 * Zero outer square border — pure floating razor-sharp logo with pen-tip spark and settle pulse.
 */
@Composable
fun GobleLogoMarkAnimated(
    modifier: Modifier = Modifier,
    size: Dp = 108.dp,
    bodyColor: Color? = null,
    accentColor: Color? = null,
    withDarkBadge: Boolean = false,
    onFinished: () -> Unit = {},
) {
    val motion = LocalGobleMotion.current
    val drawProgress = remember { Animatable(if (motion.isNone) 1f else 0f) }
    val scale = remember { Animatable(if (motion.isNone) 1f else 0.88f) }

    LaunchedEffect(motion.effectiveMode) {
        if (!motion.isNone) {
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motion.scaleDuration(GobleMotion.SPLASH_DRAW_MS),
                    easing = SplashPenEase,
                ),
            )
        }
        onFinished()
    }

    LaunchedEffect(motion.effectiveMode) {
        if (!motion.isNone) {
            val drawMs = motion.scaleDuration(GobleMotion.SPLASH_DRAW_MS)
            scale.animateTo(
                targetValue = 1.045f,
                animationSpec = tween(
                    durationMillis = (drawMs * 0.78f).toInt().coerceAtLeast(120),
                    easing = SplashEaseOut,
                ),
            )
            scale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(
                    durationMillis = (drawMs * 0.30f).toInt().coerceAtLeast(80),
                    easing = SplashEaseOut,
                ),
            )
        }
    }

    GobleLogoMark(
        modifier = modifier.graphicsLayer {
            val s = scale.value
            scaleX = s
            scaleY = s
        },
        size = size,
        drawProgress = drawProgress.value,
        bodyColor = bodyColor,
        accentColor = accentColor,
        withDarkBadge = withDarkBadge,
        showPenTip = !motion.isNone,
    )
}

/**
 * Thinking indicator: crisp rounded G mark surrounded by a calm 60fps rotating accent arc.
 */
@Composable
fun GobleThinkingLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val tokens = LocalGobleColors.current
    val loopsActive = rememberLoopsActive()

    val rotation: Float
    val pulse: Float
    if (loopsActive) {
        val infinite = rememberInfiniteTransition(label = "goble_thinking")
        val r by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(GobleMotion.THINK_SPIN_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "thinking_arc_rot",
        )
        val p by infinite.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(GobleMotion.THINK_PULSE_MS, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "thinking_pulse",
        )
        rotation = r
        pulse = p
    } else {
        rotation = 0f
        pulse = 1f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation },
        ) {
            val outerStroke = this.size.minDimension * 0.08f
            val inset = outerStroke * 0.7f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            drawArc(
                color = tokens.accent.copy(alpha = 0.20f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = outerStroke),
            )
            drawArc(
                color = tokens.accent,
                startAngle = -90f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round),
            )
        }
        GobleLogoMark(
            size = size * 0.62f,
            drawProgress = 1f,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        )
    }
}

@Composable
fun ServerNotConfiguredBanner(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.accentSoft.copy(alpha = if (colors.isDark) 0.55f else 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_not_configured_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.server_not_configured),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!compact) {
                    Text(
                        text = stringResource(R.string.server_not_configured_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("banner_open_settings"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(text = stringResource(R.string.nav_settings))
            }
        }
    }
}
