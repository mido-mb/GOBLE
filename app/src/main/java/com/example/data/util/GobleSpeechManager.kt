package com.example.data.util

import android.content.Context
import android.content.Intent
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
    private var retryRunnable: Runnable? = null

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
                tts?.setSpeechRate(1.12f)
                tts?.setPitch(1.0f)
                applyLocaleIfNeeded("ar")
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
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

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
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
            })
        }
    }

    private fun applyLocaleIfNeeded(text: String) {
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val tag = if (hasArabic) "ar" else "en-US"
        if (lastLocaleTag != tag) {
            val targetLocale = if (hasArabic) Locale("ar") else Locale.US
            runCatching { tts?.language = targetLocale }
            lastLocaleTag = tag
        }
    }

    private fun cleanForSpeech(text: String): String {
        return text
            .replace("[رد تجريبي]", "")
            .replace(Regex("```[\\s\\S]*?```"), " كود برمجي ")
            .replace(Regex("[*#`>\\[\\]|_]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3_500)
    }

    fun speak(text: String, messageId: Long? = null, onDone: (() -> Unit)? = null) {
        val cleaned = cleanForSpeech(text)
        if (!ttsReady || cleaned.isBlank()) {
            if (onDone != null) mainHandler.post { onDone.invoke() }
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
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, uttId)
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
        tts?.speak(cleaned, mode, null, uttId)
    }

    fun stopSpeaking() {
        cancelPendingRetry()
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

    fun startListening(
        onResult: (String) -> Unit,
        onError: (message: String, recoverable: Boolean) -> Unit,
    ) {
        mainHandler.post {
            // Interrupt TTS immediately if speaking (natural live voice interruption)
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("التعرف على الكلام غير متوفر على هذا الجهاز", false)
                return@post
            }
            stopListeningInternal()
            _partialTranscript.value = ""
            _isListening.value = true

            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        // Android RMS ranges roughly from -2f to 10f -> normalize to 0f..1f
                        _rmsDb.value = ((rmsdB + 2f) / 10f).coerceIn(0f, 1f)
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { _rmsDb.value = 0f }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsDb.value = 0f
                        val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت"
                            SpeechRecognizer.ERROR_NO_MATCH -> "لم يُلتقط كلام واضح"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الصمت"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم إذن الميكروفون"
                            else -> "توقف الإملاء الصوتي"
                        }
                        onError(msg, recoverable)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsDb.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        _partialTranscript.value = ""
                        if (text.isNotEmpty()) {
                            onResult(text)
                        } else {
                            onError("لم يُلتقط كلام واضح", true)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        _partialTranscript.value = matches?.firstOrNull().orEmpty()
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                // Tuned for ultra-fast snappy turn-taking in Live Voice mode
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 750L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 550L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 450L)
            }
            runCatching { recognizer?.startListening(intent) }
                .onFailure {
                    _isListening.value = false
                    onError("تعذر تشغيل الميكروفون", false)
                }
        }
    }

    // Overload keeping older callers simple
    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) = startListening(onResult = onResult, onError = { msg, _ -> onError(msg) })

    private fun stopListeningInternal() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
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
        stopListeningInternal()
        runCatching { tts?.shutdown() }
    }
}
