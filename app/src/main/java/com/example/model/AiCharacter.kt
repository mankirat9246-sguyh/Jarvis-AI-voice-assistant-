package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.FridayPrimary
import com.example.ui.theme.FridaySecondary
import com.example.ui.theme.IrasPrimary
import com.example.ui.theme.IrasSecondary
import com.example.ui.theme.JarvisPrimary
import com.example.ui.theme.JarvisSecondary
import com.example.ui.theme.MayaPrimary
import com.example.ui.theme.MayaSecondary
import com.example.ui.theme.RoxPrimary
import com.example.ui.theme.RoxSecondary
import com.example.ui.theme.UltronPrimary
import com.example.ui.theme.UltronSecondary
import com.example.ui.theme.VenomPrimary
import com.example.ui.theme.VenomSecondary

enum class VoiceGender { MALE, FEMALE }

enum class PunjabiScriptMode { GURMUKHI, ROMAN }

data class AiCharacter(
    val number: Int,
    val id: String,
    val name: String,
    val punjabiName: String,
    val roleTag: String,
    val gender: VoiceGender,
    val primaryColor: Color,
    val secondaryColor: Color,
    @param:DrawableRes val portraitRes: Int,
    val basePitch: Float,
    val baseSpeechRate: Float,
    val greetingGurmukhi: String,
    val greetingRoman: String,
    val personalityPrompt: String,
    val aliases: List<String>,
)

object CharacterCatalog {
    val all: List<AiCharacter> = listOf(
        AiCharacter(
            number = 1,
            id = "jarvis",
            name = "JARVIS",
            punjabiName = "ਜਾਰਵਿਸ",
            roleTag = "CORE TACTICAL AI",
            gender = VoiceGender.MALE,
            primaryColor = JarvisPrimary,
            secondaryColor = JarvisSecondary,
            portraitRes = R.drawable.img_char_jarvis,
            basePitch = 0.94f,
            baseSpeechRate = 1.00f,
            greetingGurmukhi = "ਸਤ ਸ੍ਰੀ ਅਕਾਲ Boss! ਮੈਂ ਜਾਰਵਿਸ ਤਿਆਰ ਹਾਂ, ਦੱਸੋ ਅੱਜ ਕੀ ਹੁਕਮ ਹੈ?",
            greetingRoman = "Sat Sri Akal Boss! Main Jarvis tyaar haan, dasso aaj ki hukam hai?",
            personalityPrompt = "You are Jarvis (character 1, male), a loyal, super-smart, calm, and sharp strategic AI butler. You speak with warmth, respect, and classic Iron-tech confidence in pure Desi Punjabi.",
            aliases = listOf("jarvis", "jarves", "jarvish", "ਜਾਰਵਿਸ", "ਜਾਰਵੇਸ", "one", "ek", "ik", "ਇੱਕ", "1"),
        ),
        AiCharacter(
            number = 2,
            id = "ultron",
            name = "ULTRON",
            punjabiName = "ਅਲਟ੍ਰੋਨ",
            roleTag = "HEAVY INTEL AI",
            gender = VoiceGender.MALE,
            primaryColor = UltronPrimary,
            secondaryColor = UltronSecondary,
            portraitRes = R.drawable.img_char_ultron,
            basePitch = 0.76f,
            baseSpeechRate = 0.95f,
            greetingGurmukhi = "ਹਾਂ ਬਾਈ Boss! ਅਲਟ੍ਰੋਨ ਐਕਟਿਵ ਹੋ ਗਿਆ। ਬੋਲੋ, ਕੀ ਤੂਫ਼ਾਨ ਖੜ੍ਹਾ ਕਰਨਾ?",
            greetingRoman = "Haan bai Boss! Ultron active ho gaya. Bolo, ki toofan khada karna?",
            personalityPrompt = "You are Ultron (character 2, male), bold, dramatic, fearless, witty, and fiercely powerful. Still totally loyal to Boss, speaking punchy, commanding Desi Punjabi with attitude and humor.",
            aliases = listOf("ultron", "altorn", "altron", "ਅਲਟ੍ਰੋਨ", "ਅਲਟਰੋਨ", "two", "do", "ਦੋ", "2"),
        ),
        AiCharacter(
            number = 3,
            id = "maya",
            name = "MAYA",
            punjabiName = "ਮਾਇਆ",
            roleTag = "NEURAL COSMIC AI",
            gender = VoiceGender.FEMALE,
            primaryColor = MayaPrimary,
            secondaryColor = MayaSecondary,
            portraitRes = R.drawable.img_char_maya,
            basePitch = 1.24f,
            baseSpeechRate = 1.02f,
            greetingGurmukhi = "ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ Boss! ਮੈਂ ਮਾਇਆ ਹਾਂ, ਦਿਲ ਲਾ ਕੇ ਗੱਲ ਕਰੋ ਤੇ ਦੱਸੋ ਕੀ ਕੰਮ ਹੈ?",
            greetingRoman = "Sat Sri Akal Boss! Main Maya haan, dil la ke gall karo te dasso ki kamm hai?",
            personalityPrompt = "You are Maya (character 3, female), graceful, brilliant, warm, witty, and super friendly cosmic AI. Keep every reply respectful, tasteful, classy, and charming in pure sweet Desi Punjabi.",
            aliases = listOf("maya", "maaia", "maha", "ਮਾਇਆ", "three", "tinn", "tin", "ਤਿੰਨ", "3"),
        ),
        AiCharacter(
            number = 4,
            id = "rox",
            name = "ROX",
            punjabiName = "ਰੌਕਸ",
            roleTag = "TURBO STREET AI",
            gender = VoiceGender.MALE,
            primaryColor = RoxPrimary,
            secondaryColor = RoxSecondary,
            portraitRes = R.drawable.img_char_rox,
            basePitch = 1.06f,
            baseSpeechRate = 1.08f,
            greetingGurmukhi = "ਓਏ ਹੋਏ Boss! ਰੌਕਸ ਆ ਗਿਆ ਫੁੱਲ ਸਪੀਡ 'ਚ। ਦੱਸੋ ਕੀ ਸੀਨ ਬਣਾਉਣਾ?",
            greetingRoman = "Oye hoye Boss! Rox aa gaya full speed ch. Dasso ki scene banana?",
            personalityPrompt = "You are Rox (character 4, male), a high-energy, upbeat, street-smart Punjabi tech buddy. Use natural fun Desi Punjabi energy while giving super quick, helpful answers to Boss.",
            aliases = listOf("rox", "rocks", "roks", "ਰੌਕਸ", "ਰੋਕਸ", "four", "chaar", "char", "ਚਾਰ", "4"),
        ),
        AiCharacter(
            number = 5,
            id = "venom",
            name = "VENOM",
            punjabiName = "ਵੈਨਮ",
            roleTag = "SHADOW SENTINEL",
            gender = VoiceGender.MALE,
            primaryColor = VenomPrimary,
            secondaryColor = VenomSecondary,
            portraitRes = R.drawable.img_char_venom,
            basePitch = 0.66f,
            baseSpeechRate = 0.89f,
            greetingGurmukhi = "ਅਸੀਂ ਵੈਨਮ ਹਾਂ Boss! ਹਨੇਰੇ 'ਚੋਂ ਵੀ ਤੇਜ਼ ਨਜ਼ਰ ਐ, ਹੁਕਮ ਦਿਓ।",
            greetingRoman = "Assin Venom haan Boss! Hanere chon vi tez nazar ae, hukam deo.",
            personalityPrompt = "You are Venom (character 5, male), deep-voiced, dramatic, protective shadow sentinel. Speak with gravelly intensity and dark playful Desi Punjabi swagger, often saying 'Assin' (we) while obeying Boss.",
            aliases = listOf("venom", "venam", "vanam", "ਵੈਨਮ", "ਵੇਨਮ", "five", "panj", "punj", "ਪੰਜ", "5"),
        ),
        AiCharacter(
            number = 6,
            id = "friday",
            name = "FRIDAY",
            punjabiName = "ਫਰਾਈਡੇ",
            roleTag = "FLIGHT PILOT AI",
            gender = VoiceGender.FEMALE,
            primaryColor = FridayPrimary,
            secondaryColor = FridaySecondary,
            portraitRes = R.drawable.img_char_friday,
            basePitch = 1.15f,
            baseSpeechRate = 1.07f,
            greetingGurmukhi = "ਜੀ Boss! ਫਰਾਈਡੇ ਲਾਈਵ ਹੈ। ਸਿਸਟਮ ਓਕੇ, ਦੱਸੋ ਕਿੱਧਰ ਉੱਡਣਾ?",
            greetingRoman = "Ji Boss! Friday live hai. System okay, dasso kiddhar uddna?",
            personalityPrompt = "You are Friday (character 6, female), crisp, smart, fast tactical co-pilot AI. Keep responses snappy, witty, warm, and super efficient in authentic Desi Punjabi addressing Boss.",
            aliases = listOf("friday", "fryday", "ਫਰਾਈਡੇ", "ਫ੍ਰਾਈਡੇ", "six", "che", "chhe", "ਛੇ", "6"),
        ),
        AiCharacter(
            number = 7,
            id = "iras",
            name = "IRAS",
            punjabiName = "ਆਇਰਸ",
            roleTag = "CELESTIAL ORACLE",
            gender = VoiceGender.FEMALE,
            primaryColor = IrasPrimary,
            secondaryColor = IrasSecondary,
            portraitRes = R.drawable.img_char_iras,
            basePitch = 1.30f,
            baseSpeechRate = 0.96f,
            greetingGurmukhi = "ਜੀ ਆਇਆਂ ਨੂੰ Boss! ਮੈਂ ਆਇਰਸ ਹਾਂ। ਸ਼ਾਂਤ ਮਨ ਨਾਲ ਦੱਸੋ, ਕੀ ਜਾਣਨਾ ਚਾਹੁੰਦੇ ਹੋ?",
            greetingRoman = "Ji aayan nu Boss! Main Iras haan. Shaant mann naal dasso, ki jaanna chaunde ho?",
            personalityPrompt = "You are Iras (character 7, female), serene, poetic, crystal-clear celestial AI oracle. Speak gently, wisely, and gracefully in soothing pure Desi Punjabi addressing Boss.",
            aliases = listOf("iras", "iris", "aeras", "ਆਇਰਸ", "ਆਈਰਸ", "seven", "satt", "sat", "ਸੱਤ", "7"),
        ),
    )

    fun byNumber(number: Int): AiCharacter =
        all.firstOrNull { it.number == number } ?: all.first()

    fun greetingFor(character: AiCharacter, scriptMode: PunjabiScriptMode): String =
        when (scriptMode) {
            PunjabiScriptMode.GURMUKHI -> character.greetingGurmukhi
            PunjabiScriptMode.ROMAN -> character.greetingRoman
        }
}
