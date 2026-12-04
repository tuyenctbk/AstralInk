package com.example.domain.donation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun `builds PayPal preset and Ko-fi deep links accurately`() {
        assertEquals("https://paypal.me/AstralInkDev/3USD", DonationConfig.buildPayPalUrl(PayPalPreset.THREE))
        assertEquals("https://paypal.me/AstralInkDev/5USD", DonationConfig.buildPayPalUrl(PayPalPreset.FIVE))
        assertEquals("https://paypal.me/AstralInkDev/10USD", DonationConfig.buildPayPalUrl(PayPalPreset.TEN))
        assertEquals("https://paypal.me/AstralInkDev", DonationConfig.buildPayPalUrl(PayPalPreset.ANY))
        assertEquals("https://paypal.me/AstralInkDev/25USD", DonationConfig.buildPayPalUrl(PayPalPreset.ANY, customUsd = 25))
        assertEquals("https://ko-fi.com/astralindie", DonationConfig.buildKofiUrl())
    }

    @Test
    fun `encodes spec-compliant QR matrices for all PayPal presets and Ko-fi`() {
        val urls = listOf(
            DonationConfig.buildPayPalUrl(PayPalPreset.THREE),
            DonationConfig.buildPayPalUrl(PayPalPreset.FIVE),
            DonationConfig.buildPayPalUrl(PayPalPreset.TEN),
            DonationConfig.buildPayPalUrl(PayPalPreset.ANY),
            DonationConfig.buildKofiUrl()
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
            matrix
        }

        // Different amounts must yield distinct encoded QR patterns
        assertNotEquals(matrices[0], matrices[1])
        assertNotEquals(matrices[1], matrices[2])
        assertNotEquals(matrices[2], matrices[3])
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
