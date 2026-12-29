package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "AstralAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class SignatureMakeoverBlueprint(
    val title: String,
    val fengShuiRationale: String,
    val strokeInstruction: String,
    val targetSlantDeg: Float,
    val addUnderlineAnchor: Boolean,
    val liftFinaleTail: Boolean
)

data class SignatureAnalysisResult(
    val fengShuiScore: Int,
    val leadershipStyle: String,
    val emotionalOpenness: String,
    val opennessScore: Int,
    val conscientiousnessScore: Int,
    val extraversionScore: Int,
    val agreeablenessScore: Int,
    val stabilityScore: Int,
    val summary: String,
    val energyLeaks: List<String>,
    val makeovers: List<SignatureMakeoverBlueprint>,
    val tierUsed: AiTierUsed = AiTierUsed.PRIMARY_CLOUD
)

data class AstralChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val tierUsed: AiTierUsed? = null
)

data class StreamedAiUpdate(
    val text: String,
    val tierUsed: AiTierUsed,
    val cascadedToLite: Boolean = false,
    val fromCache: Boolean = false
)

class RateLimitOrQuotaException(message: String, cause: Throwable? = null) : Exception(message, cause)

private data class CachedTextEntry(
    val text: String,
    val timestampMs: Long
)

internal object SignatureJsonHelper {
    /**
     * Extracts clean JSON object string for BYOK/REST responses that may occasionally wrap JSON
     * in markdown fences or prose, while leaving strict Firebase AI Logic JSON untouched.
     */
    fun normalizeJsonObject(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) return trimmed
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace in 0 until lastBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1)
        }
        return trimmed
    }
}

class AstralAiService(
    proxyEndpointUrl: String? = null
) {

    private val proxyClient: FirebaseFunctionsProxyClient? = proxyEndpointUrl
        ?.trim()
        ?.takeIf { ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(it) }
        ?.let { FirebaseFunctionsProxyClient(it) }

    val isUsingFunctionsProxy: Boolean
        get() = proxyClient != null

    private val systemPrompt =
        "You are Astral Ink, an insightful, warm, grounded self-discovery consultant combining " +
            "Western Astrology, Eastern BaZi (Four Pillars) & Tu Vi, Pythagorean/Chaldean Numerology, " +
            "Behavioral Graphology, Tarot, I Ching, and Jungian Dream Symbolism. Speak clearly in modern, " +
            "empowering, secular-friendly prose without fatalism, fear-mongering, or medical/legal/financial claims. " +
            "Use crisp section headings and actionable advice."

    private val primaryNarrativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val liteNarrativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val signatureSchema = Schema.obj(
        properties = mapOf(
            "fengShuiScore" to Schema.integer(description = "Overall Feng Shui signature balance score from 40 to 98"),
            "leadershipStyle" to Schema.string(description = "Short archetype title for leadership style, e.g. Visionary Strategist"),
            "emotionalOpenness" to Schema.string(description = "One concise sentence about emotional openness and communication warmth"),
            "opennessScore" to Schema.integer(description = "Big Five Openness 0-100"),
            "conscientiousnessScore" to Schema.integer(description = "Big Five Conscientiousness 0-100"),
            "extraversionScore" to Schema.integer(description = "Big Five Extraversion 0-100"),
            "agreeablenessScore" to Schema.integer(description = "Big Five Agreeableness 0-100"),
            "stabilityScore" to Schema.integer(description = "Big Five Emotional Stability 0-100"),
            "summary" to Schema.string(description = "2-3 sentence holistic synthesis linking visual signature traits, stroke velocity/slant telemetry, and the user's chart."),
            "energyLeaks" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concrete visual/stroke observations or Feng Shui signature energy leaks"
            ),
            "makeovers" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short blueprint name"),
                        "fengShuiRationale" to Schema.string(description = "Why this tweak strengthens flow or presence"),
                        "strokeInstruction" to Schema.string(description = "Actionable pen movement adjustment"),
                        "targetSlantDeg" to Schema.double(description = "Ideal ascending baseline slant in degrees between 4.0 and 12.0"),
                        "addUnderlineAnchor" to Schema.boolean(description = "Whether to draw a clean horizontal base anchor"),
                        "liftFinaleTail" to Schema.boolean(description = "Whether the final stroke sweeps upward")
                    )
                ),
                description = "Exactly 3 tailored signature makeover blueprints"
            )
        )
    )

    private fun signatureGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = signatureSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySignatureModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = signatureGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val liteSignatureModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = signatureGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    // 45-second SHA-256 fingerprint deduplication cache to save free-tier tokens on double taps
    private val textDedupCache = ConcurrentHashMap<String, CachedTextEntry>()

    suspend fun analyzeSignature(
        signatureBitmap: Bitmap,
        telemetrySummary: String,
        chartContext: String,
        preferEcoLite: Boolean = false,
        byokApiKey: String? = null
    ): SignatureAnalysisResult {
        val scaledBitmap = downscaleForVision(signatureBitmap, maxDim = 768)
        val shouldRecycleScaled = scaledBitmap !== signatureBitmap
        val promptText =
            "Analyze this handwritten signature image using behavioral graphology and Eastern Feng Shui signature balance.\n" +
                "Captured Canvas Stroke Telemetry:\n$telemetrySummary\n\n" +
                "User Chart Context:\n$chartContext\n\n" +
                "Return thoughtful, non-fatalistic self-reflection insights, Big Five personality estimates, " +
                "concrete stroke/energy leak observations, and exactly 3 signature makeover practice blueprints."

        try {
            // Optional BYOK direct pass-through (zero developer API cost)
            if (!byokApiKey.isNullOrBlank()) {
                val modelName = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
                val json = callByokSignatureRest(byokApiKey, modelName, scaledBitmap, promptText)
                return parseSignatureJson(SignatureJsonHelper.normalizeJsonObject(json), AiTierUsed.BYOK_DIRECT)
            }

            // Optional Firebase Functions App Check proxy (when deployed URL is configured)
            val activeProxy = proxyClient
            if (activeProxy != null) {
                val requestedModel = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
                val jsonPrompt = "$promptText\nReturn ONLY valid JSON with keys: fengShuiScore (int), leadershipStyle (string), emotionalOpenness (string), opennessScore (int), conscientiousnessScore (int), extraversionScore (int), agreeablenessScore (int), stabilityScore (int), summary (string), energyLeaks (array of strings), makeovers (array of 3 objects with title, fengShuiRationale, strokeInstruction, targetSlantDeg, addUnderlineAnchor, liftFinaleTail)."
                val response = activeProxy.generate(
                    ProxyGenerationRequest(
                        feature = AiFeature.VISION,
                        model = requestedModel,
                        prompt = jsonPrompt,
                        responseMimeType = "application/json",
                        maxOutputTokens = 4096,
                        inlineImageBitmap = scaledBitmap
                    )
                )
                val tier = if (response.modelUsed == AiModelConfig.ECONOMY_LITE_MODEL) {
                    AiTierUsed.ECO_LITE_CLOUD
                } else {
                    AiTierUsed.PRIMARY_CLOUD
                }
                return parseSignatureJson(SignatureJsonHelper.normalizeJsonObject(response.text), tier)
            }

            val multimodalPrompt = content {
                image(scaledBitmap)
                text(promptText)
            }

            if (preferEcoLite) {
                return try {
                    val jsonString = streamModelJson(liteSignatureModel, multimodalPrompt, FALLBACK_TIMEOUT_MS)
                    parseSignatureJson(jsonString, AiTierUsed.ECO_LITE_CLOUD)
                } catch (e: TimeoutCancellationException) {
                    throw IllegalStateException("Signature analysis timed out. Please try again.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isRateLimitOrQuotaError(e)) {
                        throw RateLimitOrQuotaException("Cloud AI rate limit reached. Try Grace Credits or instant Local Reflex.", e)
                    }
                    Log.e(TAG, "Eco Lite signature analysis failed", e)
                    throw e
                }
            }

            // Primary attempt with split timeout (25s), cascading to Eco Lite (35s) on timeout or transient 429/503/504
            val primaryError: Throwable = try {
                val jsonString = streamModelJson(primarySignatureModel, multimodalPrompt, PRIMARY_TIMEOUT_MS)
                return parseSignatureJson(jsonString, AiTierUsed.PRIMARY_CLOUD)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary vision timed out after ${PRIMARY_TIMEOUT_MS}ms; auto-cascading to Eco Lite", e)
                e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailoverError(e)) {
                    Log.e(TAG, "Signature analysis failed with non-transient error", e)
                    throw e
                }
                Log.w(TAG, "Primary vision hit transient error; auto-cascading to Eco Lite", e)
                e
            }

            return try {
                val liteJson = streamModelJson(liteSignatureModel, multimodalPrompt, FALLBACK_TIMEOUT_MS)
                parseSignatureJson(liteJson, AiTierUsed.ECO_LITE_CLOUD)
            } catch (liteErr: TimeoutCancellationException) {
                Log.e(TAG, "Eco Lite signature fallback also timed out", liteErr)
                throw IllegalStateException("Signature analysis timed out. Please try again.")
            } catch (liteErr: CancellationException) {
                throw liteErr
            } catch (liteErr: Exception) {
                if (isRateLimitOrQuotaError(liteErr) || isRateLimitOrQuotaError(primaryError)) {
                    throw RateLimitOrQuotaException("Cloud AI is temporarily busy (429). Use Eco Lite retry, Grace Credits, or Local Reflex.", liteErr)
                }
                throw liteErr
            }
        } finally {
            if (shouldRecycleScaled && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
        }
    }

    private suspend fun streamModelJson(
        model: com.google.firebase.ai.GenerativeModel,
        prompt: com.google.firebase.ai.type.Content,
        timeoutMs: Long
    ): String = withTimeout(timeoutMs) {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val piece = chunk.text
            if (!piece.isNullOrEmpty()) {
                buffer.append(piece)
            }
        }
        buffer.toString().ifBlank { throw IllegalStateException("AI returned an empty signature analysis.") }
    }

    fun streamSynthesis(
        prompt: String,
        preferEcoLite: Boolean = false,
        byokApiKey: String? = null,
        feature: AiFeature = AiFeature.SYNTHESIS
    ): Flow<StreamedAiUpdate> = flow {
        val fingerprint = sha256("narrative|$prompt")
        val cached = getFreshCache(fingerprint)
        if (cached != null) {
            emit(StreamedAiUpdate(text = cached, tierUsed = AiTierUsed.DEDUP_CACHE, fromCache = true))
            return@flow
        }

        // Optional BYOK direct pass-through (zero developer API cost)
        if (!byokApiKey.isNullOrBlank()) {
            val modelName = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
            val reply = callByokTextRest(byokApiKey, modelName, prompt)
            putCache(fingerprint, reply)
            emit(StreamedAiUpdate(text = reply, tierUsed = AiTierUsed.BYOK_DIRECT))
            return@flow
        }

        // Optional Firebase Functions App Check proxy (when deployed URL is configured)
        val activeProxy = proxyClient
        if (activeProxy != null) {
            val modelName = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
            val response = activeProxy.generate(
                ProxyGenerationRequest(
                    feature = feature,
                    model = modelName,
                    prompt = prompt,
                    systemInstruction = systemPrompt,
                    responseMimeType = "text/plain"
                )
            )
            val tier = if (response.modelUsed == AiModelConfig.ECONOMY_LITE_MODEL) {
                AiTierUsed.ECO_LITE_CLOUD
            } else {
                AiTierUsed.PRIMARY_CLOUD
            }
            putCache(fingerprint, response.text)
            emit(
                StreamedAiUpdate(
                    text = response.text,
                    tierUsed = tier,
                    cascadedToLite = response.cascadedToLite
                )
            )
            return@flow
        }

        val firstModel = if (preferEcoLite) liteNarrativeModel else primaryNarrativeModel
        val firstTier = if (preferEcoLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
        val firstTimeout = if (preferEcoLite) FALLBACK_TIMEOUT_MS else PRIMARY_TIMEOUT_MS

        var primaryFailure: Throwable? = null
        try {
            val builder = StringBuilder()
            withTimeout(firstTimeout) {
                firstModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        builder.append(piece)
                        emit(StreamedAiUpdate(text = builder.toString(), tierUsed = firstTier))
                    }
                }
            }
            if (builder.isBlank()) throw IllegalStateException("Model returned an empty response.")
            putCache(fingerprint, builder.toString())
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (preferEcoLite) {
                Log.e(TAG, "Eco Lite streaming timed out", e)
                throw IllegalStateException("Response timed out. Please try again.")
            }
            Log.w(TAG, "Primary narrative timed out after ${PRIMARY_TIMEOUT_MS}ms; auto-cascading to Eco Lite", e)
            primaryFailure = e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!preferEcoLite && isTransientFailoverError(e)) {
                Log.w(TAG, "Primary narrative hit transient error; auto-cascading to Eco Lite", e)
                primaryFailure = e
            } else {
                if (isRateLimitOrQuotaError(e)) {
                    throw RateLimitOrQuotaException("Cloud AI rate limit reached. Try Grace Credits or Local Reflex.", e)
                }
                Log.e(TAG, "Streaming generation failed", e)
                throw e
            }
        }

        // Automatic fallback to Eco Lite with 35s window
        val fallbackBuilder = StringBuilder()
        try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                liteNarrativeModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        fallbackBuilder.append(piece)
                        emit(
                            StreamedAiUpdate(
                                text = fallbackBuilder.toString(),
                                tierUsed = AiTierUsed.ECO_LITE_CLOUD,
                                cascadedToLite = true
                            )
                        )
                    }
                }
            }
            if (fallbackBuilder.isBlank()) throw IllegalStateException("Eco Lite returned empty text.")
            putCache(fingerprint, fallbackBuilder.toString())
        } catch (liteErr: TimeoutCancellationException) {
            Log.e(TAG, "Eco Lite streaming fallback timed out", liteErr)
            throw IllegalStateException("Response timed out. Please try again.")
        } catch (liteErr: CancellationException) {
            throw liteErr
        } catch (liteErr: Exception) {
            if (isRateLimitOrQuotaError(liteErr) || isRateLimitOrQuotaError(primaryFailure)) {
                throw RateLimitOrQuotaException("Cloud AI rate limit reached. Try Grace Credits or Local Reflex.", liteErr)
            }
            throw liteErr
        }
    }

    /**
     * Multi-turn Astral Guide chat with strict sliding window (MAX_CHAT_TURNS) to stretch free-tier tokens 3x.
     */
    fun streamAstralChat(
        history: List<AstralChatMessage>,
        userMessage: String,
        chartContext: String,
        preferEcoLite: Boolean = false,
        byokApiKey: String? = null
    ): Flow<StreamedAiUpdate> = flow {
        val recentTurns = history.takeLast(AiModelConfig.MAX_CHAT_TURNS)
        val compactPrompt = buildString {
            appendLine("User Holistic Chart Summary:")
            appendLine(chartContext)
            if (recentTurns.isNotEmpty()) {
                appendLine("\nRecent Conversation (Sliding Window):")
                recentTurns.forEach { msg ->
                    val role = if (msg.isUser) "User" else "Astral Guide"
                    appendLine("$role: ${msg.text.take(360)}")
                }
            }
            appendLine("\nUser's Latest Question: $userMessage")
            appendLine("Reply warmly and concisely in 3–5 sentences grounded in their actual Astrology, BaZi, and Numerology data.")
        }

        if (!byokApiKey.isNullOrBlank()) {
            val modelName = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
            val reply = callByokTextRest(byokApiKey, modelName, compactPrompt)
            emit(StreamedAiUpdate(text = reply, tierUsed = AiTierUsed.BYOK_DIRECT))
            return@flow
        }

        val activeProxy = proxyClient
        if (activeProxy != null) {
            val modelName = if (preferEcoLite) AiModelConfig.ECONOMY_LITE_MODEL else AiModelConfig.PRIMARY_REASONING_MODEL
            val response = activeProxy.generate(
                ProxyGenerationRequest(
                    feature = AiFeature.CHAT,
                    model = modelName,
                    prompt = compactPrompt,
                    systemInstruction = systemPrompt,
                    responseMimeType = "text/plain"
                )
            )
            val tier = if (response.modelUsed == AiModelConfig.ECONOMY_LITE_MODEL) {
                AiTierUsed.ECO_LITE_CLOUD
            } else {
                AiTierUsed.PRIMARY_CLOUD
            }
            emit(
                StreamedAiUpdate(
                    text = response.text,
                    tierUsed = tier,
                    cascadedToLite = response.cascadedToLite
                )
            )
            return@flow
        }

        val model = if (preferEcoLite) liteNarrativeModel else primaryNarrativeModel
        val tier = if (preferEcoLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
        val firstTimeout = if (preferEcoLite) FALLBACK_TIMEOUT_MS else PRIMARY_TIMEOUT_MS

        var primaryFailure: Throwable? = null
        try {
            val chatHistory = buildList {
                add(content("user") { text("Here is my birth chart context:\n$chartContext") })
                add(content("model") { text("I have your Astrology, BaZi, and Numerology blueprint ready. What would you like to explore?") })
                // Normalize recentTurns so roles strictly alternate user/model and end on model
                val normalized = mutableListOf<AstralChatMessage>()
                for (turn in recentTurns) {
                    if (normalized.isEmpty() && !turn.isUser) continue
                    val prev = normalized.lastOrNull()
                    if (prev != null && prev.isUser == turn.isUser) {
                        normalized[normalized.lastIndex] = turn
                    } else {
                        normalized.add(turn)
                    }
                }
                if (normalized.lastOrNull()?.isUser == true) {
                    normalized.removeAt(normalized.lastIndex)
                }
                normalized.forEach { turn ->
                    add(content(if (turn.isUser) "user" else "model") { text(turn.text.take(400)) })
                }
            }
            val chat = model.startChat(history = chatHistory)
            val builder = StringBuilder()
            withTimeout(firstTimeout) {
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        builder.append(piece)
                        emit(StreamedAiUpdate(text = builder.toString(), tierUsed = tier))
                    }
                }
            }
            if (builder.isBlank()) throw IllegalStateException("Chat returned an empty response.")
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (preferEcoLite) {
                throw IllegalStateException("Chat timed out. Please try again.")
            }
            Log.w(TAG, "Primary chat timed out; auto-cascading to Eco Lite", e)
            primaryFailure = e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!preferEcoLite && isTransientFailoverError(e)) {
                Log.w(TAG, "Primary chat hit transient error; auto-cascading to Eco Lite", e)
                primaryFailure = e
            } else {
                if (isRateLimitOrQuotaError(e)) {
                    throw RateLimitOrQuotaException("Chat rate limit reached. Try Local Reflex or Grace Credits.", e)
                }
                throw e
            }
        }

        // Eco Lite chat fallback
        val fallbackBuilder = StringBuilder()
        try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                liteNarrativeModel.generateContentStream(compactPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        fallbackBuilder.append(piece)
                        emit(
                            StreamedAiUpdate(
                                text = fallbackBuilder.toString(),
                                tierUsed = AiTierUsed.ECO_LITE_CLOUD,
                                cascadedToLite = true
                            )
                        )
                    }
                }
            }
            if (fallbackBuilder.isBlank()) throw IllegalStateException("Chat returned an empty response.")
        } catch (liteErr: TimeoutCancellationException) {
            throw IllegalStateException("Chat timed out. Please try again.")
        } catch (liteErr: CancellationException) {
            throw liteErr
        } catch (liteErr: Exception) {
            if (isRateLimitOrQuotaError(liteErr) || isRateLimitOrQuotaError(primaryFailure)) {
                throw RateLimitOrQuotaException("Chat rate limit reached. Try Local Reflex or Grace Credits.", liteErr)
            }
            throw liteErr
        }
    }

    private fun isTransientFailoverError(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val msg = (e.message.orEmpty() + " " + e.cause?.message.orEmpty()).lowercase()
        if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        if (e is ServerException) {
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_ERROR_PHRASES.any { phrase -> phrase in msg }
        }
        return isRateLimitOrQuotaError(e) || TRANSIENT_HTTP_REGEX.containsMatchIn(msg)
    }

    private fun isRateLimitOrQuotaError(e: Throwable): Boolean {
        if (e is QuotaExceededException) return true
        val msg = (e.message.orEmpty() + " " + e.cause?.message.orEmpty()).lowercase()
        return msg.contains("429") ||
            msg.contains("resource_exhausted") ||
            msg.contains("quota") ||
            msg.contains("rate limit") ||
            msg.contains("too many requests")
    }

    private fun getFreshCache(key: String): String? {
        val entry = textDedupCache[key] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs <= AiModelConfig.DEDUP_CACHE_TTL_MS) {
            entry.text
        } else {
            textDedupCache.remove(key)
            null
        }
    }

    private fun putCache(key: String, text: String) {
        if (textDedupCache.size > 24) textDedupCache.clear()
        textDedupCache[key] = CachedTextEntry(text, System.currentTimeMillis())
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun downscaleForVision(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    /**
     * Lightweight live test of a user-entered personal Gemini API key against the economy model.
     * Never logs the raw API key; returns Result.success with latency/status or Result.failure with reason.
     */
    suspend fun verifyByokKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val cleaned = apiKey.trim()
        if (cleaned.length < 20) {
            return@withContext Result.failure(IllegalArgumentException("API key looks too short. Paste a valid Gemini API key."))
        }
        try {
            withTimeout(15_000L) {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/${AiModelConfig.ECONOMY_LITE_MODEL}:generateContent")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", cleaned)
                }
                try {
                    val body = JSONObject().apply {
                        put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Reply OK")))))
                        put("generationConfig", JSONObject().put("maxOutputTokens", 8))
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    when (val code = conn.responseCode) {
                        in 200..299 -> Result.success("Key verified with ${AiModelConfig.ECONOMY_LITE_MODEL}!")
                        400, 401, 403 -> Result.failure(IllegalArgumentException("Key rejected by Gemini (HTTP $code). Double-check key permissions."))
                        429 -> Result.success("Key recognized (HTTP 429 rate-limited right now, but valid).")
                        else -> Result.failure(IllegalStateException("Verification returned HTTP $code. Try again shortly."))
                    }
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(IllegalStateException("Network check timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Network check failed: ${e.localizedMessage ?: "Unable to reach Gemini."}"))
        }
    }

    private suspend fun callByokTextRest(apiKey: String, modelName: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            try {
                withTimeout(AiModelConfig.REQUEST_TIMEOUT_MS) {
                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 20_000
                        readTimeout = 50_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("x-goog-api-key", apiKey)
                    }
                    try {
                        val body = JSONObject().apply {
                            put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                            put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                        }
                        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        if (code == 429) throw RateLimitOrQuotaException("Your BYOK API key hit a 429 rate limit.")
                        if (code !in 200..299) throw IllegalStateException("BYOK request failed (HTTP $code). Verify your Gemini API key in Settings.")
                        extractRestText(raw)
                    } finally {
                        conn.disconnect()
                    }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                throw IllegalStateException("Request timed out. Please try again.")
            }
        }

    private suspend fun callByokSignatureRest(
        apiKey: String,
        modelName: String,
        bitmap: Bitmap,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        try {
            withTimeout(AiModelConfig.REQUEST_TIMEOUT_MS) {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20_000
                    readTimeout = 50_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                try {
                    val jsonPrompt = "$prompt\nReturn ONLY valid JSON with keys: fengShuiScore (int), leadershipStyle (string), emotionalOpenness (string), opennessScore (int), conscientiousnessScore (int), extraversionScore (int), agreeablenessScore (int), stabilityScore (int), summary (string), energyLeaks (array of strings), makeovers (array of 3 objects with title, fengShuiRationale, strokeInstruction, targetSlantDeg, addUnderlineAnchor, liftFinaleTail)."
                    val parts = JSONArray().apply {
                        put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
                        put(JSONObject().put("text", jsonPrompt))
                    }
                    val body = JSONObject().apply {
                        put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                        put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code == 429) throw RateLimitOrQuotaException("Your BYOK API key hit a 429 rate limit.")
                    if (code !in 200..299) throw IllegalStateException("BYOK vision failed (HTTP $code). Verify your Gemini API key.")
                    extractRestText(raw)
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            throw IllegalStateException("Vision request timed out. Please try again.")
        }
    }

    /**
     * Generates a personalized Visual Talisman bitmap strictly using the user's own BYOK Gemini API key
     * against gemini-nano-banana-2.1 ($0 developer API cost). Surfaces authentic API/network errors without mocks.
     */
    suspend fun generateTalismanImageByok(
        apiKey: String,
        prompt: String
    ): Bitmap = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            throw IllegalStateException("A personal Gemini API key (BYOK) is required to generate AI talisman artwork.")
        }
        try {
            withTimeout(AiModelConfig.REQUEST_TIMEOUT_MS) {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/${AiModelConfig.IMAGE_TALISMAN_MODEL}:generateContent")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20_000
                    readTimeout = 58_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", cleanedKey)
                }
                try {
                    val body = JSONObject().apply {
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", prompt))
                                )
                            )
                        )
                        put(
                            "generationConfig",
                            JSONObject().put("responseModalities", JSONArray().put("IMAGE"))
                        )
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code == 429) {
                        throw RateLimitOrQuotaException("Your Gemini API key hit a rate or billing quota limit (HTTP 429). Check your Google AI Studio quota.")
                    }
                    if (code !in 200..299) {
                        val apiMsg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty() }.getOrDefault("")
                        throw IllegalStateException(
                            if (apiMsg.isNotBlank()) "Image generation failed (HTTP $code): $apiMsg"
                            else "Image generation failed (HTTP $code). Verify your BYOK Gemini API key supports image generation."
                        )
                    }
                    extractRestBitmap(raw)
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            throw IllegalStateException("Image generation timed out. Please try again.")
        }
    }

    private fun extractRestBitmap(raw: String): Bitmap {
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("No artwork candidates were returned by the model.")
        for (c in 0 until candidates.length()) {
            val parts = candidates.optJSONObject(c)?.optJSONObject("content")?.optJSONArray("parts") ?: continue
            for (p in 0 until parts.length()) {
                val part = parts.optJSONObject(p) ?: continue
                val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data") ?: continue
                val b64 = inline.optString("data")
                if (b64.isNotBlank()) {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) return decoded
                }
            }
        }
        throw IllegalStateException("The model completed without returning an image payload. Please try another prompt or check key billing.")
    }

    private fun extractRestText(raw: String): String {
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates") ?: throw IllegalStateException("Empty BYOK response.")
        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("No text returned from BYOK model.")
        return buildString {
            for (i in 0 until parts.length()) {
                append(parts.optJSONObject(i)?.optString("text").orEmpty())
            }
        }.ifBlank { throw IllegalStateException("Empty BYOK model output.") }
    }

    private fun parseSignatureJson(raw: String, tierUsed: AiTierUsed): SignatureAnalysisResult {
        val json = JSONObject(SignatureJsonHelper.normalizeJsonObject(raw))
        val leaksArr = json.optJSONArray("energyLeaks")
        val leaks = buildList {
            if (leaksArr != null) {
                for (i in 0 until leaksArr.length()) {
                    add(leaksArr.optString(i))
                }
            }
        }.filter { it.isNotBlank() }

        val makeoversArr = json.optJSONArray("makeovers")
        val parsedMakeovers = buildList {
            if (makeoversArr != null) {
                for (i in 0 until makeoversArr.length()) {
                    val obj = makeoversArr.optJSONObject(i) ?: continue
                    add(
                        SignatureMakeoverBlueprint(
                            title = obj.optString("title", "Balanced Ascent"),
                            fengShuiRationale = obj.optString("fengShuiRationale", "Encourages calm forward momentum."),
                            strokeInstruction = obj.optString("strokeInstruction", "Lift your closing stroke smoothly upward by 7°."),
                            targetSlantDeg = obj.optDouble("targetSlantDeg", 7.0).toFloat().coerceIn(3f, 14f),
                            addUnderlineAnchor = obj.optBoolean("addUnderlineAnchor", true),
                            liftFinaleTail = obj.optBoolean("liftFinaleTail", true)
                        )
                    )
                }
            }
        }

        val makeovers = parsedMakeovers.ifEmpty {
            listOf(
                SignatureMakeoverBlueprint(
                    title = "Rising Phoenix Tail",
                    fengShuiRationale = "A gentle 7° upward finale strengthens optimism and career momentum.",
                    strokeInstruction = "Sweep your closing pen tail smoothly above the baseline.",
                    targetSlantDeg = 7f,
                    addUnderlineAnchor = false,
                    liftFinaleTail = true
                ),
                SignatureMakeoverBlueprint(
                    title = "Grounded Sovereign Anchor",
                    fengShuiRationale = "A clean underline beneath core letters creates Earth-element stability.",
                    strokeInstruction = "Draw one uncrossed left-to-right anchor beneath your middle zone.",
                    targetSlantDeg = 5f,
                    addUnderlineAnchor = true,
                    liftFinaleTail = false
                )
            )
        }

        return SignatureAnalysisResult(
            fengShuiScore = json.optInt("fengShuiScore", 78).coerceIn(0, 100),
            leadershipStyle = json.optString("leadershipStyle", "Adaptive Strategist"),
            emotionalOpenness = json.optString("emotionalOpenness", "Balanced emotional poise with deliberate expression."),
            opennessScore = json.optInt("opennessScore", 75).coerceIn(0, 100),
            conscientiousnessScore = json.optInt("conscientiousnessScore", 72).coerceIn(0, 100),
            extraversionScore = json.optInt("extraversionScore", 68).coerceIn(0, 100),
            agreeablenessScore = json.optInt("agreeablenessScore", 74).coerceIn(0, 100),
            stabilityScore = json.optInt("stabilityScore", 76).coerceIn(0, 100),
            summary = json.optString("summary", "Your signature shows deliberate rhythm and structured poise."),
            energyLeaks = leaks.ifEmpty { listOf("Subtle end-stroke flattening—lift the final flourish slightly upward.") },
            makeovers = makeovers,
            tierUsed = tierUsed
        )
    }
}



