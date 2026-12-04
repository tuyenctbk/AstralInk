package com.example.data.ai

import com.example.data.model.UsageQuotaRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageQuotaManagerTest {

    @Test
    fun atomicDeductIncrementsSpecificFeatureUntilExhausted() {
        var snapshot = QuotaSnapshot(dateIso = "2026-12-03")
        repeat(AiModelConfig.DAILY_BASE_QUOTA) { idx ->
            val feature = when (idx % 5) {
                0 -> AiFeature.SYNTHESIS
                1 -> AiFeature.VISION
                2 -> AiFeature.ORACLE
                3 -> AiFeature.CHAT
                else -> AiFeature.DREAM
            }
            val outcome = QuotaLedgerEngine.applyDeduct(snapshot, feature, "2026-12-03")
            assertTrue("Deduction #$idx should succeed", outcome.allowed)
            snapshot = outcome.snapshot
        }

        assertEquals(AiModelConfig.DAILY_BASE_QUOTA, snapshot.totalUsed)
        assertEquals(0, snapshot.remaining)
        assertTrue(snapshot.isExhausted)

        val denied = QuotaLedgerEngine.applyDeduct(snapshot, AiFeature.SYNTHESIS, "2026-12-03")
        assertFalse("Deduction beyond daily limit must be rejected atomically", denied.allowed)
        assertEquals(snapshot.totalUsed, denied.snapshot.totalUsed)
    }

    @Test
    fun atomicRefundRestoresCreditAndClampsAtZero() {
        val initial = QuotaSnapshot(dateIso = "2026-12-03", chatUsed = 1)
        val afterRefund = QuotaLedgerEngine.applyRefund(initial, AiFeature.CHAT, "2026-12-03")
        assertEquals(0, afterRefund.chatUsed)

        val afterSecondRefund = QuotaLedgerEngine.applyRefund(afterRefund, AiFeature.CHAT, "2026-12-03")
        assertEquals(0, afterSecondRefund.chatUsed)
    }

    @Test
    fun quotaLeaseMarkRefundedOncePreventsDoubleRefund() {
        val lease = QuotaLease(
            feature = AiFeature.VISION,
            dateIso = "2026-12-03",
            byokBypass = false
        )
        assertFalse(lease.isRefunded)
        assertTrue("First refund must succeed", lease.markRefundedOnce())
        assertTrue(lease.isRefunded)
        assertFalse("Second refund must be ignored (idempotent)", lease.markRefundedOnce())
    }

    @Test
    fun midnightRolloverResetsCountersAndPreservesEcoLite() {
        val yesterday = QuotaSnapshot(
            dateIso = "2026-12-02",
            synthesisUsed = 6,
            visionUsed = 4,
            oracleUsed = 3,
            chatUsed = 2,
            dreamUsed = 1,
            bonusGraceCredits = 3,
            graceClaimed = true,
            ecoLiteMode = true,
            fallbackCascadeCount = 2
        )

        val rolled = QuotaLedgerEngine.ensurePeriodFresh(yesterday, "2026-12-03")
        assertEquals("2026-12-03", rolled.dateIso)
        assertEquals(0, rolled.totalUsed)
        assertEquals(0, rolled.bonusGraceCredits)
        assertFalse(rolled.graceClaimed)
        assertTrue("Eco Lite preference must survive midnight rollover", rolled.ecoLiteMode)
    }

    @Test
    fun graceCreditsCanOnlyBeClaimedOncePerDay() {
        val start = QuotaSnapshot(dateIso = "2026-12-03", synthesisUsed = AiModelConfig.DAILY_BASE_QUOTA)
        assertTrue(start.isExhausted)

        val first = QuotaLedgerEngine.applyClaimGrace(start, "2026-12-03")
        assertTrue(first.allowed)
        assertEquals(AiModelConfig.GRACE_CREDITS_AMOUNT, first.snapshot.bonusGraceCredits)
        assertEquals(AiModelConfig.GRACE_CREDITS_AMOUNT, first.snapshot.remaining)
        assertTrue(first.snapshot.graceClaimed)

        val second = QuotaLedgerEngine.applyClaimGrace(first.snapshot, "2026-12-03")
        assertFalse(second.allowed)
        assertEquals(AiModelConfig.GRACE_CREDITS_AMOUNT, second.snapshot.bonusGraceCredits)
    }

    @Test
    fun byokBypassDoesNotConsumeFreeTierQuota() {
        val exhausted = QuotaSnapshot(
            dateIso = "2026-12-03",
            synthesisUsed = AiModelConfig.DAILY_BASE_QUOTA,
            byokActive = true
        )
        val outcome = QuotaLedgerEngine.applyDeduct(
            snapshot = exhausted,
            feature = AiFeature.SYNTHESIS,
            todayIso = "2026-12-03",
            byokBypass = true
        )
        assertTrue(outcome.allowed)
        assertEquals(AiModelConfig.DAILY_BASE_QUOTA, outcome.snapshot.synthesisUsed)
    }

    @Test
    fun offlineLocalMirrorMergesSafelyWithRemoteFirestoreSnapshot() {
        val localOffline = QuotaSnapshot(
            dateIso = "2026-12-03",
            synthesisUsed = 4,
            chatUsed = 2,
            ecoLiteMode = false
        )
        val remote = UsageQuotaRecord(
            userId = "uid-1",
            dateIso = "2026-12-03",
            synthesisUsed = 2,
            visionUsed = 3,
            chatUsed = 2,
            ecoLiteMode = true,
            graceClaimed = true,
            bonusGraceCredits = 3
        )

        val merged = QuotaLedgerEngine.applyRemoteSnapshot(
            local = localOffline,
            remote = remote,
            todayIso = "2026-12-03",
            byokActive = false,
            maskedByokKey = "",
            preferServerExact = false
        )
        assertEquals(4, merged.synthesisUsed)
        assertEquals(3, merged.visionUsed)
        assertEquals(2, merged.chatUsed)
        assertTrue(merged.ecoLiteMode)
        assertTrue(merged.graceClaimed)
        assertEquals(3, merged.bonusGraceCredits)
    }

    @Test
    fun proxyEndpointValidatorAcceptsOnlyVerifiedHttpsFirebaseOrigins() {
        assertTrue(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "https://us-central1-tvnav-browser.cloudfunctions.net/geminiProxyHttp"
            )
        )
        assertTrue(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "https://geminiproxyhttp-abc123-uc.a.run.app"
            )
        )
        assertFalse(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "http://us-central1-tvnav-browser.cloudfunctions.net/geminiProxyHttp"
            )
        )
        assertFalse(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "https://169.254.169.254/latest/meta-data"
            )
        )
        assertFalse(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "https://evil.example.com/geminiProxyHttp"
            )
        )
        assertFalse(
            ProxyEndpointValidator.isAllowedFirebaseFunctionsUrl(
                "https://user:pass@us-central1-tvnav-browser.cloudfunctions.net/geminiProxyHttp"
            )
        )
    }
}
