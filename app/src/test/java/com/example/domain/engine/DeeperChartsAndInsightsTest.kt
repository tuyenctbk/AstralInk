package com.example.domain.engine

import com.example.data.model.OracleReading
import com.example.ui.theme.AstralAccentPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DeeperChartsAndInsightsTest {

    @Test
    fun natalHouseEngine_builds12WholeSignHousesAndComputesAspects() {
        val chart = AstrologyEngine.calculateChart(1994, 5, 18, 9)
        val aspects = NatalHouseEngine.calculateAspects(chart)
        val houses = NatalHouseEngine.buildHouses(chart, aspects)

        assertEquals(12, houses.size)
        assertEquals(chart.rising.sign, houses.first().sign)
        assertEquals("I", houses.first().romanNumeral)
        assertEquals("XII", houses.last().romanNumeral)

        val totalPlacements = houses.sumOf { it.placements.size }
        assertEquals(chart.allPlacements.size, totalPlacements)

        assertTrue(aspects.all { it.orbDegrees <= it.type.maxOrb })
    }

    @Test
    fun cosmicCalendarEngine_computesFullMonthAndHandlesMonthRollover() {
        val astro = AstrologyEngine.calculateChart(1994, 5, 18, 9)
        val bazi = BaZiEngine.calculateChart(1994, 5, 18, 9)
        val num = NumerologyEngine.calculateProfile("Minh", 1994, 5, 18)

        val month = CosmicCalendarEngine.calculateMonth(
            year = 2026,
            month = 12,
            birthYear = 1994,
            birthMonth = 5,
            birthDay = 18,
            astrology = astro,
            bazi = bazi,
            numerology = num
        )

        assertEquals(31, month.days.size)
        assertTrue(month.averageScore in 1..100)
        assertTrue(month.firstDayOffsetMonday in 0..6)
        assertEquals(month.days.count { it.isAuspicious }, month.auspiciousCount)
        assertTrue(month.fullMoonDays.isNotEmpty() || month.newMoonDays.isNotEmpty())

        assertEquals(2027 to 1, CosmicCalendarEngine.shiftMonth(2026, 12, 1))
        assertEquals(2025 to 12, CosmicCalendarEngine.shiftMonth(2026, 1, -1))
    }

    @Test
    fun journalInsightsEngine_extractsDreamMoodsFiltersAndFindsRecurringSymbols() {
        val entries = listOf(
            OracleReading(
                id = "d1",
                mode = "DREAM",
                question = "I saw a silver ocean and a bridge under the moon",
                drawnSummary = "Dream · Mystical Mood · Pisces Moon",
                interpretation = "Tides of intuition."
            ),
            OracleReading(
                id = "d2",
                mode = "DREAM",
                question = "Crossing an ocean bridge toward a quiet forest",
                drawnSummary = "Dream · Peaceful Mood (Local Reflex)",
                interpretation = "Gentle transition.",
                favorite = true
            ),
            OracleReading(
                id = "t1",
                mode = "TAROT",
                question = "Should I launch my studio this spring?",
                drawnSummary = "The Star · Upright",
                interpretation = "Stay patient and build steadily."
            )
        )

        assertEquals("Mystical", JournalInsightsEngine.extractDreamMood(entries[0]))
        assertEquals("Peaceful", JournalInsightsEngine.extractDreamMood(entries[1]))
        assertNull(JournalInsightsEngine.extractDreamMood(entries[2]))

        val moody = JournalInsightsEngine.filterEntries(
            entries = entries,
            modeFilter = "DREAM",
            dreamMoodFilter = "Peaceful",
            searchQuery = ""
        )
        assertEquals(1, moody.size)
        assertEquals("d2", moody.first().id)

        val symbols = JournalInsightsEngine.findRecurringSymbols(entries, maxSymbols = 6)
        assertTrue(symbols.any { it.keyword.equals("Ocean", ignoreCase = true) && it.count == 2 })
        assertTrue(symbols.any { it.keyword.equals("Bridge", ignoreCase = true) && it.count == 2 })
    }

    @Test
    fun astralAccentPalette_resolvesAllThreeVariantsWithFallback() {
        assertEquals(3, AstralAccentPalette.entries.size)
        assertEquals(AstralAccentPalette.GOLD, AstralAccentPalette.fromKey("GOLD"))
        assertEquals(AstralAccentPalette.AMETHYST, AstralAccentPalette.fromKey("amethyst"))
        assertEquals(AstralAccentPalette.JADE, AstralAccentPalette.fromKey("jade"))
        assertEquals(AstralAccentPalette.GOLD, AstralAccentPalette.fromKey("unknown"))
    }
}
