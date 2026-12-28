package com.example.domain.engine

import com.example.data.model.MoodCheckIn
import com.example.ui.components.BirthDatePickerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodAlignmentAndDatePickerTest {

    @Test
    fun summarize_emptyEntries_returnsZeroes() {
        val summary = MoodAlignmentEngine.summarize(emptyList(), todayIso = "2026-12-27")
        assertNull(summary.todayEntry)
        assertEquals(0, summary.totalCheckIns)
        assertEquals(0, summary.alignmentPercent)
        assertTrue(summary.recentSeven.isEmpty())
    }

    @Test
    fun summarize_closelyAlignedMoods_producesHighAlignmentScore() {
        val entries = listOf(
            MoodCheckIn(dateIso = "2026-12-27", moodKey = "RADIANT", energyScore = 92, note = "Great flow"),
            MoodCheckIn(dateIso = "2026-12-26", moodKey = "FOCUSED", energyScore = 81, note = ""),
            MoodCheckIn(dateIso = "2026-12-25", moodKey = "BALANCED", energyScore = 69, note = "")
        )
        val summary = MoodAlignmentEngine.summarize(entries, todayIso = "2026-12-27")
        assertNotNull(summary.todayEntry)
        assertEquals("RADIANT", summary.todayEntry?.moodKey)
        assertEquals(3, summary.totalCheckIns)
        assertTrue("Expected alignment >= 95, got ${summary.alignmentPercent}", summary.alignmentPercent >= 95)
        assertEquals("2026-12-27", summary.recentSeven.first().dateIso)
    }

    @Test
    fun birthDatePickerHelper_roundTripsUtcDatesWithoutTimezoneDrift() {
        val testDates = listOf(
            Triple(1992, 8, 15),
            Triple(2000, 2, 29),
            Triple(1985, 1, 1),
            Triple(2026, 12, 31)
        )
        for ((y, m, d) in testDates) {
            val millis = BirthDatePickerHelper.toUtcEpochMillis(y, m, d)
            val (ry, rm, rd) = BirthDatePickerHelper.fromUtcEpochMillis(millis)
            assertEquals(Triple(y, m, d), Triple(ry, rm, rd))
        }
    }
}
