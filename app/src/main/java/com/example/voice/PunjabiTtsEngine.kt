package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.model.AiCharacter
import com.example.model.PunjabiScriptMode
import com.example.model.VoiceGender
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "PunjabiTtsEngine"

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isNetwork: Boolean,
    val likelyFemale: Boolean,
)

class PunjabiTtsEngine(
    context: Context,
    private val onSpeakingStarted: () -> Unit,
    private val onSpeakingCompleted: () -> Unit,
) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val pendingUtterances = AtomicInteger(0)
    @Volatile
    private var streamFinishedMarker = true

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("Auto")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var cachedVoices: List<Voice> = emptyList()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    _isReady.value = true
                    refreshVoices()
                    attachListener()
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech", e)
        }
    }

    private fun refreshVoices() {
        val engine = tts ?: return
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        cachedVoices = voices
        val prioritized = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "pa" || lang == "hi" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language == "pa" }
                    .thenByDescending { it.locale.language == "hi" }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.name },
            )
            .take(28)
            .map { v ->
                val femaleHint = isLikelyFemale(v.name)
                val localeReadable = "${v.locale.language.uppercase()}-${v.locale.country.uppercase()}"
                val shortCode = v.name.substringAfterLast('-').uppercase().take(8)
                val genderTag = if (femaleHint) " (F)" else if (isLikelyMale(v.name)) " (M)" else ""
                TtsVoiceOption(
                    name = v.name,
                    label = "$localeReadable • $shortCode$genderTag",
                    localeTag = v.locale.toLanguageTag(),
                    isNetwork = v.isNetworkConnectionRequired,
                    likelyFemale = femaleHint,
                )
            }
        _availableVoices.value = prioritized
    }

    private fun isLikelyFemale(rawName: String): Boolean {
        val n = rawName.lowercase()
        return n.contains("female") ||
            n.contains("ind-f") ||
            n.contains("-f-") ||
            n.contains("hia") ||
            n.contains("hie") ||
            n.contains("ena") ||
            n.contains("enc") ||
            n.contains("pae") ||
            n.contains("paf") ||
            n.contains("wavenet-a") ||
            n.contains("wavenet-d")
    }

    private fun isLikelyMale(rawName: String): Boolean {
        val n = rawName.lowercase()
        return (n.contains("male") && !n.contains("female")) ||
            n.contains("ind-m") ||
            n.contains("-m-") ||
            n.contains("hib") ||
            n.contains("hic") ||
            n.contains("hid") ||
            n.contains("enb") ||
            n.contains("end") ||
            n.contains("pad") ||
            n.contains("pag") ||
            n.contains("wavenet-b") ||
            n.contains("wavenet-c")
    }

    private fun attachListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakingStarted()
            }

            override fun onDone(utteranceId: String?) {
                decrementAndCheckComplete()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                decrementAndCheckComplete()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.w(TAG, "TTS utterance error code=$errorCode")
                decrementAndCheckComplete()
            }
        })
    }

    private fun decrementAndCheckComplete() {
        val left = pendingUtterances.updateAndGet { (it - 1).coerceAtLeast(0) }
        if (left == 0 && streamFinishedMarker) {
            onSpeakingCompleted()
        }
    }

    fun configureForCharacter(
        character: AiCharacter,
        scriptMode: PunjabiScriptMode,
        rateMultiplier: Float,
        pitchOffset: Float,
        preferredVoiceName: String?,
    ) {
        val engine = tts ?: return
        if (!isInitialized) return

        val finalPitch = (character.basePitch + pitchOffset).coerceIn(0.55f, 1.75f)
        val finalRate = (character.baseSpeechRate * rateMultiplier).coerceIn(0.60f, 1.60f)
        engine.setPitch(finalPitch)
        engine.setSpeechRate(finalRate)

        val chosenVoice = pickBestVoice(
            gender = character.gender,
            scriptMode = scriptMode,
            preferredVoiceName = preferredVoiceName,
        )

        if (chosenVoice != null) {
            runCatching { engine.voice = chosenVoice }
            val gTag = if (isLikelyFemale(chosenVoice.name)) "F" else if (isLikelyMale(chosenVoice.name)) "M" else ""
            val suffix = if (gTag.isNotEmpty()) " ($gTag)" else ""
            _activeVoiceLabel.value = "${chosenVoice.locale.language.uppercase()}-${chosenVoice.locale.country.uppercase()}$suffix"
        } else {
            val targetLocales = if (scriptMode == PunjabiScriptMode.GURMUKHI) {
                listOf(
                    Locale.forLanguageTag("pa-IN"),
                    Locale.forLanguageTag("hi-IN"),
                    Locale.forLanguageTag("en-IN"),
                    Locale.getDefault(),
                )
            } else {
                listOf(
                    Locale.forLanguageTag("en-IN"),
                    Locale.forLanguageTag("hi-IN"),
                    Locale.forLanguageTag("pa-IN"),
                    Locale.getDefault(),
                )
            }
            for (loc in targetLocales) {
                val res = engine.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    _activeVoiceLabel.value = loc.toLanguageTag().uppercase()
                    break
                }
            }
        }
    }

    private fun pickBestVoice(
        gender: VoiceGender,
        scriptMode: PunjabiScriptMode,
        preferredVoiceName: String?,
    ): Voice? {
        if (cachedVoices.isEmpty()) return null
        if (!preferredVoiceName.isNullOrBlank()) {
            cachedVoices.firstOrNull { it.name == preferredVoiceName }?.let { return it }
        }

        val localePriority = if (scriptMode == PunjabiScriptMode.GURMUKHI) {
            listOf("pa", "hi", "en")
        } else {
            listOf("en", "hi", "pa")
        }

        for (langCode in localePriority) {
            val candidates = cachedVoices.filter {
                it.locale.language.equals(langCode, ignoreCase = true) &&
                    (langCode != "en" || it.locale.country.equals("IN", ignoreCase = true))
            }.ifEmpty {
                cachedVoices.filter { it.locale.language.equals(langCode, ignoreCase = true) }
            }

            if (candidates.isNotEmpty()) {
                val wantFemale = gender == VoiceGender.FEMALE
                val scored = candidates.maxByOrNull { v ->
                    var score = v.quality
                    if (wantFemale && isLikelyFemale(v.name)) score += 220
                    if (!wantFemale && isLikelyMale(v.name)) score += 220
                    if (!v.isNetworkConnectionRequired) score += 60 // crisp low-latency playback
                    score
                }
                if (scored != null) return scored
            }
        }
        return null
    }

    fun beginStream() {
        stop()
        streamFinishedMarker = false
    }

    fun enqueueSentence(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts
        if (engine == null || !isInitialized) {
            return
        }
        val id = "jarvis_${UUID.randomUUID()}"
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        pendingUtterances.incrementAndGet()
        val result = engine.speak(clean, TextToSpeech.QUEUE_ADD, params, id)
        if (result == TextToSpeech.ERROR) {
            pendingUtterances.updateAndGet { (it - 1).coerceAtLeast(0) }
            Log.w(TAG, "TTS speak failed for chunk")
        }
    }

    fun finishStream() {
        streamFinishedMarker = true
        if (pendingUtterances.get() <= 0) {
            onSpeakingCompleted()
        }
    }

    fun speakImmediate(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        stop()
        streamFinishedMarker = true
        val engine = tts
        if (engine == null || !isInitialized) {
            onSpeakingCompleted()
            return
        }
        val id = "jarvis_now_${UUID.randomUUID()}"
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        pendingUtterances.set(1)
        val result = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, id)
        if (result == TextToSpeech.ERROR) {
            pendingUtterances.set(0)
            onSpeakingCompleted()
        }
    }

    fun stop() {
        streamFinishedMarker = true
        pendingUtterances.set(0)
        runCatching { tts?.stop() }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        _isReady.value = false
    }
}
