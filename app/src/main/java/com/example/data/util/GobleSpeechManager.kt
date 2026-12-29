package com.example.data.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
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
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private var onSpeakDone: (() -> Unit)? = null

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
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) { _isSpeaking.value = false; _speakingMessageId.value = null; val callback = onSpeakDone; onSpeakDone = null; callback?.invoke() }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { _isSpeaking.value = false; _speakingMessageId.value = null; val callback = onSpeakDone; onSpeakDone = null; callback?.invoke() }
            })
        }
    }

    fun speak(text: String, messageId: Long? = null, onDone: (() -> Unit)? = null) {
        if (!ttsReady || text.isBlank()) { onDone?.invoke(); return }
        onSpeakDone = onDone
        stopSpeaking()
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val targetLocale = if (hasArabic) Locale("ar") else Locale.US
        tts?.language = targetLocale
        val cleaned = text
            .replace(Regex("```[\\s\\S]*?```"), " كود برمجي ")
            .replace(Regex("[*#`>\\[\\]]"), " ")
            .take(3_500)
        _speakingMessageId.value = messageId
        _isSpeaking.value = true
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        onSpeakDone = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _speakingMessageId.value = null
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        // Interrupt TTS immediately if speaking (natural live voice interruption!)
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("التعرف على الكلام غير متوفر على هذا الجهاز")
            return
        }
        stopListening()
        _partialTranscript.value = ""
        _isListening.value = true

        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    // Android RMS ranges roughly from -2f to 10f -> normalize to 0f..1f
                    _rmsDb.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { _rmsDb.value = 0f }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsDb.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت"
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم يُلتقط كلام واضح"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم إذن الميكروفون"
                        else -> "توقف الإملاء الصوتي"
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsDb.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    _partialTranscript.value = ""
                    if (text.isNotEmpty()) onResult(text)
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
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3000L)
        }
        runCatching { recognizer?.startListening(intent) }
            .onFailure {
                _isListening.value = false
                onError("تعذر تشغيل الميكروفون")
            }
    }

    fun stopListening() {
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

    fun release() {
        stopSpeaking()
        stopListening()
        runCatching { tts?.shutdown() }
    }
}
