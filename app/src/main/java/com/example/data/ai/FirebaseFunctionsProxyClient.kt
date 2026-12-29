package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import com.google.firebase.Firebase
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ProxyGenerationRequest(
    val feature: AiFeature,
    val model: String,
    val prompt: String,
    val systemInstruction: String? = null,
    val responseMimeType: String? = null,
    val maxOutputTokens: Int? = null,
    val inlineImageBitmap: Bitmap? = null,
    val dateIso: String? = null
)

data class ProxyGenerationResponse(
    val text: String,
    val modelUsed: String,
    val cascadedToLite: Boolean,
    val remainingQuota: Int,
    val dailyLimit: Int
)

/**
 * Pure-Kotlin endpoint allowlist validator ensuring the proxy client only transmits
 * Firebase App Check and Auth tokens to verified HTTPS Firebase Functions / Cloud Run origins.
 */
object ProxyEndpointValidator {
    fun isAllowedFirebaseFunctionsUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        val allowedHost = host.endsWith(".cloudfunctions.net") || host.endsWith(".run.app")
        if (!allowedHost) return false
        if (host.startsWith(".") || host.contains("..")) return false
        return true
    }
}

/**
 * Native Android client for the Firebase Functions v2 Gemini Proxy (`geminiProxyHttp`).
 *
 * Security invariants:
 * - Contains ZERO Gemini API keys (keys live exclusively in Firebase Secret Manager on the server).
 * - Attaches both `X-Firebase-AppCheck` (Play Integrity / reCAPTCHA / Debug attestation) and
 *   `Authorization: Bearer <Firebase ID Token>` on every request.
 * - Rejects non-HTTPS or non-Firebase Functions URLs via [ProxyEndpointValidator].
 */
class FirebaseFunctionsProxyClient(
    private val endpointUrl: String
) {
    init {
        require(ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(endpointUrl)) {
            "Proxy endpoint must be a valid HTTPS Firebase Functions (.cloudfunctions.net or .run.app) URL."
        }
    }

    suspend fun generate(request: ProxyGenerationRequest): ProxyGenerationResponse {
        val appCheckToken = try {
            FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (err: Exception) {
            throw IllegalStateException(
                "App Check attestation unavailable. Please ensure Google Play services are active.",
                err
            )
        }
        if (appCheckToken.isBlank()) {
            throw IllegalStateException("App Check returned an empty attestation token.")
        }

        val currentUser = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google before calling the AI proxy.")
        val idToken = try {
            currentUser.getIdToken(false).await().token
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (err: Exception) {
            throw IllegalStateException("Unable to verify your Firebase Auth session.", err)
        }
        if (idToken.isNullOrBlank()) {
            throw IllegalStateException("Firebase Auth ID token is empty.")
        }

        return withContext(Dispatchers.IO) {
            val payloadJson = buildRequestJson(request)
            try {
                withTimeout(AiModelConfig.REQUEST_TIMEOUT_MS) {
                    val url = URL(endpointUrl)
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15_000
                        readTimeout = 55_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                        setRequestProperty("Authorization", "Bearer $idToken")
                    }
                    try {
                        conn.outputStream.use { out ->
                            out.write(payloadJson.toString().toByteArray(Charsets.UTF_8))
                        }
                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                        when (code) {
                            in 200..299 -> parseSuccessResponse(raw, request.model)
                            429 -> {
                                val msg = extractErrorMessage(raw)
                                    ?: "Daily AI quota or rate limit reached. Try Grace Credits or Local Reflex."
                                throw RateLimitOrQuotaException(msg)
                            }
                            401, 403 -> {
                                val msg = extractErrorMessage(raw)
                                    ?: "App Check or session verification failed (HTTP $code)."
                                throw SecurityException(msg)
                            }
                            else -> {
                                val msg = extractErrorMessage(raw)
                                    ?: "Secure AI proxy error (HTTP $code). Your credit was not consumed."
                                throw IllegalStateException(msg)
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                if (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == false) {
                    throw e
                }
                throw IllegalStateException("Cloud AI request timed out. Please try again.")
            }
        }
    }

    private fun buildRequestJson(request: ProxyGenerationRequest): JSONObject {
        val featureWire = when (request.feature) {
            AiFeature.SYNTHESIS -> "SYNTHESIS"
            AiFeature.VISION -> "VISION"
            AiFeature.ORACLE -> "ORACLE"
            AiFeature.CHAT -> "CHAT"
            AiFeature.DREAM -> "DREAM"
            AiFeature.TALISMAN -> "SYNTHESIS"
        }
        return JSONObject().apply {
            put("feature", featureWire)
            put("model", request.model)
            put("prompt", request.prompt)
            request.systemInstruction?.takeIf { it.isNotBlank() }?.let {
                put("systemInstruction", it)
            }
            request.responseMimeType?.takeIf { it.isNotBlank() }?.let {
                put("responseMimeType", it)
            }
            request.maxOutputTokens?.let {
                put("maxOutputTokens", it)
            }
            put("dateIso", request.dateIso ?: utcDateIso())
            request.inlineImageBitmap?.let { bmp ->
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                put("inlineImageBase64", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
                put("inlineImageMimeType", "image/jpeg")
            }
        }
    }

    private fun parseSuccessResponse(raw: String, fallbackModel: String): ProxyGenerationResponse {
        val json = JSONObject(raw)
        val text = json.optString("text").trim()
        if (text.isEmpty()) {
            throw IllegalStateException("Secure AI proxy returned an empty response.")
        }
        return ProxyGenerationResponse(
            text = text,
            modelUsed = json.optString("modelUsed", fallbackModel),
            cascadedToLite = json.optBoolean("cascadedToLite", false),
            remainingQuota = json.optInt("remainingQuota", 0),
            dailyLimit = json.optInt("dailyLimit", AiModelConfig.DAILY_BASE_QUOTA)
        )
    }

    private fun extractErrorMessage(raw: String): String? =
        runCatching {
            JSONObject(raw).optString("error").trim().takeIf { it.isNotEmpty() }
        }.getOrNull()

    private fun utcDateIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }
}
