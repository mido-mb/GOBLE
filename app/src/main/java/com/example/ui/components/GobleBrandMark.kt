package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Original geometric "G" mark drawn crisply at any size using theme tokens.
 */
@Composable
fun GobleLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    drawProgress: Float = 1f,
) {
    val tokens = LocalGobleColors.current
    val clamped = drawProgress.coerceIn(0f, 1f)
    val arcProgress = (clamped / 0.72f).coerceIn(0f, 1f)
    val barProgress = ((clamped - 0.58f) / 0.42f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.16f
        val pad = stroke * 0.7f
        val arcSize = Size(this.size.width - pad * 2, this.size.height - pad * 2)
        if (arcProgress > 0f) {
            drawArc(
                color = tokens.textPrimary,
                startAngle = 42f,
                sweepAngle = 285f * arcProgress,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
        }
        if (barProgress > 0f) {
            val cy = this.size.height / 2f
            val startX = this.size.width * 0.50f
            val endX = this.size.width - pad
            drawLine(
                color = tokens.accent,
                start = Offset(startX, cy),
                end = Offset(startX + (endX - startX) * barProgress, cy),
                strokeWidth = stroke,
                cap = StrokeCap.Butt,
            )
        }
    }
}

/**
 * Progressively drawn geometric "G" for the boot splash screen.
 */
@Composable
fun GobleLogoMarkAnimated(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    onFinished: () -> Unit = {},
) {
    val motion = LocalGobleMotion.current
    val progress = remember { Animatable(if (motion.isNone) 1f else 0f) }

    LaunchedEffect(motion.effectiveMode) {
        if (!motion.isNone) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motion.scaleDuration(GobleMotion.SPLASH_DRAW_MS),
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        onFinished()
    }

    GobleLogoMark(
        modifier = modifier,
        size = size,
        drawProgress = progress.value,
    )
}

/**
 * Thinking indicator: pulsing G mark surrounded by a calm rotating arc.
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
            initialValue = 0.88f,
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

    Canvas(modifier = modifier.size(size)) {
        val outerStroke = this.size.minDimension * 0.08f
        val innerPad = this.size.minDimension * 0.22f
        val innerSize = Size(this.size.width - innerPad * 2, this.size.height - innerPad * 2)
        val innerStroke = innerSize.minDimension * 0.16f

        // Rotating outer arc
        drawArc(
            color = tokens.accent.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(outerStroke, outerStroke),
            size = Size(this.size.width - outerStroke * 2, this.size.height - outerStroke * 2),
            style = Stroke(width = outerStroke),
        )
        drawArc(
            color = tokens.accent,
            startAngle = rotation,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = Offset(outerStroke, outerStroke),
            size = Size(this.size.width - outerStroke * 2, this.size.height - outerStroke * 2),
            style = Stroke(width = outerStroke, cap = StrokeCap.Round),
        )

        // Pulsing inner G
        val alpha = 0.72f + 0.28f * ((pulse - 0.88f) / 0.12f).coerceIn(0f, 1f)
        drawArc(
            color = tokens.textPrimary.copy(alpha = alpha),
            startAngle = 42f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(innerPad, innerPad),
            size = innerSize,
            style = Stroke(width = innerStroke, cap = StrokeCap.Butt),
        )
        val cy = this.size.height / 2f
        drawLine(
            color = tokens.accent.copy(alpha = alpha),
            start = Offset(this.size.width * 0.50f, cy),
            end = Offset(this.size.width - innerPad, cy),
            strokeWidth = innerStroke,
            cap = StrokeCap.Butt,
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
                Text(
                    text = stringResource(R.string.nav_settings),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}
