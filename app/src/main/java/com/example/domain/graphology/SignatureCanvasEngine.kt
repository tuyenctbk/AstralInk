package com.example.domain.graphology

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class TimedStrokePoint(
    val x: Float,
    val y: Float,
    val timeMs: Long
)

data class SignatureTelemetry(
    val strokeCount: Int,
    val liftOffCount: Int,
    val totalDurationMs: Long,
    val averageVelocityPxPerSec: Double,
    val baselineSlantDeg: Double,
    val slantLabel: String,
    val aspectRatio: Double,
    val finaleDirection: String
) {
    fun toPromptSummary(): String = buildString {
        appendLine("- Stroke count: $strokeCount (Lift-offs: $liftOffCount)")
        appendLine("- Signing duration: ${totalDurationMs}ms")
        appendLine("- Average stroke velocity: ${"%.1f".format(averageVelocityPxPerSec)} px/sec")
        appendLine("- Baseline slant angle: ${"%.1f".format(baselineSlantDeg)}° ($slantLabel)")
        appendLine("- Signature width/height ratio: ${"%.2f".format(aspectRatio)}")
        appendLine("- Closing stroke trajectory: $finaleDirection")
    }
}

object SignatureCanvasEngine {

    fun extractTelemetry(strokes: List<List<TimedStrokePoint>>): SignatureTelemetry {
        val validStrokes = strokes.filter { it.size >= 2 }
        if (validStrokes.isEmpty()) {
            return SignatureTelemetry(0, 0, 0L, 0.0, 0.0, "Insufficient strokes", 1.0, "Neutral")
        }

        val allPoints = validStrokes.flatten()
        val firstTime = allPoints.minOf { it.timeMs }
        val lastTime = allPoints.maxOf { it.timeMs }
        val durationMs = (lastTime - firstTime).coerceAtLeast(120L)

        var totalDist = 0.0
        var activeTimeMs = 0L
        for (stroke in validStrokes) {
            for (i in 1 until stroke.size) {
                val p0 = stroke[i - 1]
                val p1 = stroke[i]
                totalDist += hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble())
                activeTimeMs += (p1.timeMs - p0.timeMs).coerceIn(1L, 500L)
            }
        }
        val avgVel = if (activeTimeMs > 0) (totalDist / (activeTimeMs / 1000.0)) else 0.0

        val minX = allPoints.minOf { it.x }
        val maxX = allPoints.maxOf { it.x }
        val minY = allPoints.minOf { it.y }
        val maxY = allPoints.maxOf { it.y }
        val width = max(maxX - minX, 1f)
        val height = max(maxY - minY, 1f)
        val aspect = width.toDouble() / height.toDouble()

        // Linear regression on bottom-most points across horizontal buckets to measure baseline slant
        val bucketCount = 6
        val bucketPoints = mutableListOf<Pair<Double, Double>>()
        for (b in 0 until bucketCount) {
            val lo = minX + (width * b / bucketCount)
            val hi = minX + (width * (b + 1) / bucketCount)
            val pts = allPoints.filter { it.x in lo..hi }
            if (pts.isNotEmpty()) {
                val avgX = pts.map { it.x.toDouble() }.average()
                val baseY = pts.maxOf { it.y.toDouble() }
                bucketPoints.add(avgX to baseY)
            }
        }

        // Note: Android Canvas Y grows downward, so ascending visually means dy < 0
        val slantDeg = if (bucketPoints.size >= 2) {
            val meanX = bucketPoints.map { it.first }.average()
            val meanY = bucketPoints.map { it.second }.average()
            var num = 0.0
            var den = 0.0
            for ((x, y) in bucketPoints) {
                num += (x - meanX) * (meanY - y) // invert Y so positive = visually ascending
                den += (x - meanX) * (x - meanX)
            }
            if (den > 1e-3) Math.toDegrees(atan2(num, den)).coerceIn(-35.0, 35.0) else 0.0
        } else 0.0

        val slantLabel = when {
            slantDeg >= 3.5 -> "Ascending (+${"%.1f".format(slantDeg)}°)"
            slantDeg <= -3.5 -> "Descending (${"%.1f".format(slantDeg)}°)"
            else -> "Level (${"%.1f".format(slantDeg)}°)"
        }

        val lastStroke = validStrokes.last()
        val tailCount = min(5, lastStroke.size)
        val tailStart = lastStroke[lastStroke.size - tailCount]
        val tailEnd = lastStroke.last()
        val tailDy = tailStart.y - tailEnd.y // positive = visually upward
        val tailDx = tailEnd.x - tailStart.x
        val finaleDirection = when {
            tailDy > 14f && tailDx >= 0f -> "Upward Forward Flourish (Momentum)"
            tailDy < -14f -> "Downward Closing Drop"
            tailDx < -18f -> "Backward Return Loop"
            else -> "Steady Horizontal Finish"
        }

        return SignatureTelemetry(
            strokeCount = validStrokes.size,
            liftOffCount = (validStrokes.size - 1).coerceAtLeast(0),
            totalDurationMs = durationMs,
            averageVelocityPxPerSec = avgVel,
            baselineSlantDeg = slantDeg,
            slantLabel = slantLabel,
            aspectRatio = aspect,
            finaleDirection = finaleDirection
        )
    }

    fun renderToVisionBitmap(
        strokes: List<List<TimedStrokePoint>>,
        canvasWidth: Float,
        canvasHeight: Float
    ): Bitmap {
        val targetW = 768
        val targetH = 384
        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // High-contrast crisp ivory background + deep obsidian ink for optimal LLM vision clarity
        canvas.drawColor(Color.rgb(250, 247, 240))

        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 120, 125, 140)
            strokeWidth = 2f
        }
        canvas.drawLine(36f, targetH * 0.72f, targetW - 36f, targetH * 0.72f, guidePaint)

        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 22, 38)
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val safeW = max(canvasWidth, 1f)
        val safeH = max(canvasHeight, 1f)
        val scale = min(targetW / safeW, targetH / safeH)
        val offsetX = (targetW - safeW * scale) / 2f
        val offsetY = (targetH - safeH * scale) / 2f

        for (stroke in strokes) {
            if (stroke.size < 2) continue
            val path = Path()
            path.moveTo(stroke[0].x * scale + offsetX, stroke[0].y * scale + offsetY)
            for (i in 1 until stroke.size) {
                val prev = stroke[i - 1]
                val curr = stroke[i]
                val midX = ((prev.x + curr.x) / 2f) * scale + offsetX
                val midY = ((prev.y + curr.y) / 2f) * scale + offsetY
                path.quadTo(prev.x * scale + offsetX, prev.y * scale + offsetY, midX, midY)
            }
            val last = stroke.last()
            path.lineTo(last.x * scale + offsetX, last.y * scale + offsetY)
            canvas.drawPath(path, inkPaint)
        }
        return bmp
    }

    /**
     * Safely decodes and downscales a user-picked paper signature image (via Android Photo Picker)
     * without requiring broad storage permissions. Caps max dimension at [maxDimensionPx] to keep
     * Gemini Vision payloads fast and memory usage bounded.
     */
    fun decodeScaledSignatureBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 768
    ): Bitmap? {
        require(maxDimensionPx > 0) { "maxDimensionPx must be positive" }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= maxDimensionPx) return decoded

        val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled != decoded) {
            decoded.recycle()
        }
        return scaled
    }

    fun buildPhotoTelemetry(bitmap: Bitmap): SignatureTelemetry {
        val aspect = bitmap.width.toDouble() / bitmap.height.coerceAtLeast(1).toDouble()
        return SignatureTelemetry(
            strokeCount = 1,
            liftOffCount = 0,
            totalDurationMs = 1000L,
            averageVelocityPxPerSec = 0.0,
            baselineSlantDeg = 0.0,
            slantLabel = "Paper Photo",
            aspectRatio = aspect,
            finaleDirection = "Paper ink visual analysis"
        )
    }

    data class MakeoverMatchFeedback(
        val matchPercent: Int,
        val coachingHint: String
    )

    fun computeMakeoverMatch(
        telemetry: SignatureTelemetry,
        targetSlantDeg: Float,
        liftFinaleTail: Boolean,
        addUnderlineAnchor: Boolean
    ): MakeoverMatchFeedback {
        if (telemetry.strokeCount == 0) {
            return MakeoverMatchFeedback(0, "Trace smoothly along the emerald ascent guide.")
        }
        val slantDelta = kotlin.math.abs(telemetry.baselineSlantDeg - targetSlantDeg.toDouble())
        val slantScore = (100.0 - slantDelta * 6.5).coerceIn(25.0, 100.0)

        val finaleBonus = when {
            liftFinaleTail && telemetry.finaleDirection.startsWith("Upward") -> 100.0
            liftFinaleTail && telemetry.finaleDirection.startsWith("Steady") -> 72.0
            liftFinaleTail -> 42.0
            else -> 88.0
        }

        val anchorScore = when {
            addUnderlineAnchor && telemetry.strokeCount >= 2 && telemetry.aspectRatio >= 1.6 -> 96.0
            addUnderlineAnchor && telemetry.strokeCount >= 2 -> 78.0
            addUnderlineAnchor -> 58.0
            else -> 90.0
        }

        val rhythmScore = when {
            telemetry.averageVelocityPxPerSec in 260.0..1800.0 -> 95.0
            telemetry.averageVelocityPxPerSec > 120.0 -> 78.0
            else -> 62.0
        }

        val total = (slantScore * 0.44 + finaleBonus * 0.24 + anchorScore * 0.16 + rhythmScore * 0.16)
            .toInt()
            .coerceIn(18, 99)

        val hint = when {
            total >= 86 -> "Aligned! Crisp ${"%+.1f".format(java.util.Locale.US, telemetry.baselineSlantDeg)}° momentum & confident closing flow."
            slantDelta > 4.5 && telemetry.baselineSlantDeg < targetSlantDeg ->
                "Angle your baseline slightly higher toward +${"%.0f".format(targetSlantDeg)}°."
            slantDelta > 4.5 ->
                "Ease the upward slope gently closer to +${"%.0f".format(targetSlantDeg)}° for balance."
            liftFinaleTail && !telemetry.finaleDirection.startsWith("Upward") ->
                "Sweep your final pen tail cleanly upward at the finish."
            addUnderlineAnchor && telemetry.strokeCount < 2 ->
                "Add a crisp, grounded horizontal underline anchor beneath your name."
            else ->
                "Steady flow — one smoother, brisker pass will lock in the rhythm."
        }
        return MakeoverMatchFeedback(total, hint)
    }
}
