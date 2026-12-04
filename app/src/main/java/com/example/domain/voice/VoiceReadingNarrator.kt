package com.example.domain.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.ai.AiLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceNarrationState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeSourceId: String? = null,
    val statusNote: String? = null
)

/**
 * Purely on-device voice narrator powered by Android's built-in TextToSpeech engine.
 * Requires zero permissions and incurs $0 cloud API cost.
 */
class VoiceReadingNarrator(context: Context) {

    private companion object {
        const val TAG = "VoiceReadingNarrator"
        const val MAX_CHUNK_CHARS = 3200
    }

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(VoiceNarrationState())
    val state: StateFlow<VoiceNarrationState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var lastUtteranceId: String? = null

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = true, statusNote = null)
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == lastUtteranceId) {
                                _state.value = _state.value.copy(isSpeaking = false, activeSourceId = null)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeSourceId = null,
                                statusNote = "Voice narration stopped unexpectedly."
                            )
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeSourceId = null,
                                statusNote = "Voice playback unavailable on this device."
                            )
                        }
                    })
                    _state.value = _state.value.copy(isReady = true)
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                    _state.value = _state.value.copy(
                        isReady = false,
                        statusNote = "On-device speech engine is unavailable."
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to construct TextToSpeech", err)
            _state.value = _state.value.copy(
                isReady = false,
                statusNote = "On-device speech engine is unavailable."
            )
        }
    }

    fun toggleSpeak(sourceId: String, rawText: String, language: AiLanguage) {
        val current = _state.value
        if (current.isSpeaking && current.activeSourceId == sourceId) {
            stop()
            return
        }
        speak(sourceId, rawText, language)
    }

    fun speak(sourceId: String, rawText: String, language: AiLanguage) {
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            _state.value = _state.value.copy(statusNote = "Voice engine is initializing — please tap Listen again.")
            return
        }
        val cleanText = VoiceNarrationFormatter.sanitizeForSpeech(rawText)
        if (cleanText.isBlank()) return

        val desiredLocale = when (language) {
            AiLanguage.EN -> Locale.US
            AiLanguage.VI -> Locale.forLanguageTag("vi-VN")
        }
        val langResult = runCatching { engine.setLanguage(desiredLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val localeNote = if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            try {
                engine.setLanguage(Locale.getDefault())
            } catch (_: Exception) {
                // Fallback locale ignored
            }
            if (language == AiLanguage.VI) "Vietnamese voice pack not installed; using device default voice." else null
        } else {
            null
        }

        engine.setSpeechRate(0.96f)
        engine.setPitch(1.0f)
        engine.stop()

        val chunks = VoiceNarrationFormatter.splitIntoChunks(cleanText, MAX_CHUNK_CHARS)
        if (chunks.isEmpty()) return

        val batchId = UUID.randomUUID().toString()
        lastUtteranceId = "${batchId}_${chunks.lastIndex}"
        _state.value = _state.value.copy(
            isSpeaking = true,
            activeSourceId = sourceId,
            statusNote = localeNote
        )

        chunks.forEachIndexed { idx, chunk ->
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(chunk, queueMode, null, "${batchId}_$idx")
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Engine already released
        }
        lastUtteranceId = null
        _state.value = _state.value.copy(isSpeaking = false, activeSourceId = null)
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
            // Engine already released
        }
        tts = null
        lastUtteranceId = null
        _state.value = VoiceNarrationState()
    }
}

/**
 * Pure-Kotlin speech text normalizer so markdown headings, bullets, and emojis read smoothly aloud.
 */
object VoiceNarrationFormatter {
    private val markdownHeadingRegex = Regex("(?m)^#{1,6}\\s*")
    private val markdownBulletRegex = Regex("(?m)^\\s*[-*•]+\\s+")
    private val markdownDecorRegex = Regex("[*_`~>|]")
    private val multiSpaceRegex = Regex("\\s{2,}")

    fun sanitizeForSpeech(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("\r\n", "\n")
            .replace(markdownHeadingRegex, "")
            .replace(markdownBulletRegex, "")
            .replace(markdownDecorRegex, " ")
            .replace("·", ", ")
            .replace("—", ", ")
            .replace("\n\n", ". ")
            .replace("\n", ". ")
            .replace("..", ".")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun splitIntoChunks(text: String, maxChars: Int = 3200): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxChars) return listOf(trimmed)

        val result = mutableListOf<String>()
        var start = 0
        while (start < trimmed.length) {
            val endLimit = (start + maxChars).coerceAtMost(trimmed.length)
            if (endLimit == trimmed.length) {
                result.add(trimmed.substring(start).trim())
                break
            }
            val splitAt = trimmed.lastIndexOf('.', endLimit)
                .takeIf { it > start + maxChars / 2 }
                ?: trimmed.lastIndexOf(' ', endLimit).takeIf { it > start }
                ?: endLimit
            result.add(trimmed.substring(start, splitAt).trim())
            start = (splitAt + 1).coerceAtMost(trimmed.length)
        }
        return result.filter { it.isNotEmpty() }
    }
}
