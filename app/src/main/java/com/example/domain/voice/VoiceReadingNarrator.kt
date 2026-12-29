package com.example.domain.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.ai.AiLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isShutdown = false
    @Volatile
    private var activeBatchId: String? = null
    @Volatile
    private var lastUtteranceId: String? = null

    init {
        runCatching {
            lateinit var engine: TextToSpeech
            engine = TextToSpeech(appContext) { status ->
                if (isShutdown) {
                    runCatching { engine.shutdown() }
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    val listener = object : UtteranceProgressListener() {
                        private fun isActiveUtterance(utteranceId: String?): Boolean {
                            val batch = activeBatchId ?: return false
                            return utteranceId != null && utteranceId.startsWith("${batch}_")
                        }

                        override fun onStart(utteranceId: String?) {
                            if (!isActiveUtterance(utteranceId)) return
                            _state.update { it.copy(isSpeaking = true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            if (!isActiveUtterance(utteranceId)) return
                            if (utteranceId == lastUtteranceId) {
                                activeBatchId = null
                                lastUtteranceId = null
                                _state.update { it.copy(isSpeaking = false, activeSourceId = null) }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (!isActiveUtterance(utteranceId)) return
                            activeBatchId = null
                            lastUtteranceId = null
                            _state.update {
                                it.copy(
                                    isSpeaking = false,
                                    activeSourceId = null,
                                    statusNote = "Voice narration stopped unexpectedly."
                                )
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (!isActiveUtterance(utteranceId)) return
                            activeBatchId = null
                            lastUtteranceId = null
                            _state.update {
                                it.copy(
                                    isSpeaking = false,
                                    activeSourceId = null,
                                    statusNote = "Voice playback unavailable on this device."
                                )
                            }
                        }
                    }
                    runCatching { (tts ?: engine).setOnUtteranceProgressListener(listener) }
                    _state.update { it.copy(isReady = true) }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                    _state.update {
                        it.copy(
                            isReady = false,
                            statusNote = "On-device speech engine is unavailable."
                        )
                    }
                }
            }
            tts = engine
            if (isShutdown) {
                tts = null
                runCatching { engine.shutdown() }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to construct TextToSpeech", err)
            _state.update {
                it.copy(
                    isReady = false,
                    statusNote = "On-device speech engine is unavailable."
                )
            }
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
            _state.update { it.copy(statusNote = "Voice engine is initializing — please tap Listen again.") }
            return
        }
        val cleanText = VoiceNarrationFormatter.sanitizeForSpeech(rawText)
        if (cleanText.isBlank()) return

        val desiredLocale = Locale.forLanguageTag(language.ttsLocaleTag)
        val langResult = runCatching { engine.setLanguage(desiredLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val localeNote = if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.setLanguage(Locale.getDefault()) }
            if (language != AiLanguage.EN) {
                "${language.displayLabel} voice pack not installed; using device default voice."
            } else {
                null
            }
        } else {
            null
        }

        engine.setSpeechRate(0.96f)
        engine.setPitch(1.0f)
        engine.stop()

        val chunks = VoiceNarrationFormatter.splitIntoChunks(cleanText, MAX_CHUNK_CHARS)
        if (chunks.isEmpty()) return

        val batchId = UUID.randomUUID().toString()
        activeBatchId = batchId
        lastUtteranceId = "${batchId}_${chunks.lastIndex}"
        _state.update {
            it.copy(
                isSpeaking = true,
                activeSourceId = sourceId,
                statusNote = localeNote
            )
        }

        var enqueueFailed = false
        for ((idx, chunk) in chunks.withIndex()) {
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val res = runCatching {
                engine.speak(chunk, queueMode, null, "${batchId}_$idx")
            }.getOrDefault(TextToSpeech.ERROR)
            if (res == TextToSpeech.ERROR) {
                enqueueFailed = true
                break
            }
        }
        if (enqueueFailed) {
            runCatching { engine.stop() }
            activeBatchId = null
            lastUtteranceId = null
            _state.update {
                it.copy(
                    isSpeaking = false,
                    activeSourceId = null,
                    statusNote = "Voice playback unavailable on this device."
                )
            }
        }
    }

    fun stop() {
        activeBatchId = null
        lastUtteranceId = null
        runCatching { tts?.stop() }
        _state.update { it.copy(isSpeaking = false, activeSourceId = null) }
    }

    fun shutdown() {
        isShutdown = true
        activeBatchId = null
        lastUtteranceId = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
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
        require(maxChars > 0) { "maxChars must be positive" }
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
            val dotAt = trimmed.lastIndexOf('.', endLimit - 1).takeIf { it > start + maxChars / 2 }
            val spaceAt = trimmed.lastIndexOf(' ', endLimit - 1).takeIf { it > start }
            val splitAt = dotAt ?: spaceAt ?: endLimit
            val chunkEnd = if (dotAt != null) splitAt + 1 else splitAt
            result.add(trimmed.substring(start, chunkEnd).trim())
            start = if (splitAt == endLimit) endLimit else (splitAt + 1).coerceAtMost(trimmed.length)
        }
        return result.filter { it.isNotEmpty() }
    }
}
