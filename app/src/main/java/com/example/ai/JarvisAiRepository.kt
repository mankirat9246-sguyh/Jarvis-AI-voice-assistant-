package com.example.ai

import android.util.Log
import com.example.model.AiCharacter
import com.example.model.PunjabiScriptMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "JarvisAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamOutcome(
    val spokenText: String,
    val actionTag: String?,
)

class JarvisAiRepository {
    // Cache GenerativeModel instances per (model, character, script) to eliminate lag between voice turns.
    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun buildSystemPrompt(
        character: AiCharacter,
        scriptMode: PunjabiScriptMode,
    ): String {
        val scriptRule = when (scriptMode) {
            PunjabiScriptMode.GURMUKHI ->
                "Write your spoken reply in PURE DESI PUNJABI using Gurmukhi script (ਪੰਜਾਬੀ), natural everyday spoken Majhi/Doabi/Malwai phrasing."
            PunjabiScriptMode.ROMAN ->
                "Write your spoken reply in PURE DESI PUNJABI using easy-to-read Roman letters (e.g., 'Haan Boss, dasso ki kamm hai?')."
        }

        return """
            ${character.personalityPrompt}

            STRICT VOICE ASSISTANT RULES:
            1. ALWAYS address the user naturally as "Boss".
            2. $scriptRule
            3. Keep replies ultra-crisp, punchy, and voice-friendly: 1 to 3 short sentences ONLY (no bullet lists, no markdown symbols, no emojis, no asterisks, no stage directions).
            4. If the user asks to perform a mobile action, output ONLY ONE tag on the VERY FIRST LINE before your Punjabi reply, chosen strictly from:
               - [ACTION:OPEN_CAMERA]
               - [ACTION:OPEN_SETTINGS]
               - [ACTION:OPEN_CALCULATOR]
               - [ACTION:OPEN_CALENDAR]
               - [ACTION:FLASHLIGHT:ON] or [ACTION:FLASHLIGHT:OFF]
               - [ACTION:OPEN_YOUTUBE:<query>]
               - [ACTION:SEARCH:<query>]
               - [ACTION:OPEN_MAPS:<place>]
               - [ACTION:CALL:<digits>]
               - [ACTION:OPEN_ALARM:HH:MM:<label>]
               - [ACTION:SET_TIMER:<seconds>:<label>]
               - [ACTION:SWITCH_CHAR:<1-7>]
               Then immediately on the next line give your short Desi Punjabi confirmation. If no phone action is needed, DO NOT output any tag.
            5. Keep all content respectful, helpful, and PG-13.
        """.trimIndent()
    }

    private fun getOrCreateModel(
        modelName: String,
        level: ThinkingLevel,
        character: AiCharacter,
        scriptMode: PunjabiScriptMode,
    ): GenerativeModel {
        val cacheKey = "${modelName}_${character.id}_${scriptMode.name}"
        return modelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                    temperature = 0.85f
                    maxOutputTokens = 1024
                },
                systemInstruction = content("system") {
                    text(buildSystemPrompt(character, scriptMode))
                },
            )
        }
    }

    // Lightweight multi-turn context without displaying a chat history list
    private val history = ArrayDeque<Content>()

    fun clearMemory() {
        history.clear()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        onBeforeFallback: () -> Unit,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        onBeforeFallback()
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        userMessage: String,
        character: AiCharacter,
        scriptMode: PunjabiScriptMode,
        onStreamReset: () -> Unit,
        onActionTag: (String) -> Unit,
        onSentenceReady: (String) -> Unit,
        onCaptionUpdate: (String) -> Unit,
    ): AiStreamOutcome {
        val primary = getOrCreateModel("gemini-4-hydrogen", ThinkingLevel.LOW, character, scriptMode)
        val fallback = getOrCreateModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, character, scriptMode)
        val snapshotHistory = history.toList()

        val outcome = runWithFallback(
            primary = primary,
            fallback = fallback,
            onBeforeFallback = onStreamReset,
        ) { model ->
            val chat = model.startChat(history = snapshotHistory)
            val fullBuffer = StringBuilder()
            val pendingSentence = StringBuilder()
            var actionHandled = false
            var extractedAction: String? = null
            var captionBuffer = StringBuilder()

            fun flushCompleteSentences(force: Boolean) {
                val content = pendingSentence.toString()
                if (content.isBlank()) return
                if (force) {
                    val clean = sanitizeForSpeech(content)
                    if (clean.isNotBlank()) onSentenceReady(clean)
                    pendingSentence.clear()
                    return
                }
                val boundaryIndex = content.indexOfLast {
                    it == '.' || it == '?' || it == '!' || it == '।' || it == '\n'
                }
                if (boundaryIndex >= 0) {
                    val readyPart = content.substring(0, boundaryIndex + 1)
                    val remaining = content.substring(boundaryIndex + 1)
                    val clean = sanitizeForSpeech(readyPart)
                    if (clean.isNotBlank()) onSentenceReady(clean)
                    pendingSentence.clear()
                    pendingSentence.append(remaining)
                }
            }

            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (delta.isNullOrEmpty()) return@collect

                fullBuffer.append(delta)
                val soFar = fullBuffer.toString()

                if (!actionHandled) {
                    val trimmedStart = soFar.trimStart()
                    if (trimmedStart.startsWith("[ACTION:")) {
                        val closeIdx = trimmedStart.indexOf(']')
                        if (closeIdx != -1) {
                            extractedAction = trimmedStart.substring(0, closeIdx + 1)
                            actionHandled = true
                            onActionTag(extractedAction!!)
                            val afterTag = trimmedStart.substring(closeIdx + 1).trimStart('\n', '\r', ' ')
                            pendingSentence.clear()
                            captionBuffer = StringBuilder()
                            if (afterTag.isNotEmpty()) {
                                pendingSentence.append(afterTag)
                                captionBuffer.append(afterTag)
                                onCaptionUpdate(sanitizeForSpeech(captionBuffer.toString()))
                                flushCompleteSentences(force = false)
                            }
                        }
                        return@collect
                    } else if (trimmedStart.length >= 8 || !"[ACTION:".startsWith(trimmedStart)) {
                        actionHandled = true
                        pendingSentence.append(soFar)
                        captionBuffer.append(soFar)
                        onCaptionUpdate(sanitizeForSpeech(captionBuffer.toString()))
                        flushCompleteSentences(force = false)
                        return@collect
                    } else {
                        return@collect
                    }
                }

                pendingSentence.append(delta)
                captionBuffer.append(delta)
                onCaptionUpdate(sanitizeForSpeech(captionBuffer.toString()))
                flushCompleteSentences(force = false)
            }

            flushCompleteSentences(force = true)

            val finalCaption = sanitizeForSpeech(
                captionBuffer.toString().ifBlank { stripActionTag(fullBuffer.toString()) },
            )
            if (finalCaption.isNotBlank()) {
                onCaptionUpdate(finalCaption)
            }
            AiStreamOutcome(spokenText = finalCaption, actionTag = extractedAction)
        }

        if (outcome.spokenText.isNotBlank()) {
            history.addLast(content("user") { text(userMessage) })
            history.addLast(content("model") { text(outcome.spokenText) })
            while (history.size > 12) {
                history.removeFirst()
            }
        }
        return outcome
    }

    private fun stripActionTag(raw: String): String {
        val trimmed = raw.trimStart()
        return if (trimmed.startsWith("[ACTION:")) {
            val end = trimmed.indexOf(']')
            if (end != -1) trimmed.substring(end + 1).trim() else ""
        } else {
            raw.trim()
        }
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw.replace("**", "")
            .replace("*", "")
            .replace("`", "")
            .replace("#", "")
            .replace(Regex("\\[ACTION:[^\\]]*\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
}
