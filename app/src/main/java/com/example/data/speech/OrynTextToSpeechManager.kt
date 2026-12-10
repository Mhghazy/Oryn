package com.example.data.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val activeMessageId: String? = null,
    val speechRate: Float = 1.0f,
    val errorMessage: String? = null
)

class OrynTextToSpeechManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var sentenceQueue: List<String> = emptyList()
    private var currentSentenceIndex: Int = 0
    private var activeLangHint: String = "en"
    private var completionCallback: (() -> Unit)? = null
    private var currentSpeechRate: Float = 1.0f

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (!_state.value.isPaused) {
                                currentSentenceIndex++
                                if (currentSentenceIndex < sentenceQueue.size) {
                                    speakNextSentence()
                                } else {
                                    finishPlayback(invokeCompletion = true)
                                }
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            _state.update {
                                it.copy(
                                    isSpeaking = false,
                                    isPaused = false,
                                    activeMessageId = null,
                                    errorMessage = "Voice playback could not read this message."
                                )
                            }
                            completionCallback?.invoke()
                            completionCallback = null
                        }
                    }
                })
                _state.update { it.copy(isReady = true) }
            } else {
                _state.update {
                    it.copy(
                        isReady = false,
                        errorMessage = "Text-to-Speech engine unavailable on this device."
                    )
                }
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate.coerceIn(0.75f, 1.4f)
        tts?.setSpeechRate(currentSpeechRate)
        _state.update { it.copy(speechRate = currentSpeechRate) }
    }

    fun speak(
        messageId: String,
        text: String,
        languageHint: String = "auto",
        onCompleted: (() -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onCompleted?.invoke()
            return
        }
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            _state.update { it.copy(errorMessage = "Voice output is still initializing or unavailable.") }
            onCompleted?.invoke()
            return
        }

        stopInternal(invokeCompletion = false)
        completionCallback = onCompleted
        activeLangHint = resolveLanguageHint(clean, languageHint)
        sentenceQueue = splitIntoSentences(clean)
        currentSentenceIndex = 0

        applyLocale(engine, activeLangHint)
        engine.setSpeechRate(currentSpeechRate)
        _state.update {
            it.copy(
                isSpeaking = true,
                isPaused = false,
                activeMessageId = messageId,
                errorMessage = null
            )
        }
        speakNextSentence()
    }

    fun pauseOrResume() {
        val current = _state.value
        val msgId = current.activeMessageId ?: return
        if (current.isSpeaking && !current.isPaused) {
            tts?.stop()
            _state.update { it.copy(isSpeaking = false, isPaused = true) }
        } else if (current.isPaused && currentSentenceIndex < sentenceQueue.size) {
            _state.update { it.copy(isSpeaking = true, isPaused = false, activeMessageId = msgId) }
            speakNextSentence()
        }
    }

    fun stop() {
        stopInternal(invokeCompletion = false)
    }

    private fun stopInternal(invokeCompletion: Boolean) {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        finishPlayback(invokeCompletion = invokeCompletion)
    }

    private fun finishPlayback(invokeCompletion: Boolean) {
        val cb = completionCallback
        completionCallback = null
        sentenceQueue = emptyList()
        currentSentenceIndex = 0
        _state.update {
            it.copy(
                isSpeaking = false,
                isPaused = false,
                activeMessageId = null
            )
        }
        if (invokeCompletion) {
            cb?.invoke()
        }
    }

    private fun speakNextSentence() {
        val engine = tts ?: return
        val msgId = _state.value.activeMessageId ?: return
        val sentence = sentenceQueue.getOrNull(currentSentenceIndex) ?: run {
            finishPlayback(invokeCompletion = true)
            return
        }
        val utteranceId = "${msgId}_$currentSentenceIndex"
        engine.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun resolveLanguageHint(text: String, hint: String): String {
        val hasArabic = text.any { ch -> ch in '\u0600'..'\u06FF' }
        if (hasArabic) return "ar-EG"
        return when {
            hint.startsWith("ar", ignoreCase = true) -> "ar-EG"
            else -> "en-US"
        }
    }

    private fun applyLocale(engine: TextToSpeech, langTag: String) {
        val candidates = if (langTag.startsWith("ar", ignoreCase = true)) {
            listOf(Locale.forLanguageTag("ar-EG"), Locale.forLanguageTag("ar"), Locale.US)
        } else {
            listOf(Locale.US, Locale.UK)
        }
        for (locale in candidates) {
            val res = engine.isLanguageAvailable(locale)
            if (res >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
                return
            }
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        val parts = text.split(Regex("(?<=[.!؟?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.isEmpty()) listOf(text) else parts
    }

    fun shutdown() {
        stopInternal(invokeCompletion = false)
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
