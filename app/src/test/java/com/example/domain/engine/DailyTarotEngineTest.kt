package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTarotEngineTest {

    @Test
    fun drawForDate_isDeterministicForSameDateAndBirthProfile() {
        val first = DailyTarotEngine.drawForDate("2026-12-27", 1994, 5, 18)
        val second = DailyTarotEngine.drawForDate("2026-12-27", 1994, 5, 18)
        assertEquals(first, second)
        assertEquals("2026-12-27", first.dateIso)
        assertTrue(OracleCatalog.majorArcana.contains(first.card))
    }

    @Test
    fun drawForDate_variesAcrossDatesAndProfiles() {
        val uniqueCardsAcrossMonth = (1..30).map { day ->
            val iso = "2026-12-${day.toString().padStart(2, '0')}"
            DailyTarotEngine.drawForDate(iso, 1994, 5, 18).card.name
        }.toSet()
        assertTrue("Expected variety across 30 days, got ${uniqueCardsAcrossMonth.size}", uniqueCardsAcrossMonth.size >= 10)

        val profileResults = (1..15).map { day ->
            DailyTarotEngine.drawForDate("2026-12-27", 1990, 3, day)
        }.toSet()
        assertTrue("Expected variety across profiles, got ${profileResults.size}", profileResults.size >= 8)

        val reversedCount = (1..100).count { idx ->
            val y = 1980 + (idx % 40)
            val m = 1 + (idx % 12)
            val d = 1 + (idx % 28)
            DailyTarotEngine.drawForDate("2026-12-27", y, m, d).reversed
        }
        assertNotEquals(0, reversedCount)
        assertTrue("Expected balanced reversed ratio, got $reversedCount/100", reversedCount in 5..40)
    }
}
