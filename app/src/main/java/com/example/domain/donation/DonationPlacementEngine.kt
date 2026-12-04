package com.example.domain.donation

import com.example.data.analytics.AppEventType
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.domain.engagement.AutoSuggestionEngine
import com.example.domain.engagement.SuggestionUiContext
import java.util.concurrent.TimeUnit

data class DonationPlacementDecision(
    val showHomeBanner: Boolean = false,
    val bannerReason: String = "",
    val showPostOperationCard: Boolean = false,
    val postOpReason: String = "",
    val showAutoPromptDialog: Boolean = false,
    val autoPromptReason: String = "",
    val activeMilestoneToCelebrate: Int? = null
)

/**
 * Pure, anti-annoyance donation placement engine implementing the lifecycle trigger strategy:
 * - Satisfaction safeguard: never shown to new/casual users, at app start, or after errors/quota limits.
 * - Home Screen Compact Banner: 3+ ops, 3+ launches, 2+ days since install; 14-day dismiss cooldown.
 * - Smart Auto-Prompt Dialog: 7+ ops, 4+ sessions, 2+ days since install; 30-day cooldown & session guardrails.
 * - Post-Operation Value Realization card & Milestones (10, 25, 50) suppressed immediately once user becomes Active Supporter.
 */
object DonationPlacementEngine {

    // Home banner thresholds
    const val BANNER_MIN_OPERATIONS: Int = 3
    const val BANNER_MIN_SESSIONS: Int = 3
    const val BANNER_MIN_DAYS_INSTALLED: Long = 2L
    val BANNER_DISMISS_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(14)

    // Post-operation subtle card thresholds
    const val POST_OP_MIN_OPERATIONS: Int = 3
    const val POST_OP_MIN_SESSIONS: Int = 2
    val POST_OP_COOLDOWN_MS: Long = TimeUnit.HOURS.toMillis(48)

    // Smart Auto-Prompt thresholds
    const val AUTO_PROMPT_MIN_OPERATIONS: Int = 7
    const val AUTO_PROMPT_MIN_SESSIONS: Int = 4
    const val AUTO_PROMPT_MIN_DAYS_INSTALLED: Long = 2L
    val AUTO_PROMPT_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(30)
    const val AUTO_PROMPT_MAX_DISMISSALS: Int = 3

    val MILESTONE_THRESHOLDS: List<Int> = listOf(10, 25, 50)

    fun evaluatePlacements(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        nowMs: Long
    ): DonationPlacementDecision {
        val donation = stats.donationState
        if (donation.isActiveSupporter) {
            return DonationPlacementDecision(
                bannerReason = "active_supporter",
                postOpReason = "active_supporter",
                autoPromptReason = "active_supporter"
            )
        }

        val inFrustration = stats.lastFrustrationAtMs > 0L &&
            (nowMs - stats.lastFrustrationAtMs) < AutoSuggestionEngine.FRUSTRATION_COOLDOWN_MS

        // 1. Compact Home Banner eligibility (visible on TodayScreen)
        val bannerResult = evaluateHomeBanner(stats, inFrustration, nowMs)

        // 2. Post-Operation Value Realization card eligibility
        val postOpResult = evaluatePostOperationCard(stats, inFrustration, nowMs)

        // 3. Milestone celebration (10, 25, 50 core operations)
        val milestone = if (!donation.optedOut && !inFrustration) {
            MILESTONE_THRESHOLDS
                .lastOrNull { stats.totalPositiveActions >= it && donation.lastCelebratedMilestone < it }
        } else {
            null
        }

        // 4. Smart Auto-Prompt Dialog eligibility
        val autoPromptResult = evaluateAutoPrompt(stats, ui, inFrustration, nowMs)

        return DonationPlacementDecision(
            showHomeBanner = bannerResult.first,
            bannerReason = bannerResult.second,
            showPostOperationCard = postOpResult.first,
            postOpReason = postOpResult.second,
            showAutoPromptDialog = autoPromptResult.first,
            autoPromptReason = autoPromptResult.second,
            activeMilestoneToCelebrate = milestone
        )
    }

    private fun evaluateHomeBanner(
        stats: EngagementStatsSnapshot,
        inFrustration: Boolean,
        nowMs: Long
    ): Pair<Boolean, String> {
        val d = stats.donationState
        return when {
            d.optedOut -> false to "opted_out"
            inFrustration -> false to "frustration_cooldown_24h"
            stats.totalPositiveActions < BANNER_MIN_OPERATIONS ->
                false to "needs_${BANNER_MIN_OPERATIONS}_operations"
            stats.sessionCount < BANNER_MIN_SESSIONS ->
                false to "needs_${BANNER_MIN_SESSIONS}_sessions"
            stats.daysSinceInstall(nowMs) < BANNER_MIN_DAYS_INSTALLED ->
                false to "needs_${BANNER_MIN_DAYS_INSTALLED}_days_installed"
            d.bannerDismissedAtMs > 0L && (nowMs - d.bannerDismissedAtMs) < BANNER_DISMISS_COOLDOWN_MS ->
                false to "banner_14d_dismiss_cooldown"
            d.autoPromptLastShownAtMs > 0L && (nowMs - d.autoPromptLastShownAtMs) < BANNER_DISMISS_COOLDOWN_MS ->
                false to "recent_auto_prompt_cooldown"
            else -> true to "verified_utility_banner"
        }
    }

    private fun evaluatePostOperationCard(
        stats: EngagementStatsSnapshot,
        inFrustration: Boolean,
        nowMs: Long
    ): Pair<Boolean, String> {
        val d = stats.donationState
        return when {
            d.optedOut -> false to "opted_out"
            inFrustration -> false to "frustration_cooldown_24h"
            stats.totalPositiveActions < POST_OP_MIN_OPERATIONS ->
                false to "needs_${POST_OP_MIN_OPERATIONS}_operations"
            stats.sessionCount < POST_OP_MIN_SESSIONS ->
                false to "needs_${POST_OP_MIN_SESSIONS}_sessions"
            d.postOpNudgeDismissedAtMs > 0L && (nowMs - d.postOpNudgeDismissedAtMs) < POST_OP_COOLDOWN_MS ->
                false to "post_op_48h_cooldown"
            d.bannerDismissedAtMs > 0L && (nowMs - d.bannerDismissedAtMs) < POST_OP_COOLDOWN_MS ->
                false to "recent_banner_dismiss_cooldown"
            else -> true to "value_realization_moment"
        }
    }

    private fun evaluateAutoPrompt(
        stats: EngagementStatsSnapshot,
        ui: SuggestionUiContext,
        inFrustration: Boolean,
        nowMs: Long
    ): Pair<Boolean, String> {
        val d = stats.donationState
        if (d.optedOut) return false to "opted_out"
        if (d.autoPromptDismissCount >= AUTO_PROMPT_MAX_DISMISSALS) {
            return false to "auto_silenced_after_${d.autoPromptDismissCount}_dismissals"
        }

        // Strict UI & App-start safety gates
        val uiBlock = when {
            ui.isSplashVisible -> "splash_visible"
            ui.hasModalOpen -> "another_modal_open"
            ui.isUserDrawing -> "user_drawing_signature"
            ui.isAiBusy -> "ai_request_in_flight"
            ui.triggerEvent == AppEventType.APP_SESSION_START -> "blocked_at_app_start"
            else -> null
        }
        if (uiBlock != null) return false to uiBlock

        val sessionElapsed = stats.elapsedInSessionMs(nowMs)
        return when {
            stats.promptsShownThisSession >= AutoSuggestionEngine.MAX_PROMPTS_PER_SESSION ->
                false to "session_cap_reached"
            sessionElapsed < AutoSuggestionEngine.MIN_SESSION_ELAPSED_MS ->
                false to "app_start_grace"
            stats.currentSessionPositiveActions < AutoSuggestionEngine.MIN_SESSION_POSITIVE_ACTIONS ->
                false to "awaiting_positive_session_action"
            inFrustration ->
                false to "frustration_cooldown_24h"
            stats.promptsInLast30Days(nowMs) >= AutoSuggestionEngine.MAX_PROMPTS_PER_30_DAYS ->
                false to "monthly_budget_exhausted"
            stats.lastAnyPromptShownAtMs > 0L &&
                (nowMs - stats.lastAnyPromptShownAtMs) < AutoSuggestionEngine.GLOBAL_MIN_COOLDOWN_MS ->
                false to "global_time_cooldown"
            stats.sessionsAtLastAnyPrompt >= 0 &&
                (stats.sessionCount - stats.sessionsAtLastAnyPrompt) < AutoSuggestionEngine.GLOBAL_MIN_SESSIONS_BETWEEN_PROMPTS ->
                false to "global_session_spacing"
            stats.totalPositiveActions < AUTO_PROMPT_MIN_OPERATIONS ->
                false to "needs_${AUTO_PROMPT_MIN_OPERATIONS}_operations"
            stats.sessionCount < AUTO_PROMPT_MIN_SESSIONS ->
                false to "needs_${AUTO_PROMPT_MIN_SESSIONS}_sessions"
            stats.daysSinceInstall(nowMs) < AUTO_PROMPT_MIN_DAYS_INSTALLED ->
                false to "needs_${AUTO_PROMPT_MIN_DAYS_INSTALLED}_days_installed"
            d.autoPromptLastShownAtMs > 0L && (nowMs - d.autoPromptLastShownAtMs) < AUTO_PROMPT_COOLDOWN_MS ->
                false to "donation_30d_cooldown"
            ui.triggerEvent?.isPositiveSignal != true ->
                false to "awaiting_post_task_trigger"
            else -> true to "high_utility_auto_prompt(${stats.totalPositiveActions}_ops)"
        }
    }
}
