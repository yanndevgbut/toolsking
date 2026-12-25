package com.toolsking.id.feature.speech

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechUiState(
    val listening: Boolean = false,
    val partial: String = "",
    val final: String = "",
    val error: String? = null
)

/**
 * Wraps platform SpeechRecognizer. Free-form, device locale, partial results
 * streamed to the UI. Works offline on devices that ship the offline model.
 */
class SpeechToText(private val recognizer: SpeechRecognizer) {

    private val _state = MutableStateFlow(SpeechUiState())
    val state: StateFlow<SpeechUiState> = _state.asStateFlow()

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(listening = true, error = null)
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(listening = false)
        }

        override fun onError(error: Int) {
            val key = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "no_match"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "permission"
                else -> "error"
            }
            _state.value = _state.value.copy(listening = false, error = key)
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _state.value = _state.value.copy(
                listening = false,
                final = text,
                partial = ""
            )
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _state.value = _state.value.copy(partial = text)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    init {
        recognizer.setRecognitionListener(listener)
    }

    fun start() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        _state.value = SpeechUiState()
        recognizer.startListening(intent)
    }

    fun stop() {
        recognizer.stopListening()
        _state.value = _state.value.copy(listening = false)
    }

    fun destroy() {
        recognizer.destroy()
    }

    companion object {
        fun isAvailable(context: android.content.Context): Boolean =
            SpeechRecognizer.isRecognitionAvailable(context)
    }
}
