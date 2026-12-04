package com.example.domain.engine

import com.example.domain.voice.VoiceNarrationFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FengShuiAndVoiceTest {

    @Test
    fun compassNormalizeAndSignedDelta_handleWrapAroundCorrectly() {
        assertEquals(350f, FengShuiCompassEngine.normalizeAzimuth(-10f), 0.01f)
        assertEquals(15f, FengShuiCompassEngine.normalizeAzimuth(375f), 0.01f)
        assertEquals(20f, FengShuiCompassEngine.signedAngleDelta(350f, 10f), 0.01f)
        assertEquals(-20f, FengShuiCompassEngine.signedAngleDelta(10f, 350f), 0.01f)
    }

    @Test
    fun directionForAzimuth_mapsAllEightSectorsAccurately() {
        assertEquals(CompassDirection.NORTH, FengShuiCompassEngine.directionForAzimuth(0f))
        assertEquals(CompassDirection.NORTH, FengShuiCompassEngine.directionForAzimuth(355f))
        assertEquals(CompassDirection.NORTHEAST, FengShuiCompassEngine.directionForAzimuth(45f))
        assertEquals(CompassDirection.EAST, FengShuiCompassEngine.directionForAzimuth(92f))
        assertEquals(CompassDirection.SOUTHEAST, FengShuiCompassEngine.directionForAzimuth(135f))
        assertEquals(CompassDirection.SOUTH, FengShuiCompassEngine.directionForAzimuth(180f))
        assertEquals(CompassDirection.SOUTHWEST, FengShuiCompassEngine.directionForAzimuth(225f))
        assertEquals(CompassDirection.WEST, FengShuiCompassEngine.directionForAzimuth(270f))
        assertEquals(CompassDirection.NORTHWEST, FengShuiCompassEngine.directionForAzimuth(315f))
    }

    @Test
    fun evaluateHeading_detectsAuspiciousLockOnForUserChart() {
        val chart = BaZiEngine.calculateChart(1995, 8, 14, 10)
        val sectors = FengShuiCompassEngine.buildSectorMap(chart)
        assertEquals(8, sectors.size)
        val wealth = sectors.first { it.role == AuspiciousRole.SHENG_QI }

        val locked = FengShuiCompassEngine.evaluateHeading(wealth.direction.centerDeg + 5f, chart)
        assertTrue(locked.isLockedOnAuspicious)
        assertEquals(wealth.direction, locked.currentSector.direction)

        val cautious = sectors.firstOrNull { !it.role.isAuspicious }
        if (cautious != null) {
            val notLocked = FengShuiCompassEngine.evaluateHeading(cautious.direction.centerDeg, chart)
            assertFalse(notLocked.isLockedOnAuspicious)
        }
    }

    @Test
    fun voiceFormatter_sanitizesMarkdownAndSplitsLongTextCleanly() {
        val raw = """
            ## Today's Guidance
            - **Focus**: Lead with calm precision.
            * Keep your *timing* aligned | avoid haste.
        """.trimIndent()
        val spoken = VoiceNarrationFormatter.sanitizeForSpeech(raw)
        assertFalse(spoken.contains("#"))
        assertFalse(spoken.contains("*"))
        assertFalse(spoken.contains("|"))
        assertTrue(spoken.contains("Today's Guidance"))
        assertTrue(spoken.contains("Lead with calm precision"))

        val longText = List(40) { "Sentence number $it brings clarity and steady progress." }.joinToString(" ")
        val chunks = VoiceNarrationFormatter.splitIntoChunks(longText, maxChars = 300)
        assertTrue(chunks.size > 3)
        assertTrue(chunks.all { it.length <= 300 })
    }
}
