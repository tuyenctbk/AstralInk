package com.example.ui.components

import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ai.AiLanguage
import com.example.data.model.UserProfile
import com.example.domain.engine.WesternAstrologyChart
import com.example.domain.engine.ZodiacSign
import com.example.domain.voice.VoiceReadingNarrator
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.ElevatedIndigo
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.theme.SlateVelvet
import com.example.ui.viewmodel.AiStreamState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalVoiceNarrator = compositionLocalOf<VoiceReadingNarrator?> { null }
val LocalAiLanguage = compositionLocalOf { AiLanguage.EN }

fun maxDaysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

@Composable
fun StaggeredReveal(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(durationMillis = 260, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 12 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        content()
    }
}

@Composable
fun CelestialCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(ChampagneGold.copy(alpha = 0.7f), AstralViolet.copy(alpha = 0.35f), ChampagneGold.copy(alpha = 0.45f))
        )
    } else {
        Brush.linearGradient(
            listOf(BorderGoldSubtle.copy(alpha = 0.8f), BorderGoldSubtle.copy(alpha = 0.4f))
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) ElevatedIndigo.copy(alpha = 0.94f) else SlateVelvet.copy(alpha = 0.90f)
        ),
        border = BorderStroke(1.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun PulsingCosmicLoader(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val transition = rememberInfiniteTransition(label = "cosmic_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "orbit"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            color = ChampagneGold.copy(alpha = 0.25f),
            radius = r * 0.85f,
            center = c,
            style = Stroke(width = 2.dp.toPx())
        )
        rotate(angle, pivot = c) {
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, ChampagneGold, LuminousAmber)),
                startAngle = 0f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.85f, c.y - r * 0.85f),
                size = Size(r * 1.7f, r * 1.7f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = LuminousAmber,
                radius = 3.dp.toPx(),
                center = Offset(c.x + r * 0.85f, c.y)
            )
        }
        drawCircle(
            color = JadeEmerald.copy(alpha = pulse),
            radius = 3.5.dp.toPx(),
            center = c
        )
    }
}

@Composable
fun AnimatedSplashOverlay(
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = null
) {
    val infinite = rememberInfiniteTransition(label = "splash_astrolabe")
    val outerRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "outer_rot"
    )
    val innerRot by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "inner_rot"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.58f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )
    val shimmerOffset by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing)),
        label = "shimmer_sweep"
    )

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val starTwinkle by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "star_twinkle"
    )

    val emblemScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.74f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "emblem_scale"
    )
    val ringExpand by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.65f,
        animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
        label = "ring_expand"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 620, delayMillis = 140),
        label = "text_alpha"
    )

    val splashCrestBg = Color(0xFF050C1B)
    val clickMod = if (onSkip != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onSkip
        )
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(clickMod)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF142449), splashCrestBg, ObsidianNight),
                    radius = 1100f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Ambient twinkling constellation starfield + delicate constellation threads
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stars = listOf(
                Triple(0.14f, 0.16f, 2.2f), Triple(0.28f, 0.24f, 1.5f),
                Triple(0.82f, 0.18f, 1.9f), Triple(0.72f, 0.28f, 2.3f),
                Triple(0.12f, 0.66f, 1.9f), Triple(0.24f, 0.78f, 2.1f),
                Triple(0.88f, 0.62f, 1.7f), Triple(0.74f, 0.80f, 1.8f),
                Triple(0.50f, 0.11f, 2.0f), Triple(0.48f, 0.88f, 1.6f)
            )
            // Subtle constellation filaments
            val pairs = listOf(0 to 1, 2 to 3, 4 to 5, 6 to 7)
            pairs.forEach { (a, b) ->
                val p1 = Offset(size.width * stars[a].first, size.height * stars[a].second)
                val p2 = Offset(size.width * stars[b].first, size.height * stars[b].second)
                drawLine(
                    color = ChampagneGold.copy(alpha = 0.14f * textAlpha),
                    start = p1,
                    end = p2,
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            stars.forEachIndexed { idx, (fx, fy, radDp) ->
                val phase = if (idx % 2 == 0) starTwinkle else (1.2f - starTwinkle).coerceIn(0.2f, 1f)
                val starColor = if (idx % 3 == 0) LuminousAmber else IvoryInk
                drawCircle(
                    color = starColor.copy(alpha = 0.60f * phase),
                    radius = radDp.dp.toPx(),
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            // Concentrically locked astrolabe rings + upgraded golden emblem crest
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.42f * ringExpand

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ChampagneGold.copy(alpha = 0.30f * glowPulse), Color.Transparent),
                            center = center,
                            radius = baseR * 1.28f
                        ),
                        radius = baseR * 1.28f,
                        center = center
                    )

                    rotate(outerRot, pivot = center) {
                        drawCircle(
                            color = ChampagneGold.copy(alpha = 0.40f),
                            radius = baseR * 1.08f,
                            center = center,
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f))
                            )
                        )
                        for (i in 0 until 12) {
                            val rad = (i * 30.0) * PI / 180.0
                            val p = Offset(
                                center.x + (baseR * 1.08f * cos(rad)).toFloat(),
                                center.y + (baseR * 1.08f * sin(rad)).toFloat()
                            )
                            drawCircle(
                                color = if (i % 3 == 0) LuminousAmber.copy(alpha = 0.90f) else ChampagneGold.copy(alpha = 0.48f),
                                radius = (if (i % 3 == 0) 2.8f else 1.7f).dp.toPx(),
                                center = p
                            )
                        }
                    }

                    rotate(innerRot, pivot = center) {
                        drawCircle(
                            color = AstralViolet.copy(alpha = 0.40f),
                            radius = baseR * 0.88f,
                            center = center,
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                        for (i in 0 until 4) {
                            val rad = (i * 90.0 + 45.0) * PI / 180.0
                            val p = Offset(
                                center.x + (baseR * 0.88f * cos(rad)).toFloat(),
                                center.y + (baseR * 0.88f * sin(rad)).toFloat()
                            )
                            drawCircle(JadeEmerald.copy(alpha = 0.78f), radius = 2.2.dp.toPx(), center = p)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(emblemScale)
                        .clip(CircleShape)
                        .background(splashCrestBg)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_splash_crest),
                        contentDescription = "Astral Ink emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "ASTRAL INK",
                style = MaterialTheme.typography.displayMedium,
                color = LuminousAmber,
                modifier = Modifier.alpha(textAlpha)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ASTROLOGY · BAZI · GRAPHOLOGY · ORACLE",
                style = MaterialTheme.typography.labelSmall,
                color = MutedStarlight,
                modifier = Modifier.alpha(textAlpha)
            )
            Spacer(modifier = Modifier.height(18.dp))
            // Luminous sweeping golden horizon line
            Canvas(
                modifier = Modifier
                    .width(96.dp)
                    .height(3.dp)
                    .alpha(textAlpha)
            ) {
                val sweepStart = size.width * (shimmerOffset - 0.35f)
                val sweepEnd = size.width * (shimmerOffset + 0.35f)
                drawLine(
                    color = ChampagneGold.copy(alpha = 0.22f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, ChampagneGold, LuminousAmber, Color.Transparent),
                        startX = sweepStart,
                        endX = sweepEnd
                    ),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun NatalWheelCanvas(
    chart: WesternAstrologyChart,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "natal_wheel_shimmer")
    val haloRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
        label = "halo_rot"
    )

    val goldArgb = LuminousAmber.toArgb()
    val mutedArgb = MutedStarlight.toArgb()
    val emeraldArgb = JadeEmerald.toArgb()
    val roseArgb = RoseQuartz.toArgb()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.06f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.47f
            val signRingInnerR = outerR * 0.78f
            val planetOrbitR = outerR * 0.62f
            val coreR = outerR * 0.30f

            // Subtle ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AstralViolet.copy(alpha = 0.14f), Color.Transparent),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )

            // Slowly rotating outer celestial dash halo
            rotate(haloRot, pivot = center) {
                drawCircle(
                    color = ChampagneGold.copy(alpha = 0.25f),
                    radius = outerR * 1.03f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f)))
                )
            }

            // Concentric astrolabe rings
            drawCircle(ChampagneGold.copy(alpha = 0.55f), outerR, center, style = Stroke(1.5.dp.toPx()))
            drawCircle(BorderGoldSubtle.copy(alpha = 0.85f), signRingInnerR, center, style = Stroke(1.2.dp.toPx()))
            drawCircle(BorderGoldSubtle.copy(alpha = 0.45f), planetOrbitR, center, style = Stroke(0.8.dp.toPx()))

            val signTextPaint = AndroidPaint().apply {
                color = mutedArgb
                textAlign = AndroidPaint.Align.CENTER
                textSize = 13.dp.toPx()
                isAntiAlias = true
            }
            val planetTextPaint = AndroidPaint().apply {
                color = goldArgb
                textAlign = AndroidPaint.Align.CENTER
                textSize = 14.dp.toPx()
                isFakeBoldText = true
                isAntiAlias = true
            }

            // Draw 12 Zodiac divisions + glyphs
            for (i in 0 until 12) {
                val deg = i * 30.0
                val rad = Math.toRadians(deg - 90.0)
                val pOuter = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat())
                val pInner = Offset(center.x + (signRingInnerR * cos(rad)).toFloat(), center.y + (signRingInnerR * sin(rad)).toFloat())
                drawLine(BorderGoldSubtle.copy(alpha = 0.65f), pInner, pOuter, strokeWidth = 1.dp.toPx())

                val midRad = Math.toRadians(deg + 15.0 - 90.0)
                val glyphR = (outerR + signRingInnerR) / 2f
                val gx = center.x + (glyphR * cos(midRad)).toFloat()
                val gy = center.y + (glyphR * sin(midRad)).toFloat() + 4.dp.toPx()
                val sign = ZodiacSign.entries[i]
                signTextPaint.color = if (sign == chart.sun.sign) goldArgb else mutedArgb
                drawContext.canvas.nativeCanvas.drawText(sign.symbol, gx, gy, signTextPaint)
            }

            // Aspect chord between Natal Sun and Moon (drawn before core medallion so it never cuts across the center badge)
            val sunRad = Math.toRadians(chart.sun.eclipticLongitude - 90.0)
            val moonRad = Math.toRadians(chart.moon.eclipticLongitude - 90.0)
            val sunPt = Offset(center.x + (planetOrbitR * cos(sunRad)).toFloat(), center.y + (planetOrbitR * sin(sunRad)).toFloat())
            val moonPt = Offset(center.x + (planetOrbitR * cos(moonRad)).toFloat(), center.y + (planetOrbitR * sin(moonRad)).toFloat())
            drawLine(
                color = if (chart.todayTransit.harmonious) JadeEmerald.copy(alpha = 0.45f) else RoseQuartz.copy(alpha = 0.45f),
                start = sunPt,
                end = moonPt,
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )

            // Center obsidian medallion masking aspect chords behind Sun emblem
            drawCircle(ElevatedIndigo, coreR, center)
            drawCircle(ChampagneGold.copy(alpha = 0.45f), coreR, center, style = Stroke(1.1.dp.toPx()))

            // Plot all 8 placements with anti-overlap radial staggering
            val placements = chart.allPlacements.sortedBy { it.eclipticLongitude }
            var lastLon = -999.0
            var tier = 0
            placements.forEach { p ->
                tier = if (p.eclipticLongitude - lastLon < 16.0) (tier + 1) % 3 else 0
                lastLon = p.eclipticLongitude
                val r = planetOrbitR - (tier * 16.dp.toPx())
                val rad = Math.toRadians(p.eclipticLongitude - 90.0)
                val px = center.x + (r * cos(rad)).toFloat()
                val py = center.y + (r * sin(rad)).toFloat()

                // Degree tick mark on zodiac ring
                val tickOuter = Offset(center.x + (signRingInnerR * cos(rad)).toFloat(), center.y + (signRingInnerR * sin(rad)).toFloat())
                val tickInner = Offset(center.x + ((signRingInnerR - 6.dp.toPx()) * cos(rad)).toFloat(), center.y + ((signRingInnerR - 6.dp.toPx()) * sin(rad)).toFloat())
                val dotColor = when (p.body) {
                    "Sun" -> LuminousAmber
                    "Moon" -> JadeEmerald
                    "Rising" -> RoseQuartz
                    else -> ChampagneGold.copy(alpha = 0.8f)
                }
                drawLine(dotColor, tickInner, tickOuter, strokeWidth = 2.dp.toPx())

                // Subtle planet halo badge
                drawCircle(DeepCelestial, radius = 11.dp.toPx(), center = Offset(px, py))
                drawCircle(dotColor.copy(alpha = 0.65f), radius = 11.dp.toPx(), center = Offset(px, py), style = Stroke(1.dp.toPx()))

                planetTextPaint.color = when (p.body) {
                    "Moon" -> emeraldArgb
                    "Rising" -> roseArgb
                    else -> goldArgb
                }
                planetTextPaint.textSize = if (p.body == "Rising") 9.5.dp.toPx() else 12.5.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(p.glyph, px, py + 4.dp.toPx(), planetTextPaint)
            }
        }

        // Center Sun Emblem
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(chart.sun.sign.symbol, style = MaterialTheme.typography.headlineLarge, color = LuminousAmber)
            Text(chart.sun.sign.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
        }
    }
}

@Composable
fun ScoreRingGauge(
    score: Int,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    accentColor: Color = ChampagneGold
) {
    val clamped = score.coerceIn(0, 100)
    var animatedStarted by remember { mutableStateOf(false) }
    LaunchedEffect(clamped) { animatedStarted = true }

    val targetSweep = if (animatedStarted) (clamped / 100f) * 280f else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "score_ring"
    )
    val animatedNumber by animateIntAsState(
        targetValue = if (animatedStarted) clamped else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "score_number"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = (this.size.minDimension - strokePx) / 2f

            drawArc(
                color = BorderGoldSubtle.copy(alpha = 0.55f),
                startAngle = 130f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Rotate canvas so sweep gradient begins smoothly at arc start (130°) with zero 0° wrap seam
            rotate(degrees = 130f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentColor,
                        0.42f to LuminousAmber,
                        0.78f to JadeEmerald,
                        1.0f to accentColor,
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            // Luminous star point at the leading edge of the arc
            if (animatedSweep > 4f) {
                val endRad = Math.toRadians((130f + animatedSweep).toDouble())
                val tip = Offset(
                    x = center.x + (radius * cos(endRad)).toFloat(),
                    y = center.y + (radius * sin(endRad)).toFloat()
                )
                drawCircle(
                    color = LuminousAmber.copy(alpha = 0.40f),
                    radius = strokePx * 0.72f,
                    center = tip
                )
                drawCircle(
                    color = IvoryInk,
                    radius = strokePx * 0.24f,
                    center = tip
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Text(
                text = "$animatedNumber",
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "lnum"),
                color = LuminousAmber
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.7.sp),
                color = MutedStarlight,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MetricProgressBar(
    label: String,
    score: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
    trailingText: String = "$score%"
) {
    val fraction by animateFloatAsState(
        targetValue = score.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "metric_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = trailingText, style = MaterialTheme.typography.labelMedium, color = barColor)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(DeepCelestial, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .background(
                        Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.8f), barColor)),
                        RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

@Composable
fun AiResponseCard(
    title: String,
    state: AiStreamState,
    featureSource: String,
    onRetry: () -> Unit,
    onFlagContent: (reason: String, excerpt: String) -> Unit,
    modifier: Modifier = Modifier,
    onShare: ((String) -> Unit)? = null,
    onUseLocalReflex: (() -> Unit)? = null
) {
    var showFlagDialog by remember { mutableStateOf(false) }

    when (state) {
        AiStreamState.Idle -> Unit
        AiStreamState.Loading -> {
            CelestialCard(modifier = modifier, highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PulsingCosmicLoader(size = 34.dp)
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                        Text(
                            text = stringResource(R.string.ai_synthesizing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                    }
                }
            }
        }
        is AiStreamState.Streaming, is AiStreamState.Success -> {
            val contentText = when (state) {
                is AiStreamState.Streaming -> state.text
                is AiStreamState.Success -> state.text
            }
            val tierUsed = when (state) {
                is AiStreamState.Streaming -> state.tierUsed
                is AiStreamState.Success -> state.tierUsed
            }
            val isStreaming = state is AiStreamState.Streaming

            CelestialCard(modifier = modifier, highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI Synthesis",
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tierUsed != null) {
                            AiTierBadge(tier = tierUsed)
                        }
                        if (isStreaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ChampagneGold,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = contentText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))
                val voiceNarrator = LocalVoiceNarrator.current
                val aiLanguage = LocalAiLanguage.current
                val voiceState = voiceNarrator?.state?.collectAsStateWithLifecycle()?.value
                val sourceId = "ai_${featureSource.lowercase()}_${title.hashCode()}"
                val isSpeakingThis = voiceState?.isSpeaking == true && voiceState.activeSourceId == sourceId

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (voiceNarrator != null && !isStreaming && contentText.isNotBlank()) {
                            TextButton(
                                onClick = { voiceNarrator.toggleSpeak(sourceId, contentText, aiLanguage) },
                                modifier = Modifier.testTag("listen_ai_${featureSource.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingThis) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(if (isSpeakingThis) R.string.action_stop else R.string.action_listen),
                                    tint = if (isSpeakingThis) RoseQuartz else JadeEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(if (isSpeakingThis) R.string.action_stop else R.string.action_listen),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSpeakingThis) RoseQuartz else JadeEmerald
                                )
                            }
                        }
                        if (onShare != null && !isStreaming && contentText.isNotBlank()) {
                            TextButton(
                                onClick = { onShare(contentText) },
                                modifier = Modifier.testTag("share_ai_${featureSource.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.action_share),
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_share),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { showFlagDialog = true },
                        modifier = Modifier.testTag("flag_ai_${featureSource.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = stringResource(R.string.flag_ai_content),
                            tint = MutedStarlight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_report),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.disclaimer_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showFlagDialog) {
                AiFlagDialog(
                    onDismiss = { showFlagDialog = false },
                    onSubmit = { reason ->
                        showFlagDialog = false
                        onFlagContent(reason, contentText.take(300))
                    }
                )
            }
        }
        is AiStreamState.Error -> {
            CelestialCard(modifier = modifier) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.testTag("retry_ai_${featureSource.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_retry))
                    }
                    if (onUseLocalReflex != null) {
                        OutlinedButton(
                            onClick = onUseLocalReflex,
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("local_reflex_ai_${featureSource.lowercase()}")
                        ) {
                            Icon(Icons.Rounded.OfflineBolt, contentDescription = null, tint = LuminousAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.recovery_local_reflex), color = LuminousAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiFlagDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val reasons = listOf(
        stringResource(R.string.flag_reason_inaccurate),
        stringResource(R.string.flag_reason_inappropriate),
        stringResource(R.string.flag_reason_alarmist),
        stringResource(R.string.flag_reason_other)
    )
    var selected by remember(reasons) { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.flag_ai_content),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.flag_ai_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                Spacer(modifier = Modifier.height(4.dp))
                reasons.forEach { reason ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selected == reason,
                            onClick = { selected = reason }
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selected) },
                modifier = Modifier.testTag("confirm_flag_ai_button")
            ) {
                Text(stringResource(R.string.flag_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun BirthProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (name: String, year: Int, month: Int, day: Int, hour: Int) -> Unit,
    isFirstRun: Boolean = false
) {
    var name by remember(profile) { mutableStateOf(profile.displayName) }
    var yearStr by remember(profile) { mutableStateOf(if (profile.birthYear in 1900..2100) profile.birthYear.toString() else "") }
    var monthStr by remember(profile) { mutableStateOf(if (profile.birthMonth in 1..12) profile.birthMonth.toString() else "") }
    var dayStr by remember(profile) { mutableStateOf(if (profile.birthDay in 1..31) profile.birthDay.toString() else "") }
    var hourStr by remember(profile) { mutableStateOf(if (profile.isConfigured) profile.birthHour.toString() else "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val errName = stringResource(R.string.err_enter_name)
    val errYear = stringResource(R.string.err_invalid_year)
    val errMonth = stringResource(R.string.err_invalid_month)
    val errHour = stringResource(R.string.err_invalid_hour)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (isFirstRun) R.string.profile_setup_title else R.string.profile_edit_title),
                style = MaterialTheme.typography.headlineSmall,
                color = LuminousAmber
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(if (isFirstRun) R.string.profile_setup_desc else R.string.profile_edit_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text(stringResource(R.string.label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { if (it.length <= 4) yearStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_year)) },
                        placeholder = { Text("YYYY") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("profile_year_input")
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { if (it.length <= 2) monthStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_month)) },
                        placeholder = { Text("MM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_month_input")
                    )
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { if (it.length <= 2) dayStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_day)) },
                        placeholder = { Text("DD") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_day_input")
                    )
                }
                OutlinedTextField(
                    value = hourStr,
                    onValueChange = { if (it.length <= 2) hourStr = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.label_hour)) },
                    placeholder = { Text("0–23") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_hour_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val y = yearStr.toIntOrNull()
                    val m = monthStr.toIntOrNull()
                    val d = dayStr.toIntOrNull()
                    val h = hourStr.toIntOrNull()
                    when {
                        name.isBlank() -> errorMsg = errName
                        y == null || y !in 1900..2100 -> errorMsg = errYear
                        m == null || m !in 1..12 -> errorMsg = errMonth
                        d == null || d !in 1..maxDaysInMonth(y, m) -> errorMsg = context.getString(R.string.err_invalid_day, maxDaysInMonth(y, m))
                        h == null || h !in 0..23 -> errorMsg = errHour
                        else -> onSave(name.trim(), y, m, d, h)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun BirthProfileOnboardingScreen(
    initialDisplayName: String,
    isGuestMode: Boolean,
    onSave: (name: String, year: Int, month: Int, day: Int, hour: Int) -> Unit,
    onSwitchAccount: () -> Unit
) {
    var name by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var yearStr by remember { mutableStateOf("") }
    var monthStr by remember { mutableStateOf("") }
    var dayStr by remember { mutableStateOf("") }
    var hourStr by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val errName = stringResource(R.string.err_enter_name)
    val errYear = stringResource(R.string.err_invalid_year)
    val errMonth = stringResource(R.string.err_invalid_month)
    val errHour = stringResource(R.string.err_invalid_hour)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CelestialCard(highlighted = true) {
                Text(
                    text = stringResource(R.string.today_daily_guidance),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.profile_setup_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = LuminousAmber
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.profile_setup_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStarlight
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text(stringResource(R.string.label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { if (it.length <= 4) yearStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_year)) },
                        placeholder = { Text("YYYY") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("onboarding_year_input")
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { if (it.length <= 2) monthStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_month)) },
                        placeholder = { Text("MM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("onboarding_month_input")
                    )
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { if (it.length <= 2) dayStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_day)) },
                        placeholder = { Text("DD") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("onboarding_day_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = hourStr,
                    onValueChange = { if (it.length <= 2) hourStr = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.label_hour)) },
                    placeholder = { Text("0–23") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_hour_input")
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val y = yearStr.toIntOrNull()
                        val m = monthStr.toIntOrNull()
                        val d = dayStr.toIntOrNull()
                        val h = hourStr.toIntOrNull()
                        when {
                            name.isBlank() -> errorMsg = errName
                            y == null || y !in 1900..2100 -> errorMsg = errYear
                            m == null || m !in 1..12 -> errorMsg = errMonth
                            d == null || d !in 1..maxDaysInMonth(y, m) -> errorMsg = context.getString(R.string.err_invalid_day, maxDaysInMonth(y, m))
                            h == null || h !in 0..23 -> errorMsg = errHour
                            else -> {
                                errorMsg = null
                                onSave(name.trim(), y, m, d, h)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_save_profile_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = stringResource(if (isGuestMode) R.string.exit_guest_mode else R.string.sign_out),
                        color = MutedStarlight
                    )
                }
            }
        }
    }
}
