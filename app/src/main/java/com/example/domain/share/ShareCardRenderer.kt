package com.example.domain.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ShareCardRenderer {

    fun shareCompatibilityCard(
        context: Context,
        userName: String,
        partnerName: String,
        bondLabel: String,
        overallScore: Int,
        resonanceTitle: String,
        astroScore: Int,
        baziScore: Int,
        numScore: Int
    ) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Luxury midnight obsidian gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(10, 14, 26), Color.rgb(22, 29, 54), Color.rgb(13, 18, 34)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ornamental double gold frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 36f, 36f, borderPaint)
        borderPaint.alpha = 90
        canvas.drawRoundRect(RectF(66f, 66f, width - 66f, height - 66f), 28f, 28f, borderPaint)

        // Subtle astrolabe rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(width / 2f, 520f, 220f, ringPaint)
        canvas.drawCircle(width / 2f, 520f, 265f, ringPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        val ivoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(244, 240, 232)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 170, 196)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
        }

        goldPaint.textSize = 34f
        canvas.drawText("ASTRAL INK · SYNASTRY CARD", width / 2f, 150f, goldPaint)

        val pairTitle = "${userName.take(20)}  ×  ${partnerName.take(20)}"
        ivoryPaint.textSize = 52f
        ivoryPaint.isFakeBoldText = true
        while (ivoryPaint.measureText(pairTitle) > width - 160f && ivoryPaint.textSize > 28f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(pairTitle, width / 2f, 235f, ivoryPaint)

        mutedPaint.textSize = 32f
        canvas.drawText(bondLabel.uppercase(), width / 2f, 288f, mutedPaint)

        // Big score emblem
        goldPaint.textSize = 180f
        goldPaint.isFakeBoldText = true
        canvas.drawText("$overallScore%", width / 2f, 565f, goldPaint)

        ivoryPaint.textSize = 44f
        ivoryPaint.isFakeBoldText = false
        ivoryPaint.typeface = Typeface.SERIF
        canvas.drawText(resonanceTitle, width / 2f, 650f, ivoryPaint)

        // 3 Layer Pillars
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 24, 32, 56)
        }
        val pillars = listOf(
            Triple("WESTERN ASTROLOGY", "$astroScore%", 820f),
            Triple("EASTERN BAZI", "$baziScore%", 955f),
            Triple("NUMEROLOGY", "$numScore%", 1090f)
        )
        for ((label, score, topY) in pillars) {
            canvas.drawRoundRect(RectF(120f, topY, width - 120f, topY + 104f), 22f, 22f, cardPaint)
            val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(216, 209, 196)
                textSize = 30f
                textAlign = Paint.Align.LEFT
            }
            val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(228, 190, 115)
                textSize = 40f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(label, 165f, topY + 64f, leftPaint)
            canvas.drawText(score, width - 165f, topY + 66f, rightPaint)
        }

        mutedPaint.textSize = 24f
        canvas.drawText("For self-reflection & cultural exploration · Astral Ink", width / 2f, height - 96f, mutedPaint)

        shareBitmap(context, bitmap, "astral_bond_card.png", "Share Compatibility Aura Card")
    }

    fun shareSignatureCard(
        context: Context,
        userName: String,
        fengShuiScore: Int,
        leadershipStyle: String,
        slantLabel: String,
        summary: String
    ) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(10, 14, 26), Color.rgb(20, 28, 50), Color.rgb(11, 15, 29)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 36f, 36f, borderPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        val ivoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(244, 240, 232)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 170, 196)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
        }

        goldPaint.textSize = 34f
        canvas.drawText("ASTRAL INK · SIGNATURE SCORECARD", width / 2f, 155f, goldPaint)

        ivoryPaint.textSize = 50f
        ivoryPaint.isFakeBoldText = true
        val safeUserName = userName.take(28)
        while (ivoryPaint.measureText(safeUserName) > width - 160f && ivoryPaint.textSize > 28f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(safeUserName, width / 2f, 240f, ivoryPaint)

        goldPaint.textSize = 180f
        goldPaint.isFakeBoldText = true
        canvas.drawText("$fengShuiScore", width / 2f, 495f, goldPaint)

        mutedPaint.textSize = 30f
        canvas.drawText("FENG SHUI SIGNATURE BALANCE", width / 2f, 555f, mutedPaint)

        ivoryPaint.textSize = 44f
        ivoryPaint.typeface = Typeface.SERIF
        val safeStyle = leadershipStyle.take(40)
        while (ivoryPaint.measureText(safeStyle) > width - 160f && ivoryPaint.textSize > 26f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(safeStyle, width / 2f, 660f, ivoryPaint)

        mutedPaint.textSize = 30f
        canvas.drawText("Baseline Slant: $slantLabel", width / 2f, 725f, mutedPaint)

        // Wrap summary text cleanly
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 219, 210)
            textSize = 32f
            textAlign = Paint.Align.CENTER
        }
        drawWrappedCenteredText(canvas, summary.take(280), width / 2f, 845f, width - 220f, 46f, 1160f, bodyPaint)

        mutedPaint.textSize = 24f
        canvas.drawText("AI Graphology & Self-Reflection · Astral Ink", width / 2f, height - 96f, mutedPaint)

        shareBitmap(context, bitmap, "astral_signature_card.png", "Share Signature Scorecard")
    }

    fun shareOracleCard(
        context: Context,
        modeTitle: String,
        drawnSummary: String,
        question: String,
        excerpt: String
    ) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(9, 14, 28), Color.rgb(25, 22, 52), Color.rgb(11, 16, 30)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 36f, 36f, borderPaint)
        borderPaint.alpha = 85
        canvas.drawRoundRect(RectF(66f, 66f, width - 66f, height - 66f), 28f, 28f, borderPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(width / 2f, 310f, 150f, ringPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
            textSize = 32f
        }
        val ivoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(244, 240, 232)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(86, 199, 163)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 30f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 219, 210)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 31f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 170, 196)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 24f
        }

        canvas.drawText("ASTRAL INK · ${modeTitle.uppercase().take(26)}", width / 2f, 148f, goldPaint)

        val cleanDrawn = drawnSummary.take(72)
        while (emeraldPaint.measureText(cleanDrawn) > width - 170f && emeraldPaint.textSize > 22f) {
            emeraldPaint.textSize -= 2f
        }
        canvas.drawText(cleanDrawn, width / 2f, 236f, emeraldPaint)

        ivoryPaint.textSize = 42f
        val qEndY = drawWrappedCenteredText(
            canvas,
            "“${question.trim().take(120)}”",
            width / 2f,
            340f,
            width - 200f,
            54f,
            500f,
            ivoryPaint
        )

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 228, 190, 115)
            strokeWidth = 2f
        }
        val divY = (qEndY + 34f).coerceAtMost(540f)
        canvas.drawLine(240f, divY, width - 240f, divY, dividerPaint)

        val sanitizedExcerpt = excerpt
            .replace(Regex("[#*`]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(440)
        drawWrappedCenteredText(
            canvas,
            sanitizedExcerpt,
            width / 2f,
            divY + 72f,
            width - 200f,
            46f,
            1165f,
            bodyPaint
        )

        canvas.drawText("For self-reflection & cultural exploration · Astral Ink", width / 2f, height - 96f, mutedPaint)
        shareBitmap(context, bitmap, "astral_oracle_card.png", "Share Reflection Card")
    }

    fun shareTalismanArtwork(
        context: Context,
        artwork: Bitmap,
        title: String,
        subtitle: String
    ) {
        if (artwork.isRecycled) return
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(9, 13, 25), Color.rgb(19, 27, 50), Color.rgb(10, 14, 28)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(44f, 44f, width - 44f, height - 44f), 36f, 36f, borderPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
            textSize = 32f
        }
        canvas.drawText("ASTRAL INK · PERSONAL TALISMAN", width / 2f, 126f, goldPaint)

        val artRect = RectF(100f, 166f, width - 100f, 1046f)
        canvas.drawBitmap(artwork, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.drawRect(artRect, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 240, 230)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
            textSize = 48f
            isFakeBoldText = true
        }
        canvas.drawText(title.take(32), width / 2f, 1138f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(168, 179, 207)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 30f
        }
        canvas.drawText(subtitle.take(48), width / 2f, 1196f, subPaint)

        subPaint.textSize = 22f
        canvas.drawText("Crafted via Astral Ink Visual Talisman Studio", width / 2f, height - 82f, subPaint)

        shareBitmap(context, bitmap, "astral_talisman_card.png", "Share Personal Talisman")
    }

    private fun drawWrappedCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxY: Float,
        paint: Paint
    ): Float {
        val words = text.split(" ").filter { it.isNotBlank() }
        var line = ""
        var y = startY
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, centerX, y, paint)
                line = word
                y += lineHeight
                if (y > maxY) return y
            } else {
                line = test
            }
        }
        if (line.isNotEmpty() && y <= maxY) {
            canvas.drawText(line, centerX, y, paint)
        }
        return y
    }

    private fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, chooserTitle: String) {
        try {
            val dir = File(context.cacheDir, "cards").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle)
            if (context !is android.app.Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(chooser)
            } catch (_: Exception) {
                // No share target installed
            }
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }
}
