package com.example.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.data.locale.AppLocaleManager
import java.security.KeyStore
import java.util.Calendar
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object AiModelConfig {
    // Tier 1: Primary standard multimodal reasoning (no Blaze billing required)
    const val PRIMARY_REASONING_MODEL = "gemini-3.8-flash"

    // Tier 2: High-efficiency economy model for >=80% quota, Eco Lite toggle, or 429 auto-cascade
    const val ECONOMY_LITE_MODEL = "gemini-3.5-flash-lite"

    // Optional BYOK-gated visual talisman image model (zero developer API cost)
    const val IMAGE_TALISMAN_MODEL = "gemini-nano-banana-2.1"

    // Daily free-tier starter guardrails
    const val DAILY_BASE_QUOTA = 15
    const val GRACE_CREDITS_AMOUNT = 3
    const val SOFT_NUDGE_THRESHOLD = 0.80f

    // Token & request hygiene
    const val DEDUP_CACHE_TTL_MS = 45_000L
    const val MAX_CHAT_TURNS = 8
    const val REQUEST_TIMEOUT_MS = 60_000L
}

enum class AiLanguage(
    val code: String,
    val bcp47Tag: String,
    val ttsLocaleTag: String,
    val shortLabel: String,
    val displayLabel: String,
    val promptInstruction: String
) {
    EN(
        code = "EN",
        bcp47Tag = "en",
        ttsLocaleTag = "en-US",
        shortLabel = "EN",
        displayLabel = "English",
        promptInstruction = "Write your entire response in natural, warm modern English."
    ),
    VI(
        code = "VI",
        bcp47Tag = "vi",
        ttsLocaleTag = "vi-VN",
        shortLabel = "VI",
        displayLabel = "Tiếng Việt",
        promptInstruction = "Write your entire response in natural, refined modern Vietnamese (Tiếng Việt), keeping standard Eastern terms (Bát Tự, Ngũ Hành, Dụng Thần, Tử Vi, Kinh Dịch) accurate and empowering."
    ),
    ES(
        code = "ES",
        bcp47Tag = "es",
        ttsLocaleTag = "es-ES",
        shortLabel = "ES",
        displayLabel = "Español",
        promptInstruction = "Write your entire response in natural, warm modern Spanish (Español)."
    ),
    FR(
        code = "FR",
        bcp47Tag = "fr",
        ttsLocaleTag = "fr-FR",
        shortLabel = "FR",
        displayLabel = "Français",
        promptInstruction = "Write your entire response in natural, refined modern French (Français)."
    ),
    DE(
        code = "DE",
        bcp47Tag = "de",
        ttsLocaleTag = "de-DE",
        shortLabel = "DE",
        displayLabel = "Deutsch",
        promptInstruction = "Write your entire response in natural, clear modern German (Deutsch)."
    ),
    PT(
        code = "PT",
        bcp47Tag = "pt",
        ttsLocaleTag = "pt-BR",
        shortLabel = "PT",
        displayLabel = "Português",
        promptInstruction = "Write your entire response in natural, warm modern Portuguese (Português)."
    ),
    IT(
        code = "IT",
        bcp47Tag = "it",
        ttsLocaleTag = "it-IT",
        shortLabel = "IT",
        displayLabel = "Italiano",
        promptInstruction = "Write your entire response in natural, expressive modern Italian (Italiano)."
    ),
    JA(
        code = "JA",
        bcp47Tag = "ja",
        ttsLocaleTag = "ja-JP",
        shortLabel = "JA",
        displayLabel = "日本語",
        promptInstruction = "Write your entire response in polite, natural modern Japanese (日本語), keeping astrological and Eastern philosophy terms (四柱推命, 五行, 易経) clear and thoughtful."
    ),
    KO(
        code = "KO",
        bcp47Tag = "ko",
        ttsLocaleTag = "ko-KR",
        shortLabel = "KO",
        displayLabel = "한국어",
        promptInstruction = "Write your entire response in warm, polite modern Korean (한국어), keeping Eastern terms (사주, 오행, 주역) natural and empowering."
    ),
    ZH_CN(
        code = "ZH_CN",
        bcp47Tag = "zh-CN",
        ttsLocaleTag = "zh-CN",
        shortLabel = "简中",
        displayLabel = "简体中文",
        promptInstruction = "Write your entire response in natural, graceful Simplified Chinese (简体中文), using accurate BaZi, Five Elements (五行), and I Ching (易经) terminology."
    ),
    ZH_TW(
        code = "ZH_TW",
        bcp47Tag = "zh-TW",
        ttsLocaleTag = "zh-TW",
        shortLabel = "繁中",
        displayLabel = "繁體中文",
        promptInstruction = "Write your entire response in natural, graceful Traditional Chinese (繁體中文), using accurate BaZi (八字), Five Elements (五行), Zi Wei Dou Shu (紫微斗數), and I Ching (易經) terminology."
    ),
    HI(
        code = "HI",
        bcp47Tag = "hi",
        ttsLocaleTag = "hi-IN",
        shortLabel = "HI",
        displayLabel = "हिन्दी",
        promptInstruction = "Write your entire response in natural, warm modern Hindi (हिन्दी)."
    ),
    ID(
        code = "ID",
        bcp47Tag = "id",
        ttsLocaleTag = "id-ID",
        shortLabel = "ID",
        displayLabel = "Bahasa Indonesia",
        promptInstruction = "Write your entire response in natural, friendly modern Indonesian (Bahasa Indonesia)."
    ),
    TH(
        code = "TH",
        bcp47Tag = "th",
        ttsLocaleTag = "th-TH",
        shortLabel = "TH",
        displayLabel = "ไทย",
        promptInstruction = "Write your entire response in natural, polite modern Thai (ภาษาไทย)."
    ),
    AR(
        code = "AR",
        bcp47Tag = "ar",
        ttsLocaleTag = "ar-SA",
        shortLabel = "AR",
        displayLabel = "العربية",
        promptInstruction = "Write your entire response in clear, warm Modern Standard Arabic (العربية)."
    ),
    TR(
        code = "TR",
        bcp47Tag = "tr",
        ttsLocaleTag = "tr-TR",
        shortLabel = "TR",
        displayLabel = "Türkçe",
        promptInstruction = "Write your entire response in natural, warm modern Turkish (Türkçe)."
    ),
    RU(
        code = "RU",
        bcp47Tag = "ru",
        ttsLocaleTag = "ru-RU",
        shortLabel = "RU",
        displayLabel = "Русский",
        promptInstruction = "Write your entire response in natural, thoughtful modern Russian (Русский)."
    ),
    PL(
        code = "PL",
        bcp47Tag = "pl",
        ttsLocaleTag = "pl-PL",
        shortLabel = "PL",
        displayLabel = "Polski",
        promptInstruction = "Write your entire response in natural, warm modern Polish (Polski)."
    ),
    NL(
        code = "NL",
        bcp47Tag = "nl",
        ttsLocaleTag = "nl-NL",
        shortLabel = "NL",
        displayLabel = "Nederlands",
        promptInstruction = "Write your entire response in natural, clear modern Dutch (Nederlands)."
    ),
    UK(
        code = "UK",
        bcp47Tag = "uk",
        ttsLocaleTag = "uk-UA",
        shortLabel = "UK",
        displayLabel = "Українська",
        promptInstruction = "Write your entire response in natural, warm modern Ukrainian (Українська)."
    );

    companion object {
        fun fromBcp47Tag(tag: String?, fallbackSystemTag: String = Locale.getDefault().toLanguageTag()): AiLanguage {
            val normalized = AppLocaleManager.normalizeTag(tag).ifEmpty {
                AppLocaleManager.normalizeTag(fallbackSystemTag)
            }
            return entries.firstOrNull { it.bcp47Tag.equals(normalized, ignoreCase = true) } ?: EN
        }

        fun resolveForApp(context: Context): AiLanguage {
            val savedTag = AppLocaleManager.getSelectedLocaleTag(context)
            val effectiveTag = savedTag.ifEmpty {
                context.resources.configuration.locales[0]?.toLanguageTag()
                    ?: Locale.getDefault().toLanguageTag()
            }
            return fromBcp47Tag(effectiveTag)
        }
    }
}

enum class AiFeature(val label: String) {
    SYNTHESIS("Cross-System Synthesis"),
    VISION("Signature Graphology"),
    ORACLE("Tarot / I Ching / Bonds"),
    CHAT("Astral Guide Chat"),
    DREAM("Voice-to-Dream Journal"),
    TALISMAN("Visual Talisman Studio")
}

enum class AiTierUsed(val badgeLabel: String) {
    PRIMARY_CLOUD("Gemini 3.8 Flash"),
    ECO_LITE_CLOUD("Eco Lite AI"),
    BYOK_DIRECT("BYOK Direct"),
    DEDUP_CACHE("Instant Cache · 0 cr"),
    LOCAL_REFLEX("Local Reflex · 0 cr")
}

/**
 * Local-only optional Bring Your Own Key (BYOK) store protected by Android Keystore AES-256-GCM.
 * Keys remain strictly on-device, encrypted at rest, and are never logged or synced to Firestore.
 */
class ByokKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "astral_ink_byok_local_v1",
        Context.MODE_PRIVATE
    )

    fun getApiKey(): String? {
        val encCipher = prefs.getString(KEY_GEMINI_BYOK_ENC, null)
        val encIv = prefs.getString(KEY_GEMINI_BYOK_IV, null)
        if (!encCipher.isNullOrBlank() && !encIv.isNullOrBlank()) {
            return runCatching { decrypt(encCipher, encIv) }
                .getOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }
        // Transparently migrate any legacy plaintext entry into Keystore-encrypted storage
        val legacy = prefs.getString(KEY_GEMINI_BYOK_LEGACY, null)?.trim()?.takeIf { it.isNotEmpty() }
        if (legacy != null) {
            val migrated = setApiKeyInternal(legacy)
            return if (migrated) legacy else null
        }
        return null
    }

    fun setApiKey(rawKey: String?) {
        setApiKeyInternal(rawKey)
    }

    private fun setApiKeyInternal(rawKey: String?): Boolean {
        val cleaned = rawKey?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            prefs.edit()
                .remove(KEY_GEMINI_BYOK_ENC)
                .remove(KEY_GEMINI_BYOK_IV)
                .remove(KEY_GEMINI_BYOK_LEGACY)
                .apply()
            return true
        }
        return runCatching { encrypt(cleaned) }
            .onSuccess { (cipherB64, ivB64) ->
                prefs.edit()
                    .putString(KEY_GEMINI_BYOK_ENC, cipherB64)
                    .putString(KEY_GEMINI_BYOK_IV, ivB64)
                    .remove(KEY_GEMINI_BYOK_LEGACY)
                    .apply()
            }
            .onFailure { err ->
                prefs.edit().remove(KEY_GEMINI_BYOK_LEGACY).apply()
                Log.w(TAG, "Keystore encryption unavailable; key not stored in plaintext", err)
            }
            .isSuccess
    }

    fun hasCustomKey(): Boolean = getApiKey() != null

    fun maskedKey(): String {
        val key = getApiKey() ?: return ""
        return if (key.length <= 10) "••••••••" else "${key.take(6)}••••${key.takeLast(4)}"
    }

    private fun getOrCreateSecretKey(): SecretKey = synchronized(KEYSTORE_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@synchronized existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        keyGenerator.generateKey()
    }

    private fun encrypt(plaintext: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
    }

    private fun decrypt(cipherB64: String, ivB64: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val encrypted = Base64.decode(cipherB64, Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private companion object {
        val KEYSTORE_LOCK = Any()
        const val TAG = "ByokKeyStore"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "astral_ink_byok_aes_gcm_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_GEMINI_BYOK_ENC = "user_gemini_api_key_enc"
        const val KEY_GEMINI_BYOK_IV = "user_gemini_api_key_iv"
        const val KEY_GEMINI_BYOK_LEGACY = "user_gemini_api_key"
    }
}

/**
 * Lightweight device-local preferences for AI language (EN/VI) and Daily Ritual Streak.
 */
class RitualAndPrefsStore(context: Context, userId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "astral_ink_prefs_$userId",
        Context.MODE_PRIVATE
    )

    fun getLanguage(): AiLanguage {
        val code = prefs.getString(KEY_LANG, AiLanguage.EN.code)
        return AiLanguage.entries.firstOrNull { it.code == code } ?: AiLanguage.EN
    }

    fun setLanguage(lang: AiLanguage) {
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }

    /**
     * Records today's ritual check-in and returns the current consecutive day streak (>= 1).
     */
    fun recordDailyCheckIn(): Int {
        val todayCal = Calendar.getInstance()
        val todayIso = formatIso(todayCal)
        val lastIso = prefs.getString(KEY_LAST_CHECKIN, null)
        val currentStreak = prefs.getInt(KEY_STREAK_DAYS, 0)

        if (lastIso == todayIso && currentStreak > 0) {
            return currentStreak
        }

        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayIso = formatIso(yesterdayCal)
        val nextStreak = if (lastIso == yesterdayIso && currentStreak > 0) currentStreak + 1 else 1

        prefs.edit()
            .putString(KEY_LAST_CHECKIN, todayIso)
            .putInt(KEY_STREAK_DAYS, nextStreak)
            .apply()
        return nextStreak
    }

    fun getStreakDays(): Int = prefs.getInt(KEY_STREAK_DAYS, 1).coerceAtLeast(1)

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun formatIso(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    private companion object {
        const val KEY_LANG = "ai_response_language"
        const val KEY_LAST_CHECKIN = "ritual_last_checkin_iso"
        const val KEY_STREAK_DAYS = "ritual_streak_days"
    }
}
