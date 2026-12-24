package com.example.voice

import com.example.model.CharacterCatalog

sealed interface LocalVoiceCommand {
    data class WakeActivated(
        val trailingQuery: String?,
        val targetCharacterNumber: Int? = null,
    ) : LocalVoiceCommand
    data class SwitchCharacter(val number: Int) : LocalVoiceCommand
    data class DeviceAction(val action: ParsedAction) : LocalVoiceCommand
    data object StopSpeaking : LocalVoiceCommand
}

sealed interface ParsedAction {
    data object OpenCamera : ParsedAction
    data object OpenSettings : ParsedAction
    data object OpenCalculator : ParsedAction
    data object OpenCalendar : ParsedAction
    data class SetTorch(val enabled: Boolean) : ParsedAction
    data class OpenYouTube(val query: String) : ParsedAction
    data class WebSearch(val query: String) : ParsedAction
    data class OpenMaps(val query: String) : ParsedAction
    data class Dial(val phoneNumber: String) : ParsedAction
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : ParsedAction
    data class SetTimer(val seconds: Int, val label: String) : ParsedAction
    data class SwitchCharacter(val number: Int) : ParsedAction
}

object VoiceCommandRouter {
    private val WAKE_GREETINGS = listOf(
        "hello", "hey", "hi", "ok", "okay", "oye", "sun", "suno",
        "ਹੈਲੋ", "ਹੇ", "ਹਾਏ", "ਓਕੇ", "ਓਏ", "ਸੁਣੋ", "ਸੁਣ",
    )

    private val WAKE_NAME_TO_NUMBER = mapOf(
        "jarvis" to 1, "jarves" to 1, "jarvish" to 1, "jarviz" to 1, "service" to 1, "ਜਾਰਵਿਸ" to 1, "ਜਾਰਵੇਸ" to 1,
        "ultron" to 2, "altron" to 2, "altorn" to 2, "ਅਲਟ੍ਰੋਨ" to 2, "ਅਲਟਰੋਨ" to 2,
        "maya" to 3, "maha" to 3, "maaya" to 3, "ਮਾਇਆ" to 3,
        "rox" to 4, "rocks" to 4, "roks" to 4, "ਰੌਕਸ" to 4, "ਰੋਕਸ" to 4,
        "venom" to 5, "venam" to 5, "vanam" to 5, "ਵੈਨਮ" to 5, "ਵੇਨਮ" to 5,
        "friday" to 6, "fryday" to 6, "ਫਰਾਈਡੇ" to 6, "ਫ੍ਰਾਈਡੇ" to 6,
        "iras" to 7, "iris" to 7, "aeras" to 7, "airas" to 7, "ਆਇਰਸ" to 7, "ਆਈਰਸ" to 7,
    )

    private val SWITCH_VERBS = listOf(
        "switch to",
        "switch",
        "change to",
        "change character",
        "character number",
        "character",
        "number",
        "num",
        "activate",
        "badlo",
        "badal",
        "bulao",
        "bula",
        "lagao",
        "laga",
        "lao",
        "le ao",
        "ਚਾਲੂ ਕਰੋ",
        "ਬਦਲੋ",
        "ਬੁਲਾਓ",
        "ਲਗਾਓ",
        "ਲਿਆਓ",
        "ਨੰਬਰ",
        "ਕੈਕਟਰ",
        "ਕੈਰੈਕਟਰ",
        "ਕਿਰੇਕਟਰ",
    )

    private val STOP_WORDS = listOf(
        "stop",
        "chup",
        "chupp",
        "bas karo",
        "bas",
        "ruko",
        "ruk ja",
        "quiet",
        "silence",
        "ਚੁੱਪ",
        "ਰੁਕੋ",
        "ਬੰਦ ਕਰੋ",
        "ਬੱਸ ਕਰੋ",
    )

    private val NUMBER_TOKEN_MAP = mapOf(
        "1" to 1, "one" to 1, "won" to 1, "first" to 1, "ek" to 1, "ik" to 1, "ikk" to 1, "ਇੱਕ" to 1, "ਇਕ" to 1, "ਪਹਿਲਾ" to 1,
        "2" to 2, "two" to 2, "too" to 2, "to" to 2, "second" to 2, "do" to 2, "ਦੋ" to 2, "ਦੂਜਾ" to 2,
        "3" to 3, "three" to 3, "free" to 3, "tree" to 3, "third" to 3, "tinn" to 3, "tin" to 3, "teen" to 3, "ਤਿੰਨ" to 3, "ਤੀਜਾ" to 3,
        "4" to 4, "four" to 4, "for" to 4, "fourth" to 4, "chaar" to 4, "char" to 4, "ਚਾਰ" to 4, "ਚੌਥਾ" to 4,
        "5" to 5, "five" to 5, "fifth" to 5, "panj" to 5, "punj" to 5, "paanch" to 5, "panch" to 5, "ਪੰਜ" to 5, "ਪੰਜਵਾਂ" to 5,
        "6" to 6, "six" to 6, "sixth" to 6, "che" to 6, "chhe" to 6, "chhay" to 6, "ਛੇ" to 6, "ਛੇਵਾਂ" to 6,
        "7" to 7, "seven" to 7, "seventh" to 7, "satt" to 7, "sat" to 7, "saat" to 7, "ਸੱਤ" to 7, "ਸੱਤਵਾਂ" to 7,
    )

    fun detectWakeWord(rawText: String): LocalVoiceCommand.WakeActivated? {
        val text = rawText.trim().lowercase()
        if (text.isEmpty()) return null

        // Check "<greeting> <character>" (e.g., "hello jarvis", "hey maya", "ਹੈਲੋ ਜਾਰਵਿਸ")
        for (greet in WAKE_GREETINGS) {
            if (!text.startsWith("$greet ")) continue
            val afterGreet = text.removePrefix(greet).trim()
            for ((alias, charNum) in WAKE_NAME_TO_NUMBER) {
                if (afterGreet == alias || afterGreet.startsWith("$alias ") || afterGreet.startsWith("$alias,")) {
                    val remainder = afterGreet.removePrefix(alias)
                        .trim(' ', ',', '.', '!', '?', '।')
                        .takeIf { it.isNotBlank() }
                    return LocalVoiceCommand.WakeActivated(
                        trailingQuery = remainder,
                        targetCharacterNumber = charNum,
                    )
                }
            }
        }

        // Also match "jarvis wake up" / "wake up jarvis"
        if (text.startsWith("jarvis wake") || text.startsWith("wake up jarvis")) {
            return LocalVoiceCommand.WakeActivated(trailingQuery = null, targetCharacterNumber = 1)
        }
        return null
    }

    fun matchLocalCommand(rawText: String): LocalVoiceCommand? {
        val normalized = rawText.trim().lowercase()
        if (normalized.isEmpty()) return null

        if (STOP_WORDS.any { normalized == it || normalized == "$it boss" }) {
            return LocalVoiceCommand.StopSpeaking
        }

        detectWakeWord(normalized)?.let { return it }

        parseCharacterSwitch(normalized)?.let { return LocalVoiceCommand.SwitchCharacter(it) }

        parseDirectDeviceAction(normalized)?.let { return LocalVoiceCommand.DeviceAction(it) }

        return null
    }

    private fun parseCharacterSwitch(text: String): Int? {
        val hasSwitchIntent = SWITCH_VERBS.any { text.contains(it) }

        // Bare number or single exact word (avoid hijacking normal sentences like "to")
        if (text.length <= 6 && text != "to" && text != "for" && text != "free" && text in NUMBER_TOKEN_MAP) {
            return NUMBER_TOKEN_MAP[text]
        }
        for (character in CharacterCatalog.all) {
            if (text == character.id || text == character.punjabiName.lowercase()) {
                return character.number
            }
        }

        if (!hasSwitchIntent) return null

        // Check character names / phonetic aliases
        for ((alias, num) in WAKE_NAME_TO_NUMBER) {
            if (alias == "service") continue
            if (Regex("(^|\\s)${Regex.escape(alias)}(\\s|,|\\.|$)").containsMatchIn(text)) {
                return num
            }
        }

        // Check explicit digit 1..7
        Regex("\\b([1-7])\\b").find(text)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it
        }

        // Check Punjabi / English number words (last token wins for phrases like "switch to 3")
        val tokens = text.split(Regex("[\\s,\\.!?।]+")).filter { it.isNotBlank() }
        for (token in tokens.asReversed()) {
            if (token == "to" || token == "for") continue
            NUMBER_TOKEN_MAP[token]?.let { return it }
        }
        return null
    }

    private fun parseDirectDeviceAction(text: String): ParsedAction? {
        return when {
            containsAny(text, "torch on", "flashlight on", "flash on", "light on", "ਟਾਰਚ ਚਾਲੂ", "ਲਾਈਟ ਚਾਲੂ", "ਬੱਤੀ ਜਗਾਓ") ->
                ParsedAction.SetTorch(true)

            containsAny(text, "torch off", "flashlight off", "flash off", "light off", "ਟਾਰਚ ਬੰਦ", "ਲਾਈਟ ਬੰਦ", "ਬੱਤੀ ਬੁਝਾਓ") ->
                ParsedAction.SetTorch(false)

            containsAny(text, "open camera", "camera khol", "camera kholo", "ਕੈਮਰਾ ਖੋਲ੍ਹੋ", "ਕੈਮਰਾ ਖੋਲ") ->
                ParsedAction.OpenCamera

            containsAny(text, "open settings", "settings khol", "settings kholo", "ਸੈਟਿੰਗ ਖੋਲ੍ਹੋ", "ਸੈਟਿੰਗਜ਼ ਖੋਲ੍ਹੋ") ->
                ParsedAction.OpenSettings

            containsAny(text, "open calculator", "calculator khol", "calculator", "ਕੈਲਕੂਲੇਟਰ") ->
                ParsedAction.OpenCalculator

            containsAny(text, "open calendar", "calendar khol", "calendar", "ਕੈਲੰਡਰ") ->
                ParsedAction.OpenCalendar

            containsAny(text, "open youtube", "youtube khol", "youtube", "ਯੂਟਿਊਬ") -> {
                val query = text
                    .replace(Regex(".*?(youtube|ਯੂਟਿਊਬ)"), "")
                    .replace(Regex("^(kholo|khol|open|on|ch|par|pe|ਤੇ|ਖੋਲ੍ਹੋ|ਖੋਲ|ਚਲਾਓ|play|search)\\s*"), "")
                    .trim()
                ParsedAction.OpenYouTube(query)
            }

            containsAny(text, "open maps", "google maps", "map khol", "ਨਕਸ਼ਾ", "ਮੈਪ") -> {
                val query = text
                    .replace(Regex(".*?(google maps|maps|map|ਨਕਸ਼ਾ|ਮੈਪ)"), "")
                    .trim()
                ParsedAction.OpenMaps(query)
            }

            containsAny(text, "dial ", "call number ") -> {
                val digits = text.filter { it.isDigit() || it == '+' }
                if (digits.length >= 3) ParsedAction.Dial(digits) else null
            }

            else -> null
        }
    }

    fun parseTagFromModelOutput(rawTag: String): ParsedAction? {
        val cleaned = rawTag.trim().removePrefix("[ACTION:").removeSuffix("]").trim()
        val parts = cleaned.split(":", limit = 3)
        return when (parts.firstOrNull()?.uppercase()) {
            "OPEN_CAMERA" -> ParsedAction.OpenCamera
            "OPEN_SETTINGS" -> ParsedAction.OpenSettings
            "OPEN_CALCULATOR" -> ParsedAction.OpenCalculator
            "OPEN_CALENDAR" -> ParsedAction.OpenCalendar
            "FLASHLIGHT" -> {
                val state = parts.getOrNull(1)?.uppercase()
                ParsedAction.SetTorch(state == "ON" || state == "TRUE" || state == "1")
            }
            "OPEN_YOUTUBE" -> ParsedAction.OpenYouTube(parts.getOrNull(1).orEmpty())
            "SEARCH" -> ParsedAction.WebSearch(parts.getOrNull(1).orEmpty())
            "OPEN_MAPS" -> ParsedAction.OpenMaps(parts.getOrNull(1).orEmpty())
            "CALL" -> {
                val number = parts.getOrNull(1).orEmpty().filter { it.isDigit() || it == '+' }
                if (number.isNotBlank()) ParsedAction.Dial(number) else null
            }
            "OPEN_ALARM" -> {
                val timePart = parts.getOrNull(1).orEmpty()
                val hm = timePart.split(":")
                val hour = hm.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
                val min = hm.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                ParsedAction.SetAlarm(hour, min, parts.getOrNull(2).orEmpty().ifBlank { "Jarvis Alarm" })
            }
            "SET_TIMER" -> {
                val secs = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(5) ?: 60
                ParsedAction.SetTimer(secs, parts.getOrNull(2).orEmpty().ifBlank { "Jarvis Timer" })
            }
            "SWITCH_CHAR" -> {
                val num = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 7)
                if (num != null) ParsedAction.SwitchCharacter(num) else null
            }
            else -> null
        }
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }
}
