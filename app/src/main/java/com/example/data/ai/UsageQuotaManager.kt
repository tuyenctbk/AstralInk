package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.data.model.UsageQuotaRecord
import com.example.data.repository.AstralRepository
import com.example.data.repository.QuotaMutationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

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
        val utc = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(utc)
        val midnight = Calendar.getInstance(utc).apply {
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
            "No cloud AI calls used today yet · $dailyLimit free credits ready"
        } else {
            parts.joinToString(" · ")
        }
    }
}

/**
 * Represents a single reserved AI quota credit with an idempotent refund guard.
 * Calling [markRefundedOnce] guarantees a failed/cancelled request can never double-refund.
 */
class QuotaLease(
    val leaseId: String = UUID.randomUUID().toString(),
    val feature: AiFeature,
    val dateIso: String,
    val byokBypass: Boolean
) {
    private val refunded = AtomicBoolean(false)

    val isRefunded: Boolean
        get() = refunded.get()

    /**
     * Atomically transitions this lease into the refunded state.
     * Returns `true` strictly once; all subsequent calls return `false`.
     */
    fun markRefundedOnce(): Boolean = refunded.compareAndSet(false, true)
}

data class LedgerMutationOutcome(
    val allowed: Boolean,
    val snapshot: QuotaSnapshot
)

/**
 * Pure-Kotlin deterministic quota ledger engine (zero Android framework dependencies).
 * Shared by [UsageQuotaManager] and pure-JVM unit tests to guarantee exact rollover,
 * deduction, refund, grace-credit, and offline-to-online merge invariants.
 */
object QuotaLedgerEngine {
    const val MAX_COUNTER_VALUE = 500
    const val MAX_GRACE_CREDITS = 10

    fun ensurePeriodFresh(
        snapshot: QuotaSnapshot,
        todayIso: String,
        byokActive: Boolean = snapshot.byokActive,
        maskedByokKey: String = snapshot.maskedByokKey
    ): QuotaSnapshot {
        return if (snapshot.dateIso == todayIso) {
            snapshot.copy(byokActive = byokActive, maskedByokKey = maskedByokKey)
        } else {
            QuotaSnapshot(
                dateIso = todayIso,
                ecoLiteMode = snapshot.ecoLiteMode,
                byokActive = byokActive,
                maskedByokKey = maskedByokKey
            )
        }
    }

    fun applyRemoteSnapshot(
        local: QuotaSnapshot,
        remote: UsageQuotaRecord?,
        todayIso: String,
        byokActive: Boolean,
        maskedByokKey: String,
        preferServerExact: Boolean = false
    ): QuotaSnapshot {
        val current = ensurePeriodFresh(local, todayIso, byokActive, maskedByokKey)
        if (remote == null) return current
        if (remote.dateIso != todayIso) {
            return QuotaSnapshot(
                dateIso = todayIso,
                ecoLiteMode = remote.ecoLiteMode,
                byokActive = byokActive,
                maskedByokKey = maskedByokKey
            )
        }
        return if (preferServerExact) {
            QuotaSnapshot(
                dateIso = todayIso,
                synthesisUsed = remote.synthesisUsed.coerceIn(0, MAX_COUNTER_VALUE),
                visionUsed = remote.visionUsed.coerceIn(0, MAX_COUNTER_VALUE),
                oracleUsed = remote.oracleUsed.coerceIn(0, MAX_COUNTER_VALUE),
                chatUsed = remote.chatUsed.coerceIn(0, MAX_COUNTER_VALUE),
                dreamUsed = remote.dreamUsed.coerceIn(0, MAX_COUNTER_VALUE),
                bonusGraceCredits = remote.bonusGraceCredits.coerceIn(0, MAX_GRACE_CREDITS),
                graceClaimed = remote.graceClaimed,
                ecoLiteMode = remote.ecoLiteMode,
                fallbackCascadeCount = remote.fallbackCascadeCount.coerceIn(0, MAX_COUNTER_VALUE),
                byokActive = byokActive,
                maskedByokKey = maskedByokKey
            )
        } else {
            QuotaSnapshot(
                dateIso = todayIso,
                synthesisUsed = maxOf(current.synthesisUsed, remote.synthesisUsed).coerceIn(0, MAX_COUNTER_VALUE),
                visionUsed = maxOf(current.visionUsed, remote.visionUsed).coerceIn(0, MAX_COUNTER_VALUE),
                oracleUsed = maxOf(current.oracleUsed, remote.oracleUsed).coerceIn(0, MAX_COUNTER_VALUE),
                chatUsed = maxOf(current.chatUsed, remote.chatUsed).coerceIn(0, MAX_COUNTER_VALUE),
                dreamUsed = maxOf(current.dreamUsed, remote.dreamUsed).coerceIn(0, MAX_COUNTER_VALUE),
                bonusGraceCredits = maxOf(current.bonusGraceCredits, remote.bonusGraceCredits).coerceIn(0, MAX_GRACE_CREDITS),
                graceClaimed = current.graceClaimed || remote.graceClaimed,
                ecoLiteMode = remote.ecoLiteMode,
                fallbackCascadeCount = maxOf(current.fallbackCascadeCount, remote.fallbackCascadeCount).coerceIn(0, MAX_COUNTER_VALUE),
                byokActive = byokActive,
                maskedByokKey = maskedByokKey
            )
        }
    }

    fun applyDeduct(
        snapshot: QuotaSnapshot,
        feature: AiFeature,
        todayIso: String,
        byokBypass: Boolean = false,
        cascadedToLite: Boolean = false,
        allowOverdraftForEcoLite: Boolean = false
    ): LedgerMutationOutcome {
        val fresh = ensurePeriodFresh(snapshot, todayIso)
        if (byokBypass || feature == AiFeature.TALISMAN) {
            return LedgerMutationOutcome(allowed = true, snapshot = fresh)
        }
        if (fresh.remaining <= 0 && !allowOverdraftForEcoLite) {
            return LedgerMutationOutcome(allowed = false, snapshot = fresh)
        }
        val incremented = applyFeatureDelta(fresh, feature, delta = 1).let { s ->
            if (cascadedToLite) {
                s.copy(fallbackCascadeCount = (s.fallbackCascadeCount + 1).coerceAtMost(MAX_COUNTER_VALUE))
            } else s
        }
        return LedgerMutationOutcome(allowed = true, snapshot = incremented)
    }

    fun applyRefund(
        snapshot: QuotaSnapshot,
        feature: AiFeature,
        todayIso: String
    ): QuotaSnapshot {
        val fresh = ensurePeriodFresh(snapshot, todayIso)
        return applyFeatureDelta(fresh, feature, delta = -1)
    }

    fun applyClaimGrace(
        snapshot: QuotaSnapshot,
        todayIso: String
    ): LedgerMutationOutcome {
        val fresh = ensurePeriodFresh(snapshot, todayIso)
        if (fresh.graceClaimed) {
            return LedgerMutationOutcome(allowed = false, snapshot = fresh)
        }
        val updated = fresh.copy(
            bonusGraceCredits = (fresh.bonusGraceCredits + AiModelConfig.GRACE_CREDITS_AMOUNT)
                .coerceIn(0, MAX_GRACE_CREDITS),
            graceClaimed = true
        )
        return LedgerMutationOutcome(allowed = true, snapshot = updated)
    }

    fun applyFeatureDelta(snapshot: QuotaSnapshot, feature: AiFeature, delta: Int): QuotaSnapshot =
        when (feature) {
            AiFeature.SYNTHESIS -> snapshot.copy(synthesisUsed = (snapshot.synthesisUsed + delta).coerceIn(0, MAX_COUNTER_VALUE))
            AiFeature.VISION -> snapshot.copy(visionUsed = (snapshot.visionUsed + delta).coerceIn(0, MAX_COUNTER_VALUE))
            AiFeature.ORACLE -> snapshot.copy(oracleUsed = (snapshot.oracleUsed + delta).coerceIn(0, MAX_COUNTER_VALUE))
            AiFeature.CHAT -> snapshot.copy(chatUsed = (snapshot.chatUsed + delta).coerceIn(0, MAX_COUNTER_VALUE))
            AiFeature.DREAM -> snapshot.copy(dreamUsed = (snapshot.dreamUsed + delta).coerceIn(0, MAX_COUNTER_VALUE))
            AiFeature.TALISMAN -> snapshot
        }

    fun toRecord(userId: String, snapshot: QuotaSnapshot): UsageQuotaRecord = UsageQuotaRecord(
        userId = userId,
        dateIso = snapshot.dateIso,
        synthesisUsed = snapshot.synthesisUsed,
        visionUsed = snapshot.visionUsed,
        oracleUsed = snapshot.oracleUsed,
        chatUsed = snapshot.chatUsed,
        dreamUsed = snapshot.dreamUsed,
        bonusGraceCredits = snapshot.bonusGraceCredits,
        graceClaimed = snapshot.graceClaimed,
        ecoLiteMode = snapshot.ecoLiteMode,
        fallbackCascadeCount = snapshot.fallbackCascadeCount
    )
}

/**
 * Hybrid Quota Ledger:
 * - Synchronizes daily per-feature AI counters with Firestore `/users/{uid}/usageQuota/daily`
 *   using real atomic `db.runTransaction` read-modify-write operations.
 * - Maintains an instant local SharedPreferences data mirror so quota badges render with zero
 *   latency on cold start and remain responsive offline.
 * - Supports atomic pre-deduction (`tryReserveQuota`) paired with idempotent automatic refunding
 *   (`refundLease`) so failed, timed-out, or cached calls never cost the user free credits.
 */
class UsageQuotaManager(
    context: Context,
    private val repository: AstralRepository,
    private val userId: String,
    private val scope: CoroutineScope,
    val byokKeyStore: ByokKeyStore
) {
    private companion object {
        const val TAG = "UsageQuotaManager"
    }

    private val prefs = context.applicationContext.getSharedPreferences(
        "astral_quota_mirror_$userId",
        Context.MODE_PRIVATE
    )

    private val stateLock = Any()
    private val remoteTxMutex = Mutex()
    private val mutationSeq = AtomicLong(0L)

    private val _state = MutableStateFlow(loadLocalMirror())
    val state: StateFlow<QuotaSnapshot> = _state.asStateFlow()

    fun currentDateIso(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun syncFromRemote(remote: UsageQuotaRecord?) = synchronized(stateLock) {
        val today = currentDateIso()
        val merged = QuotaLedgerEngine.applyRemoteSnapshot(
            local = _state.value,
            remote = remote,
            todayIso = today,
            byokActive = byokKeyStore.hasCustomKey(),
            maskedByokKey = byokKeyStore.maskedKey(),
            preferServerExact = false
        )
        _state.value = merged
        saveLocalMirror(merged)
    }

    fun canRunCloudCall(): Boolean = synchronized(stateLock) {
        val fresh = refreshRolloverLocked()
        fresh.byokActive || fresh.remaining > 0
    }

    fun shouldPreferEcoLite(): Boolean = synchronized(stateLock) {
        val fresh = refreshRolloverLocked()
        fresh.shouldAutoPreferEcoLite
    }

    /**
     * Atomically reserves 1 daily credit before invoking a cloud AI call.
     * Updates the local SharedPreferences mirror synchronously for instant offline responsiveness
     * and dispatches a Firestore `runTransaction(DEDUCT)` to reconcile atomically on the server.
     *
     * Returns a [QuotaLease] on success, or `null` if the daily quota is exhausted.
     */
    fun tryReserveQuota(
        feature: AiFeature,
        byokUsed: Boolean = byokKeyStore.hasCustomKey(),
        cascadedToLite: Boolean = false
    ): QuotaLease? {
        val today = currentDateIso()
        val lease: QuotaLease? = synchronized(stateLock) {
            val fresh = refreshRolloverLocked(today)
            val outcome = QuotaLedgerEngine.applyDeduct(
                snapshot = fresh,
                feature = feature,
                todayIso = today,
                byokBypass = byokUsed,
                cascadedToLite = cascadedToLite
            )
            if (!outcome.allowed) {
                return null
            }
            if (!byokUsed && feature != AiFeature.TALISMAN) {
                _state.value = outcome.snapshot
                saveLocalMirror(outcome.snapshot)
            }
            QuotaLease(
                feature = feature,
                dateIso = today,
                byokBypass = byokUsed || feature == AiFeature.TALISMAN
            )
        }

        if (lease != null && !lease.byokBypass) {
            syncAtomicTransactionAsync(
                dateIso = today,
                mutation = QuotaMutationType.DEDUCT,
                feature = feature,
                cascadedToLite = cascadedToLite,
                fallbackSnapshot = _state.value
            )
        }
        return lease
    }

    /**
     * Idempotently refunds a previously reserved [QuotaLease] when a cloud AI call fails,
     * times out, is cancelled, or is served from the 0-credit deduplication cache.
     */
    fun refundLease(lease: QuotaLease?) {
        if (lease == null || lease.byokBypass) return
        if (!lease.markRefundedOnce()) return

        val updated = synchronized(stateLock) {
            val refunded = QuotaLedgerEngine.applyRefund(
                snapshot = _state.value,
                feature = lease.feature,
                todayIso = currentDateIso()
            )
            _state.value = refunded
            saveLocalMirror(refunded)
            refunded
        }

        syncAtomicTransactionAsync(
            dateIso = updated.dateIso,
            mutation = QuotaMutationType.REFUND,
            feature = lease.feature,
            fallbackSnapshot = updated
        )
    }

    /**
     * Records that an already-reserved request auto-cascaded from Primary to Eco Lite.
     */
    fun recordCascadeForLease(lease: QuotaLease?) {
        if (lease == null || lease.byokBypass || lease.isRefunded) return
        val updated = synchronized(stateLock) {
            val fresh = refreshRolloverLocked()
            val next = fresh.copy(
                fallbackCascadeCount = (fresh.fallbackCascadeCount + 1)
                    .coerceAtMost(QuotaLedgerEngine.MAX_COUNTER_VALUE)
            )
            _state.value = next
            saveLocalMirror(next)
            next
        }
        syncAtomicTransactionAsync(
            dateIso = updated.dateIso,
            mutation = QuotaMutationType.RECORD_CASCADE,
            fallbackSnapshot = updated
        )
    }

    /**
     * Convenience helper that reserves quota atomically before running [block] and guarantees
     * an idempotent atomic refund if [block] throws any exception (including CancellationException).
     */
    suspend fun <T> withAtomicQuota(
        feature: AiFeature,
        byokUsed: Boolean = byokKeyStore.hasCustomKey(),
        block: suspend (QuotaLease) -> T
    ): T {
        val lease = tryReserveQuota(feature = feature, byokUsed = byokUsed)
            ?: throw RateLimitOrQuotaException("Daily free AI quota reached.")
        return try {
            block(lease)
        } catch (err: Throwable) {
            refundLease(lease)
            throw err
        }
    }

    fun recordCloudSuccess(feature: AiFeature, cascadedToLite: Boolean, byokUsed: Boolean) {
        if (byokUsed || feature == AiFeature.TALISMAN) return
        val updated = synchronized(stateLock) {
            val today = currentDateIso()
            val outcome = QuotaLedgerEngine.applyDeduct(
                snapshot = refreshRolloverLocked(today),
                feature = feature,
                todayIso = today,
                byokBypass = false,
                cascadedToLite = cascadedToLite,
                allowOverdraftForEcoLite = true
            )
            _state.value = outcome.snapshot
            saveLocalMirror(outcome.snapshot)
            outcome.snapshot
        }
        syncAtomicTransactionAsync(
            dateIso = updated.dateIso,
            mutation = QuotaMutationType.DEDUCT,
            feature = feature,
            cascadedToLite = cascadedToLite,
            fallbackSnapshot = updated
        )
    }

    fun refundInteraction(feature: AiFeature) {
        if (feature == AiFeature.TALISMAN) return
        val updated = synchronized(stateLock) {
            val refunded = QuotaLedgerEngine.applyRefund(
                snapshot = _state.value,
                feature = feature,
                todayIso = currentDateIso()
            )
            _state.value = refunded
            saveLocalMirror(refunded)
            refunded
        }
        syncAtomicTransactionAsync(
            dateIso = updated.dateIso,
            mutation = QuotaMutationType.REFUND,
            feature = feature,
            fallbackSnapshot = updated
        )
    }

    fun claimGraceCredits(): Boolean {
        val outcome = synchronized(stateLock) {
            val today = currentDateIso()
            val result = QuotaLedgerEngine.applyClaimGrace(refreshRolloverLocked(today), today)
            if (result.allowed) {
                _state.value = result.snapshot
                saveLocalMirror(result.snapshot)
            }
            result
        }
        if (outcome.allowed) {
            syncAtomicTransactionAsync(
                dateIso = outcome.snapshot.dateIso,
                mutation = QuotaMutationType.CLAIM_GRACE,
                fallbackSnapshot = outcome.snapshot
            )
        }
        return outcome.allowed
    }

    fun setEcoLiteMode(enabled: Boolean) {
        val updated = synchronized(stateLock) {
            val fresh = refreshRolloverLocked()
            if (fresh.ecoLiteMode == enabled) return
            val next = fresh.copy(ecoLiteMode = enabled)
            _state.value = next
            saveLocalMirror(next)
            next
        }
        syncAtomicTransactionAsync(
            dateIso = updated.dateIso,
            mutation = QuotaMutationType.SET_ECO_LITE,
            ecoLiteEnabled = enabled,
            fallbackSnapshot = updated
        )
    }

    fun saveByokKey(rawKey: String?) = synchronized(stateLock) {
        byokKeyStore.setApiKey(rawKey)
        val fresh = refreshRolloverLocked().copy(
            byokActive = byokKeyStore.hasCustomKey(),
            maskedByokKey = byokKeyStore.maskedKey()
        )
        _state.value = fresh
        saveLocalMirror(fresh)
    }

    private fun syncAtomicTransactionAsync(
        dateIso: String,
        mutation: QuotaMutationType,
        feature: AiFeature? = null,
        cascadedToLite: Boolean = false,
        ecoLiteEnabled: Boolean = false,
        fallbackSnapshot: QuotaSnapshot
    ) {
        val seq = mutationSeq.incrementAndGet()
        scope.launch {
            remoteTxMutex.withLock {
                val txResult = repository.runAtomicQuotaTransaction(
                    dateIso = dateIso,
                    mutation = mutation,
                    feature = feature,
                    cascadedToLite = cascadedToLite,
                    ecoLiteEnabled = ecoLiteEnabled
                )
                txResult.onSuccess { outcome ->
                    synchronized(stateLock) {
                        val isLatest = seq == mutationSeq.get()
                        val synced = QuotaLedgerEngine.applyRemoteSnapshot(
                            local = _state.value,
                            remote = outcome.record,
                            todayIso = currentDateIso(),
                            byokActive = byokKeyStore.hasCustomKey(),
                            maskedByokKey = byokKeyStore.maskedKey(),
                            preferServerExact = isLatest
                        )
                        _state.value = synced
                        saveLocalMirror(synced)
                    }
                }.onFailure { err ->
                    // Offline or transient Firestore error: local mirror stays responsive and
                    // queues a best-effort Firestore write using the latest local state snapshot.
                    Log.w(TAG, "Atomic quota transaction deferred while offline (${mutation.name}): ${err.localizedMessage}")
                    val latest = synchronized(stateLock) { _state.value }
                    repository.saveUsageQuota(QuotaLedgerEngine.toRecord(userId, latest))
                }
            }
        }
    }

    private fun refreshRolloverLocked(today: String = currentDateIso()): QuotaSnapshot {
        val fresh = QuotaLedgerEngine.ensurePeriodFresh(
            snapshot = _state.value,
            todayIso = today,
            byokActive = byokKeyStore.hasCustomKey(),
            maskedByokKey = byokKeyStore.maskedKey()
        )
        if (fresh != _state.value) {
            _state.value = fresh
            saveLocalMirror(fresh)
        }
        return fresh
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
