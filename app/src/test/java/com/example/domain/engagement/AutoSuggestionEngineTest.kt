package com.example.domain.engagement

import com.example.data.analytics.AppEventType
import com.example.data.analytics.AutoSuggestionType
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.data.analytics.PromptChannelState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AutoSuggestionEngineTest {

    private val dayMs = TimeUnit.DAYS.toMillis(1)
    private val now = 1_760_000_000_000L

    private fun matureStats(
        daysInstalled: Long = 6L,
        sessions: Int = 6,
        distinctDays: Int = 3,
        sessionElapsedSec: Long = 180L,
        sessionPositives: Int = 2,
        totalPositives: Int = 6,
        highDelightCount: Int = 2
    ): EngagementStatsSnapshot = EngagementStatsSnapshot(
        firstInstallAtMs = now - daysInstalled * dayMs,
        sessionCount = sessions,
        distinctActiveDaysCount = distinctDays,
        lastActiveDayIso = "2026-12-02",
        currentSessionStartMs = now - TimeUnit.SECONDS.toMillis(sessionElapsedSec),
        currentSessionPositiveActions = sessionPositives,
        totalPositiveActions = totalPositives,
        highDelightCount = highDelightCount,
        lastHighDelightAtMs = now - 5_000L,
        lastHighDelightEvent = AppEventType.SIGNATURE_ANALYZED
    )

    @Test
    fun `never triggers rate or any suggestion at app start`() {
        val stats = matureStats(sessionElapsedSec = 5L, sessionPositives = 0)
        val atStartEvent = AutoSuggestionEngine.evaluate(
            stats = stats,
            ui = SuggestionUiContext(triggerEvent = AppEventType.APP_SESSION_START, ritualStreakDays = 4),
            updateInfo = AppUpdateAvailability(1, "1.0", 2, "1.1"),
            nowMs = now
        )
        assertNull(atStartEvent.selectedSuggestion)
        assertEquals("blocked_at_app_start", atStartEvent.globalBlockReason)

        val duringGrace = AutoSuggestionEngine.evaluate(
            stats = matureStats(sessionElapsedSec = 45L, sessionPositives = 1),
            ui = SuggestionUiContext(triggerEvent = AppEventType.TAROT_COMPLETED, ritualStreakDays = 4),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertNull(duringGrace.selectedSuggestion)
        assertTrue(duringGrace.globalBlockReason?.startsWith("app_start_grace") == true)
    }

    @Test
    fun `never interrupts drawing, AI loading, splash, or open modals`() {
        val stats = matureStats()
        val upToDate = AppUpdateAvailability(1, "1.0", 1, "1.0")

        assertEquals(
            "user_drawing_signature",
            AutoSuggestionEngine.evaluate(stats, SuggestionUiContext(isUserDrawing = true), upToDate, now).globalBlockReason
        )
        assertEquals(
            "ai_request_in_flight",
            AutoSuggestionEngine.evaluate(stats, SuggestionUiContext(isAiBusy = true), upToDate, now).globalBlockReason
        )
        assertEquals(
            "another_modal_open",
            AutoSuggestionEngine.evaluate(stats, SuggestionUiContext(hasModalOpen = true), upToDate, now).globalBlockReason
        )
        assertEquals(
            "splash_visible",
            AutoSuggestionEngine.evaluate(stats, SuggestionUiContext(isSplashVisible = true), upToDate, now).globalBlockReason
        )
    }

    @Test
    fun `suppresses suggestions for 24 hours after AI error or quota frustration`() {
        val frustrated = matureStats().copy(lastFrustrationAtMs = now - TimeUnit.HOURS.toMillis(2))
        val decision = AutoSuggestionEngine.evaluate(
            stats = frustrated,
            ui = SuggestionUiContext(ritualStreakDays = 5, triggerEvent = AppEventType.TAROT_COMPLETED),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertNull(decision.selectedSuggestion)
        assertEquals("frustration_cooldown_24h", decision.globalBlockReason)
    }

    @Test
    fun `enforces strict session cap, 7-day global cooldown, and max 2 prompts per 30 days`() {
        val sameSession = matureStats().copy(promptsShownThisSession = 1)
        assertEquals(
            "session_cap_reached",
            AutoSuggestionEngine.evaluate(sameSession, SuggestionUiContext(ritualStreakDays = 4), AppUpdateAvailability(1, "1.0", 1, "1.0"), now).globalBlockReason
        )

        val recentGlobal = matureStats(sessions = 10).copy(
            lastAnyPromptShownAtMs = now - 5 * dayMs,
            sessionsAtLastAnyPrompt = 5
        )
        assertEquals(
            "global_time_cooldown",
            AutoSuggestionEngine.evaluate(recentGlobal, SuggestionUiContext(ritualStreakDays = 4), AppUpdateAvailability(1, "1.0", 1, "1.0"), now).globalBlockReason
        )

        val monthlyExhausted = matureStats(sessions = 20).copy(
            lastAnyPromptShownAtMs = now - 8 * dayMs,
            sessionsAtLastAnyPrompt = 10,
            recentPromptTimestampsMs = listOf(now - 22 * dayMs, now - 8 * dayMs)
        )
        assertEquals(
            "monthly_budget_exhausted",
            AutoSuggestionEngine.evaluate(monthlyExhausted, SuggestionUiContext(ritualStreakDays = 4), AppUpdateAvailability(1, "1.0", 1, "1.0"), now).globalBlockReason
        )
    }

    @Test
    fun `selects Rate App only after sustained multi-day engagement and silences after 2 dismissals`() {
        val eligible = matureStats(
            daysInstalled = 6L,
            sessions = 6,
            distinctDays = 3,
            totalPositives = 6,
            highDelightCount = 2
        ).copy(lastCardSharedAtMs = now - TimeUnit.HOURS.toMillis(3))

        val picked = AutoSuggestionEngine.evaluate(
            stats = eligible,
            ui = SuggestionUiContext(ritualStreakDays = 3, triggerEvent = AppEventType.SYNTHESIS_COMPLETED),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertEquals(AutoSuggestionType.RATE_APP, picked.selectedSuggestion)

        val dismissedTwice = eligible.copy(
            rateState = PromptChannelState(
                dismissCount = 2,
                lastShownAtMs = now - 35 * dayMs,
                sessionsAtLastShown = 1
            )
        )
        val blocked = AutoSuggestionEngine.evaluate(
            stats = dismissedTwice,
            ui = SuggestionUiContext(ritualStreakDays = 3, triggerEvent = AppEventType.SYNTHESIS_COMPLETED),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertNull(blocked.selectedSuggestion)
    }

    @Test
    fun `selects Share App on fresh high-delight moment when user has not shared card recently`() {
        val stats = matureStats(
            daysInstalled = 3L,
            sessions = 4,
            distinctDays = 2,
            totalPositives = 4,
            highDelightCount = 1
        )
        val shareDecision = AutoSuggestionEngine.evaluate(
            stats = stats,
            ui = SuggestionUiContext(ritualStreakDays = 2, triggerEvent = AppEventType.COMPATIBILITY_EVALUATED),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertEquals(AutoSuggestionType.SHARE_APP, shareDecision.selectedSuggestion)

        val sharedCardRecently = stats.copy(lastCardSharedAtMs = now - TimeUnit.HOURS.toMillis(6))
        val suppressedShare = AutoSuggestionEngine.evaluate(
            stats = sharedCardRecently,
            ui = SuggestionUiContext(ritualStreakDays = 2, triggerEvent = AppEventType.COMPATIBILITY_EVALUATED),
            updateInfo = AppUpdateAvailability(1, "1.0", 1, "1.0"),
            nowMs = now
        )
        assertNull(suppressedShare.selectedSuggestion)
    }

    @Test
    fun `update prompt triggers only when newer version is available and respects skip`() {
        val stats = matureStats(daysInstalled = 2L, sessions = 3, distinctDays = 1, totalPositives = 2, highDelightCount = 0)
        val updateDecision = AutoSuggestionEngine.evaluate(
            stats = stats,
            ui = SuggestionUiContext(currentScreen = "today", triggerEvent = AppEventType.PROFILE_SAVED),
            updateInfo = AppUpdateAvailability(installedVersionCode = 1, latestVersionCode = 2, latestVersionName = "1.1", isRecommended = true),
            nowMs = now
        )
        assertEquals(AutoSuggestionType.UPDATE_APP, updateDecision.selectedSuggestion)

        val skippedStats = stats.copy(updateState = PromptChannelState(dismissedForVersionCode = 2))
        val skippedDecision = AutoSuggestionEngine.evaluate(
            stats = skippedStats,
            ui = SuggestionUiContext(currentScreen = "today", triggerEvent = AppEventType.PROFILE_SAVED),
            updateInfo = AppUpdateAvailability(installedVersionCode = 1, latestVersionCode = 2, latestVersionName = "1.1"),
            nowMs = now
        )
        assertNull(skippedDecision.selectedSuggestion)
    }
}
