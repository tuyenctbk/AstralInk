package com.example.domain.donation

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level M, Versions 1..6)
 * so live PayPal/donation QR codes render reliably offline without external barcode dependencies.
 */
object QrCodeGenerator {

    data class QrMatrix(
        val version: Int,
        val size: Int,
        private val modules: BooleanArray
    ) {
        fun isDark(x: Int, y: Int): Boolean {
            if (x !in 0 until size || y !in 0 until size) return false
            return modules[y * size + x]
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is QrMatrix) return false
            return version == other.version && size == other.size && modules.contentEquals(other.modules)
        }

        override fun hashCode(): Int {
            var result = version
            result = 31 * result + size
            result = 31 * result + modules.contentHashCode()
            return result
        }
    }

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val dataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val alignmentPos: Int?
    )

    // ECC Level M specs for Versions 1..6
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 26, 16, 10, 1, null),
        VersionSpec(2, 25, 44, 28, 16, 1, 18),
        VersionSpec(3, 29, 70, 44, 26, 1, 22),
        VersionSpec(4, 33, 100, 64, 18, 2, 26),
        VersionSpec(5, 37, 134, 86, 24, 2, 30),
        VersionSpec(6, 41, 172, 108, 16, 4, 34)
    )

    // Precomputed GF(256) log / antilog tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    fun encodeMatrix(content: String): QrMatrix {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { rawBytes.size <= it.dataCodewords - 2 }
            ?: throw IllegalArgumentException("Content too long for QR V1-V6 M (${rawBytes.size} bytes)")

        val dataCodewords = buildDataCodewords(rawBytes, spec)
        val finalStream = interleaveBlocksWithEcc(dataCodewords, spec)
        val size = spec.size

        val bestModules = selectBestMaskedGrid(size, spec.alignmentPos, finalStream)
        return QrMatrix(version = spec.version, size = size, modules = bestModules)
    }

    fun renderQrBitmap(
        content: String,
        targetPixels: Int = 520,
        quietZoneModules: Int = 4,
        darkColor: Int = Color.BLACK,
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val matrix = encodeMatrix(content)
        val totalModules = matrix.size + quietZoneModules * 2
        val modulePx = (targetPixels / totalModules).coerceAtLeast(4)
        val imgSize = totalModules * modulePx
        val pixels = IntArray(imgSize * imgSize) { lightColor }

        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                if (matrix.isDark(mx, my)) {
                    val startX = (mx + quietZoneModules) * modulePx
                    val startY = (my + quietZoneModules) * modulePx
                    for (dy in 0 until modulePx) {
                        val rowOffset = (startY + dy) * imgSize + startX
                        for (dx in 0 until modulePx) {
                            pixels[rowOffset + dx] = darkColor
                        }
                    }
                }
            }
        }

        return Bitmap.createBitmap(imgSize, imgSize, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, imgSize, 0, 0, imgSize, imgSize)
        }
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.dataCodewords * 8)

        fun appendBits(value: Int, bitCount: Int) {
            for (i in bitCount - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit character count (valid for V1..V9)
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val maxBits = spec.dataCodewords * 8
        val terminatorBits = (maxBits - bits.size).coerceIn(0, 4)
        appendBits(0, terminatorBits)

        while (bits.size % 8 != 0) {
            bits.add(0)
        }

        val codewords = IntArray(spec.dataCodewords)
        var idx = 0
        var bitPos = 0
        while (bitPos < bits.size && idx < codewords.size) {
            var byteVal = 0
            for (k in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[bitPos + k]
            }
            codewords[idx++] = byteVal
            bitPos += 8
        }

        var padToggle = true
        while (idx < codewords.size) {
            codewords[idx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return codewords
    }

    private fun interleaveBlocksWithEcc(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val blockDataSize = spec.dataCodewords / spec.numBlocks
        val eccCount = spec.ecCodewordsPerBlock
        val generator = buildRsGenerator(eccCount)

        val dataBlocks = Array(spec.numBlocks) { b ->
            val offset = b * blockDataSize
            dataCodewords.copyOfRange(offset, offset + blockDataSize)
        }
        val eccBlocks = Array(spec.numBlocks) { b ->
            computeRsRemainder(dataBlocks[b], generator, eccCount)
        }

        val result = IntArray(spec.totalCodewords)
        var out = 0
        for (i in 0 until blockDataSize) {
            for (b in 0 until spec.numBlocks) {
                result[out++] = dataBlocks[b][i]
            }
        }
        for (i in 0 until eccCount) {
            for (b in 0 until spec.numBlocks) {
                result[out++] = eccBlocks[b][i]
            }
        }
        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun buildRsGenerator(degree: Int): IntArray {
        var poly = IntArray(degree) { if (it == degree - 1) 1 else 0 }
        var root = 1
        // Compute polynomial coefficients descending order [1, ..., c0]
        var coeffs = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(coeffs.size + 1)
            for (j in coeffs.indices) {
                next[j] = next[j] xor coeffs[j]
                next[j + 1] = next[j + 1] xor gfMul(coeffs[j], root)
            }
            coeffs = next
            root = gfMul(root, 2)
        }
        // Drop leading 1 (not needed in synthetic division) and store degree elements
        for (i in 0 until degree) {
            poly[i] = coeffs[i + 1]
        }
        return poly
    }

    private fun computeRsRemainder(data: IntArray, generator: IntArray, eccCount: Int): IntArray {
        val rem = IntArray(eccCount)
        for (byte in data) {
            val factor = byte xor rem[0]
            System.arraycopy(rem, 1, rem, 0, eccCount - 1)
            rem[eccCount - 1] = 0
            if (factor != 0) {
                for (i in 0 until eccCount) {
                    rem[i] = rem[i] xor gfMul(generator[i], factor)
                }
            }
        }
        return rem
    }

    private fun selectBestMaskedGrid(
        size: Int,
        alignmentPos: Int?,
        codewords: IntArray
    ): BooleanArray {
        val isFunction = BooleanArray(size * size)
        val baseGrid = BooleanArray(size * size)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            isFunction[y * size + x] = true
            baseGrid[y * size + x] = dark
        }

        // Finder patterns + 1-module white separator
        fun drawFinder(topX: Int, topY: Int) {
            for (dy in -1..7) {
                for (dx in -1..7) {
                    val xx = topX + dx
                    val yy = topY + dy
                    if (xx in 0 until size && yy in 0 until size) {
                        val inOuter = dx in 0..6 && dy in 0..6
                        val dark = inOuter && (
                            dx == 0 || dx == 6 || dy == 0 || dy == 6 ||
                                (dx in 2..4 && dy in 2..4)
                            )
                        setFunc(xx, yy, dark)
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(size - 7, 0)
        drawFinder(0, size - 7)

        // Alignment pattern (Versions 2..6 have one single bottom-right pattern)
        if (alignmentPos != null) {
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dark = kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1
                    setFunc(alignmentPos + dx, alignmentPos + dy, dark)
                }
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            if (!isFunction[6 * size + i]) setFunc(i, 6, dark)
            if (!isFunction[i * size + 6]) setFunc(6, i, dark)
        }

        // Dark module & reserve format info areas
        setFunc(8, size - 8, true)
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8 * size + i] = true
                isFunction[i * size + 8] = true
            }
        }
        for (i in 0 until 8) {
            isFunction[8 * size + (size - 1 - i)] = true
            isFunction[(size - 1 - i) * size + 8] = true
        }

        // Place data & ECC bits in standard zig-zag order
        var cwIdx = 0
        var bitIdx = 7
        var x = size - 1
        var upward = true
        while (x >= 1) {
            if (x == 6) x-- // Skip vertical timing column
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (colShift in 0..1) {
                    val col = x - colShift
                    val cell = y * size + col
                    if (!isFunction[cell]) {
                        val bit = if (cwIdx < codewords.size) {
                            ((codewords[cwIdx] ushr bitIdx) and 1) == 1
                        } else {
                            false
                        }
                        baseGrid[cell] = bit
                        bitIdx--
                        if (bitIdx < 0) {
                            bitIdx = 7
                            cwIdx++
                        }
                    }
                }
            }
            upward = !upward
            x -= 2
        }

        // Evaluate all 8 mask patterns and pick lowest ISO penalty
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestGrid = baseGrid

        for (mask in 0 until 8) {
            val candidate = baseGrid.copyOf()
            applyMaskAndFormat(candidate, isFunction, size, mask)
            val penalty = computePenalty(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestGrid = candidate
            }
        }
        // Best mask already placed in bestGrid
        if (bestMask >= 0) return bestGrid
        return bestGrid
    }

    private fun applyMaskAndFormat(
        grid: BooleanArray,
        isFunction: BooleanArray,
        size: Int,
        mask: Int
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunction[y * size + x]) {
                    val flip = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (y / 2 + x / 3) % 2 == 0
                        5 -> (x * y) % 2 + (x * y) % 3 == 0
                        6 -> (((x * y) % 2) + ((x * y) % 3)) % 2 == 0
                        else -> (((x + y) % 2) + ((x * y) % 3)) % 2 == 0
                    }
                    if (flip) {
                        grid[y * size + x] = !grid[y * size + x]
                    }
                }
            }
        }

        // ECC Level M indicator is 0b00; format data = (0b00 shl 3) or mask = mask (bits 0..2)
        val formatBits = computeBchFormatBits(eccLevelBits = 0b00, mask = mask)

        // Write 15 format bits around top-left finder (ISO/IEC 18004 Figure 25):
        // bits 0..5 at (8, 0..5), bit 6 at (8, 7), bit 7 at (8, 8), bit 8 at (7, 8), bits 9..14 at (5..0, 8)
        for (i in 0..5) {
            grid[i * size + 8] = ((formatBits ushr i) and 1) == 1
        }
        grid[7 * size + 8] = ((formatBits ushr 6) and 1) == 1
        grid[8 * size + 8] = ((formatBits ushr 7) and 1) == 1
        grid[8 * size + 7] = ((formatBits ushr 8) and 1) == 1
        for (i in 9..14) {
            grid[8 * size + (14 - i)] = ((formatBits ushr i) and 1) == 1
        }

        // Write mirror copy: bits 0..7 at (size-1..size-8, 8), bits 8..14 at (8, size-7..size-1)
        for (i in 0..7) {
            grid[8 * size + (size - 1 - i)] = ((formatBits ushr i) and 1) == 1
        }
        for (i in 8..14) {
            grid[(size - 15 + i) * size + 8] = ((formatBits ushr i) and 1) == 1
        }
    }

    private fun computeBchFormatBits(eccLevelBits: Int, mask: Int): Int {
        val data = (eccLevelBits shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412
        return bits and 0x7FFF
    }

    private fun computePenalty(grid: BooleanArray, size: Int): Int {
        var penalty = 0

        // Rule 1: 5+ adjacent same-color modules in row/col
        for (y in 0 until size) {
            var runLen = 1
            var prev = grid[y * size]
            for (x in 1 until size) {
                val cur = grid[y * size + x]
                if (cur == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runLen = 1
            var prev = grid[x]
            for (y in 1 until size) {
                val cur = grid[y * size + x]
                if (cur == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 solid blocks
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = grid[y * size + x]
                if (grid[y * size + x + 1] == c &&
                    grid[(y + 1) * size + x] == c &&
                    grid[(y + 1) * size + x + 1] == c
                ) {
                    penalty += 3
                }
            }
        }

        // Rule 4: balance of dark modules
        val darkCount = grid.count { it }
        val total = size * size
        val k = kotlin.math.abs((darkCount * 20 - total * 10) / total)
        penalty += k * 10

        return penalty
    }
}
