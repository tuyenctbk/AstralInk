package com.example.domain.engine

import com.example.data.export.UserDataExporter
import com.example.data.export.UserDataImporter
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonAndBackupTest {

    @Test
    fun moonPhaseEngine_matchesKnownNewMoonAndFullMoonAnchors() {
        // Known New Moon: 2000-01-06 18:14 UTC
        val newMoon = MoonPhaseEngine.calculate(947182440000L)
        assertEquals(MoonPhaseType.NEW_MOON, newMoon.type)
        assertEquals(0, newMoon.illuminationPercent)
        assertEquals(0, newMoon.daysToNewMoon)
        assertTrue(newMoon.daysToFullMoon in 14..15)

        // Half synodic cycle later (~14.765 days) => Full Moon
        val fullMoonMs = 947182440000L + (14.765 * 86_400_000.0).toLong()
        val fullMoon = MoonPhaseEngine.calculate(fullMoonMs)
        assertEquals(MoonPhaseType.FULL_MOON, fullMoon.type)
        assertTrue(fullMoon.illuminationPercent >= 98)
        assertEquals(0, fullMoon.daysToFullMoon)

        // Quarter moon (~7.38 days) => ~50% waxing
        val q1 = MoonPhaseEngine.calculate(947182440000L + (7.38 * 86_400_000.0).toLong())
        assertEquals(MoonPhaseType.FIRST_QUARTER, q1.type)
        assertTrue(q1.isWaxing)
        assertTrue(q1.illuminationPercent in 46..54)
    }

    @Test
    fun userDataImporter_roundTripsExporterJsonWithEscapedUnicode() {
        val profile = UserProfile(
            displayName = "Minh \"Astral\" Nguyễn",
            birthYear = 1994,
            birthMonth = 5,
            birthDay = 18,
            birthHour = 9
        )
        val moods = listOf(
            MoodCheckIn(dateIso = "2026-12-27", moodKey = "RADIANT", energyScore = 88, note = "Line 1\nLine 2"),
            MoodCheckIn(dateIso = "2026-12-26", moodKey = "FOCUSED", energyScore = 79, note = "Deep work day")
        )
        val bonds = listOf(
            CompatibilityRecord(
                id = "b1",
                partnerName = "Lan",
                partnerBirthYear = 1996,
                partnerBirthMonth = 8,
                partnerBirthDay = 11,
                bondType = "ROMANTIC",
                overallScore = 91,
                astrologyScore = 88,
                baziScore = 94,
                numerologyScore = 90,
                resonanceTitle = "Golden Resonance",
                aiInsight = "Strong Water-Wood flow."
            )
        )
        val readings = listOf(
            OracleReading(
                id = "o1",
                mode = "TAROT",
                question = "Next quarter focus?",
                drawnSummary = "I · The Magician",
                interpretation = "Act decisively on your strengths.",
                favorite = true
            )
        )
        val signatures = listOf(
            SignatureReading(
                id = "s1",
                fengShuiScore = 84,
                leadershipStyle = "Visionary",
                slantLabel = "Upward",
                summary = "Clear ascending terminal stroke.",
                strokeCount = 4,
                energyLeaks = listOf("Slight hesitation on initial loop")
            )
        )

        val json = UserDataExporter.buildExportJson(
            profile = profile,
            moodCheckIns = moods,
            savedBonds = bonds,
            oracleReadings = readings,
            signatureReadings = signatures,
            exportedAtIso = "2026-12-27"
        )

        val parsed = UserDataImporter.parseBackupJson(json).getOrThrow()
        assertEquals("2026-12-27", parsed.exportedDate)
        assertEquals("Minh \"Astral\" Nguyễn", parsed.profile?.displayName)
        assertEquals(2, parsed.moodCheckIns.size)
        assertEquals("Line 1\nLine 2", parsed.moodCheckIns.first().note)
        assertEquals(1, parsed.savedBonds.size)
        assertEquals("Lan", parsed.savedBonds.first().partnerName)
        assertEquals(1, parsed.oracleReadings.size)
        assertTrue(parsed.oracleReadings.first().favorite)
        assertEquals(1, parsed.signatureReadings.size)
        assertEquals(84, parsed.signatureReadings.first().fengShuiScore)
        assertEquals(5, parsed.totalRecords)
    }

    @Test
    fun userDataImporter_rejectsInvalidAppOrMalformedJson() {
        assertTrue(UserDataImporter.parseBackupJson("{broken").isFailure)
        assertTrue(UserDataImporter.parseBackupJson("""{"app":"OtherApp"}""").isFailure)
        assertTrue(UserDataImporter.parseBackupJson("   ").isFailure)
    }

    @Test
    fun monthlyMoodRecap_filtersTo30DaysAndFindsDominantMoodAndBestDay() {
        val entries = listOf(
            MoodCheckIn(dateIso = "2026-12-27", moodKey = "FOCUSED", energyScore = 80), // diff 0 (best!)
            MoodCheckIn(dateIso = "2026-12-25", moodKey = "FOCUSED", energyScore = 70), // diff 10
            MoodCheckIn(dateIso = "2026-12-20", moodKey = "RADIANT", energyScore = 60), // diff 34
            MoodCheckIn(dateIso = "2026-11-01", moodKey = "DRAINED", energyScore = 10)  // outside 30-day window
        )
        val recap = MoodAlignmentEngine.calculateMonthlyRecap(entries, todayIso = "2026-12-27")
        assertEquals(3, recap.daysLogged)
        assertEquals("FOCUSED", recap.topMoodKey)
        assertEquals(70, recap.avgEnergyScore)
        assertEquals("2026-12-27", recap.bestAlignedDateIso)
        assertFalse(recap.avgAlignmentPercent == 0)
    }
}
