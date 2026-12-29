package com.example.domain.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.util.concurrent.Executors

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

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(10, 14, 26), Color.rgb(22, 29, 54), Color.rgb(13, 18, 34)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        drawOrnateFrame(canvas, width, height)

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

        val appName = context.getString(R.string.app_name).uppercase()
        goldPaint.textSize = 32f
        canvas.drawText(
            "$appName · ${context.getString(R.string.share_card_synastry_header).uppercase()}",
            width / 2f,
            150f,
            goldPaint
        )

        val pairTitle = "${userName.take(20)}  ×  ${partnerName.take(20)}"
        ivoryPaint.textSize = 52f
        ivoryPaint.isFakeBoldText = true
        while (ivoryPaint.measureText(pairTitle) > width - 160f && ivoryPaint.textSize > 28f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(pairTitle, width / 2f, 235f, ivoryPaint)

        mutedPaint.textSize = 32f
        canvas.drawText(bondLabel.uppercase(), width / 2f, 288f, mutedPaint)

        goldPaint.textSize = 180f
        goldPaint.isFakeBoldText = true
        canvas.drawText("$overallScore%", width / 2f, 565f, goldPaint)

        ivoryPaint.textSize = 44f
        ivoryPaint.isFakeBoldText = false
        ivoryPaint.typeface = Typeface.SERIF
        while (ivoryPaint.measureText(resonanceTitle) > width - 160f && ivoryPaint.textSize > 24f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(resonanceTitle, width / 2f, 650f, ivoryPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 24, 32, 56)
        }
        val pillars = listOf(
            Triple(context.getString(R.string.charts_tab_astro).uppercase(), "$astroScore%", 820f),
            Triple(context.getString(R.string.charts_tab_bazi).uppercase(), "$baziScore%", 955f),
            Triple(context.getString(R.string.charts_tab_num).uppercase(), "$numScore%", 1090f)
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
        canvas.drawText(
            context.getString(R.string.share_card_footer, context.getString(R.string.app_name)),
            width / 2f,
            height - 96f,
            mutedPaint
        )

        shareBitmap(
            context,
            bitmap,
            "astral_bond_card.png",
            context.getString(R.string.share_card_chooser_bond)
        )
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

        drawOrnateFrame(canvas, width, height)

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

        val appName = context.getString(R.string.app_name)
        goldPaint.textSize = 32f
        canvas.drawText(
            "${appName.uppercase()} · ${context.getString(R.string.share_card_signature_header).uppercase()}",
            width / 2f,
            155f,
            goldPaint
        )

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
        canvas.drawText(
            context.getString(R.string.share_card_signature_subtitle).uppercase(),
            width / 2f,
            555f,
            mutedPaint
        )

        ivoryPaint.textSize = 44f
        ivoryPaint.typeface = Typeface.SERIF
        val safeStyle = leadershipStyle.take(40)
        while (ivoryPaint.measureText(safeStyle) > width - 160f && ivoryPaint.textSize > 26f) {
            ivoryPaint.textSize -= 2f
        }
        canvas.drawText(safeStyle, width / 2f, 660f, ivoryPaint)

        mutedPaint.textSize = 30f
        canvas.drawText(
            context.getString(R.string.share_card_signature_slant, slantLabel),
            width / 2f,
            725f,
            mutedPaint
        )

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 219, 210)
            textSize = 32f
            textAlign = Paint.Align.CENTER
        }
        drawWrappedCenteredText(canvas, summary.take(280), width / 2f, 845f, width - 220f, 46f, 1160f, bodyPaint)

        mutedPaint.textSize = 24f
        canvas.drawText(
            context.getString(R.string.share_card_footer, appName),
            width / 2f,
            height - 96f,
            mutedPaint
        )

        shareBitmap(
            context,
            bitmap,
            "astral_signature_card.png",
            context.getString(R.string.share_card_chooser_signature)
        )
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
                intArrayOf(Color.rgb(8, 12, 26), Color.rgb(28, 22, 58), Color.rgb(11, 16, 30)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ambient starfield accents
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 240, 214, 150)
        }
        listOf(
            Triple(165f, 200f, 3.5f), Triple(910f, 240f, 4f), Triple(130f, 640f, 2.5f),
            Triple(950f, 700f, 3f), Triple(210f, 1080f, 3f), Triple(870f, 1040f, 3.5f),
            Triple(540f, 104f, 4.5f), Triple(310f, 310f, 2f), Triple(770f, 320f, 2f)
        ).forEach { (cx, cy, r) -> canvas.drawCircle(cx, cy, r, starPaint) }

        drawOrnateFrame(canvas, width, height)

        // Concentric celestial emblem behind quote
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(width / 2f, 330f, 165f, ringPaint)
        ringPaint.alpha = 24
        canvas.drawCircle(width / 2f, 330f, 210f, ringPaint)

        val appName = context.getString(R.string.app_name)
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
            textSize = 31f
        }
        val ivoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(246, 242, 234)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(86, 199, 163)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 29f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 223, 214)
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

        // Top header
        canvas.drawText(
            "${appName.uppercase()} · ${modeTitle.uppercase().take(26)}",
            width / 2f,
            152f,
            goldPaint
        )

        // Drawn card / hexagram pill badge
        val cleanDrawn = drawnSummary.take(72)
        if (cleanDrawn.isNotBlank()) {
            while (emeraldPaint.measureText(cleanDrawn) > width - 220f && emeraldPaint.textSize > 20f) {
                emeraldPaint.textSize -= 2f
            }
            val pillW = (emeraldPaint.measureText(cleanDrawn) + 76f).coerceAtMost(width - 140f)
            val pillRect = RectF(
                (width - pillW) / 2f,
                192f,
                (width + pillW) / 2f,
                258f
            )
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, 86, 199, 163)
            }
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(135, 86, 199, 163)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(pillRect, 34f, 34f, pillFill)
            canvas.drawRoundRect(pillRect, 34f, 34f, pillBorder)
            canvas.drawText(cleanDrawn, width / 2f, 236f, emeraldPaint)
        }

        // Question quote
        ivoryPaint.textSize = 42f
        val qEndY = drawWrappedCenteredText(
            canvas,
            "“${question.trim().take(120)}”",
            width / 2f,
            345f,
            width - 200f,
            54f,
            520f,
            ivoryPaint
        )

        // Ornamental diamond divider
        val divY = (qEndY + 42f).coerceAtMost(565f)
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 228, 190, 115)
            strokeWidth = 2f
        }
        canvas.drawLine(200f, divY, width / 2f - 28f, divY, dividerPaint)
        canvas.drawLine(width / 2f + 28f, divY, width - 200f, divY, dividerPaint)
        drawDiamondStar(canvas, width / 2f, divY, 12f, Color.rgb(228, 190, 115))

        // Interpretation card surface
        val excerptTop = divY + 38f
        val excerptBottom = height - 150f
        val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 16, 22, 42)
        }
        val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(RectF(108f, excerptTop, width - 108f, excerptBottom), 28f, 28f, panelFill)
        canvas.drawRoundRect(RectF(108f, excerptTop, width - 108f, excerptBottom), 28f, 28f, panelBorder)

        val sanitizedExcerpt = excerpt
            .replace(Regex("[#*`]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(460)
        drawWrappedCenteredText(
            canvas,
            sanitizedExcerpt,
            width / 2f,
            excerptTop + 72f,
            width - 280f,
            46f,
            excerptBottom - 44f,
            bodyPaint
        )

        canvas.drawText(
            context.getString(R.string.share_card_footer, appName),
            width / 2f,
            height - 92f,
            mutedPaint
        )
        shareBitmap(
            context,
            bitmap,
            "astral_oracle_card.png",
            context.getString(R.string.share_card_chooser_oracle)
        )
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

        drawOrnateFrame(canvas, width, height)

        val appName = context.getString(R.string.app_name)
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
            textSize = 31f
        }
        canvas.drawText(
            "${appName.uppercase()} · ${context.getString(R.string.share_card_talisman_header).uppercase()}",
            width / 2f,
            126f,
            goldPaint
        )

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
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
        val cleanTitle = title.take(40)
        while (titlePaint.measureText(cleanTitle) > width - 140f && titlePaint.textSize > 26f) {
            titlePaint.textSize -= 2f
        }
        canvas.drawText(cleanTitle, width / 2f, 1138f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(168, 179, 207)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SANS_SERIF
            textSize = 30f
        }
        drawWrappedCenteredText(
            canvas = canvas,
            text = subtitle.take(110),
            centerX = width / 2f,
            startY = 1172f,
            maxWidth = width - 160f,
            lineHeight = 36f,
            maxY = 1236f,
            paint = subPaint
        )

        subPaint.textSize = 22f
        canvas.drawText(
            context.getString(R.string.share_card_footer, appName),
            width / 2f,
            height - 82f,
            subPaint
        )

        shareBitmap(
            context,
            bitmap,
            "astral_talisman_card.png",
            context.getString(R.string.share_card_chooser_talisman)
        )
    }

    private fun drawOrnateFrame(canvas: Canvas, width: Int, height: Int) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 190, 115)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 36f, 36f, borderPaint)
        borderPaint.alpha = 85
        canvas.drawRoundRect(RectF(66f, 66f, width - 66f, height - 66f), 28f, 28f, borderPaint)

        val cornerColor = Color.rgb(228, 190, 115)
        drawDiamondStar(canvas, 86f, 86f, 8f, cornerColor)
        drawDiamondStar(canvas, width - 86f, 86f, 8f, cornerColor)
        drawDiamondStar(canvas, 86f, height - 86f, 8f, cornerColor)
        drawDiamondStar(canvas, width - 86f, height - 86f, 8f, cornerColor)
    }

    private fun drawDiamondStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.35f, cy - r * 0.35f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.35f, cy + r * 0.35f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.35f, cy + r * 0.35f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.35f, cy - r * 0.35f)
            close()
        }
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        )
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
        if (text.isBlank()) return startY
        val tp = TextPaint(paint).apply {
            textAlign = Paint.Align.LEFT
        }
        val widthPx = maxWidth.toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
        val maxHeight = (maxY - startY).coerceAtLeast(lineHeight)
        val maxLines = (maxHeight / lineHeight).toInt().coerceAtLeast(1)
        val linesToDraw = layout.lineCount.coerceAtMost(maxLines)
        var y = startY
        for (i in 0 until linesToDraw) {
            val lineStart = layout.getLineStart(i)
            val lineEnd = layout.getLineEnd(i)
            val lineText = text.substring(lineStart, lineEnd).trimEnd('\n', '\r')
            if (y > maxY) break
            canvas.drawText(lineText, centerX, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun unwrapActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            val next = current.baseContext
            if (next === current) return null
            current = next
        }
        return null
    }

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, chooserTitle: String) {
        val appContext = context.applicationContext
        val activityRef = WeakReference(unwrapActivity(context))
        ioExecutor.execute {
            try {
                val dir = File(appContext.cacheDir, "cards").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(chooserTitle, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                mainHandler.post {
                    try {
                        val activity = activityRef.get()?.takeUnless { it.isFinishing || it.isDestroyed }
                        val chooser = Intent.createChooser(intent, chooserTitle).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            if (activity == null) {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        if (activity != null) {
                            activity.startActivity(chooser)
                        } else {
                            appContext.startActivity(chooser)
                        }
                    } catch (_: Exception) {
                        // No share target installed
                    }
                }
            } catch (_: Exception) {
                // Storage failure
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }
    }
}
