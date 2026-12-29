package com.example.domain.donation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun `builds PayPal preset and Ko-fi deep links accurately`() {
        assertEquals("", DonationConfig.buildPayPalUrl(PayPalPreset.FIVE, username = ""))
        assertEquals("", DonationConfig.buildKofiUrl(handle = ""))
        assertEquals("https://paypal.me/exampledev/3USD", DonationConfig.buildPayPalUrl(PayPalPreset.THREE, username = "exampledev"))
        assertEquals("https://paypal.me/exampledev/5USD", DonationConfig.buildPayPalUrl(PayPalPreset.FIVE, username = "exampledev"))
        assertEquals("https://paypal.me/exampledev/10USD", DonationConfig.buildPayPalUrl(PayPalPreset.TEN, username = "exampledev"))
        assertEquals("https://paypal.me/exampledev", DonationConfig.buildPayPalUrl(PayPalPreset.ANY, username = "exampledev"))
        assertEquals("https://paypal.me/exampledev/25USD", DonationConfig.buildPayPalUrl(PayPalPreset.ANY, customUsd = 25, username = "exampledev"))
        assertEquals("https://ko-fi.com/exampledev", DonationConfig.buildKofiUrl(handle = "exampledev"))
    }

    @Test
    fun `encodes spec-compliant QR matrices for all PayPal presets and Ko-fi`() {
        val urls = listOf(
            DonationConfig.buildPayPalUrl(PayPalPreset.THREE, username = "exampledev"),
            DonationConfig.buildPayPalUrl(PayPalPreset.FIVE, username = "exampledev"),
            DonationConfig.buildPayPalUrl(PayPalPreset.TEN, username = "exampledev"),
            DonationConfig.buildPayPalUrl(PayPalPreset.ANY, username = "exampledev"),
            DonationConfig.buildKofiUrl(handle = "exampledev")
        )

        val matrices = urls.map { url ->
            val matrix = QrCodeGenerator.encodeMatrix(url)
            assertTrue("QR version must be >= 2 for URL", matrix.version >= 2)
            assertEquals(17 + matrix.version * 4, matrix.size)

            // Verify all three 7x7 finder patterns
            assertFinderPattern(matrix, 0, 0)
            assertFinderPattern(matrix, matrix.size - 7, 0)
            assertFinderPattern(matrix, 0, matrix.size - 7)

            // Verify alternating timing patterns along row 6 and column 6
            for (i in 8 until matrix.size - 8) {
                val expectedDark = (i % 2 == 0)
                assertEquals("Row 6 timing mismatch at x=$i", expectedDark, matrix.isDark(i, 6))
                assertEquals("Col 6 timing mismatch at y=$i", expectedDark, matrix.isDark(6, i))
            }

            // Verify ISO dark module at (8, size - 8)
            assertTrue("Missing dark module", matrix.isDark(8, matrix.size - 8))

            // Verify both ISO/IEC 18004 format-information copies match identically and encode valid ECC-M BCH word
            val topLeftBits = readTopLeftFormatBits(matrix)
            val mirrorBits = readMirrorFormatBits(matrix)
            assertEquals("Top-left and mirror format bits must match", topLeftBits, mirrorBits)
            val validEccMFormatWords = (0..7).map { mask -> computeExpectedFormatBits(0b00, mask) }.toSet()
            assertTrue(
                "Format bits ${topLeftBits.toString(2)} must be a valid ECC-M BCH word",
                topLeftBits in validEccMFormatWords
            )
            matrix
        }

        // Different amounts must yield distinct encoded QR patterns
        assertNotEquals(matrices[0], matrices[1])
        assertNotEquals(matrices[1], matrices[2])
        assertNotEquals(matrices[2], matrices[3])
    }

    private fun readTopLeftFormatBits(matrix: QrCodeGenerator.QrMatrix): Int {
        var bits = 0
        for (i in 0..5) if (matrix.isDark(8, i)) bits = bits or (1 shl i)
        if (matrix.isDark(8, 7)) bits = bits or (1 shl 6)
        if (matrix.isDark(8, 8)) bits = bits or (1 shl 7)
        if (matrix.isDark(7, 8)) bits = bits or (1 shl 8)
        for (i in 9..14) if (matrix.isDark(14 - i, 8)) bits = bits or (1 shl i)
        return bits
    }

    private fun readMirrorFormatBits(matrix: QrCodeGenerator.QrMatrix): Int {
        val size = matrix.size
        var bits = 0
        for (i in 0..7) if (matrix.isDark(size - 1 - i, 8)) bits = bits or (1 shl i)
        for (i in 8..14) if (matrix.isDark(8, size - 15 + i)) bits = bits or (1 shl i)
        return bits
    }

    private fun computeExpectedFormatBits(eccLevelBits: Int, mask: Int): Int {
        val data = (eccLevelBits shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        return (((data shl 10) or rem) xor 0x5412) and 0x7FFF
    }

    private fun assertFinderPattern(matrix: QrCodeGenerator.QrMatrix, topX: Int, topY: Int) {
        for (dy in 0..6) {
            for (dx in 0..6) {
                val dark = matrix.isDark(topX + dx, topY + dy)
                val shouldBeDark = dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx in 2..4 && dy in 2..4)
                if (shouldBeDark) {
                    assertTrue("Finder dark expected at (${topX + dx},${topY + dy})", dark)
                } else {
                    assertFalse("Finder light expected at (${topX + dx},${topY + dy})", dark)
                }
            }
        }
    }
}
