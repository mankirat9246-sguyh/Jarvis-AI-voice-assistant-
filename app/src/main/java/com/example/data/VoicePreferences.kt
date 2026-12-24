package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PunjabiScriptMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voiceDataStore by preferencesDataStore(name = "jarvis_voice_prefs")

data class VoiceSettings(
    val activeCharacterNumber: Int = 1,
    val scriptMode: PunjabiScriptMode = PunjabiScriptMode.GURMUKHI,
    val wakeModeEnabled: Boolean = false,
    val autoListenAfterReply: Boolean = true,
    val rgbEdgeGlowEnabled: Boolean = true,
    val speechRateMultiplier: Float = 1.0f,
    val pitchOffset: Float = 0.0f,
    val selectedVoiceName: String? = null,
)

class VoicePreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_CHARACTER = intPreferencesKey("active_character")
        val SCRIPT_MODE = stringPreferencesKey("script_mode")
        val WAKE_MODE = booleanPreferencesKey("wake_mode_enabled")
        val AUTO_LISTEN = booleanPreferencesKey("auto_listen_after_reply")
        val RGB_GLOW = booleanPreferencesKey("rgb_edge_glow_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate_multiplier")
        val PITCH_OFFSET = floatPreferencesKey("pitch_offset")
        val SELECTED_VOICE = stringPreferencesKey("selected_voice_name")
    }

    val settingsFlow: Flow<VoiceSettings> = context.voiceDataStore.data.map { prefs ->
        val modeRaw = prefs[Keys.SCRIPT_MODE] ?: PunjabiScriptMode.GURMUKHI.name
        val mode = runCatching { PunjabiScriptMode.valueOf(modeRaw) }
            .getOrDefault(PunjabiScriptMode.GURMUKHI)
        VoiceSettings(
            activeCharacterNumber = (prefs[Keys.ACTIVE_CHARACTER] ?: 1).coerceIn(1, 7),
            scriptMode = mode,
            wakeModeEnabled = prefs[Keys.WAKE_MODE] ?: false,
            autoListenAfterReply = prefs[Keys.AUTO_LISTEN] ?: true,
            rgbEdgeGlowEnabled = prefs[Keys.RGB_GLOW] ?: true,
            speechRateMultiplier = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.65f, 1.45f),
            pitchOffset = (prefs[Keys.PITCH_OFFSET] ?: 0.0f).coerceIn(-0.35f, 0.35f),
            selectedVoiceName = prefs[Keys.SELECTED_VOICE]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun setActiveCharacter(number: Int) {
        context.voiceDataStore.edit { it[Keys.ACTIVE_CHARACTER] = number.coerceIn(1, 7) }
    }

    suspend fun setScriptMode(mode: PunjabiScriptMode) {
        context.voiceDataStore.edit { it[Keys.SCRIPT_MODE] = mode.name }
    }

    suspend fun setWakeMode(enabled: Boolean) {
        context.voiceDataStore.edit { it[Keys.WAKE_MODE] = enabled }
    }

    suspend fun setAutoListen(enabled: Boolean) {
        context.voiceDataStore.edit { it[Keys.AUTO_LISTEN] = enabled }
    }

    suspend fun setRgbGlow(enabled: Boolean) {
        context.voiceDataStore.edit { it[Keys.RGB_GLOW] = enabled }
    }

    suspend fun setSpeechRate(multiplier: Float) {
        context.voiceDataStore.edit { it[Keys.SPEECH_RATE] = multiplier.coerceIn(0.65f, 1.45f) }
    }

    suspend fun setPitchOffset(offset: Float) {
        context.voiceDataStore.edit { it[Keys.PITCH_OFFSET] = offset.coerceIn(-0.35f, 0.35f) }
    }

    suspend fun setSelectedVoice(voiceName: String?) {
        context.voiceDataStore.edit {
            if (voiceName.isNullOrBlank()) {
                it.remove(Keys.SELECTED_VOICE)
            } else {
                it[Keys.SELECTED_VOICE] = voiceName
            }
        }
    }
}
