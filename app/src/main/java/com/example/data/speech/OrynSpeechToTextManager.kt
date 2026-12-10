package com.example.data.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.domain.ai.SpeechLanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class SpeechRecognitionUiState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialText: String = "",
    val finalText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null
)

class OrynSpeechToTextManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        SpeechRecognitionUiState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        )
    )
    val state: StateFlow<SpeechRecognitionUiState> = _state.asStateFlow()

    private var onFinalCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.update {
                it.copy(
                    isAvailable = false,
                    isListening = false,
                    errorMessage = "Speech recognition service is unavailable on this device."
                )
            }
            return null
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.update { it.copy(isListening = true, errorMessage = null) }
                    }

                    override fun onBeginningOfSpeech() {
                        _state.update { it.copy(isListening = true) }
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _state.update { it.copy(rmsDb = rmsdB.coerceIn(0f, 12f)) }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _state.update { it.copy(isListening = false, rmsDb = 0f) }
                    }

                    override fun onError(error: Int) {
                        val message = mapSpeechError(error)
                        _state.update {
                            it.copy(
                                isListening = false,
                                rmsDb = 0f,
                                errorMessage = message
                            )
                        }
                        if (error != SpeechRecognizer.ERROR_CLIENT) {
                            onErrorCallback?.invoke(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val best = matches.firstOrNull()?.trim().orEmpty()
                        _state.update {
                            it.copy(
                                isListening = false,
                                rmsDb = 0f,
                                partialText = "",
                                finalText = best,
                                errorMessage = if (best.isBlank()) "Didn't catch that. Please try speaking again." else null
                            )
                        }
                        if (best.isNotBlank()) {
                            onFinalCallback?.invoke(best)
                        } else {
                            onErrorCallback?.invoke("Didn't catch that. Please try speaking again.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _state.update { it.copy(partialText = partial) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        return recognizer
    }

    fun startListening(
        languageMode: SpeechLanguageMode,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        onFinalCallback = onFinalResult
        onErrorCallback = onError
        runOnMain {
            val sr = ensureRecognizer() ?: run {
                onError("Speech recognition service is unavailable on this device.")
                return@runOnMain
            }
            val localeTag = when (languageMode) {
                SpeechLanguageMode.ARABIC_EGYPT -> "ar-EG"
                SpeechLanguageMode.ENGLISH -> "en-US"
                SpeechLanguageMode.AUTO -> {
                    val sys = Locale.getDefault().toLanguageTag()
                    if (sys.startsWith("ar", ignoreCase = true)) "ar-EG" else "en-US"
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            _state.update {
                it.copy(
                    isListening = true,
                    partialText = "",
                    finalText = "",
                    errorMessage = null
                )
            }
            try {
                sr.startListening(intent)
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Unable to start microphone listener."
                _state.update { it.copy(isListening = false, errorMessage = msg) }
                onError(msg)
            }
        }
    }

    fun stopListening() {
        runOnMain {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
            }
            _state.update { it.copy(isListening = false, rmsDb = 0f) }
        }
    }

    fun cancel() {
        runOnMain {
            onFinalCallback = null
            onErrorCallback = null
            try {
                recognizer?.cancel()
            } catch (_: Exception) {
            }
            _state.update { it.copy(isListening = false, partialText = "", rmsDb = 0f) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun destroy() {
        runOnMain {
            onFinalCallback = null
            onErrorCallback = null
            try {
                recognizer?.destroy()
            } catch (_: Exception) {
            }
            recognizer = null
        }
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone availability."
        SpeechRecognizer.ERROR_CLIENT -> "Voice capture stopped."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network speech recognition unavailable."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please speak clearly and try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy; please wait a moment."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition server error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected before timeout."
        else -> "Voice input error ($code)."
    }
}
