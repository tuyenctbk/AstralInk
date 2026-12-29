package com.example.data.repository

import android.content.Context
import com.example.data.ai.AiFeature
import com.example.data.ai.AiModelConfig
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UsageQuotaRecord
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

/**
 * Local-first on-device storage used when exploring Astral Ink in Guest / Offline mode
 * (without requiring a Google Sign-In session). Keeps profile, signature scans, oracle
 * journal entries, compatibility bonds, and daily quota persisted across app restarts.
 */
class LocalGuestStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _signatures = MutableStateFlow(loadSignatures())
    val signatures: StateFlow<List<SignatureReading>> = _signatures.asStateFlow()

    private val _oracles = MutableStateFlow(loadOracles())
    val oracles: StateFlow<List<OracleReading>> = _oracles.asStateFlow()

    private val _bonds = MutableStateFlow(loadBonds())
    val bonds: StateFlow<List<CompatibilityRecord>> = _bonds.asStateFlow()

    private val _moodCheckIns = MutableStateFlow(loadMoodCheckIns())
    val moodCheckIns: StateFlow<List<MoodCheckIn>> = _moodCheckIns.asStateFlow()

    private val _quota = MutableStateFlow(loadQuota())
    val quota: StateFlow<UsageQuotaRecord?> = _quota.asStateFlow()

    fun saveProfile(
        displayName: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        birthHour: Int,
        aiConsentAccepted: Boolean
    ) = synchronized(lock) {
        val now = Timestamp(Date())
        val existing = _profile.value
        val updated = UserProfile(
            id = GUEST_USER_ID,
            userId = GUEST_USER_ID,
            displayName = displayName.trim().take(80),
            birthYear = birthYear.coerceIn(1900, 2100),
            birthMonth = birthMonth.coerceIn(1, 12),
            birthDay = birthDay.coerceIn(1, 31),
            birthHour = birthHour.coerceIn(0, 23),
            aiConsentAccepted = aiConsentAccepted,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        _profile.value = updated
        val json = JSONObject().apply {
            put("displayName", updated.displayName)
            put("birthYear", updated.birthYear)
            put("birthMonth", updated.birthMonth)
            put("birthDay", updated.birthDay)
            put("birthHour", updated.birthHour)
            put("aiConsentAccepted", updated.aiConsentAccepted)
            put("createdAtMs", updated.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            put("updatedAtMs", updated.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    fun saveSignature(
        fengShuiScore: Int,
        slantLabel: String,
        leadershipStyle: String,
        summary: String,
        energyLeaks: List<String>,
        makeoverTitles: List<String>,
        strokeCount: Int,
        avgVelocity: Double
    ) = synchronized(lock) {
        val entry = SignatureReading(
            id = UUID.randomUUID().toString(),
            userId = GUEST_USER_ID,
            fengShuiScore = fengShuiScore.coerceIn(0, 100),
            slantLabel = slantLabel.trim().ifBlank { "Balanced" }.take(40),
            leadershipStyle = leadershipStyle.trim().ifBlank { "Adaptive Leader" }.take(120),
            summary = summary.trim().ifBlank { "Signature analyzed." }.take(2000),
            energyLeaks = energyLeaks.map { it.take(180) }.take(8),
            makeoverTitles = makeoverTitles.map { it.take(100) }.take(5),
            strokeCount = strokeCount.coerceIn(1, 500),
            avgVelocity = avgVelocity.coerceIn(0.0, 50000.0),
            createdAt = Timestamp(Date())
        )
        val next = (listOf(entry) + _signatures.value).take(20)
        _signatures.value = next
        persistSignatures(next)
    }

    fun deleteSignature(id: String) = synchronized(lock) {
        val next = _signatures.value.filterNot { it.id == id }
        _signatures.value = next
        persistSignatures(next)
    }

    fun saveOracle(
        mode: String,
        question: String,
        drawnSummary: String,
        interpretation: String,
        favorite: Boolean = false
    ) = synchronized(lock) {
        val validMode = if (mode in setOf("TAROT", "ICHING", "SYNTHESIS", "DREAM", "CHAT")) mode else "TAROT"
        val entry = OracleReading(
            id = UUID.randomUUID().toString(),
            userId = GUEST_USER_ID,
            mode = validMode,
            question = question.trim().ifBlank { "General guidance" }.take(400),
            drawnSummary = drawnSummary.trim().ifBlank { validMode }.take(400),
            interpretation = interpretation.trim().ifBlank { "Guidance generated." }.take(5000),
            favorite = favorite,
            createdAt = Timestamp(Date())
        )
        val next = (listOf(entry) + _oracles.value).take(25)
        _oracles.value = next
        persistOracles(next)
    }

    fun setOracleFavorite(id: String, favorite: Boolean) = synchronized(lock) {
        val next = _oracles.value.map { item ->
            if (item.id == id) item.copy(favorite = favorite) else item
        }
        _oracles.value = next
        persistOracles(next)
    }

    fun saveMoodCheckIn(
        dateIso: String,
        moodKey: String,
        energyScore: Int,
        note: String
    ) = synchronized(lock) {
        val cleanDate = dateIso.trim()
        val validMood = if (moodKey in setOf("RADIANT", "FOCUSED", "BALANCED", "REFLECTIVE", "DRAINED")) {
            moodKey
        } else {
            "BALANCED"
        }
        val entry = MoodCheckIn(
            id = cleanDate,
            userId = GUEST_USER_ID,
            dateIso = cleanDate,
            moodKey = validMood,
            energyScore = energyScore.coerceIn(0, 100),
            note = note.trim().take(200),
            updatedAt = Timestamp(Date())
        )
        val next = (_moodCheckIns.value.filterNot { it.dateIso == cleanDate } + entry)
            .sortedByDescending { it.dateIso }
            .take(35)
        _moodCheckIns.value = next
        persistMoodCheckIns(next)
    }

    fun deleteOracle(id: String) = synchronized(lock) {
        val next = _oracles.value.filterNot { it.id == id }
        _oracles.value = next
        persistOracles(next)
    }

    fun saveBond(
        partnerName: String,
        bondType: String,
        partnerBirthYear: Int,
        partnerBirthMonth: Int,
        partnerBirthDay: Int,
        overallScore: Int,
        astrologyScore: Int,
        baziScore: Int,
        numerologyScore: Int,
        resonanceTitle: String,
        aiInsight: String
    ) = synchronized(lock) {
        val validBond = if (bondType in setOf("ROMANTIC", "COFOUNDER", "FRIENDSHIP", "FAMILY")) bondType else "ROMANTIC"
        val entry = CompatibilityRecord(
            id = UUID.randomUUID().toString(),
            userId = GUEST_USER_ID,
            partnerName = partnerName.trim().ifBlank { "Partner" }.take(80),
            bondType = validBond,
            partnerBirthYear = partnerBirthYear.coerceIn(1900, 2100),
            partnerBirthMonth = partnerBirthMonth.coerceIn(1, 12),
            partnerBirthDay = partnerBirthDay.coerceIn(1, 31),
            overallScore = overallScore.coerceIn(0, 100),
            astrologyScore = astrologyScore.coerceIn(0, 100),
            baziScore = baziScore.coerceIn(0, 100),
            numerologyScore = numerologyScore.coerceIn(0, 100),
            resonanceTitle = resonanceTitle.trim().ifBlank { "Harmonic Bond" }.take(80),
            aiInsight = aiInsight.trim().take(4000),
            createdAt = Timestamp(Date())
        )
        val next = (listOf(entry) + _bonds.value).take(20)
        _bonds.value = next
        persistBonds(next)
    }

    fun deleteBond(id: String) = synchronized(lock) {
        val next = _bonds.value.filterNot { it.id == id }
        _bonds.value = next
        persistBonds(next)
    }

    fun clearAll() = synchronized(lock) {
        _profile.value = null
        _signatures.value = emptyList()
        _oracles.value = emptyList()
        _bonds.value = emptyList()
        _moodCheckIns.value = emptyList()
        _quota.value = null
        prefs.edit().clear().apply()
    }

    fun saveQuota(record: UsageQuotaRecord) = synchronized(lock) {
        val safe = record.copy(userId = GUEST_USER_ID, updatedAt = Timestamp(Date()))
        _quota.value = safe
        persistQuota(safe)
    }

    fun mutateQuota(
        dateIso: String,
        mutation: QuotaMutationType,
        feature: AiFeature?,
        cascadedToLite: Boolean,
        ecoLiteEnabled: Boolean
    ): QuotaTransactionResult = synchronized(lock) {
        val existing = _quota.value
        val base = if (existing == null || existing.dateIso != dateIso) {
            UsageQuotaRecord(
                userId = GUEST_USER_ID,
                dateIso = dateIso,
                ecoLiteMode = existing?.ecoLiteMode ?: false
            )
        } else {
            existing.copy(userId = GUEST_USER_ID, dateIso = dateIso)
        }

        val outcome = when (mutation) {
            QuotaMutationType.DEDUCT -> {
                val targetFeature = feature ?: AiFeature.SYNTHESIS
                val dailyLimit = AiModelConfig.DAILY_BASE_QUOTA + base.bonusGraceCredits
                if (base.totalUsed >= dailyLimit) {
                    QuotaTransactionResult(allowed = false, record = base)
                } else {
                    val next = applyDelta(base, targetFeature, 1).let { r ->
                        if (cascadedToLite) r.copy(fallbackCascadeCount = (r.fallbackCascadeCount + 1).coerceAtMost(500)) else r
                    }
                    QuotaTransactionResult(allowed = true, record = next)
                }
            }
            QuotaMutationType.REFUND -> {
                val next = applyDelta(base, feature ?: AiFeature.SYNTHESIS, -1)
                QuotaTransactionResult(allowed = true, record = next)
            }
            QuotaMutationType.CLAIM_GRACE -> {
                if (base.graceClaimed) {
                    QuotaTransactionResult(allowed = false, record = base)
                } else {
                    val next = base.copy(
                        bonusGraceCredits = (base.bonusGraceCredits + AiModelConfig.GRACE_CREDITS_AMOUNT).coerceIn(0, 10),
                        graceClaimed = true
                    )
                    QuotaTransactionResult(allowed = true, record = next)
                }
            }
            QuotaMutationType.SET_ECO_LITE -> {
                QuotaTransactionResult(allowed = true, record = base.copy(ecoLiteMode = ecoLiteEnabled))
            }
            QuotaMutationType.RECORD_CASCADE -> {
                QuotaTransactionResult(
                    allowed = true,
                    record = base.copy(fallbackCascadeCount = (base.fallbackCascadeCount + 1).coerceIn(0, 500))
                )
            }
        }
        if (outcome.allowed) {
            saveQuota(outcome.record)
        }
        outcome
    }

    private fun applyDelta(record: UsageQuotaRecord, feature: AiFeature, delta: Int): UsageQuotaRecord = when (feature) {
        AiFeature.SYNTHESIS -> record.copy(synthesisUsed = (record.synthesisUsed + delta).coerceIn(0, 500))
        AiFeature.VISION -> record.copy(visionUsed = (record.visionUsed + delta).coerceIn(0, 500))
        AiFeature.ORACLE -> record.copy(oracleUsed = (record.oracleUsed + delta).coerceIn(0, 500))
        AiFeature.CHAT -> record.copy(chatUsed = (record.chatUsed + delta).coerceIn(0, 500))
        AiFeature.DREAM -> record.copy(dreamUsed = (record.dreamUsed + delta).coerceIn(0, 500))
        AiFeature.TALISMAN -> record
    }

    private fun loadProfile(): UserProfile? = runCatching {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        val j = JSONObject(raw)
        val year = j.optInt("birthYear", 0)
        val month = j.optInt("birthMonth", 0)
        val day = j.optInt("birthDay", 0)
        val hour = j.optInt("birthHour", -1)
        if (year !in 1900..2100 || month !in 1..12 || day !in 1..31 || hour !in 0..23) {
            return null
        }
        UserProfile(
            id = GUEST_USER_ID,
            userId = GUEST_USER_ID,
            displayName = j.optString("displayName", "").trim(),
            birthYear = year,
            birthMonth = month,
            birthDay = day,
            birthHour = hour,
            aiConsentAccepted = j.optBoolean("aiConsentAccepted", true),
            createdAt = j.optLong("createdAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) },
            updatedAt = j.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) }
        )
    }.getOrNull()

    private fun loadSignatures(): List<SignatureReading> = runCatching {
        val raw = prefs.getString(KEY_SIGNATURES, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val j = arr.optJSONObject(i) ?: continue
                add(
                    SignatureReading(
                        id = j.optString("id"),
                        userId = GUEST_USER_ID,
                        fengShuiScore = j.optInt("fengShuiScore", 75),
                        slantLabel = j.optString("slantLabel"),
                        leadershipStyle = j.optString("leadershipStyle"),
                        summary = j.optString("summary"),
                        energyLeaks = jsonArrayToStrings(j.optJSONArray("energyLeaks")),
                        makeoverTitles = jsonArrayToStrings(j.optJSONArray("makeoverTitles")),
                        strokeCount = j.optInt("strokeCount", 1),
                        avgVelocity = j.optDouble("avgVelocity", 0.0),
                        createdAt = j.optLong("createdAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) }
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun persistSignatures(items: List<SignatureReading>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("fengShuiScore", item.fengShuiScore)
                put("slantLabel", item.slantLabel)
                put("leadershipStyle", item.leadershipStyle)
                put("summary", item.summary)
                put("energyLeaks", JSONArray(item.energyLeaks))
                put("makeoverTitles", JSONArray(item.makeoverTitles))
                put("strokeCount", item.strokeCount)
                put("avgVelocity", item.avgVelocity)
                put("createdAtMs", item.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString(KEY_SIGNATURES, arr.toString()).apply()
    }

    private fun loadOracles(): List<OracleReading> = runCatching {
        val raw = prefs.getString(KEY_ORACLES, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val j = arr.optJSONObject(i) ?: continue
                add(
                    OracleReading(
                        id = j.optString("id"),
                        userId = GUEST_USER_ID,
                        mode = j.optString("mode", "TAROT"),
                        question = j.optString("question"),
                        drawnSummary = j.optString("drawnSummary"),
                        interpretation = j.optString("interpretation"),
                        favorite = j.optBoolean("favorite", false),
                        createdAt = j.optLong("createdAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) }
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun persistOracles(items: List<OracleReading>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("mode", item.mode)
                put("question", item.question)
                put("drawnSummary", item.drawnSummary)
                put("interpretation", item.interpretation)
                put("favorite", item.favorite)
                put("createdAtMs", item.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString(KEY_ORACLES, arr.toString()).apply()
    }

    private fun loadMoodCheckIns(): List<MoodCheckIn> = runCatching {
        val raw = prefs.getString(KEY_MOOD_CHECKINS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val j = arr.optJSONObject(i) ?: continue
                val dateIso = j.optString("dateIso")
                if (dateIso.isBlank()) continue
                add(
                    MoodCheckIn(
                        id = dateIso,
                        userId = GUEST_USER_ID,
                        dateIso = dateIso,
                        moodKey = j.optString("moodKey", "BALANCED"),
                        energyScore = j.optInt("energyScore", 50).coerceIn(0, 100),
                        note = j.optString("note", ""),
                        updatedAt = j.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) }
                    )
                )
            }
        }.sortedByDescending { it.dateIso }
    }.getOrDefault(emptyList())

    private fun persistMoodCheckIns(items: List<MoodCheckIn>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("dateIso", item.dateIso)
                put("moodKey", item.moodKey)
                put("energyScore", item.energyScore)
                put("note", item.note)
                put("updatedAtMs", item.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString(KEY_MOOD_CHECKINS, arr.toString()).apply()
    }

    private fun loadBonds(): List<CompatibilityRecord> = runCatching {
        val raw = prefs.getString(KEY_BONDS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val j = arr.optJSONObject(i) ?: continue
                add(
                    CompatibilityRecord(
                        id = j.optString("id"),
                        userId = GUEST_USER_ID,
                        partnerName = j.optString("partnerName"),
                        bondType = j.optString("bondType", "ROMANTIC"),
                        partnerBirthYear = j.optInt("partnerBirthYear", 0),
                        partnerBirthMonth = j.optInt("partnerBirthMonth", 0),
                        partnerBirthDay = j.optInt("partnerBirthDay", 0),
                        overallScore = j.optInt("overallScore", 0),
                        astrologyScore = j.optInt("astrologyScore", 0),
                        baziScore = j.optInt("baziScore", 0),
                        numerologyScore = j.optInt("numerologyScore", 0),
                        resonanceTitle = j.optString("resonanceTitle"),
                        aiInsight = j.optString("aiInsight"),
                        createdAt = j.optLong("createdAtMs", 0L).takeIf { it > 0L }?.let { Timestamp(Date(it)) }
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun persistBonds(items: List<CompatibilityRecord>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("partnerName", item.partnerName)
                put("bondType", item.bondType)
                put("partnerBirthYear", item.partnerBirthYear)
                put("partnerBirthMonth", item.partnerBirthMonth)
                put("partnerBirthDay", item.partnerBirthDay)
                put("overallScore", item.overallScore)
                put("astrologyScore", item.astrologyScore)
                put("baziScore", item.baziScore)
                put("numerologyScore", item.numerologyScore)
                put("resonanceTitle", item.resonanceTitle)
                put("aiInsight", item.aiInsight)
                put("createdAtMs", item.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        prefs.edit().putString(KEY_BONDS, arr.toString()).apply()
    }

    private fun loadQuota(): UsageQuotaRecord? = runCatching {
        val raw = prefs.getString(KEY_QUOTA, null) ?: return null
        val j = JSONObject(raw)
        UsageQuotaRecord(
            id = "daily",
            userId = GUEST_USER_ID,
            dateIso = j.optString("dateIso"),
            synthesisUsed = j.optInt("synthesisUsed"),
            visionUsed = j.optInt("visionUsed"),
            oracleUsed = j.optInt("oracleUsed"),
            chatUsed = j.optInt("chatUsed"),
            dreamUsed = j.optInt("dreamUsed"),
            bonusGraceCredits = j.optInt("bonusGraceCredits"),
            graceClaimed = j.optBoolean("graceClaimed"),
            ecoLiteMode = j.optBoolean("ecoLiteMode"),
            fallbackCascadeCount = j.optInt("fallbackCascadeCount")
        )
    }.getOrNull()

    private fun persistQuota(record: UsageQuotaRecord) {
        val j = JSONObject().apply {
            put("dateIso", record.dateIso)
            put("synthesisUsed", record.synthesisUsed)
            put("visionUsed", record.visionUsed)
            put("oracleUsed", record.oracleUsed)
            put("chatUsed", record.chatUsed)
            put("dreamUsed", record.dreamUsed)
            put("bonusGraceCredits", record.bonusGraceCredits)
            put("graceClaimed", record.graceClaimed)
            put("ecoLiteMode", record.ecoLiteMode)
            put("fallbackCascadeCount", record.fallbackCascadeCount)
        }
        prefs.edit().putString(KEY_QUOTA, j.toString()).apply()
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }

    companion object {
        const val GUEST_USER_ID = "guest_local"
        private const val PREFS_NAME = "astral_ink_guest_local_v1"
        private const val SESSION_PREFS_NAME = "astral_ink_session_v1"
        private const val KEY_GUEST_ENABLED = "guest_mode_enabled"
        private const val KEY_PROFILE = "guest_profile_json"
        private const val KEY_SIGNATURES = "guest_signatures_json"
        private const val KEY_ORACLES = "guest_oracles_json"
        private const val KEY_MOOD_CHECKINS = "guest_mood_checkins_json"
        private const val KEY_BONDS = "guest_bonds_json"
        private const val KEY_QUOTA = "guest_quota_json"

        fun isGuestSessionEnabled(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_GUEST_ENABLED, false)

        fun setGuestSessionEnabled(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_GUEST_ENABLED, enabled)
                .apply()
        }
    }
}
