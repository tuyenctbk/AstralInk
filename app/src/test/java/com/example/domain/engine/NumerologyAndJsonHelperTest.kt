package com.example.domain.engine

import com.example.data.ai.SignatureJsonHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NumerologyAndJsonHelperTest {

    @Test
    fun normalizeName_handlesVietnameseDiacriticsAndStrokeD() {
        assertEquals("NGUYENMINHANH", NumerologyEngine.normalizeNameToAsciiLetters("Nguyễn Minh Anh"))
        assertEquals("DANGTHUTHAO", NumerologyEngine.normalizeNameToAsciiLetters("Đặng Thu Thảo"))
        assertEquals("TRANQUOCBAO", NumerologyEngine.normalizeNameToAsciiLetters("Trần Quốc Bảo"))
        assertEquals("ASTRAL", NumerologyEngine.normalizeNameToAsciiLetters("   12345 !@#  "))
    }

    @Test
    fun calculateProfile_vietnameseNameMatchesAsciiEquivalent() {
        val fixedToday = Calendar.getInstance().apply { set(2026, Calendar.MAY, 15) }
        val accented = NumerologyEngine.calculateProfile("Đặng Thu Thảo", 1995, 8, 22, fixedToday)
        val ascii = NumerologyEngine.calculateProfile("Dang Thu Thao", 1995, 8, 22, fixedToday)

        assertEquals(ascii.lifePath, accented.lifePath)
        assertEquals(ascii.destinyNumber, accented.destinyNumber)
        assertEquals(ascii.soulUrge, accented.soulUrge)
        assertEquals(ascii.personalityNumber, accented.personalityNumber)
        assertEquals(ascii.chaldeanCompound, accented.chaldeanCompound)
    }

    @Test
    fun calculateProfile_clampsOutOfRangeDatesSafely() {
        val fixedToday = Calendar.getInstance().apply { set(2026, Calendar.MAY, 15) }
        val profile = NumerologyEngine.calculateProfile("Alex", 1800, 99, 0, fixedToday)
        assertTrue(profile.lifePath in 1..33)
        assertTrue(profile.personalDay in 1..9)
    }

    @Test
    fun signatureJsonHelper_stripsMarkdownFencesAndSurroundingProse() {
        val fenced = """
            Here is your analysis:
            ```json
            {"fengShuiScore": 84, "leadershipStyle": "Visionary"}
            ```
            Hope that helps!
        """.trimIndent()

        val cleaned = SignatureJsonHelper.normalizeJsonObject(fenced)
        assertEquals("""{"fengShuiScore": 84, "leadershipStyle": "Visionary"}""", cleaned)
    }

    @Test
    fun signatureJsonHelper_preservesCleanJsonAndLeavesNonJsonUnwrappedForFallback() {
        val clean = """{"fengShuiScore": 90}"""
        assertEquals(clean, SignatureJsonHelper.normalizeJsonObject("  $clean  "))
        assertEquals("not json at all", SignatureJsonHelper.normalizeJsonObject("  not json at all  "))
        assertEquals("", SignatureJsonHelper.normalizeJsonObject("   "))
    }
}
