package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.model.PunjabiScriptMode
import java.util.Locale

private const val TAG = "SpeechListenEngine"

class SpeechListenEngine(
    context: Context,
    private val onReadyForSpeech: () -> Unit,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onRmsChangedNormalized: (Float) -> Unit,
    private val onError: (errorCode: Int, isRecoverable: Boolean, message: String) -> Unit,
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var isListeningActive = false
    private var localeFallbackIndex = 0

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!isAvailable) return null
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListeningActive = true
                        onReadyForSpeech()
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        onRmsChangedNormalized(normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListeningActive = false
                        onRmsChangedNormalized(0f)
                    }

                    override fun onError(error: Int) {
                        isListeningActive = false
                        onRmsChangedNormalized(0f)
                        val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                        if (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                            error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                        ) {
                            localeFallbackIndex++
                        }
                        onError(error, recoverable, mapErrorMessage(error))
                    }

                    override fun onResults(results: Bundle?) {
                        isListeningActive = false
                        onRmsChangedNormalized(0f)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim().orEmpty()
                        if (best.isNotEmpty()) {
                            onFinalTranscript(best)
                        } else {
                            onError(SpeechRecognizer.ERROR_NO_MATCH, true, "No speech detected")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            onPartialTranscript(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        return recognizer
    }

    fun startListening(scriptMode: PunjabiScriptMode) {
        val sr = ensureRecognizer()
        if (sr == null) {
            onError(SpeechRecognizer.ERROR_CLIENT, false, "Speech recognizer not available on this device.")
            return
        }

        val candidates = if (scriptMode == PunjabiScriptMode.GURMUKHI) {
            listOf("pa-IN", "hi-IN", "en-IN", Locale.getDefault().toLanguageTag())
        } else {
            listOf("en-IN", "hi-IN", "pa-IN", Locale.getDefault().toLanguageTag())
        }
        val selectedTag = candidates[localeFallbackIndex.coerceAtMost(candidates.lastIndex)]

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
        }

        try {
            if (isListeningActive) {
                sr.cancel()
            }
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            isListeningActive = false
            onError(SpeechRecognizer.ERROR_CLIENT, false, "Could not start microphone listener.")
        }
    }

    fun stopListening() {
        isListeningActive = false
        onRmsChangedNormalized(0f)
        runCatching { recognizer?.stopListening() }
    }

    fun cancel() {
        isListeningActive = false
        onRmsChangedNormalized(0f)
        runCatching { recognizer?.cancel() }
    }

    fun release() {
        cancel()
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun mapErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue"
        SpeechRecognizer.ERROR_CLIENT -> "Voice client busy"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
        SpeechRecognizer.ERROR_NETWORK -> "Network needed for speech recognition"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network timeout"
        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy, retrying"
        SpeechRecognizer.ERROR_SERVER -> "Speech server error"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waiting for voice"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Switching speech locale"
        else -> "Mic error ($error)"
    }
}
