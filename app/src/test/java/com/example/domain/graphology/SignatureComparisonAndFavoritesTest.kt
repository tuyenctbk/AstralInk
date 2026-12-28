package com.example.domain.graphology

import com.example.data.export.UserDataExporter
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignatureComparisonAndFavoritesTest {

    @Test
    fun compareLatestWithIndex_handlesLessThanTwoItems() {
        assertNull(SignatureComparisonEngine.compareLatestWithIndex(emptyList()))
        assertNull(
            SignatureComparisonEngine.compareLatestWithIndex(
                listOf(SignatureReading(id = "s1", fengShuiScore = 75))
            )
        )
    }

    @Test
    fun compareLatestWithIndex_computesDeltasAndChanges() {
        val latest = SignatureReading(
            id = "s2",
            fengShuiScore = 88,
            strokeCount = 5,
            slantLabel = "Ascending (+8°)",
            leadershipStyle = "Visionary Builder"
        )
        val baseline = SignatureReading(
            id = "s1",
            fengShuiScore = 74,
            strokeCount = 7,
            slantLabel = "Level (0°)",
            leadershipStyle = "Steady Anchor"
        )
        val comp = SignatureComparisonEngine.compareLatestWithIndex(listOf(latest, baseline), 1)
        assertNotNull(comp)
        assertEquals(14, comp!!.scoreDelta)
        assertEquals(-2, comp.strokeDelta)
        assertTrue(comp.slantChanged)
        assertTrue(comp.archetypeChanged)
        assertEquals("+14", SignatureComparisonEngine.formatSignedDelta(comp.scoreDelta))
        assertEquals("-2", SignatureComparisonEngine.formatSignedDelta(comp.strokeDelta))
        assertEquals("0", SignatureComparisonEngine.formatSignedDelta(0))
    }

    @Test
    fun compareLatestWithIndex_clampsOutOfRangeIndex() {
        val list = listOf(
            SignatureReading(id = "s3", fengShuiScore = 90),
            SignatureReading(id = "s2", fengShuiScore = 80),
            SignatureReading(id = "s1", fengShuiScore = 70)
        )
        val comp = SignatureComparisonEngine.compareLatestWithIndex(list, baselineIndex = 99)
        assertNotNull(comp)
        assertEquals("s1", comp!!.baseline.id)
        assertEquals(20, comp.scoreDelta)
        assertFalse(comp.slantChanged)
    }

    @Test
    fun exportJson_includesOracleFavoriteFlag() {
        val json = UserDataExporter.buildExportJson(
            profile = UserProfile(displayName = "Sam"),
            moodCheckIns = emptyList(),
            savedBonds = emptyList(),
            oracleReadings = listOf(
                OracleReading(id = "o1", mode = "TAROT", question = "Path?", drawnSummary = "The Sun", favorite = true),
                OracleReading(id = "o2", mode = "DREAM", question = "Ocean", drawnSummary = "Water", favorite = false)
            ),
            signatureReadings = emptyList(),
            exportedAtIso = "2026-12-27"
        )
        assertTrue(json.contains("\"favorite\": true"))
        assertTrue(json.contains("\"favorite\": false"))
    }
}
