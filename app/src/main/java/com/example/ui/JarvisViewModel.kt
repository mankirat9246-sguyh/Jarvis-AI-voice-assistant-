package com.example.ui

import android.app.Application
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiRepository
import com.example.data.VoicePreferencesRepository
import com.example.data.VoiceSettings
import com.example.model.AiCharacter
import com.example.model.CharacterCatalog
import com.example.model.PunjabiScriptMode
import com.example.voice.DeviceActionExecutor
import com.example.voice.LocalVoiceCommand
import com.example.voice.ParsedAction
import com.example.voice.PunjabiTtsEngine
import com.example.voice.SpeechListenEngine
import com.example.voice.TtsVoiceOption
import com.example.voice.VoiceCommandRouter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

enum class VoicePhase {
    IDLE,
    WAKE_LISTENING,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR,
}

data class JarvisUiState(
    val activeCharacter: AiCharacter = CharacterCatalog.byNumber(1),
    val phase: VoicePhase = VoicePhase.IDLE,
    val captionText: String = CharacterCatalog.byNumber(1).greetingGurmukhi,
    val userTranscript: String = "",
    val lastActionBadge: String? = null,
    val errorMessage: String? = null,
    val amplitude: Float = 0f,
    val hasMicPermission: Boolean = false,
    val isTtsReady: Boolean = false,
    val activeVoiceLabel: String = "Auto",
    val availableVoices: List<TtsVoiceOption> = emptyList(),
    val settings: VoiceSettings = VoiceSettings(),
    val torchEnabled: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val wakePulseCounter: Int = 0,
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = VoicePreferencesRepository(application)
    private val aiRepository = JarvisAiRepository()
    private val actionExecutor = DeviceActionExecutor(application)

    private val _uiState = MutableStateFlow(JarvisUiState())
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private var activeAiJob: Job? = null
    private var restartWakeJob: Job? = null
    private var badgeClearJob: Job? = null
    private var speakWaveJob: Job? = null
    private var awaitingActiveQueryFromWake = false

    private var autoListenPendingAfterSpeech = false

    private val ttsEngine = PunjabiTtsEngine(
        context = application,
        onSpeakingStarted = {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(phase = VoicePhase.SPEAKING, errorMessage = null)
                }
                startSpeakingWave()
            }
        },
        onSpeakingCompleted = {
            viewModelScope.launch {
                stopSpeakingWave()
                val current = _uiState.value
                val shouldAutoListen = autoListenPendingAfterSpeech &&
                    current.settings.autoListenAfterReply &&
                    current.hasMicPermission
                autoListenPendingAfterSpeech = false

                if (current.phase == VoicePhase.SPEAKING) {
                    if (shouldAutoListen) {
                        restartWakeJob?.cancel()
                        restartWakeJob = viewModelScope.launch {
                            delay(420L)
                            if (_uiState.value.phase == VoicePhase.SPEAKING ||
                                _uiState.value.phase == VoicePhase.IDLE
                            ) {
                                startActiveListening()
                            }
                        }
                    } else if (current.settings.wakeModeEnabled && current.hasMicPermission) {
                        resumeWakeLoopAfterDelay(450L)
                    } else {
                        _uiState.update { it.copy(phase = VoicePhase.IDLE) }
                    }
                }
            }
        },
    )

    private val speechEngine: SpeechListenEngine = SpeechListenEngine(
        context = application,
        onReadyForSpeech = {
            viewModelScope.launch {
                val targetPhase = if (_uiState.value.settings.wakeModeEnabled && !awaitingActiveQueryFromWake) {
                    VoicePhase.WAKE_LISTENING
                } else {
                    VoicePhase.LISTENING
                }
                _uiState.update {
                    it.copy(phase = targetPhase, errorMessage = null)
                }
            }
        },
        onPartialTranscript = { partial ->
            viewModelScope.launch {
                val st = _uiState.value
                if (st.phase == VoicePhase.WAKE_LISTENING && !awaitingActiveQueryFromWake) {
                    val wake = VoiceCommandRouter.detectWakeWord(partial)
                    if (wake != null) {
                        speechEngine.cancel()
                        handleWakeActivated(wake.trailingQuery, wake.targetCharacterNumber)
                        return@launch
                    }
                } else {
                    _uiState.update { it.copy(userTranscript = partial) }
                }
            }
        },
        onFinalTranscript = { text ->
            viewModelScope.launch {
                handleRecognizedSpeech(text)
            }
        },
        onRmsChangedNormalized = { rms ->
            _uiState.update { state ->
                if (state.phase == VoicePhase.LISTENING || state.phase == VoicePhase.WAKE_LISTENING) {
                    state.copy(amplitude = rms)
                } else {
                    state
                }
            }
        },
        onError = { code, isRecoverable, message ->
            viewModelScope.launch {
                val st = _uiState.value
                if (code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    _uiState.update {
                        it.copy(
                            hasMicPermission = false,
                            phase = VoicePhase.IDLE,
                            errorMessage = message,
                        )
                    }
                    return@launch
                }
                if (st.settings.wakeModeEnabled && st.hasMicPermission && isRecoverable) {
                    awaitingActiveQueryFromWake = false
                    resumeWakeLoopAfterDelay(
                        if (code == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 900L else 550L,
                    )
                } else if (isRecoverable && st.phase == VoicePhase.LISTENING) {
                    _uiState.update {
                        it.copy(
                            phase = VoicePhase.IDLE,
                            amplitude = 0f,
                            userTranscript = "",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            phase = VoicePhase.ERROR,
                            errorMessage = message,
                            amplitude = 0f,
                        )
                    }
                }
            }
        },
    )

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { loaded ->
                val character = CharacterCatalog.byNumber(loaded.activeCharacterNumber)
                val previous = _uiState.value.settings
                val firstLoad = _uiState.value.activeCharacter.number != character.number &&
                    _uiState.value.phase == VoicePhase.IDLE &&
                    _uiState.value.userTranscript.isBlank()
                _uiState.update {
                    it.copy(
                        settings = loaded,
                        activeCharacter = character,
                        captionText = if (firstLoad || previous.scriptMode != loaded.scriptMode) {
                            CharacterCatalog.greetingFor(character, loaded.scriptMode)
                        } else {
                            it.captionText
                        },
                    )
                }
                ttsEngine.configureForCharacter(
                    character = character,
                    scriptMode = loaded.scriptMode,
                    rateMultiplier = loaded.speechRateMultiplier,
                    pitchOffset = loaded.pitchOffset,
                    preferredVoiceName = loaded.selectedVoiceName,
                )
                _uiState.update { it.copy(activeVoiceLabel = ttsEngine.activeVoiceLabel.value) }
            }
        }
        viewModelScope.launch {
            ttsEngine.isReady.collect { ready ->
                if (ready) {
                    val st = _uiState.value
                    ttsEngine.configureForCharacter(
                        character = st.activeCharacter,
                        scriptMode = st.settings.scriptMode,
                        rateMultiplier = st.settings.speechRateMultiplier,
                        pitchOffset = st.settings.pitchOffset,
                        preferredVoiceName = st.settings.selectedVoiceName,
                    )
                }
                _uiState.update {
                    it.copy(
                        isTtsReady = ready,
                        activeVoiceLabel = ttsEngine.activeVoiceLabel.value,
                    )
                }
            }
        }
        viewModelScope.launch {
            ttsEngine.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                errorMessage = if (granted) null else it.errorMessage,
            )
        }
        if (granted && _uiState.value.settings.wakeModeEnabled) {
            resumeWakeLoopAfterDelay(300L)
        }
    }

    fun onOrbClicked() {
        val current = _uiState.value
        when (current.phase) {
            VoicePhase.SPEAKING -> {
                stopSpeakingAndCancel()
            }
            VoicePhase.THINKING -> {
                activeAiJob?.cancel()
                ttsEngine.stop()
                _uiState.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
            }
            VoicePhase.LISTENING -> {
                speechEngine.stopListening()
                awaitingActiveQueryFromWake = false
                if (current.settings.wakeModeEnabled) {
                    resumeWakeLoopAfterDelay(300L)
                } else {
                    _uiState.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
                }
            }
            else -> {
                startActiveListening()
            }
        }
    }

    fun startActiveListening() {
        if (!_uiState.value.hasMicPermission) {
            _uiState.update {
                it.copy(
                    phase = VoicePhase.ERROR,
                    errorMessage = "Please allow microphone permission first, Boss.",
                )
            }
            return
        }
        restartWakeJob?.cancel()
        activeAiJob?.cancel()
        ttsEngine.stop()
        stopSpeakingWave()
        awaitingActiveQueryFromWake = true
        _uiState.update {
            it.copy(
                phase = VoicePhase.LISTENING,
                userTranscript = "",
                errorMessage = null,
            )
        }
        speechEngine.startListening(_uiState.value.settings.scriptMode)
    }

    fun stopSpeakingAndCancel() {
        activeAiJob?.cancel()
        ttsEngine.stop()
        stopSpeakingWave()
        awaitingActiveQueryFromWake = false
        val st = _uiState.value
        if (st.settings.wakeModeEnabled && st.hasMicPermission) {
            resumeWakeLoopAfterDelay(350L)
        } else {
            _uiState.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
        }
    }

    fun switchCharacter(number: Int, speakGreeting: Boolean = true) {
        val clamped = number.coerceIn(1, 7)
        val character = CharacterCatalog.byNumber(clamped)
        val scriptMode = _uiState.value.settings.scriptMode
        val greeting = CharacterCatalog.greetingFor(character, scriptMode)

        activeAiJob?.cancel()
        restartWakeJob?.cancel()
        speechEngine.cancel()
        aiRepository.clearMemory()

        viewModelScope.launch {
            prefs.setActiveCharacter(clamped)
        }

        _uiState.update {
            it.copy(
                activeCharacter = character,
                captionText = greeting,
                userTranscript = "",
                errorMessage = null,
                wakePulseCounter = it.wakePulseCounter + 1,
            )
        }

        showActionBadge("${character.number} • ${character.name}")

        ttsEngine.configureForCharacter(
            character = character,
            scriptMode = scriptMode,
            rateMultiplier = _uiState.value.settings.speechRateMultiplier,
            pitchOffset = _uiState.value.settings.pitchOffset,
            preferredVoiceName = _uiState.value.settings.selectedVoiceName,
        )
        _uiState.update { it.copy(activeVoiceLabel = ttsEngine.activeVoiceLabel.value) }

        if (speakGreeting) {
            _uiState.update { it.copy(phase = VoicePhase.SPEAKING) }
            startSpeakingWave()
            ttsEngine.speakImmediate(greeting)
        } else if (_uiState.value.settings.wakeModeEnabled && _uiState.value.hasMicPermission) {
            resumeWakeLoopAfterDelay(350L)
        }
    }

    fun cycleCharacter(delta: Int) {
        val current = _uiState.value.activeCharacter.number
        val next = ((current - 1 + delta).mod(7)) + 1
        switchCharacter(next, speakGreeting = true)
    }

    fun toggleWakeMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setWakeMode(enabled) }
        if (enabled && _uiState.value.hasMicPermission) {
            awaitingActiveQueryFromWake = false
            resumeWakeLoopAfterDelay(250L)
            showActionBadge("WAKE ON")
        } else {
            restartWakeJob?.cancel()
            awaitingActiveQueryFromWake = false
            if (_uiState.value.phase == VoicePhase.WAKE_LISTENING) {
                speechEngine.cancel()
                _uiState.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
            }
            if (!enabled) showActionBadge("WAKE OFF")
        }
    }

    fun setScriptMode(mode: PunjabiScriptMode) {
        viewModelScope.launch { prefs.setScriptMode(mode) }
        val character = _uiState.value.activeCharacter
        val greeting = CharacterCatalog.greetingFor(character, mode)
        _uiState.update { it.copy(captionText = greeting) }
        ttsEngine.configureForCharacter(
            character = character,
            scriptMode = mode,
            rateMultiplier = _uiState.value.settings.speechRateMultiplier,
            pitchOffset = _uiState.value.settings.pitchOffset,
            preferredVoiceName = _uiState.value.settings.selectedVoiceName,
        )
        _uiState.update { it.copy(activeVoiceLabel = ttsEngine.activeVoiceLabel.value) }
        showActionBadge(if (mode == PunjabiScriptMode.GURMUKHI) "ਪੰਜਾਬੀ" else "ROMAN")
    }

    fun setAutoListen(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoListen(enabled) }
    }

    fun setRgbGlow(enabled: Boolean) {
        viewModelScope.launch { prefs.setRgbGlow(enabled) }
    }

    fun setSpeechRate(multiplier: Float) {
        viewModelScope.launch { prefs.setSpeechRate(multiplier) }
    }

    fun setPitchOffset(offset: Float) {
        viewModelScope.launch { prefs.setPitchOffset(offset) }
    }

    fun setPreferredVoice(voiceName: String?) {
        viewModelScope.launch { prefs.setSelectedVoice(voiceName) }
        val st = _uiState.value
        ttsEngine.configureForCharacter(
            character = st.activeCharacter,
            scriptMode = st.settings.scriptMode,
            rateMultiplier = st.settings.speechRateMultiplier,
            pitchOffset = st.settings.pitchOffset,
            preferredVoiceName = voiceName,
        )
        _uiState.update { it.copy(activeVoiceLabel = ttsEngine.activeVoiceLabel.value) }
    }

    fun openSettings(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun triggerQuickAction(action: ParsedAction) {
        val result = actionExecutor.execute(action)
        _uiState.update { it.copy(torchEnabled = actionExecutor.isTorchEnabled()) }
        showActionBadge(result.label)
        val feedback = result.localizedFeedback(_uiState.value.settings.scriptMode)
        if (feedback.isNotBlank()) {
            _uiState.update {
                it.copy(
                    captionText = feedback,
                    phase = VoicePhase.SPEAKING,
                    isSettingsOpen = false,
                )
            }
            startSpeakingWave()
            ttsEngine.speakImmediate(feedback)
        }
    }

    fun toggleTorch() {
        triggerQuickAction(ParsedAction.SetTorch(!actionExecutor.isTorchEnabled()))
    }

    fun submitTextCommand(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        _uiState.update { it.copy(isSettingsOpen = false) }
        handleRecognizedSpeech(clean)
    }

    private fun handleWakeActivated(
        trailingQuery: String?,
        targetCharacterNumber: Int? = null,
    ) {
        awaitingActiveQueryFromWake = true
        _uiState.update { it.copy(wakePulseCounter = it.wakePulseCounter + 1) }

        if (targetCharacterNumber != null && targetCharacterNumber != _uiState.value.activeCharacter.number) {
            switchCharacter(targetCharacterNumber, speakGreeting = false)
        }

        if (trailingQuery != null) {
            handleRecognizedSpeech(trailingQuery)
        } else {
            val char = _uiState.value.activeCharacter
            val wakeReply = if (_uiState.value.settings.scriptMode == PunjabiScriptMode.GURMUKHI) {
                "ਹਾਂਜੀ Boss! ਮੈਂ ${char.punjabiName} ਸੁਣ ਰਿਹਾ ਹਾਂ, ਬੋਲੋ ਕੀ ਹੁਕਮ ਹੈ?"
            } else {
                "Haanji Boss! Main ${char.name} sun reha haan, bolo ki hukam hai?"
            }
            showActionBadge("HELLO ${char.name}")
            autoListenPendingAfterSpeech = true
            _uiState.update {
                it.copy(
                    captionText = wakeReply,
                    phase = VoicePhase.SPEAKING,
                    userTranscript = "Hello ${char.name}",
                )
            }
            startSpeakingWave()
            ttsEngine.speakImmediate(wakeReply)
        }
    }

    private fun handleRecognizedSpeech(rawText: String) {
        val st = _uiState.value
        val wasWakeMode = st.settings.wakeModeEnabled && !awaitingActiveQueryFromWake
        awaitingActiveQueryFromWake = false

        // Wake phrase check
        val wake = VoiceCommandRouter.detectWakeWord(rawText)
        if (wake != null) {
            handleWakeActivated(wake.trailingQuery, wake.targetCharacterNumber)
            return
        }

        // If passively waiting for "Hello Jarvis", allow explicit switch commands or ignore random noise
        if (wasWakeMode) {
            val passiveCmd = VoiceCommandRouter.matchLocalCommand(rawText)
            if (passiveCmd is LocalVoiceCommand.SwitchCharacter) {
                switchCharacter(passiveCmd.number, speakGreeting = true)
            } else {
                resumeWakeLoopAfterDelay(350L)
            }
            return
        }

        _uiState.update { it.copy(userTranscript = rawText, errorMessage = null) }

        // Local fast-path (0ms character switching & direct mobile commands)
        when (val local = VoiceCommandRouter.matchLocalCommand(rawText)) {
            is LocalVoiceCommand.WakeActivated -> {
                handleWakeActivated(local.trailingQuery, local.targetCharacterNumber)
                return
            }
            is LocalVoiceCommand.StopSpeaking -> {
                stopSpeakingAndCancel()
                return
            }
            is LocalVoiceCommand.SwitchCharacter -> {
                switchCharacter(local.number, speakGreeting = true)
                return
            }
            is LocalVoiceCommand.DeviceAction -> {
                val result = actionExecutor.execute(local.action)
                _uiState.update { it.copy(torchEnabled = actionExecutor.isTorchEnabled()) }
                showActionBadge(result.label)
                val reply = result.localizedFeedback(st.settings.scriptMode)
                _uiState.update {
                    it.copy(captionText = reply, phase = VoicePhase.SPEAKING)
                }
                startSpeakingWave()
                ttsEngine.speakImmediate(reply)
                return
            }
            null -> Unit
        }

        // Route natural conversation & complex tasks through streaming Gemini AI
        askGeminiStreaming(rawText)
    }

    private fun askGeminiStreaming(userText: String) {
        val st = _uiState.value
        activeAiJob?.cancel()
        restartWakeJob?.cancel()
        speechEngine.cancel()
        ttsEngine.beginStream()

        _uiState.update {
            it.copy(
                phase = VoicePhase.THINKING,
                errorMessage = null,
            )
        }

        activeAiJob = viewModelScope.launch {
            try {
                autoListenPendingAfterSpeech = true
                val outcome = aiRepository.streamReply(
                    userMessage = userText,
                    character = st.activeCharacter,
                    scriptMode = st.settings.scriptMode,
                    onStreamReset = {
                        ttsEngine.beginStream()
                    },
                    onActionTag = { rawTag ->
                        val parsed = VoiceCommandRouter.parseTagFromModelOutput(rawTag)
                        if (parsed is ParsedAction.SwitchCharacter) {
                            viewModelScope.launch {
                                switchCharacter(parsed.number, speakGreeting = false)
                            }
                        } else if (parsed != null) {
                            viewModelScope.launch {
                                val res = actionExecutor.execute(parsed)
                                _uiState.update {
                                    it.copy(torchEnabled = actionExecutor.isTorchEnabled())
                                }
                                showActionBadge(res.label)
                            }
                        }
                    },
                    onSentenceReady = { sentence ->
                        ttsEngine.enqueueSentence(sentence)
                    },
                    onCaptionUpdate = { partialCaption ->
                        _uiState.update { it.copy(captionText = partialCaption) }
                    },
                )

                if (outcome.spokenText.isBlank()) {
                    ttsEngine.finishStream()
                    _uiState.update {
                        it.copy(
                            phase = VoicePhase.ERROR,
                            errorMessage = "Gemini returned an empty response, Boss. Please try again.",
                        )
                    }
                } else {
                    ttsEngine.finishStream()
                }
            } catch (e: TimeoutCancellationException) {
                ttsEngine.stop()
                stopSpeakingWave()
                Log.e(TAG, "Gemini streaming timed out", e)
                _uiState.update {
                    it.copy(
                        phase = VoicePhase.ERROR,
                        errorMessage = "Response timed out, Boss. Tap the orb to retry.",
                    )
                }
            } catch (e: CancellationException) {
                ttsEngine.stop()
                stopSpeakingWave()
                throw e
            } catch (e: Exception) {
                ttsEngine.stop()
                stopSpeakingWave()
                Log.e(TAG, "Gemini voice response failed", e)
                _uiState.update {
                    it.copy(
                        phase = VoicePhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Voice AI request failed, Boss.",
                    )
                }
            }
        }
    }

    private fun resumeWakeLoopAfterDelay(delayMs: Long) {
        restartWakeJob?.cancel()
        restartWakeJob = viewModelScope.launch {
            delay(delayMs)
            val st = _uiState.value
            if (st.settings.wakeModeEnabled && st.hasMicPermission &&
                st.phase != VoicePhase.SPEAKING && st.phase != VoicePhase.THINKING
            ) {
                awaitingActiveQueryFromWake = false
                _uiState.update { it.copy(phase = VoicePhase.WAKE_LISTENING) }
                speechEngine.startListening(st.settings.scriptMode)
            }
        }
    }

    private fun startSpeakingWave() {
        speakWaveJob?.cancel()
        speakWaveJob = viewModelScope.launch {
            var step = 0
            while (true) {
                step++
                val wave = ((kotlin.math.sin(step * 0.65) + 1.0) * 0.36 +
                    (kotlin.math.cos(step * 1.35) + 1.0) * 0.14).toFloat().coerceIn(0.18f, 1f)
                _uiState.update { it.copy(amplitude = wave) }
                delay(70L)
            }
        }
    }

    private fun stopSpeakingWave() {
        speakWaveJob?.cancel()
        speakWaveJob = null
        _uiState.update { it.copy(amplitude = 0f) }
    }

    private fun showActionBadge(text: String) {
        badgeClearJob?.cancel()
        _uiState.update { it.copy(lastActionBadge = text) }
        badgeClearJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(lastActionBadge = null) }
        }
    }

    fun onHostPause() {
        restartWakeJob?.cancel()
        if (_uiState.value.phase == VoicePhase.WAKE_LISTENING || _uiState.value.phase == VoicePhase.LISTENING) {
            speechEngine.cancel()
            _uiState.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
        }
    }

    fun onHostResume() {
        val st = _uiState.value
        if (st.settings.wakeModeEnabled && st.hasMicPermission && st.phase == VoicePhase.IDLE) {
            resumeWakeLoopAfterDelay(400L)
        }
    }

    override fun onCleared() {
        activeAiJob?.cancel()
        restartWakeJob?.cancel()
        badgeClearJob?.cancel()
        stopSpeakingWave()
        speechEngine.release()
        ttsEngine.release()
        super.onCleared()
    }
}
