package com.example.domain.engagement

import com.example.BuildConfig
import com.example.data.analytics.AppEventType
import com.example.data.analytics.AutoSuggestionType
import com.example.data.analytics.EngagementStatsSnapshot
import java.util.concurrent.TimeUnit

data class AppUpdateAvailability(
    val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    val installedVersionName: String = BuildConfig.VERSION_NAME,
    val latestVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val releaseNotes: String = "Includes refined astrological calculations, faster AI synthesis, and stability updates.",
    val isRecommended: Boolean = false
) {
    val isUpdateAvailable: Boolean
        get() = latestVersionCode > installedVersionCode
}

data class SuggestionUiContext(
    val currentScreen: String = "today",
    val isUserDrawing: Boolean = false,
    val isAiBusy: Boolean = false,
    val hasModalOpen: Boolean = false,
    val isSplashVisible: Boolean = false,
    val ritualStreakDays: Int = 1,
    val triggerEvent: AppEventType? = null
)

data class ChannelDecision(
    val type: AutoSuggestionType,
    val eligible: Boolean,
    val score: Int,
    val reason: String
)

data class SuggestionDecision(
    val selectedSuggestion: AutoSuggestionType? = null,
    val globalBlockReason: String? = null,
    val selectedScore: Int = 0,
    val selectedReason: String = "",
    val channelBreakdown: List<ChannelDecision> = emptyList()
)

/**
 * Pure, deterministic scheduling algorithm that picks the optimal non-intrusive moment
 * to surface Update, Share, or Rate suggestions while aggressively minimizing frequency
 * and eliminating app-start, post-error, and repetitive popup spam.
 */
object AutoSuggestionEngine {

    // Global anti-annoyance guardrails (strictly minimized popup frequency)
    val MIN_SESSION_ELAPSED_MS: Long = TimeUnit.SECONDS.toMillis(120)
    const val MIN_SESSION_POSITIVE_ACTIONS: Int = 1
    const val MAX_PROMPTS_PER_SESSION: Int = 1
    val GLOBAL_MIN_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(7)
    const val GLOBAL_MIN_SESSIONS_BETWEEN_PROMPTS: Int = 4
    const val MAX_PROMPTS_PER_30_DAYS: Int = 2
    val FRUSTRATION_COOLDOWN_MS: Long = TimeUnit.HOURS.toMillis(24)
    val RECENT_CARD_SHARE_SUPPRESSION_MS: Long = TimeUnit.HOURS.toMillis(72)

    // Per-type cooldowns & maturity requirements
    const val UPDATE_MIN_SESSIONS: Int = 3
    val UPDATE_DISMISS_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(10)
    const val UPDATE_DISMISS_MIN_SESSIONS: Int = 5

    const val RATE_MIN_DAYS_INSTALLED: Long = 5L
    const val RATE_MIN_SESSIONS: Int = 5
    const val RATE_MIN_DISTINCT_DAYS: Int = 3
    const val RATE_MIN_POSITIVE_ACTIONS: Int = 5
    val RATE_DISMISS_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(30)
    const val RATE_DISMISS_MIN_SESSIONS: Int = 8
    const val RATE_MAX_DISMISSALS_BEFORE_SILENCE: Int = 2

    const val SHARE_MIN_DAYS_INSTALLED: Long = 3L
    const val SHARE_MIN_SESSIONS: Int = 4
    const val SHARE_MIN_POSITIVE_ACTIONS: Int = 4
    val SHARE_DISMISS_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(21)
    const val SHARE_DISMISS_MIN_SESSIONS: Int = 6
    val SHARE_ACCEPTED_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(60)
    const val SHARE_MAX_DISMISSALS_BEFORE_SILENCE: Int = 2

    // Minimum readiness score (0..100) required so prompts only appear at high-confidence moments
    const val MIN_SELECTION_SCORE: Int = 74

    fun evaluate(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        updateInfo: AppUpdateAvailability,
        nowMs: Long
    ): SuggestionDecision {
        // 1. Safe UI state gates (never interrupt active work, splash, or existing modals)
        val uiBlock = when {
            ui.isSplashVisible -> "splash_visible"
            ui.hasModalOpen -> "another_modal_open"
            ui.isUserDrawing -> "user_drawing_signature"
            ui.isAiBusy -> "ai_request_in_flight"
            ui.triggerEvent == AppEventType.APP_SESSION_START -> "blocked_at_app_start"
            else -> null
        }
        if (uiBlock != null) {
            return SuggestionDecision(globalBlockReason = uiBlock)
        }

        // 2. App-start grace & per-session cap
        val sessionElapsed = stats.elapsedInSessionMs(nowMs)
        val globalBlock = when {
            stats.promptsShownThisSession >= MAX_PROMPTS_PER_SESSION ->
                "session_cap_reached"
            sessionElapsed < MIN_SESSION_ELAPSED_MS ->
                "app_start_grace (${sessionElapsed / 1000}s / ${MIN_SESSION_ELAPSED_MS / 1000}s)"
            stats.currentSessionPositiveActions < MIN_SESSION_POSITIVE_ACTIONS ->
                "awaiting_positive_session_action"
            stats.promptsInLast30Days(nowMs) >= MAX_PROMPTS_PER_30_DAYS ->
                "monthly_budget_exhausted"
            stats.lastAnyPromptShownAtMs > 0L && (nowMs - stats.lastAnyPromptShownAtMs) < GLOBAL_MIN_COOLDOWN_MS ->
                "global_time_cooldown"
            stats.sessionsAtLastAnyPrompt >= 0 && (stats.sessionCount - stats.sessionsAtLastAnyPrompt) < GLOBAL_MIN_SESSIONS_BETWEEN_PROMPTS ->
                "global_session_spacing"
            stats.lastFrustrationAtMs > 0L && (nowMs - stats.lastFrustrationAtMs) < FRUSTRATION_COOLDOWN_MS ->
                "frustration_cooldown_24h"
            else -> null
        }
        if (globalBlock != null) {
            return SuggestionDecision(globalBlockReason = globalBlock)
        }

        // 3. Evaluate each suggestion channel independently
        val candidates = listOf(
            evaluateUpdate(stats, ui, updateInfo, nowMs),
            evaluateRate(stats, ui, updateInfo, nowMs),
            evaluateShare(stats, ui, nowMs)
        )

        val winner = candidates
            .filter { it.eligible && it.score >= MIN_SELECTION_SCORE }
            .maxByOrNull { it.score }

        return SuggestionDecision(
            selectedSuggestion = winner?.type,
            selectedScore = winner?.score ?: 0,
            selectedReason = winner?.reason ?: "no_channel_above_threshold",
            channelBreakdown = candidates
        )
    }

    private fun evaluateUpdate(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        updateInfo: AppUpdateAvailability,
        nowMs: Long
    ): ChannelDecision {
        val state = stats.updateState
        if (!updateInfo.isUpdateAvailable) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "app_up_to_date")
        }
        if (stats.sessionCount < UPDATE_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "needs_${UPDATE_MIN_SESSIONS}_sessions")
        }
        if (state.acceptedForVersionCode >= updateInfo.latestVersionCode) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "already_opened_update")
        }
        if (state.dismissedForVersionCode >= updateInfo.latestVersionCode) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "skipped_version_${updateInfo.latestVersionName}")
        }
        if (state.lastShownAtMs > 0L && (nowMs - state.lastShownAtMs) < UPDATE_DISMISS_COOLDOWN_MS) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "update_7d_cooldown")
        }
        if (state.sessionsAtLastShown >= 0 && (stats.sessionCount - state.sessionsAtLastShown) < UPDATE_DISMISS_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.UPDATE_APP, false, 0, "update_4_session_spacing")
        }

        var score = 74
        if (ui.currentScreen == "today" || ui.currentScreen == "charts") score += 10
        if (updateInfo.isRecommended) score += 6
        if (state.lastTargetVersionCode == updateInfo.latestVersionCode) {
            score -= state.dismissCountForTargetVersion * 12
        }
        return ChannelDecision(
            type = AutoSuggestionType.UPDATE_APP,
            eligible = true,
            score = score.coerceIn(0, 100),
            reason = "update_available_v${updateInfo.latestVersionName}"
        )
    }

    private fun evaluateRate(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        updateInfo: AppUpdateAvailability,
        nowMs: Long
    ): ChannelDecision {
        val state = stats.rateState
        if (state.optedOut) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "user_opted_out")
        }
        if (state.acceptedForVersionCode >= updateInfo.installedVersionCode && state.acceptedCount > 0) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "already_rated")
        }
        if (state.dismissCount >= RATE_MAX_DISMISSALS_BEFORE_SILENCE) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "auto_silenced_after_${state.dismissCount}_dismissals")
        }
        if (stats.daysSinceInstall(nowMs) < RATE_MIN_DAYS_INSTALLED) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "needs_${RATE_MIN_DAYS_INSTALLED}_days_maturity")
        }
        if (stats.sessionCount < RATE_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "needs_${RATE_MIN_SESSIONS}_sessions")
        }
        if (stats.distinctActiveDaysCount < RATE_MIN_DISTINCT_DAYS) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "needs_${RATE_MIN_DISTINCT_DAYS}_active_days")
        }
        if (stats.totalPositiveActions < RATE_MIN_POSITIVE_ACTIONS) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "needs_${RATE_MIN_POSITIVE_ACTIONS}_readings")
        }
        if (state.lastShownAtMs > 0L && (nowMs - state.lastShownAtMs) < RATE_DISMISS_COOLDOWN_MS) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "rate_21d_cooldown")
        }
        if (state.sessionsAtLastShown >= 0 && (stats.sessionCount - state.sessionsAtLastShown) < RATE_DISMISS_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "rate_6_session_spacing")
        }
        if (ui.ritualStreakDays < 2 && stats.highDelightCount == 0) {
            return ChannelDecision(AutoSuggestionType.RATE_APP, false, 0, "awaiting_streak_or_delight")
        }

        var score = 62
        score += (stats.highDelightCount * 4).coerceAtMost(16)
        if (ui.ritualStreakDays >= 2) score += 8
        if (stats.currentSessionPositiveActions >= 2) score += 6
        if (ui.triggerEvent in setOf(
                AppEventType.SYNTHESIS_COMPLETED,
                AppEventType.TAROT_COMPLETED,
                AppEventType.ICHING_COMPLETED,
                AppEventType.SIGNATURE_ANALYZED
            )
        ) {
            score += 6
        }
        score -= state.dismissCount * 18

        return ChannelDecision(
            type = AutoSuggestionType.RATE_APP,
            eligible = true,
            score = score.coerceIn(0, 100),
            reason = "sustained_positive_engagement(score=${score.coerceIn(0, 100)})"
        )
    }

    private fun evaluateShare(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        nowMs: Long
    ): ChannelDecision {
        val state = stats.shareState
        if (state.optedOut) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "user_opted_out")
        }
        if (state.dismissCount >= SHARE_MAX_DISMISSALS_BEFORE_SILENCE) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "auto_silenced_after_${state.dismissCount}_dismissals")
        }
        if (stats.daysSinceInstall(nowMs) < SHARE_MIN_DAYS_INSTALLED) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "needs_${SHARE_MIN_DAYS_INSTALLED}_days_maturity")
        }
        if (stats.sessionCount < SHARE_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "needs_${SHARE_MIN_SESSIONS}_sessions")
        }
        if (stats.totalPositiveActions < SHARE_MIN_POSITIVE_ACTIONS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "needs_${SHARE_MIN_POSITIVE_ACTIONS}_readings")
        }
        if (stats.lastCardSharedAtMs > 0L && (nowMs - stats.lastCardSharedAtMs) < RECENT_CARD_SHARE_SUPPRESSION_MS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "already_shared_card_recently")
        }
        if (state.lastAcceptedAtMs > 0L && (nowMs - state.lastAcceptedAtMs) < SHARE_ACCEPTED_COOLDOWN_MS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "shared_app_45d_cooldown")
        }
        if (state.lastShownAtMs > 0L && (nowMs - state.lastShownAtMs) < SHARE_DISMISS_COOLDOWN_MS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "share_14d_cooldown")
        }
        if (state.sessionsAtLastShown >= 0 && (stats.sessionCount - state.sessionsAtLastShown) < SHARE_DISMISS_MIN_SESSIONS) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "share_5_session_spacing")
        }

        val freshDelightInWindow = stats.lastHighDelightAtMs > 0L &&
            (nowMs - stats.lastHighDelightAtMs) <= TimeUnit.MINUTES.toMillis(5)
        // Score-gated events (SIGNATURE_ANALYZED, COMPATIBILITY_EVALUATED) rely on freshDelightInWindow
        // populated by AppEventLogger when scoreOrMetric >= 72.
        val isHighDelightTrigger = ui.triggerEvent?.isHighDelight == true || freshDelightInWindow
        if (!isHighDelightTrigger) {
            return ChannelDecision(AutoSuggestionType.SHARE_APP, false, 0, "awaiting_moment_of_delight")
        }

        var score = 60
        if (isHighDelightTrigger) score += 16
        if (ui.ritualStreakDays >= 3) score += 6
        if (stats.currentSessionPositiveActions >= 2) score += 4
        score -= state.dismissCount * 16

        return ChannelDecision(
            type = AutoSuggestionType.SHARE_APP,
            eligible = true,
            score = score.coerceIn(0, 100),
            reason = "post_delight_share_moment(score=${score.coerceIn(0, 100)})"
        )
    }
}
