package com.example.ui.components

import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.NatalAspect
import com.example.domain.engine.NatalAspectType
import com.example.domain.engine.NatalHouseEngine
import com.example.domain.engine.WesternAstrologyChart
import com.example.domain.engine.ZodiacSign
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.RoseQuartz
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class AspectFilterMode {
    ALL, HARMONIOUS, CHALLENGING
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveNatalWheel(
    chart: WesternAstrologyChart,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val aspects = remember(chart) { NatalHouseEngine.calculateAspects(chart) }
    val houses = remember(chart, aspects) { NatalHouseEngine.buildHouses(chart, aspects) }
    val defaultHouse = remember(chart) {
        NatalHouseEngine.houseForSign(chart.sun.sign, chart.rising.sign)
    }

    var selectedHouseNumber by remember(chart) { mutableIntStateOf(defaultHouse) }
    var aspectFilter by remember { mutableStateOf(AspectFilterMode.ALL) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightColor = MaterialTheme.colorScheme.onPrimaryContainer
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val visibleAspects = remember(aspects, aspectFilter) {
        when (aspectFilter) {
            AspectFilterMode.ALL -> aspects
            AspectFilterMode.HARMONIOUS -> aspects.filter { it.type.harmonious }
            AspectFilterMode.CHALLENGING -> aspects.filter { !it.type.harmonious }
        }
    }

    val selectedHouse = houses.getOrNull(selectedHouseNumber - 1) ?: houses.first()
    val selectedHouseBodies = remember(selectedHouse) {
        selectedHouse.placements.map { it.body }.toSet()
    }
    val selectedHouseAspects = remember(visibleAspects, selectedHouseBodies) {
        if (selectedHouseBodies.isEmpty()) emptyList()
        else visibleAspects.filter { it.bodyA.body in selectedHouseBodies || it.bodyB.body in selectedHouseBodies }
    }

    val infinite = rememberInfiniteTransition(label = "interactive_wheel_halo")
    val animatedSelectedHouse by androidx.compose.animation.core.animateFloatAsState(
        targetValue = selectedHouseNumber.toFloat(),
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.8f,
            stiffness = 380f
        ),
        label = "selected_house_angle"
    )
    val haloRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(72000, easing = LinearEasing)),
        label = "interactive_halo_rot"
    )

    val risingCusp = chart.rising.sign.ordinal * 30.0

    // Map ecliptic longitude to canvas angle (Ascendant anchored at left = 180°, counter-clockwise zodiac)
    fun lonToCanvasDeg(lon: Double): Double {
        val deltaFromAsc = (lon - risingCusp + 360.0) % 360.0
        return (180.0 - deltaFromAsc + 360.0) % 360.0
    }

    val goldArgb = highlightColor.toArgb()
    val primaryArgb = primaryColor.toArgb()
    val mutedArgb = MutedStarlight.toArgb()
    val emeraldArgb = JadeEmerald.toArgb()
    val roseArgb = RoseQuartz.toArgb()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Aspect filter pills
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AspectFilterMode.entries.forEach { mode ->
                val labelRes = when (mode) {
                    AspectFilterMode.ALL -> R.string.natal_filter_all
                    AspectFilterMode.HARMONIOUS -> R.string.natal_filter_harmonious
                    AspectFilterMode.CHALLENGING -> R.string.natal_filter_challenging
                }
                FilterChip(
                    selected = aspectFilter == mode,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        aspectFilter = mode
                    },
                    label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primaryColor.copy(alpha = 0.22f),
                        selectedLabelColor = highlightColor
                    ),
                    modifier = Modifier.testTag("natal_aspect_filter_${mode.name.lowercase()}")
                )
            }
        }

        // Interactive 12-House Canvas Wheel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.02f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .pointerInput(chart) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val outerR = minOf(size.width, size.height) * 0.48f
                            if (dist in (outerR * 0.22f)..(outerR * 1.05f)) {
                                // Convert screen angle back to counter-clockwise house index from left (180°)
                                val angleDeg = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0
                                val offsetFromAsc = (180.0 - angleDeg + 360.0) % 360.0
                                val houseIdx = (offsetFromAsc / 30.0).toInt().coerceIn(0, 11) + 1
                                selectedHouseNumber = houseIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                    .testTag("interactive_natal_wheel_canvas")
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.47f
                val signRingInnerR = outerR * 0.80f
                val houseRingInnerR = outerR * 0.66f
                val planetOrbitR = outerR * 0.54f
                val coreR = outerR * 0.28f

                // Ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiaryColor.copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = outerR
                    ),
                    radius = outerR,
                    center = center
                )

                // Slowly rotating outer celestial dash halo
                rotate(haloRot, pivot = center) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.24f),
                        radius = outerR * 1.025f,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f))
                        )
                    )
                }

                // Highlight selected house wedge with smooth spring sweep
                val rawStartDeg = 180.0 - (animatedSelectedHouse * 30.0)
                val selectedStartDeg = ((rawStartDeg % 360.0) + 360.0) % 360.0
                drawArc(
                    color = primaryColor.copy(alpha = 0.16f),
                    startAngle = selectedStartDeg.toFloat(),
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f)
                )

                // Concentric rings
                drawCircle(primaryColor.copy(alpha = 0.62f), outerR, center, style = Stroke(1.5.dp.toPx()))
                drawCircle(outlineColor.copy(alpha = 0.90f), signRingInnerR, center, style = Stroke(1.1.dp.toPx()))
                drawCircle(outlineColor.copy(alpha = 0.65f), houseRingInnerR, center, style = Stroke(0.9.dp.toPx()))
                drawCircle(primaryColor.copy(alpha = 0.35f), coreR, center, style = Stroke(1.dp.toPx()))

                val signPaint = AndroidPaint().apply {
                    textAlign = AndroidPaint.Align.CENTER
                    textSize = 12.5.dp.toPx()
                    isAntiAlias = true
                }
                val romanPaint = AndroidPaint().apply {
                    textAlign = AndroidPaint.Align.CENTER
                    textSize = 9.5.dp.toPx()
                    isAntiAlias = true
                }
                val planetPaint = AndroidPaint().apply {
                    textAlign = AndroidPaint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }

                // 12 House & Sign wedges
                for (i in 0 until 12) {
                    val house = houses[i]
                    val startCanvasDeg = (180.0 - i * 30.0 + 360.0) % 360.0
                    val rad = Math.toRadians(startCanvasDeg)
                    val isCardinalAxis = i % 3 == 0 // AC (0), IC (3), DC (6), MC (9)

                    val pOuter = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat())
                    val pCore = Offset(center.x + (coreR * cos(rad)).toFloat(), center.y + (coreR * sin(rad)).toFloat())
                    drawLine(
                        color = if (isCardinalAxis) primaryColor.copy(alpha = 0.65f) else outlineColor.copy(alpha = 0.55f),
                        start = pCore,
                        end = pOuter,
                        strokeWidth = if (isCardinalAxis) 1.4.dp.toPx() else 0.9.dp.toPx()
                    )

                    val midRad = Math.toRadians((180.0 - (i * 30.0 + 15.0) + 360.0) % 360.0)
                    // Zodiac sign glyph
                    val signR = (outerR + signRingInnerR) / 2f
                    val sx = center.x + (signR * cos(midRad)).toFloat()
                    val sy = center.y + (signR * sin(midRad)).toFloat() + 4.dp.toPx()
                    val isSelectedHouse = house.number == selectedHouseNumber
                    signPaint.color = when {
                        isSelectedHouse -> goldArgb
                        house.sign == chart.sun.sign -> primaryArgb
                        else -> mutedArgb
                    }
                    drawContext.canvas.nativeCanvas.drawText(house.sign.symbol, sx, sy, signPaint)

                    // Roman numeral house label
                    val romanR = (signRingInnerR + houseRingInnerR) / 2f
                    val rx = center.x + (romanR * cos(midRad)).toFloat()
                    val ry = center.y + (romanR * sin(midRad)).toFloat() + 3.dp.toPx()
                    romanPaint.color = if (isSelectedHouse) goldArgb else mutedArgb
                    romanPaint.isFakeBoldText = isSelectedHouse
                    drawContext.canvas.nativeCanvas.drawText(house.romanNumeral, rx, ry, romanPaint)
                }

                // Multi-planet aspect chord web inside core ring
                visibleAspects.forEach { aspect ->
                    val radA = Math.toRadians(lonToCanvasDeg(aspect.bodyA.eclipticLongitude))
                    val radB = Math.toRadians(lonToCanvasDeg(aspect.bodyB.eclipticLongitude))
                    val ptA = Offset(center.x + (coreR * cos(radA)).toFloat(), center.y + (coreR * sin(radA)).toFloat())
                    val ptB = Offset(center.x + (coreR * cos(radB)).toFloat(), center.y + (coreR * sin(radB)).toFloat())
                    val linkedToSelection = aspect.bodyA.body in selectedHouseBodies ||
                        aspect.bodyB.body in selectedHouseBodies
                    val lineColor = when (aspect.type) {
                        NatalAspectType.CONJUNCTION -> highlightColor
                        NatalAspectType.TRINE, NatalAspectType.SEXTILE -> JadeEmerald
                        NatalAspectType.SQUARE, NatalAspectType.OPPOSITION -> RoseQuartz
                    }
                    drawLine(
                        color = lineColor.copy(alpha = if (linkedToSelection) 0.85f else 0.25f),
                        start = ptA,
                        end = ptB,
                        strokeWidth = if (linkedToSelection) 1.9.dp.toPx() else 0.9.dp.toPx()
                    )
                }

                // Plot all 8 placements with anti-overlap radial staggering
                val sorted = chart.allPlacements.sortedBy { lonToCanvasDeg(it.eclipticLongitude) }
                var lastDeg = -999.0
                var tier = 0
                sorted.forEach { p ->
                    val angleDeg = lonToCanvasDeg(p.eclipticLongitude)
                    tier = if (angleDeg - lastDeg < 15.0) (tier + 1) % 2 else 0
                    lastDeg = angleDeg
                    val r = planetOrbitR - (tier * 17.dp.toPx())
                    val rad = Math.toRadians(angleDeg)
                    val px = center.x + (r * cos(rad)).toFloat()
                    val py = center.y + (r * sin(rad)).toFloat()
                    val isInSelectedHouse = p.body in selectedHouseBodies

                    val dotColor = when (p.body) {
                        "Sun" -> highlightColor
                        "Moon" -> JadeEmerald
                        "Rising" -> RoseQuartz
                        else -> primaryColor
                    }

                    // Degree tick mark
                    val tOuter = Offset(center.x + (houseRingInnerR * cos(rad)).toFloat(), center.y + (houseRingInnerR * sin(rad)).toFloat())
                    val tInner = Offset(center.x + ((houseRingInnerR - 5.dp.toPx()) * cos(rad)).toFloat(), center.y + ((houseRingInnerR - 5.dp.toPx()) * sin(rad)).toFloat())
                    drawLine(dotColor.copy(alpha = 0.85f), tInner, tOuter, strokeWidth = 1.6.dp.toPx())

                    // Planet marker badge
                    val badgeR = if (isInSelectedHouse) 12.dp.toPx() else 10.dp.toPx()
                    drawCircle(surfaceColor, radius = badgeR, center = Offset(px, py))
                    drawCircle(
                        color = if (isInSelectedHouse) highlightColor else dotColor.copy(alpha = 0.7f),
                        radius = badgeR,
                        center = Offset(px, py),
                        style = Stroke(if (isInSelectedHouse) 1.8.dp.toPx() else 1.dp.toPx())
                    )

                    planetPaint.color = when (p.body) {
                        "Moon" -> emeraldArgb
                        "Rising" -> roseArgb
                        else -> if (isInSelectedHouse) goldArgb else primaryArgb
                    }
                    planetPaint.textSize = if (p.body == "Rising") 8.5.dp.toPx() else 11.5.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(p.glyph, px, py + 4.dp.toPx(), planetPaint)
                }

                // Cardinal axis labels (AC / DC / MC / IC) outside outer ring edge
                val axisPaint = AndroidPaint().apply {
                    color = primaryArgb
                    textAlign = AndroidPaint.Align.CENTER
                    textSize = 9.dp.toPx()
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val axisR = outerR - 8.dp.toPx()
                val labelPositions = listOf(
                    180.0 to "AC",
                    0.0 to "DC",
                    270.0 to "MC",
                    90.0 to "IC"
                )
                labelPositions.forEach { (deg, txt) ->
                    val rad = Math.toRadians(deg)
                    val ax = center.x + ((axisR + 16.dp.toPx()) * cos(rad)).toFloat()
                    val ay = center.y + ((axisR + 16.dp.toPx()) * sin(rad)).toFloat() + 3.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(txt, ax, ay, axisPaint)
                }
            }

            // Center emblem showing selected House Roman numeral
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selectedHouse.romanNumeral,
                    style = MaterialTheme.typography.headlineLarge,
                    color = highlightColor
                )
                Text(
                    text = selectedHouse.sign.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    color = primaryColor
                )
            }
        }

        // Quick 1..12 accessible house selector strip for TalkBack & precise selection
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            houses.forEach { house ->
                val isSelected = house.number == selectedHouseNumber
                Surface(
                    color = if (isSelected) primaryColor.copy(alpha = 0.22f) else surfaceColor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) highlightColor else outlineColor.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .clickable {
                            selectedHouseNumber = house.number
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .testTag("natal_house_chip_${house.number}")
                ) {
                    Text(
                        text = if (house.placements.isNotEmpty()) {
                            "${house.romanNumeral} •"
                        } else {
                            house.romanNumeral
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) highlightColor else MutedStarlight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Selected House Inspector Card
        AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("natal_house_inspector_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.natal_house_header_format,
                                selectedHouse.number,
                                selectedHouse.romanNumeral,
                                selectedHouse.sign.displayName
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = highlightColor
                        )
                        Text(
                            text = selectedHouse.sign.symbol,
                            style = MaterialTheme.typography.titleLarge,
                            color = primaryColor
                        )
                    }
                    Text(
                        text = stringResource(houseThemeRes(selectedHouse.number)),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryInk
                    )
                    Text(
                        text = stringResource(
                            R.string.natal_house_ruler_format,
                            selectedHouse.sign.rulingPlanet,
                            selectedHouse.sign.element.label
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedStarlight
                    )
                    if (selectedHouse.placements.isEmpty()) {
                        Text(
                            text = stringResource(R.string.natal_house_empty_planets),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            selectedHouse.placements.forEach { p ->
                                Surface(
                                    color = primaryColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${p.glyph} ${p.body} ${p.formattedDegree}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = highlightColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (selectedHouseAspects.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.natal_active_aspects_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor
                        )
                        selectedHouseAspects.take(4).forEach { aspect ->
                            val aspectName = stringResource(aspectNameRes(aspect.type))
                            val aspectColor = when (aspect.type) {
                                NatalAspectType.CONJUNCTION -> highlightColor
                                NatalAspectType.TRINE, NatalAspectType.SEXTILE -> JadeEmerald
                                NatalAspectType.SQUARE, NatalAspectType.OPPOSITION -> RoseQuartz
                            }
                            Text(
                                text = "${aspect.bodyA.glyph} ${aspect.bodyA.body} $aspectName ${aspect.bodyB.glyph} ${aspect.bodyB.body} (${"%.1f".format(aspect.orbDegrees)}°)",
                                style = MaterialTheme.typography.bodySmall,
                                color = aspectColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun houseThemeRes(houseNumber: Int): Int = when (houseNumber) {
    1 -> R.string.natal_house_1_theme
    2 -> R.string.natal_house_2_theme
    3 -> R.string.natal_house_3_theme
    4 -> R.string.natal_house_4_theme
    5 -> R.string.natal_house_5_theme
    6 -> R.string.natal_house_6_theme
    7 -> R.string.natal_house_7_theme
    8 -> R.string.natal_house_8_theme
    9 -> R.string.natal_house_9_theme
    10 -> R.string.natal_house_10_theme
    11 -> R.string.natal_house_11_theme
    else -> R.string.natal_house_12_theme
}

private fun aspectNameRes(type: NatalAspectType): Int = when (type) {
    NatalAspectType.CONJUNCTION -> R.string.natal_aspect_conjunction
    NatalAspectType.SEXTILE -> R.string.natal_aspect_sextile
    NatalAspectType.SQUARE -> R.string.natal_aspect_square
    NatalAspectType.TRINE -> R.string.natal_aspect_trine
    NatalAspectType.OPPOSITION -> R.string.natal_aspect_opposition
}
