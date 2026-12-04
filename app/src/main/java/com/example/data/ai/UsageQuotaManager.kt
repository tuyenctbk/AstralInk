package com.example.data.ai

import android.content.Context
import com.example.data.model.UsageQuotaRecord
import com.example.data.repository.AstralRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class QuotaSnapshot(
    val dateIso: String,
    val synthesisUsed: Int = 0,
    val visionUsed: Int = 0,
    val oracleUsed: Int = 0,
    val chatUsed: Int = 0,
    val dreamUsed: Int = 0,
    val bonusGraceCredits: Int = 0,
    val graceClaimed: Boolean = false,
    val ecoLiteMode: Boolean = false,
    val fallbackCascadeCount: Int = 0,
    val byokActive: Boolean = false,
    val maskedByokKey: String = ""
) {
    val totalUsed: Int
        get() = synthesisUsed + visionUsed + oracleUsed + chatUsed + dreamUsed

    val dailyLimit: Int
        get() = AiModelConfig.DAILY_BASE_QUOTA + bonusGraceCredits

    val remaining: Int
        get() = (dailyLimit - totalUsed).coerceAtLeast(0)

    val usageRatio: Float
        get() = (totalUsed.toFloat() / dailyLimit.coerceAtLeast(1).toFloat()).coerceIn(0f, 1.5f)

    val isSoftNudgeActive: Boolean
        get() = !byokActive && usageRatio >= AiModelConfig.SOFT_NUDGE_THRESHOLD && remaining > 0

    val isExhausted: Boolean
        get() = !byokActive && remaining <= 0

    val shouldAutoPreferEcoLite: Boolean
        get() = ecoLiteMode || (!byokActive && usageRatio >= AiModelConfig.SOFT_NUDGE_THRESHOLD)

    fun resetCountdownLabel(): String {
        val now = Calendar.getInstance()
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMin = ((midnight.timeInMillis - now.timeInMillis) / 60_000L).coerceAtLeast(1L)
        val hours = diffMin / 60L
        val mins = diffMin % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    fun valueReceiptSummary(): String {
        val parts = buildList {
            if (synthesisUsed + oracleUsed > 0) add("${synthesisUsed + oracleUsed} readings")
            if (chatUsed > 0) add("$chatUsed guide chats")
            if (dreamUsed > 0) add("$dreamUsed dreams decoded")
            if (visionUsed > 0) add("$visionUsed signature scans")
        }
        return if (parts.isEmpty()) {
            "No cloud AI calls used today yet · ${dailyLimit} free credits ready"
        } else {
            parts.joinToString(" · ")
        }
    }
}

/**
 * Hybrid Quota Ledger:
 * Mirrors Firestore /users/{uid}/usageQuota/daily locally in SharedPreferences for instant cold-start UI,
 * auto-resets at local midnight while preserving Eco Lite preference, and supports atomic deduct-with-refund.
 */
class UsageQuotaManager(
    context: Context,
    private val repository: AstralRepository,
    private val userId: String,
    private val scope: CoroutineScope,
    val byokKeyStore: ByokKeyStore
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "astral_quota_mirror_$userId",
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(loadLocalMirror())
    val state: StateFlow<QuotaSnapshot> = _state.asStateFlow()

    fun currentDateIso(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private val stateLock = Any()

    fun syncFromRemote(remote: UsageQuotaRecord?) = synchronized(stateLock) {
        val today = currentDateIso()
        val current = ensurePeriodFresh(_state.value, today)
        if (remote == null) {
            _state.value = current
            saveLocalMirror(current)
            return
        }

        val merged = if (remote.dateIso != today) {
            // Automatic midnight rollover: reset daily counters, preserve ecoLiteMode preference
            QuotaSnapshot(
                dateIso = today,
                ecoLiteMode = remote.ecoLiteMode,
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        } else {
            QuotaSnapshot(
                dateIso = today,
                synthesisUsed = maxOf(current.synthesisUsed, remote.synthesisUsed),
                visionUsed = maxOf(current.visionUsed, remote.visionUsed),
                oracleUsed = maxOf(current.oracleUsed, remote.oracleUsed),
                chatUsed = maxOf(current.chatUsed, remote.chatUsed),
                dreamUsed = maxOf(current.dreamUsed, remote.dreamUsed),
                bonusGraceCredits = maxOf(current.bonusGraceCredits, remote.bonusGraceCredits),
                graceClaimed = current.graceClaimed || remote.graceClaimed,
                ecoLiteMode = remote.ecoLiteMode,
                fallbackCascadeCount = maxOf(current.fallbackCascadeCount, remote.fallbackCascadeCount),
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        }
        _state.value = merged
        saveLocalMirror(merged)
    }

    fun canRunCloudCall(): Boolean = synchronized(stateLock) {
        val fresh = refreshRollover()
        fresh.byokActive || fresh.remaining > 0
    }

    fun shouldPreferEcoLite(): Boolean = synchronized(stateLock) {
        val fresh = refreshRollover()
        fresh.shouldAutoPreferEcoLite
    }

    fun recordCloudSuccess(feature: AiFeature, cascadedToLite: Boolean, byokUsed: Boolean) = synchronized(stateLock) {
        val fresh = refreshRollover()
        // BYOK calls do not deduct from the app's free-tier quota
        if (byokUsed) return

        val updated = when (feature) {
            AiFeature.SYNTHESIS -> fresh.copy(synthesisUsed = fresh.synthesisUsed + 1)
            AiFeature.VISION -> fresh.copy(visionUsed = fresh.visionUsed + 1)
            AiFeature.ORACLE -> fresh.copy(oracleUsed = fresh.oracleUsed + 1)
            AiFeature.CHAT -> fresh.copy(chatUsed = fresh.chatUsed + 1)
            AiFeature.DREAM -> fresh.copy(dreamUsed = fresh.dreamUsed + 1)
            AiFeature.TALISMAN -> fresh
        }.let { s ->
            if (cascadedToLite) s.copy(fallbackCascadeCount = s.fallbackCascadeCount + 1) else s
        }
        commitState(updated)
    }

    fun refundInteraction(feature: AiFeature) = synchronized(stateLock) {
        val fresh = refreshRollover()
        val updated = when (feature) {
            AiFeature.SYNTHESIS -> fresh.copy(synthesisUsed = (fresh.synthesisUsed - 1).coerceAtLeast(0))
            AiFeature.VISION -> fresh.copy(visionUsed = (fresh.visionUsed - 1).coerceAtLeast(0))
            AiFeature.ORACLE -> fresh.copy(oracleUsed = (fresh.oracleUsed - 1).coerceAtLeast(0))
            AiFeature.CHAT -> fresh.copy(chatUsed = (fresh.chatUsed - 1).coerceAtLeast(0))
            AiFeature.DREAM -> fresh.copy(dreamUsed = (fresh.dreamUsed - 1).coerceAtLeast(0))
            AiFeature.TALISMAN -> fresh
        }
        commitState(updated)
    }

    fun claimGraceCredits(): Boolean = synchronized(stateLock) {
        val fresh = refreshRollover()
        if (fresh.graceClaimed) return false
        val updated = fresh.copy(
            bonusGraceCredits = (fresh.bonusGraceCredits + AiModelConfig.GRACE_CREDITS_AMOUNT).coerceAtMost(10),
            graceClaimed = true
        )
        commitState(updated)
        true
    }

    fun setEcoLiteMode(enabled: Boolean) = synchronized(stateLock) {
        val fresh = refreshRollover()
        if (fresh.ecoLiteMode == enabled) return
        commitState(fresh.copy(ecoLiteMode = enabled))
    }

    fun saveByokKey(rawKey: String?) = synchronized(stateLock) {
        byokKeyStore.setApiKey(rawKey)
        val fresh = refreshRollover().copy(
            byokActive = byokKeyStore.hasCustomKey(),
            maskedByokKey = byokKeyStore.maskedKey()
        )
        _state.value = fresh
        saveLocalMirror(fresh)
    }

    private fun refreshRollover(): QuotaSnapshot {
        val today = currentDateIso()
        val fresh = ensurePeriodFresh(_state.value, today)
        if (fresh != _state.value) {
            _state.value = fresh
            saveLocalMirror(fresh)
        }
        return fresh
    }

    private fun ensurePeriodFresh(snapshot: QuotaSnapshot, today: String): QuotaSnapshot {
        return if (snapshot.dateIso == today) {
            snapshot.copy(
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        } else {
            QuotaSnapshot(
                dateIso = today,
                ecoLiteMode = snapshot.ecoLiteMode,
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        }
    }

    private fun commitState(updated: QuotaSnapshot) {
        _state.value = updated
        saveLocalMirror(updated)
        scope.launch {
            repository.saveUsageQuota(
                UsageQuotaRecord(
                    userId = userId,
                    dateIso = updated.dateIso,
                    synthesisUsed = updated.synthesisUsed,
                    visionUsed = updated.visionUsed,
                    oracleUsed = updated.oracleUsed,
                    chatUsed = updated.chatUsed,
                    dreamUsed = updated.dreamUsed,
                    bonusGraceCredits = updated.bonusGraceCredits,
                    graceClaimed = updated.graceClaimed,
                    ecoLiteMode = updated.ecoLiteMode,
                    fallbackCascadeCount = updated.fallbackCascadeCount
                )
            )
        }
    }

    private fun loadLocalMirror(): QuotaSnapshot {
        val today = currentDateIso()
        val storedDate = prefs.getString("dateIso", today) ?: today
        val eco = prefs.getBoolean("ecoLiteMode", false)
        return if (storedDate != today) {
            QuotaSnapshot(
                dateIso = today,
                ecoLiteMode = eco,
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        } else {
            QuotaSnapshot(
                dateIso = today,
                synthesisUsed = prefs.getInt("synthesisUsed", 0),
                visionUsed = prefs.getInt("visionUsed", 0),
                oracleUsed = prefs.getInt("oracleUsed", 0),
                chatUsed = prefs.getInt("chatUsed", 0),
                dreamUsed = prefs.getInt("dreamUsed", 0),
                bonusGraceCredits = prefs.getInt("bonusGraceCredits", 0),
                graceClaimed = prefs.getBoolean("graceClaimed", false),
                ecoLiteMode = eco,
                fallbackCascadeCount = prefs.getInt("fallbackCascadeCount", 0),
                byokActive = byokKeyStore.hasCustomKey(),
                maskedByokKey = byokKeyStore.maskedKey()
            )
        }
    }

    private fun saveLocalMirror(s: QuotaSnapshot) {
        prefs.edit()
            .putString("dateIso", s.dateIso)
            .putInt("synthesisUsed", s.synthesisUsed)
            .putInt("visionUsed", s.visionUsed)
            .putInt("oracleUsed", s.oracleUsed)
            .putInt("chatUsed", s.chatUsed)
            .putInt("dreamUsed", s.dreamUsed)
            .putInt("bonusGraceCredits", s.bonusGraceCredits)
            .putBoolean("graceClaimed", s.graceClaimed)
            .putBoolean("ecoLiteMode", s.ecoLiteMode)
            .putInt("fallbackCascadeCount", s.fallbackCascadeCount)
            .apply()
    }
}
