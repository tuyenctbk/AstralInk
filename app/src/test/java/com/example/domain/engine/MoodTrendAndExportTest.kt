package com.example.domain.engine

import com.example.data.export.UserDataExporter
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodTrendAndExportTest {

    @Test
    fun buildFourteenDayTrend_returnsFourteenOrderedDaysWithGaps() {
        val entries = listOf(
            MoodCheckIn(dateIso = "2026-12-27", moodKey = "RADIANT", energyScore = 88),
            MoodCheckIn(dateIso = "2026-12-25", moodKey = "FOCUSED", energyScore = 76),
            MoodCheckIn(dateIso = "2026-12-14", moodKey = "BALANCED", energyScore = 65)
        )
        val trend = MoodAlignmentEngine.buildFourteenDayTrend(entries, todayIso = "2026-12-27")
        assertEquals(14, trend.size)
        assertEquals("2026-12-14", trend.first().dateIso)
        assertEquals("2026-12-27", trend.last().dateIso)
        assertEquals(88, trend.last().energyScore)
        assertEquals(DailyMood.RADIANT.score, trend.last().moodScore)
        assertNull(trend[12].energyScore) // 2026-12-26 unlogged
        assertEquals(76, trend[11].energyScore) // 2026-12-25 logged
        assertEquals(65, trend.first().energyScore)
    }

    @Test
    fun calculateStreakDays_handlesTodayYesterdayAndBrokenStreak() {
        val consecutiveToday = listOf(
            MoodCheckIn(dateIso = "2026-12-27", moodKey = "FOCUSED", energyScore = 80),
            MoodCheckIn(dateIso = "2026-12-26", moodKey = "BALANCED", energyScore = 70),
            MoodCheckIn(dateIso = "2026-12-25", moodKey = "RADIANT", energyScore = 90),
            MoodCheckIn(dateIso = "2026-12-23", moodKey = "DRAINED", energyScore = 40)
        )
        assertEquals(3, MoodAlignmentEngine.calculateStreakDays(consecutiveToday, "2026-12-27"))

        val aliveFromYesterday = listOf(
            MoodCheckIn(dateIso = "2026-12-26", moodKey = "BALANCED", energyScore = 70),
            MoodCheckIn(dateIso = "2026-12-25", moodKey = "RADIANT", energyScore = 90)
        )
        assertEquals(2, MoodAlignmentEngine.calculateStreakDays(aliveFromYesterday, "2026-12-27"))

        val broken = listOf(
            MoodCheckIn(dateIso = "2026-12-24", moodKey = "BALANCED", energyScore = 70)
        )
        assertEquals(0, MoodAlignmentEngine.calculateStreakDays(broken, "2026-12-27"))
    }

    @Test
    fun summarize_populatesTrendAndStreak() {
        val summary = MoodAlignmentEngine.summarize(
            entries = listOf(
                MoodCheckIn(dateIso = "2026-12-27", moodKey = "FOCUSED", energyScore = 80),
                MoodCheckIn(dateIso = "2026-12-26", moodKey = "FOCUSED", energyScore = 78)
            ),
            todayIso = "2026-12-27"
        )
        assertNotNull(summary.todayEntry)
        assertEquals(2, summary.currentStreakDays)
        assertEquals(14, summary.trendFourteen.size)
    }

    @Test
    fun userDataExporter_buildsExpectedJsonStructure() {
        val json = UserDataExporter.buildExportJson(
            profile = UserProfile(displayName = "Alex", birthYear = 1995, birthMonth = 4, birthDay = 12, birthHour = 9),
            moodCheckIns = listOf(MoodCheckIn(dateIso = "2026-12-27", moodKey = "RADIANT", energyScore = 86, note = "Clear sky")),
            savedBonds = listOf(CompatibilityRecord(id = "b1", partnerName = "Sam", overallScore = 84)),
            oracleReadings = listOf(OracleReading(id = "o1", mode = "TAROT", question = "Next step?", drawnSummary = "The Star")),
            signatureReadings = listOf(SignatureReading(id = "s1", fengShuiScore = 88, leadershipStyle = "Visionary")),
            exportedAtIso = "2026-12-27"
        )
        assertTrue(json.contains("\"app\": \"Astral Ink\""))
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"exportedDate\": \"2026-12-27\""))
        assertTrue(json.contains("\"displayName\": \"Alex\""))
        assertTrue(json.contains("\"moodKey\": \"RADIANT\""))
        assertTrue(json.contains("\"partnerName\": \"Sam\""))
        assertTrue(json.contains("\"drawnSummary\": \"The Star\""))
        assertTrue(json.contains("\"leadershipStyle\": \"Visionary\""))
    }
}
