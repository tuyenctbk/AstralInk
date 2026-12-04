package com.example.data.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AppEventLoggerTest {

    private class InMemoryStore : EngagementKeyValueStore {
        private val map = mutableMapOf<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    @Test
    fun `persists sessions, events, frustration timestamps, and channel outcomes across restarts`() {
        val sharedStore = InMemoryStore()
        var fakeTime = 1_760_000_000_000L

        val logger1 = AppEventLogger(sharedStore, clock = { fakeTime })
        val s1 = logger1.startSessionIfNeeded(installedVersionCode = 1)
        assertEquals(1, s1.sessionCount)
        assertEquals(1, s1.distinctActiveDaysCount)

        fakeTime += TimeUnit.MINUTES.toMillis(3)
        logger1.logEvent(AppEventType.SIGNATURE_ANALYZED, detail = "PRIMARY_CLOUD", scoreOrMetric = 84)
        logger1.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "tarot")
        logger1.recordPromptShown(AutoSuggestionType.UPDATE_APP, targetVersionCode = 2, reasonDetail = "test")
        logger1.recordPromptOutcome(AutoSuggestionType.UPDATE_APP, PromptOutcome.DISMISSED, targetVersionCode = 2, installedVersionCode = 1)

        // New instance simulates cold app restart on a later day
        fakeTime += TimeUnit.DAYS.toMillis(8)
        val logger2 = AppEventLogger(sharedStore, clock = { fakeTime })
        val s2 = logger2.startSessionIfNeeded(installedVersionCode = 1)
        assertEquals(2, s2.sessionCount)
        assertEquals(2, s2.distinctActiveDaysCount)
        assertEquals(0, s2.promptsShownThisSession)
        assertEquals(1, s2.totalPositiveActions)
        assertEquals(1, s2.highDelightCount)
        assertTrue(s2.lastFrustrationAtMs > 0L)
        assertEquals(1, s2.updateState.dismissCount)
        assertEquals(0, s2.updateState.dismissedForVersionCode)

        // Second dismissal for the same update target version auto-silences that version
        logger2.recordPromptOutcome(AutoSuggestionType.UPDATE_APP, PromptOutcome.DISMISSED, targetVersionCode = 2, installedVersionCode = 1)
        val afterSecondDismiss = logger2.getSnapshot()
        assertEquals(2, afterSecondDismiss.updateState.dismissedForVersionCode)

        // Opting out of Rate App persists permanent opt-out
        logger2.recordPromptOutcome(AutoSuggestionType.RATE_APP, PromptOutcome.OPTED_OUT, targetVersionCode = 1, installedVersionCode = 1)
        val afterOptOut = logger2.getSnapshot()
        assertTrue(afterOptOut.rateState.optedOut)
        assertFalse(afterOptOut.shareState.optedOut)

        val events = logger2.getRecentEvents()
        assertTrue(events.any { it.type == AppEventType.SIGNATURE_ANALYZED && it.scoreOrMetric == 84 })
        assertTrue(events.any { it.type == AppEventType.SUGGESTION_OPTED_OUT })
    }
}
