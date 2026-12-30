package com.example.data.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class GobleSpeechManager(private val context: Context) : TextToSpeech.OnInitListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastLocaleTag: String? = null
    private var recognizer: SpeechRecognizer? = null
    private var onSpeakDone: (() -> Unit)? = null
    private var lastUtteranceId: String? = null
    private var pendingSpeakAction: (() -> Unit)? = null
    private var retryRunnable: Runnable? = null
    private var listeningGeneration = 0
    private var busyRetryCount = 0

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            runCatching {
                tts?.setSpeechRate(1.08f)
                tts?.setPitch(1.0f)
                applyLocaleIfNeeded("مرحبا")
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    finishSpeakingUtterance(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finishSpeakingUtterance(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finishSpeakingUtterance(utteranceId)
                }
            })
            val pending = pendingSpeakAction
            pendingSpeakAction = null
            if (pending != null) {
                mainHandler.post(pending)
            }
        } else {
            ttsReady = false
            pendingSpeakAction = null
        }
    }

    private fun finishSpeakingUtterance(utteranceId: String?) {
        if (lastUtteranceId != null && utteranceId != lastUtteranceId) return
        val callback = onSpeakDone
        onSpeakDone = null
        lastUtteranceId = null
        _isSpeaking.value = false
        _speakingMessageId.value = null
        if (callback != null) {
            mainHandler.post { callback.invoke() }
        }
    }

    private fun isLocaleSupported(result: Int): Boolean {
        return result == TextToSpeech.LANG_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    }

    private fun applyLocaleIfNeeded(text: String) {
        val engine = tts ?: return
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val tag = if (hasArabic) "ar" else "en-US"
        if (lastLocaleTag == tag) return

        val candidates = if (hasArabic) {
            listOf(Locale("ar", "SA"), Locale("ar"), Locale.getDefault())
        } else {
            listOf(Locale.US, Locale.ENGLISH, Locale.getDefault())
        }

        for (candidate in candidates) {
            val res = runCatching { engine.setLanguage(candidate) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (isLocaleSupported(res)) {
                lastLocaleTag = tag
                return
            }
        }
        lastLocaleTag = tag
    }

    private fun cleanForSpeech(text: String): String {
        return text
            .replace("[رد تجريبي]", "")
            .replace(Regex("\\[\\[ACTION:.*?\\]\\]"), "")
            .replace(Regex("```[\\s\\S]*?```"), " كود برمجي ")
            .replace(Regex("[*#`>\\[\\]|_]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3_500)
    }

    fun speak(text: String, messageId: Long? = null, onDone: (() -> Unit)? = null) {
        val cleaned = cleanForSpeech(text)
        if (cleaned.isBlank()) {
            if (onDone != null) mainHandler.post { onDone.invoke() }
            return
        }
        if (!ttsReady) {
            // Queue once in case TTS engine is still initializing on cold start.
            pendingSpeakAction = { speak(cleaned, messageId, onDone) }
            if (tts == null) {
                runCatching { tts = TextToSpeech(context.applicationContext, this) }
            }
            return
        }
        cancelPendingRetry()
        runCatching { tts?.stop() }
        applyLocaleIfNeeded(cleaned)
        val uttId = UUID.randomUUID().toString()
        lastUtteranceId = uttId
        onSpeakDone = onDone
        _speakingMessageId.value = messageId
        _isSpeaking.value = true
        val status = runCatching {
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, uttId) ?: TextToSpeech.ERROR
        }.getOrDefault(TextToSpeech.ERROR)
        if (status == TextToSpeech.ERROR) {
            finishSpeakingUtterance(uttId)
        }
    }

    /**
     * Streams a sentence directly into the TTS queue so GOBLE begins speaking
     * immediately after the first sentence without waiting for full generation.
     */
    fun speakChunk(text: String, flush: Boolean, isFinal: Boolean, onAllDone: (() -> Unit)? = null) {
        val cleaned = cleanForSpeech(text)
        if (!ttsReady) {
            if (isFinal && onAllDone != null) mainHandler.post { onAllDone.invoke() }
            return
        }
        if (cleaned.isBlank()) {
            if (isFinal && onAllDone != null) {
                if (_isSpeaking.value && lastUtteranceId != null) {
                    onSpeakDone = onAllDone
                } else {
                    mainHandler.post { onAllDone.invoke() }
                }
            }
            return
        }
        cancelPendingRetry()
        applyLocaleIfNeeded(cleaned)
        val uttId = UUID.randomUUID().toString()
        if (isFinal) {
            lastUtteranceId = uttId
            onSpeakDone = onAllDone
        } else if (flush) {
            lastUtteranceId = null
            onSpeakDone = null
        }
        _isSpeaking.value = true
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val status = runCatching {
            tts?.speak(cleaned, mode, null, uttId) ?: TextToSpeech.ERROR
        }.getOrDefault(TextToSpeech.ERROR)
        if (status == TextToSpeech.ERROR) {
            finishSpeakingUtterance(if (isFinal) uttId else null)
        }
    }

    fun stopSpeaking() {
        cancelPendingRetry()
        pendingSpeakAction = null
        onSpeakDone = null
        lastUtteranceId = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _speakingMessageId.value = null
    }

    fun scheduleRetry(delayMs: Long = 260L, action: () -> Unit) {
        cancelPendingRetry()
        val r = Runnable { action() }
        retryRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun cancelPendingRetry() {
        retryRunnable?.let { mainHandler.removeCallbacks(it) }
        retryRunnable = null
    }

    fun isDirectRecognitionAvailable(): Boolean {
        return runCatching {
            SpeechRecognizer.isRecognitionAvailable(context)
        }.getOrDefault(false)
    }

    fun canUseFallbackIntent(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, 0)
            }
        }.getOrNull()
        return resolved != null
    }

    fun buildFallbackRecognizerIntent(
        prompt: String = "تحدث الآن…",
        languageTag: String = "ar-SA",
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
    }

    private fun preferredRecognitionLocales(): List<String> {
        val deviceTag = Locale.getDefault().toLanguageTag().takeIf { it.isNotBlank() && it != "und" }
        return listOfNotNull("ar-SA", "ar", deviceTag, "en-US").distinct()
    }

    private fun buildRecognizerIntent(languageTag: String, fastTurnTaking: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            // Never force offline recognition; devices without downloaded packs fail immediately.
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            if (fastTurnTaking) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1_500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_100L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 700L)
            } else {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_400L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L)
            }
        }
    }

    fun startListening(
        fastTurnTaking: Boolean = false,
        onResult: (String) -> Unit,
        onError: (message: String, recoverable: Boolean, shouldOfferFallback: Boolean) -> Unit,
    ) {
        mainHandler.post {
            busyRetryCount = 0
            startListeningInternal(
                locales = preferredRecognitionLocales(),
                localeIndex = 0,
                fastTurnTaking = fastTurnTaking,
                onResult = onResult,
                onError = onError,
            )
        }
    }

    private fun startListeningInternal(
        locales: List<String>,
        localeIndex: Int,
        fastTurnTaking: Boolean,
        onResult: (String) -> Unit,
        onError: (message: String, recoverable: Boolean, shouldOfferFallback: Boolean) -> Unit,
    ) {
        // Interrupt TTS immediately if speaking (natural live voice interruption).
        stopSpeaking()
        if (!isDirectRecognitionAvailable()) {
            onError(
                "خدمة التعرف على الكلام المباشر غير متاحة",
                false,
                canUseFallbackIntent(),
            )
            return
        }

        stopListeningInternal()
        val myGen = ++listeningGeneration
        val currentLocale = locales.getOrElse(localeIndex) { "ar-SA" }
        _partialTranscript.value = ""
        _isListening.value = true

        val created = runCatching {
            SpeechRecognizer.createSpeechRecognizer(context)
        }.getOrElse {
            _isListening.value = false
            onError(
                "تعذر تشغيل الميكروفون",
                false,
                canUseFallbackIntent(),
            )
            return
        }

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                if (myGen != listeningGeneration) return
                // Android RMS ranges roughly from -2f to 10f -> normalize to 0f..1f
                _rmsDb.value = ((rmsdB + 2f) / 10f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (myGen == listeningGeneration) _rmsDb.value = 0f
            }

            override fun onError(error: Int) {
                if (myGen != listeningGeneration) return
                _isListening.value = false
                _rmsDb.value = 0f

                // Retry with next locale if Arabic regional pack isn't installed on device.
                val isLanguageError = error == ERROR_LANGUAGE_NOT_SUPPORTED || error == ERROR_LANGUAGE_UNAVAILABLE
                if (isLanguageError && localeIndex + 1 < locales.size) {
                    scheduleRetry(150L) {
                        startListeningInternal(locales, localeIndex + 1, fastTurnTaking, onResult, onError)
                    }
                    return
                }

                // Retry once quickly if the recognizer was still releasing the previous session.
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY && busyRetryCount < 1) {
                    busyRetryCount += 1
                    stopListeningInternal()
                    scheduleRetry(400L) {
                        startListeningInternal(locales, localeIndex, fastTurnTaking, onResult, onError)
                    }
                    return
                }

                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY

                val shouldOfferFallback = !recoverable &&
                    error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                    canUseFallbackIntent()

                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون"
                    SpeechRecognizer.ERROR_CLIENT -> "تعذر بدء خدمة الصوت على هذا الجهاز"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم منح إذن الميكروفون"
                    SpeechRecognizer.ERROR_NETWORK -> "تحقق من اتصال الإنترنت لخدمة الصوت"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "انتهت مهلة الاتصال بخدمة الصوت"
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يُلتقط كلام واضح"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "خدمة الصوت مشغولة، حاول مجدداً"
                    SpeechRecognizer.ERROR_SERVER -> "حدث خطأ مؤقت في خدمة التعرف على الصوت"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم يُسمع أي كلام"
                    ERROR_TOO_MANY_REQUESTS -> "طلبات صوتية متتالية كثيرة، انتظر لحظة"
                    ERROR_SERVER_DISCONNECTED -> "انقطع الاتصال بخدمة الصوت"
                    ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> "حزمة اللغة الصوتية غير متاحة"
                    else -> "توقف الإملاء الصوتي"
                }
                onError(msg, recoverable, shouldOfferFallback)
            }

            override fun onResults(results: Bundle?) {
                if (myGen != listeningGeneration) return
                _isListening.value = false
                _rmsDb.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty().trim()
                _partialTranscript.value = ""
                if (text.isNotEmpty()) {
                    busyRetryCount = 0
                    onResult(text)
                } else {
                    onError("لم يُلتقط كلام واضح", true, false)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (myGen != listeningGeneration) return
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                _partialTranscript.value = matches?.firstOrNull().orEmpty()
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        recognizer = created
        val intent = buildRecognizerIntent(currentLocale, fastTurnTaking)
        runCatching { created.startListening(intent) }
            .onFailure {
                if (myGen != listeningGeneration) return@onFailure
                stopListeningInternal()
                onError("تعذر تشغيل الميكروفون", false, canUseFallbackIntent())
            }
    }

    // Overload keeping older callers simple
    fun startListening(
        onResult: (String) -> Unit,
        onError: (message: String, recoverable: Boolean) -> Unit,
    ) = startListening(
        fastTurnTaking = true,
        onResult = onResult,
        onError = { msg, recoverable, _ -> onError(msg, recoverable) },
    )

    // Overload keeping older callers simple
    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) = startListening(
        fastTurnTaking = false,
        onResult = onResult,
        onError = { msg, _, _ -> onError(msg) },
    )

    private fun stopListeningInternal() {
        listeningGeneration += 1
        val old = recognizer
        recognizer = null
        if (old != null) {
            runCatching { old.setRecognitionListener(null) }
            runCatching { old.cancel() }
            runCatching { old.destroy() }
        }
        _isListening.value = false
        _rmsDb.value = 0f
        _partialTranscript.value = ""
    }

    fun stopListening() {
        cancelPendingRetry()
        mainHandler.post { stopListeningInternal() }
    }

    fun release() {
        cancelPendingRetry()
        stopSpeaking()
        mainHandler.post { stopListeningInternal() }
        runCatching { tts?.shutdown() }
    }

    companion object {
        // Constants introduced in API 31+ (kept inline to preserve minSdk 24 compatibility).
        private const val ERROR_TOO_MANY_REQUESTS = 10
        private const val ERROR_SERVER_DISCONNECTED = 11
        private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        private const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}
