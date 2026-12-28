package com.example.ui.theme

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Centralized light haptic feedback + optional ultra-short synthesized sounds (OFF by default).
 */
enum class GobleFeedbackEvent {
    TAP,
    SEND,
    LONG_PRESS,
    LIKE,
    DELETE,
    ERROR,
}

class GobleFeedbackController(
    private val view: View,
    private val soundsEnabled: Boolean,
) {
    fun perform(event: GobleFeedbackEvent) {
        val constant = when (event) {
            GobleFeedbackEvent.TAP -> HapticFeedbackConstants.CLOCK_TICK
            GobleFeedbackEvent.SEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            GobleFeedbackEvent.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            GobleFeedbackEvent.LIKE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            GobleFeedbackEvent.DELETE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            GobleFeedbackEvent.ERROR -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        }
        runCatching { view.performHapticFeedback(constant) }

        if (soundsEnabled) {
            playShortTone(event)
        }
    }

    private fun playShortTone(event: GobleFeedbackEvent) {
        runCatching {
            val tone = when (event) {
                GobleFeedbackEvent.SEND -> ToneGenerator.TONE_PROP_BEEP
                GobleFeedbackEvent.LIKE -> ToneGenerator.TONE_PROP_ACK
                GobleFeedbackEvent.DELETE -> ToneGenerator.TONE_PROP_BEEP2
                GobleFeedbackEvent.ERROR -> ToneGenerator.TONE_PROP_NACK
                GobleFeedbackEvent.TAP, GobleFeedbackEvent.LONG_PRESS -> ToneGenerator.TONE_SUP_PIP
            }
            val duration = when (event) {
                GobleFeedbackEvent.ERROR -> 70
                else -> 32
            }
            val gen = ToneGenerator(AudioManager.STREAM_SYSTEM, 28)
            gen.startTone(tone, duration)
            view.postDelayed({ runCatching { gen.release() } }, (duration + 80).toLong())
        }
    }
}

@Composable
fun rememberGobleFeedback(): GobleFeedbackController {
    val view = LocalView.current
    val motion = LocalGobleMotion.current
    return remember(view, motion.soundEffectsEnabled) {
        GobleFeedbackController(view, motion.soundEffectsEnabled)
    }
}
