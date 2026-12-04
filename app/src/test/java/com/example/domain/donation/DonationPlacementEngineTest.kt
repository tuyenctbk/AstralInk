package com.example.domain.donation

import com.example.data.analytics.AppEventLogger
import com.example.data.analytics.AppEventType
import com.example.data.analytics.DonationSupportState
import com.example.data.analytics.EngagementKeyValueStore
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.domain.engagement.SuggestionUiContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class DonationPlacementEngineTest {

    private val dayMs = TimeUnit.DAYS.toMillis(1)
    private val now = 1_760_500_000_000L

    private class InMemoryStore : EngagementKeyValueStore {
        private val map = mutableMapOf<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    private fun stats(
        daysInstalled: Long = 3L,
        sessions: Int = 4,
        totalOps: Int = 7,
        sessionOps: Int = 1,
        sessionElapsedSec: Long = 150L,
        donationState: DonationSupportState = DonationSupportState(),
        lastFrustrationAtMs: Long = 0L
    ): EngagementStatsSnapshot = EngagementStatsSnapshot(
        firstInstallAtMs = now - daysInstalled * dayMs,
        sessionCount = sessions,
        distinctActiveDaysCount = daysInstalled.toInt().coerceAtLeast(1),
        lastActiveDayIso = "2026-12-02",
        currentSessionStartMs = now - TimeUnit.SECONDS.toMillis(sessionElapsedSec),
        currentSessionPositiveActions = sessionOps,
        totalPositiveActions = totalOps,
        lastFrustrationAtMs = lastFrustrationAtMs,
        donationState = donationState
    )

    @Test
    fun `never shows banner, post-op nudge, or auto-prompt for new or casual users`() {
        val brandNew = stats(daysInstalled = 0L, sessions = 1, totalOps = 1, sessionElapsedSec = 5L)
        val decision = DonationPlacementEngine.evaluatePlacements(
            stats = brandNew,
            ui = SuggestionUiContext(triggerEvent = AppEventType.APP_SESSION_START),
            nowMs = now
        )
        assertFalse(decision.showHomeBanner)
        assertFalse(decision.showPostOperationCard)
        assertFalse(decision.showAutoPromptDialog)
        assertNull(decision.activeMilestoneToCelebrate)
    }

    @Test
    fun `home banner appears at 3+ ops, 3+ sessions, 2+ days and respects 14-day dismiss cooldown`() {
        val eligible = stats(daysInstalled = 2L, sessions = 3, totalOps = 3)
        val shown = DonationPlacementEngine.evaluatePlacements(
            stats = eligible,
            ui = SuggestionUiContext(),
            nowMs = now
        )
        assertTrue(shown.showHomeBanner)

        val dismissedRecently = eligible.copy(
            donationState = DonationSupportState(bannerDismissedAtMs = now - 5 * dayMs)
        )
        val suppressed = DonationPlacementEngine.evaluatePlacements(
            stats = dismissedRecently,
            ui = SuggestionUiContext(),
            nowMs = now
        )
        assertFalse(suppressed.showHomeBanner)
        assertEquals("banner_14d_dismiss_cooldown", suppressed.bannerReason)

        val afterCooldown = eligible.copy(
            donationState = DonationSupportState(bannerDismissedAtMs = now - 15 * dayMs)
        )
        assertTrue(DonationPlacementEngine.evaluatePlacements(afterCooldown, SuggestionUiContext(), now).showHomeBanner)
    }

    @Test
    fun `smart auto-prompt requires 7+ ops, post-task trigger, 90s grace, and 30-day cooldown`() {
        val eligible = stats(daysInstalled = 3L, sessions = 4, totalOps = 7, sessionElapsedSec = 120L)
        val uiPostTask = SuggestionUiContext(triggerEvent = AppEventType.TAROT_COMPLETED)

        val promptYes = DonationPlacementEngine.evaluatePlacements(eligible, uiPostTask, now)
        assertTrue(promptYes.showAutoPromptDialog)

        val atAppStart = DonationPlacementEngine.evaluatePlacements(
            eligible.copy(currentSessionStartMs = now - 5_000L),
            SuggestionUiContext(triggerEvent = AppEventType.APP_SESSION_START),
            now
        )
        assertFalse(atAppStart.showAutoPromptDialog)

        val within30Days = eligible.copy(
            donationState = DonationSupportState(autoPromptLastShownAtMs = now - 12 * dayMs)
        )
        val blocked30d = DonationPlacementEngine.evaluatePlacements(within30Days, uiPostTask, now)
        assertFalse(blocked30d.showAutoPromptDialog)
        assertEquals("donation_30d_cooldown", blocked30d.autoPromptReason)
    }

    @Test
    fun `milestones trigger at 10, 25, 50 ops and frustration suppresses all nudges`() {
        val atTen = stats(totalOps = 10)
        assertEquals(10, DonationPlacementEngine.evaluatePlacements(atTen, SuggestionUiContext(), now).activeMilestoneToCelebrate)

        val celebratedTenNow25 = stats(
            totalOps = 25,
            donationState = DonationSupportState(lastCelebratedMilestone = 10)
        )
        assertEquals(25, DonationPlacementEngine.evaluatePlacements(celebratedTenNow25, SuggestionUiContext(), now).activeMilestoneToCelebrate)

        val frustrated = atTen.copy(lastFrustrationAtMs = now - TimeUnit.HOURS.toMillis(4))
        val blocked = DonationPlacementEngine.evaluatePlacements(frustrated, SuggestionUiContext(triggerEvent = AppEventType.SYNTHESIS_COMPLETED), now)
        assertFalse(blocked.showHomeBanner)
        assertFalse(blocked.showPostOperationCard)
        assertFalse(blocked.showAutoPromptDialog)
        assertNull(blocked.activeMilestoneToCelebrate)
    }

    @Test
    fun `active supporter badge permanently disables all donation banners, milestones, and auto-prompts`() {
        val supporterStats = stats(
            daysInstalled = 30L,
            sessions = 20,
            totalOps = 50,
            donationState = DonationSupportState(
                isActiveSupporter = true,
                supporterChannel = "PayPal & QR",
                supporterSinceMs = now - dayMs
            )
        )
        val decision = DonationPlacementEngine.evaluatePlacements(
            stats = supporterStats,
            ui = SuggestionUiContext(triggerEvent = AppEventType.SIGNATURE_ANALYZED),
            nowMs = now
        )
        assertFalse(decision.showHomeBanner)
        assertFalse(decision.showPostOperationCard)
        assertFalse(decision.showAutoPromptDialog)
        assertNull(decision.activeMilestoneToCelebrate)
        assertEquals("active_supporter", decision.bannerReason)
    }

    @Test
    fun `persists donation cooldowns, milestones, and active supporter status across restarts`() {
        val sharedStore = InMemoryStore()
        var fakeTime = now
        val logger1 = AppEventLogger(sharedStore, clock = { fakeTime })
        logger1.startSessionIfNeeded(1)
        fakeTime += TimeUnit.MINUTES.toMillis(3)

        logger1.recordDonationBannerDismissed()
        logger1.recordMilestoneCelebrated(10)
        logger1.recordDonationAutoPromptShown("7_ops")
        logger1.activateActiveSupporter("Ko-fi Tip Jar")

        // Cold restart simulated with second logger reading same store
        val logger2 = AppEventLogger(sharedStore, clock = { fakeTime + dayMs })
        val restored = logger2.getSnapshot()
        assertTrue(restored.donationState.isActiveSupporter)
        assertEquals("Ko-fi Tip Jar", restored.donationState.supporterChannel)
        assertEquals(10, restored.donationState.lastCelebratedMilestone)
        assertTrue(restored.donationState.bannerDismissedAtMs > 0L)
        assertTrue(restored.donationState.autoPromptLastShownAtMs > 0L)
        assertEquals(1, restored.promptsShownThisSession)
    }
}
