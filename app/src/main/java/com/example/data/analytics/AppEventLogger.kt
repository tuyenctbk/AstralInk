package com.example.data.analytics

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AppEventType(val wireName: String, val isPositiveSignal: Boolean = false, val isHighDelight: Boolean = false) {
    APP_SESSION_START("app_session_start"),
    SCREEN_VIEWED("screen_viewed"),
    PROFILE_SAVED("profile_saved", isPositiveSignal = true),
    SIGNATURE_ANALYZED("signature_analyzed", isPositiveSignal = true, isHighDelight = true),
    SIGNATURE_MAKEOVER_HIGH_MATCH("signature_makeover_high_match", isPositiveSignal = true, isHighDelight = true),
    SYNTHESIS_COMPLETED("synthesis_completed", isPositiveSignal = true),
    TAROT_COMPLETED("tarot_completed", isPositiveSignal = true),
    ICHING_COMPLETED("iching_completed", isPositiveSignal = true),
    DREAM_COMPLETED("dream_completed", isPositiveSignal = true),
    TALISMAN_GENERATED("talisman_generated", isPositiveSignal = true, isHighDelight = true),
    COMPATIBILITY_EVALUATED("compatibility_evaluated", isPositiveSignal = true, isHighDelight = true),
    CHAT_TURN_COMPLETED("chat_turn_completed", isPositiveSignal = true),
    CARD_SHARED("card_shared", isPositiveSignal = true),
    AI_ERROR_OCCURRED("ai_error_occurred"),
    QUOTA_LIMIT_HIT("quota_limit_hit"),
    AI_CONTENT_FLAGGED("ai_content_flagged"),
    SUGGESTION_EVALUATED("suggestion_evaluated"),
    SUGGESTION_SHOWN("suggestion_shown"),
    SUGGESTION_ACCEPTED("suggestion_accepted"),
    SUGGESTION_DISMISSED("suggestion_dismissed"),
    SUGGESTION_OPTED_OUT("suggestion_opted_out"),
    MANUAL_UPDATE_CHECKED("manual_update_checked"),
    MANUAL_APP_SHARED("manual_app_shared"),
    MANUAL_APP_RATED("manual_app_rated"),
    DONATION_SHEET_OPENED("donation_sheet_opened"),
    DONATION_METHOD_SELECTED("donation_method_selected"),
    DONATION_LINK_LAUNCHED("donation_link_launched"),
    DONATION_SUPPORTER_ACTIVATED("donation_supporter_activated"),
    DONATION_BANNER_DISMISSED("donation_banner_dismissed"),
    DONATION_POST_OP_NUDGE_DISMISSED("donation_post_op_nudge_dismissed"),
    DONATION_AUTO_PROMPT_SHOWN("donation_auto_prompt_shown"),
    DONATION_AUTO_PROMPT_DISMISSED("donation_auto_prompt_dismissed"),
    DONATION_MILESTONE_SHOWN("donation_milestone_shown")
}

enum class AutoSuggestionType(val key: String, val displayName: String) {
    UPDATE_APP("update_app", "App Update"),
    RATE_APP("rate_app", "Rate App"),
    SHARE_APP("share_app", "Share App")
}

data class LoggedAppEvent(
    val type: AppEventType,
    val timestampMs: Long,
    val detail: String = "",
    val scoreOrMetric: Int? = null
)

data class PromptChannelState(
    val lastShownAtMs: Long = 0L,
    val sessionsAtLastShown: Int = -100,
    val dismissCount: Int = 0,
    val acceptedCount: Int = 0,
    val lastAcceptedAtMs: Long = 0L,
    val optedOut: Boolean = false,
    val dismissedForVersionCode: Int = 0,
    val acceptedForVersionCode: Int = 0,
    val dismissCountForTargetVersion: Int = 0,
    val lastTargetVersionCode: Int = 0
)

data class DonationSupportState(
    val isActiveSupporter: Boolean = false,
    val supporterChannel: String = "",
    val supporterSinceMs: Long = 0L,
    val bannerDismissedAtMs: Long = 0L,
    val postOpNudgeDismissedAtMs: Long = 0L,
    val autoPromptLastShownAtMs: Long = 0L,
    val autoPromptDismissCount: Int = 0,
    val optedOut: Boolean = false,
    val lastCelebratedMilestone: Int = 0
)

data class EngagementStatsSnapshot(
    val firstInstallAtMs: Long = 0L,
    val sessionCount: Int = 0,
    val distinctActiveDaysCount: Int = 0,
    val lastActiveDayIso: String = "",
    val currentSessionStartMs: Long = 0L,
    val currentSessionPositiveActions: Int = 0,
    val totalPositiveActions: Int = 0,
    val highDelightCount: Int = 0,
    val lastHighDelightAtMs: Long = 0L,
    val lastHighDelightEvent: AppEventType? = null,
    val lastFrustrationAtMs: Long = 0L,
    val lastCardSharedAtMs: Long = 0L,
    val promptsShownThisSession: Int = 0,
    val lastAnyPromptShownAtMs: Long = 0L,
    val sessionsAtLastAnyPrompt: Int = -100,
    val recentPromptTimestampsMs: List<Long> = emptyList(),
    val updateState: PromptChannelState = PromptChannelState(),
    val rateState: PromptChannelState = PromptChannelState(),
    val shareState: PromptChannelState = PromptChannelState(),
    val donationState: DonationSupportState = DonationSupportState()
) {
    fun stateFor(type: AutoSuggestionType): PromptChannelState = when (type) {
        AutoSuggestionType.UPDATE_APP -> updateState
        AutoSuggestionType.RATE_APP -> rateState
        AutoSuggestionType.SHARE_APP -> shareState
    }

    fun daysSinceInstall(nowMs: Long): Long {
        if (firstInstallAtMs <= 0L) return 0L
        return TimeUnit.MILLISECONDS.toDays((nowMs - firstInstallAtMs).coerceAtLeast(0L))
    }

    fun elapsedInSessionMs(nowMs: Long): Long {
        if (currentSessionStartMs <= 0L) return 0L
        return (nowMs - currentSessionStartMs).coerceAtLeast(0L)
    }

    fun promptsInLast30Days(nowMs: Long): Int {
        val cutoff = nowMs - TimeUnit.DAYS.toMillis(30)
        return recentPromptTimestampsMs.count { it >= cutoff }
    }
}

interface EngagementKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

private class SharedPrefsEngagementStore(
    private val prefs: android.content.SharedPreferences
) : EngagementKeyValueStore {
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}

/**
 * Privacy-safe, on-device app event logger & engagement state repository.
 * Keeps a compact ring buffer of structured events plus persistent cooldown state
 * so auto-suggestion scheduling remains deterministic and survives process restarts.
 */
class AppEventLogger internal constructor(
    private val store: EngagementKeyValueStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    constructor(
        context: Context,
        userId: String,
        clock: () -> Long = { System.currentTimeMillis() }
    ) : this(
        store = SharedPrefsEngagementStore(
            context.applicationContext.getSharedPreferences(
                "astral_ink_events_${userId.ifBlank { "default" }}",
                Context.MODE_PRIVATE
            )
        ),
        clock = clock
    )

    private val lock = Any()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    @Volatile
    private var sessionStartedInProcess = false

    fun getSnapshot(): EngagementStatsSnapshot = synchronized(lock) {
        loadSnapshotInternal()
    }

    fun getRecentEvents(limit: Int = MAX_LOG_ENTRIES): List<LoggedAppEvent> = synchronized(lock) {
        loadEventsInternal().take(limit)
    }

    fun startSessionIfNeeded(installedVersionCode: Int = BuildConfig.VERSION_CODE): EngagementStatsSnapshot = synchronized(lock) {
        if (sessionStartedInProcess) {
            return@synchronized loadSnapshotInternal()
        }
        sessionStartedInProcess = true
        val now = clock()
        val current = loadSnapshotInternal()
        val todayIso = formatDay(now)
        val firstInstall = if (current.firstInstallAtMs > 0L) current.firstInstallAtMs else now
        val newDistinctDays = if (current.lastActiveDayIso == todayIso) {
            current.distinctActiveDaysCount.coerceAtLeast(1)
        } else {
            current.distinctActiveDaysCount + 1
        }
        val updated = current.copy(
            firstInstallAtMs = firstInstall,
            sessionCount = current.sessionCount + 1,
            distinctActiveDaysCount = newDistinctDays,
            lastActiveDayIso = todayIso,
            currentSessionStartMs = now,
            currentSessionPositiveActions = 0,
            promptsShownThisSession = 0
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.APP_SESSION_START,
                timestampMs = now,
                detail = "session=${updated.sessionCount},v=$installedVersionCode"
            )
        )
        updated
    }

    /**
     * Allows testing or explicit foreground resume after long backgrounding (>30m) to begin a new session.
     */
    fun resetInProcessSessionGuard() {
        sessionStartedInProcess = false
    }

    fun logEvent(
        type: AppEventType,
        detail: String = "",
        scoreOrMetric: Int? = null
    ): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val isPositive = type.isPositiveSignal
        val isHighDelight = type.isHighDelight ||
            (type == AppEventType.COMPATIBILITY_EVALUATED && (scoreOrMetric ?: 0) >= 72) ||
            (type == AppEventType.SIGNATURE_ANALYZED && (scoreOrMetric ?: 0) >= 72)

        val isFrustration = type == AppEventType.AI_ERROR_OCCURRED ||
            type == AppEventType.QUOTA_LIMIT_HIT ||
            type == AppEventType.AI_CONTENT_FLAGGED

        val updated = current.copy(
            firstInstallAtMs = if (current.firstInstallAtMs > 0L) current.firstInstallAtMs else now,
            currentSessionStartMs = if (current.currentSessionStartMs > 0L) current.currentSessionStartMs else now,
            currentSessionPositiveActions = current.currentSessionPositiveActions + if (isPositive) 1 else 0,
            totalPositiveActions = current.totalPositiveActions + if (isPositive) 1 else 0,
            highDelightCount = current.highDelightCount + if (isHighDelight) 1 else 0,
            lastHighDelightAtMs = if (isHighDelight) now else current.lastHighDelightAtMs,
            lastHighDelightEvent = if (isHighDelight) type else current.lastHighDelightEvent,
            lastFrustrationAtMs = if (isFrustration) now else current.lastFrustrationAtMs,
            lastCardSharedAtMs = if (type == AppEventType.CARD_SHARED) now else current.lastCardSharedAtMs
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = type,
                timestampMs = now,
                detail = detail.take(140),
                scoreOrMetric = scoreOrMetric
            )
        )
        updated
    }

    fun recordPromptShown(
        type: AutoSuggestionType,
        targetVersionCode: Int,
        reasonDetail: String
    ): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val cutoff30d = now - TimeUnit.DAYS.toMillis(30)
        val trimmedTimestamps = (current.recentPromptTimestampsMs.filter { it >= cutoff30d } + now).takeLast(12)

        val prevChannel = current.stateFor(type)
        val updatedChannel = prevChannel.copy(
            lastShownAtMs = now,
            sessionsAtLastShown = current.sessionCount,
            lastTargetVersionCode = if (targetVersionCode > 0) targetVersionCode else prevChannel.lastTargetVersionCode
        )

        val updated = when (type) {
            AutoSuggestionType.UPDATE_APP -> current.copy(
                promptsShownThisSession = current.promptsShownThisSession + 1,
                lastAnyPromptShownAtMs = now,
                sessionsAtLastAnyPrompt = current.sessionCount,
                recentPromptTimestampsMs = trimmedTimestamps,
                updateState = updatedChannel
            )
            AutoSuggestionType.RATE_APP -> current.copy(
                promptsShownThisSession = current.promptsShownThisSession + 1,
                lastAnyPromptShownAtMs = now,
                sessionsAtLastAnyPrompt = current.sessionCount,
                recentPromptTimestampsMs = trimmedTimestamps,
                rateState = updatedChannel
            )
            AutoSuggestionType.SHARE_APP -> current.copy(
                promptsShownThisSession = current.promptsShownThisSession + 1,
                lastAnyPromptShownAtMs = now,
                sessionsAtLastAnyPrompt = current.sessionCount,
                recentPromptTimestampsMs = trimmedTimestamps,
                shareState = updatedChannel
            )
        }
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.SUGGESTION_SHOWN,
                timestampMs = now,
                detail = "${type.key}:$reasonDetail".take(140)
            )
        )
        updated
    }

    fun recordPromptOutcome(
        type: AutoSuggestionType,
        outcome: PromptOutcome,
        targetVersionCode: Int = BuildConfig.VERSION_CODE,
        installedVersionCode: Int = BuildConfig.VERSION_CODE,
        isManual: Boolean = false
    ): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val channel = current.stateFor(type)
        val nextChannel = when (outcome) {
            PromptOutcome.ACCEPTED -> channel.copy(
                acceptedCount = channel.acceptedCount + 1,
                lastAcceptedAtMs = now,
                acceptedForVersionCode = when (type) {
                    AutoSuggestionType.UPDATE_APP -> targetVersionCode
                    AutoSuggestionType.RATE_APP -> installedVersionCode
                    AutoSuggestionType.SHARE_APP -> installedVersionCode
                }
            )
            PromptOutcome.DISMISSED -> {
                val sameTargetDismiss = if (channel.lastTargetVersionCode == targetVersionCode) {
                    channel.dismissCountForTargetVersion + 1
                } else {
                    1
                }
                val autoSilenceUpdateVersion = type == AutoSuggestionType.UPDATE_APP && sameTargetDismiss >= 2
                channel.copy(
                    dismissCount = channel.dismissCount + 1,
                    dismissCountForTargetVersion = sameTargetDismiss,
                    lastTargetVersionCode = targetVersionCode,
                    dismissedForVersionCode = if (autoSilenceUpdateVersion) targetVersionCode else channel.dismissedForVersionCode
                )
            }
            PromptOutcome.OPTED_OUT -> channel.copy(
                dismissCount = channel.dismissCount + 1,
                optedOut = type != AutoSuggestionType.UPDATE_APP,
                dismissedForVersionCode = if (type == AutoSuggestionType.UPDATE_APP) targetVersionCode else channel.dismissedForVersionCode
            )
        }

        val updated = when (type) {
            AutoSuggestionType.UPDATE_APP -> current.copy(updateState = nextChannel)
            AutoSuggestionType.RATE_APP -> current.copy(rateState = nextChannel)
            AutoSuggestionType.SHARE_APP -> current.copy(shareState = nextChannel)
        }
        saveSnapshotInternal(updated)

        val eventType = if (isManual) {
            when (type) {
                AutoSuggestionType.UPDATE_APP -> AppEventType.MANUAL_UPDATE_CHECKED
                AutoSuggestionType.RATE_APP -> AppEventType.MANUAL_APP_RATED
                AutoSuggestionType.SHARE_APP -> AppEventType.MANUAL_APP_SHARED
            }
        } else {
            when (outcome) {
                PromptOutcome.ACCEPTED -> AppEventType.SUGGESTION_ACCEPTED
                PromptOutcome.DISMISSED -> AppEventType.SUGGESTION_DISMISSED
                PromptOutcome.OPTED_OUT -> AppEventType.SUGGESTION_OPTED_OUT
            }
        }
        appendEventInternal(
            LoggedAppEvent(
                type = eventType,
                timestampMs = now,
                detail = "${type.key}:${outcome.name.lowercase()}"
            )
        )
        updated
    }

    fun logEvaluationDiagnostic(detail: String) = synchronized(lock) {
        val now = clock()
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.SUGGESTION_EVALUATED,
                timestampMs = now,
                detail = detail.take(140)
            )
        )
    }

    fun recordDonationBannerDismissed(): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val updated = current.copy(
            donationState = current.donationState.copy(bannerDismissedAtMs = now)
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.DONATION_BANNER_DISMISSED,
                timestampMs = now,
                detail = "cooldown_14d"
            )
        )
        updated
    }

    fun recordDonationPostOpNudgeDismissed(): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val updated = current.copy(
            donationState = current.donationState.copy(postOpNudgeDismissedAtMs = now)
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.DONATION_POST_OP_NUDGE_DISMISSED,
                timestampMs = now,
                detail = "cooldown_48h"
            )
        )
        updated
    }

    fun recordDonationAutoPromptShown(reasonDetail: String): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val cutoff30d = now - TimeUnit.DAYS.toMillis(30)
        val trimmedTimestamps = (current.recentPromptTimestampsMs.filter { it >= cutoff30d } + now).takeLast(12)
        val updated = current.copy(
            promptsShownThisSession = current.promptsShownThisSession + 1,
            lastAnyPromptShownAtMs = now,
            sessionsAtLastAnyPrompt = current.sessionCount,
            recentPromptTimestampsMs = trimmedTimestamps,
            donationState = current.donationState.copy(autoPromptLastShownAtMs = now)
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.DONATION_AUTO_PROMPT_SHOWN,
                timestampMs = now,
                detail = reasonDetail.take(140)
            )
        )
        updated
    }

    fun recordDonationAutoPromptOutcome(
        openedDialog: Boolean,
        optOut: Boolean = false
    ): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val prev = current.donationState
        val next = when {
            optOut -> prev.copy(
                autoPromptDismissCount = prev.autoPromptDismissCount + 1,
                optedOut = true
            )
            openedDialog -> prev
            else -> prev.copy(
                autoPromptDismissCount = prev.autoPromptDismissCount + 1,
                bannerDismissedAtMs = maxOf(prev.bannerDismissedAtMs, now)
            )
        }
        val updated = current.copy(donationState = next)
        saveSnapshotInternal(updated)
        if (!openedDialog) {
            appendEventInternal(
                LoggedAppEvent(
                    type = AppEventType.DONATION_AUTO_PROMPT_DISMISSED,
                    timestampMs = now,
                    detail = if (optOut) "opted_out" else "dismissed_30d"
                )
            )
        }
        updated
    }

    fun recordMilestoneCelebrated(milestone: Int): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val updated = current.copy(
            donationState = current.donationState.copy(
                lastCelebratedMilestone = maxOf(current.donationState.lastCelebratedMilestone, milestone)
            )
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.DONATION_MILESTONE_SHOWN,
                timestampMs = now,
                detail = "tasks=$milestone",
                scoreOrMetric = milestone
            )
        )
        updated
    }

    fun activateActiveSupporter(channel: String): EngagementStatsSnapshot = synchronized(lock) {
        val now = clock()
        val current = loadSnapshotInternal()
        val updated = current.copy(
            donationState = current.donationState.copy(
                isActiveSupporter = true,
                supporterChannel = channel,
                supporterSinceMs = if (current.donationState.supporterSinceMs > 0L) {
                    current.donationState.supporterSinceMs
                } else {
                    now
                }
            )
        )
        saveSnapshotInternal(updated)
        appendEventInternal(
            LoggedAppEvent(
                type = AppEventType.DONATION_SUPPORTER_ACTIVATED,
                timestampMs = now,
                detail = channel.take(80)
            )
        )
        updated
    }

    private fun formatDay(timeMs: Long): String = synchronized(dateFormat) {
        dateFormat.format(Date(timeMs))
    }

    private fun appendEventInternal(event: LoggedAppEvent) {
        try {
            Log.d(TAG, "${event.type.wireName} | ${event.detail} | metric=${event.scoreOrMetric ?: "-"}")
        } catch (_: Exception) {
            // Ignored in pure-JVM unit tests where android.util.Log is unmocked
        }
        val existing = loadEventsInternal().toMutableList()
        existing.add(0, event)
        val trimmed = existing.take(MAX_LOG_ENTRIES)
        val encoded = trimmed.joinToString("\n") { item ->
            listOf(
                item.type.name,
                item.timestampMs.toString(),
                encodeField(item.detail),
                item.scoreOrMetric?.toString() ?: ""
            ).joinToString("|")
        }
        store.putString(KEY_EVENT_LOG, encoded)
    }

    private fun loadEventsInternal(): List<LoggedAppEvent> {
        val raw = store.getString(KEY_EVENT_LOG) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 3) return@mapNotNull null
                val type = runCatching { AppEventType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
                val ts = parts[1].toLongOrNull() ?: return@mapNotNull null
                val detail = decodeField(parts[2])
                val metric = parts.getOrNull(3)?.takeIf { it.isNotBlank() }?.toIntOrNull()
                LoggedAppEvent(
                    type = type,
                    timestampMs = ts,
                    detail = detail,
                    scoreOrMetric = metric
                )
            }
            .toList()
    }

    private fun loadSnapshotInternal(): EngagementStatsSnapshot {
        val raw = store.getString(KEY_SNAPSHOT_JSON) ?: return EngagementStatsSnapshot()
        if (raw.isBlank()) return EngagementStatsSnapshot()
        val map = raw.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null else pair.substring(0, idx) to decodeField(pair.substring(idx + 1))
            }
            .toMap()
        if (map.isEmpty()) return EngagementStatsSnapshot()

        val timestamps = map["recentPromptTimestampsMs"]
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?: emptyList()
        val highDelightEnum = map["lastHighDelightEvent"]
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { AppEventType.valueOf(it) }.getOrNull() }

        return EngagementStatsSnapshot(
            firstInstallAtMs = map["firstInstallAtMs"]?.toLongOrNull() ?: 0L,
            sessionCount = map["sessionCount"]?.toIntOrNull() ?: 0,
            distinctActiveDaysCount = map["distinctActiveDaysCount"]?.toIntOrNull() ?: 0,
            lastActiveDayIso = map["lastActiveDayIso"].orEmpty(),
            currentSessionStartMs = map["currentSessionStartMs"]?.toLongOrNull() ?: 0L,
            currentSessionPositiveActions = map["currentSessionPositiveActions"]?.toIntOrNull() ?: 0,
            totalPositiveActions = map["totalPositiveActions"]?.toIntOrNull() ?: 0,
            highDelightCount = map["highDelightCount"]?.toIntOrNull() ?: 0,
            lastHighDelightAtMs = map["lastHighDelightAtMs"]?.toLongOrNull() ?: 0L,
            lastHighDelightEvent = highDelightEnum,
            lastFrustrationAtMs = map["lastFrustrationAtMs"]?.toLongOrNull() ?: 0L,
            lastCardSharedAtMs = map["lastCardSharedAtMs"]?.toLongOrNull() ?: 0L,
            promptsShownThisSession = map["promptsShownThisSession"]?.toIntOrNull() ?: 0,
            lastAnyPromptShownAtMs = map["lastAnyPromptShownAtMs"]?.toLongOrNull() ?: 0L,
            sessionsAtLastAnyPrompt = map["sessionsAtLastAnyPrompt"]?.toIntOrNull() ?: -100,
            recentPromptTimestampsMs = timestamps,
            updateState = parseChannel(map, "u_"),
            rateState = parseChannel(map, "r_"),
            shareState = parseChannel(map, "s_"),
            donationState = parseDonation(map)
        )
    }

    private fun saveSnapshotInternal(snapshot: EngagementStatsSnapshot) {
        val pairs = linkedMapOf(
            "firstInstallAtMs" to snapshot.firstInstallAtMs.toString(),
            "sessionCount" to snapshot.sessionCount.toString(),
            "distinctActiveDaysCount" to snapshot.distinctActiveDaysCount.toString(),
            "lastActiveDayIso" to snapshot.lastActiveDayIso,
            "currentSessionStartMs" to snapshot.currentSessionStartMs.toString(),
            "currentSessionPositiveActions" to snapshot.currentSessionPositiveActions.toString(),
            "totalPositiveActions" to snapshot.totalPositiveActions.toString(),
            "highDelightCount" to snapshot.highDelightCount.toString(),
            "lastHighDelightAtMs" to snapshot.lastHighDelightAtMs.toString(),
            "lastHighDelightEvent" to (snapshot.lastHighDelightEvent?.name ?: ""),
            "lastFrustrationAtMs" to snapshot.lastFrustrationAtMs.toString(),
            "lastCardSharedAtMs" to snapshot.lastCardSharedAtMs.toString(),
            "promptsShownThisSession" to snapshot.promptsShownThisSession.toString(),
            "lastAnyPromptShownAtMs" to snapshot.lastAnyPromptShownAtMs.toString(),
            "sessionsAtLastAnyPrompt" to snapshot.sessionsAtLastAnyPrompt.toString(),
            "recentPromptTimestampsMs" to snapshot.recentPromptTimestampsMs.joinToString(",")
        )
        putChannel(pairs, "u_", snapshot.updateState)
        putChannel(pairs, "r_", snapshot.rateState)
        putChannel(pairs, "s_", snapshot.shareState)
        putDonation(pairs, snapshot.donationState)

        val encoded = pairs.entries.joinToString("&") { (k, v) -> "$k=${encodeField(v)}" }
        store.putString(KEY_SNAPSHOT_JSON, encoded)
    }

    private fun putDonation(target: MutableMap<String, String>, d: DonationSupportState) {
        target["d_isActiveSupporter"] = d.isActiveSupporter.toString()
        target["d_supporterChannel"] = d.supporterChannel
        target["d_supporterSinceMs"] = d.supporterSinceMs.toString()
        target["d_bannerDismissedAtMs"] = d.bannerDismissedAtMs.toString()
        target["d_postOpNudgeDismissedAtMs"] = d.postOpNudgeDismissedAtMs.toString()
        target["d_autoPromptLastShownAtMs"] = d.autoPromptLastShownAtMs.toString()
        target["d_autoPromptDismissCount"] = d.autoPromptDismissCount.toString()
        target["d_optedOut"] = d.optedOut.toString()
        target["d_lastCelebratedMilestone"] = d.lastCelebratedMilestone.toString()
    }

    private fun parseDonation(map: Map<String, String>): DonationSupportState = DonationSupportState(
        isActiveSupporter = map["d_isActiveSupporter"]?.toBooleanStrictOrNull() ?: false,
        supporterChannel = map["d_supporterChannel"].orEmpty(),
        supporterSinceMs = map["d_supporterSinceMs"]?.toLongOrNull() ?: 0L,
        bannerDismissedAtMs = map["d_bannerDismissedAtMs"]?.toLongOrNull() ?: 0L,
        postOpNudgeDismissedAtMs = map["d_postOpNudgeDismissedAtMs"]?.toLongOrNull() ?: 0L,
        autoPromptLastShownAtMs = map["d_autoPromptLastShownAtMs"]?.toLongOrNull() ?: 0L,
        autoPromptDismissCount = map["d_autoPromptDismissCount"]?.toIntOrNull() ?: 0,
        optedOut = map["d_optedOut"]?.toBooleanStrictOrNull() ?: false,
        lastCelebratedMilestone = map["d_lastCelebratedMilestone"]?.toIntOrNull() ?: 0
    )

    private fun putChannel(target: MutableMap<String, String>, prefix: String, c: PromptChannelState) {
        target["${prefix}lastShownAtMs"] = c.lastShownAtMs.toString()
        target["${prefix}sessionsAtLastShown"] = c.sessionsAtLastShown.toString()
        target["${prefix}dismissCount"] = c.dismissCount.toString()
        target["${prefix}acceptedCount"] = c.acceptedCount.toString()
        target["${prefix}lastAcceptedAtMs"] = c.lastAcceptedAtMs.toString()
        target["${prefix}optedOut"] = c.optedOut.toString()
        target["${prefix}dismissedForVersionCode"] = c.dismissedForVersionCode.toString()
        target["${prefix}acceptedForVersionCode"] = c.acceptedForVersionCode.toString()
        target["${prefix}dismissCountForTargetVersion"] = c.dismissCountForTargetVersion.toString()
        target["${prefix}lastTargetVersionCode"] = c.lastTargetVersionCode.toString()
    }

    private fun parseChannel(map: Map<String, String>, prefix: String): PromptChannelState = PromptChannelState(
        lastShownAtMs = map["${prefix}lastShownAtMs"]?.toLongOrNull() ?: 0L,
        sessionsAtLastShown = map["${prefix}sessionsAtLastShown"]?.toIntOrNull() ?: -100,
        dismissCount = map["${prefix}dismissCount"]?.toIntOrNull() ?: 0,
        acceptedCount = map["${prefix}acceptedCount"]?.toIntOrNull() ?: 0,
        lastAcceptedAtMs = map["${prefix}lastAcceptedAtMs"]?.toLongOrNull() ?: 0L,
        optedOut = map["${prefix}optedOut"]?.toBooleanStrictOrNull() ?: false,
        dismissedForVersionCode = map["${prefix}dismissedForVersionCode"]?.toIntOrNull() ?: 0,
        acceptedForVersionCode = map["${prefix}acceptedForVersionCode"]?.toIntOrNull() ?: 0,
        dismissCountForTargetVersion = map["${prefix}dismissCountForTargetVersion"]?.toIntOrNull() ?: 0,
        lastTargetVersionCode = map["${prefix}lastTargetVersionCode"]?.toIntOrNull() ?: 0
    )

    private fun encodeField(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8") }.getOrDefault(value)

    private fun decodeField(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

    private companion object {
        const val TAG = "AstralEventLog"
        const val MAX_LOG_ENTRIES = 120
        const val KEY_EVENT_LOG = "astral_event_log_v2"
        const val KEY_SNAPSHOT_JSON = "astral_engagement_snapshot_v2"
    }
}

enum class PromptOutcome {
    ACCEPTED,
    DISMISSED,
    OPTED_OUT
}
