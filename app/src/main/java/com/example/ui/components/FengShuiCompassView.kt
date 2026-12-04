package com.example.ui.components

import android.content.Context
import android.graphics.Paint as AndroidPaint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.BaZiChart
import com.example.domain.engine.CompassDirection
import com.example.domain.engine.FengShuiCompassEngine
import com.example.domain.engine.FiveElement
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.ElementEarth
import com.example.ui.theme.ElementFire
import com.example.ui.theme.ElementMetal
import com.example.ui.theme.ElementWater
import com.example.ui.theme.ElementWood
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive real-time Feng Shui Luopan Compass powered by Android's hardware magnetometer
 * (Rotation Vector preferred, Accel+Mag fallback) combined with the user's BaZi Kua & Five Elements.
 * 100% offline, zero permissions required.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FengShuiCompassSection(
    bazi: BaZiChart,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var manualPreviewEnabled by remember { mutableStateOf(false) }
    val manualSliderState = remember { SliderState(value = 45f / 359f) }
    var hasSensorHardware by remember { mutableStateOf(true) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var lastLockedSector by remember { mutableStateOf<CompassDirection?>(null) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sensorManager == null || (rotationVector == null && (accel == null || magnet == null))) {
            hasSensorHardware = false
            onDispose { }
        } else {
            hasSensorHardware = true
            val rotationMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasGeomagnetic = false
            var smoothSin = 0.0
            var smoothCos = 1.0
            var initialized = false

            fun pushAzimuth(rawDeg: Float) {
                val rad = Math.toRadians(FengShuiCompassEngine.normalizeAzimuth(rawDeg).toDouble())
                val alpha = 0.16
                if (!initialized) {
                    smoothSin = sin(rad)
                    smoothCos = cos(rad)
                    initialized = true
                } else {
                    smoothSin = smoothSin * (1.0 - alpha) + sin(rad) * alpha
                    smoothCos = smoothCos * (1.0 - alpha) + cos(rad) * alpha
                }
                val filteredDeg = Math.toDegrees(atan2(smoothSin, smoothCos)).toFloat()
                azimuthDeg = FengShuiCompassEngine.normalizeAzimuth(filteredDeg)
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            pushAzimuth(deg)
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                            if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                pushAzimuth(Math.toDegrees(orientationAngles[0].toDouble()).toFloat())
                            }
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeomagnetic = true
                            if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                pushAzimuth(Math.toDegrees(orientationAngles[0].toDouble()).toFloat())
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                        sensorAccuracy = accuracy
                    }
                }
            }

            if (rotationVector != null) {
                sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val sectors = remember(bazi) { FengShuiCompassEngine.buildSectorMap(bazi) }
    val activeAzimuthDeg = if (manualPreviewEnabled || !hasSensorHardware) manualSliderState.value * 359f else azimuthDeg
    val reading = remember(activeAzimuthDeg, bazi) { FengShuiCompassEngine.evaluateHeading(activeAzimuthDeg, bazi) }
    val displayDeg = reading.azimuthDeg.roundToInt() % 360

    // Gentle haptic lock-on when aligning with an auspicious Kua or Balancing Element direction
    LaunchedEffect(reading.isLockedOnAuspicious, reading.currentSector.direction) {
        if (hasSensorHardware && reading.isLockedOnAuspicious) {
            if (lastLockedSector != reading.currentSector.direction) {
                lastLockedSector = reading.currentSector.direction
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } else if (!reading.isLockedOnAuspicious) {
            lastLockedSector = null
        }
    }

    val statusAccent by animateColorAsState(
        targetValue = if (reading.currentSector.role.isAuspicious) JadeEmerald else ChampagneGold,
        animationSpec = tween(250),
        label = "compass_status_accent"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CelestialCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val kuaShortGroup = if (bazi.kuaGroup.startsWith("East")) "EAST GROUP" else "WEST GROUP"
                    Text(
                        text = "LIVE LUOPAN · KUA ${bazi.kuaNumber} · $kuaShortGroup",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.compass_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LuminousAmber
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = statusAccent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${displayDeg}° ${reading.currentSector.direction.code}",
                        style = MaterialTheme.typography.labelLarge,
                        color = statusAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("compass_heading_badge")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.compass_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MutedStarlight
            )

            if (!hasSensorHardware) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoseQuartz.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.SensorsOff, contentDescription = null, tint = RoseQuartz, modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(R.string.compass_no_sensor),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryInk
                        )
                    }
                }
            } else if (sensorAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.compass_calibrate),
                    style = MaterialTheme.typography.labelSmall,
                    color = LuminousAmber
                )
            }

            Spacer(Modifier.height(14.dp))

            // Celestial Luopan Compass Dial
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .testTag("feng_shui_compass_canvas")
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f * 0.90f

                    // Outer dark bezel halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1A2547), Color(0xFF0A1024), ObsidianNight),
                            center = center,
                            radius = radius * 1.12f
                        ),
                        radius = radius * 1.06f,
                        center = center
                    )

                    // Fixed top lubber triangle (phone heading pointer)
                    val pointerY = center.y - radius * 1.04f
                    val pointerPath = Path().apply {
                        moveTo(center.x, pointerY + 14.dp.toPx())
                        lineTo(center.x - 8.dp.toPx(), pointerY - 2.dp.toPx())
                        lineTo(center.x + 8.dp.toPx(), pointerY - 2.dp.toPx())
                        close()
                    }
                    drawPath(pointerPath, color = if (reading.isLockedOnAuspicious) JadeEmerald else LuminousAmber)

                    // Rotating compass rose (-activeAzimuthDeg so North points toward magnetic North)
                    rotate(degrees = -activeAzimuthDeg, pivot = center) {
                        // 8 Bagua / Kua directional wedges
                        sectors.forEach { sector ->
                            val startAngle = sector.direction.centerDeg - 90f - 22.5f
                            val wedgeColor = when {
                                sector.direction == reading.bestWealthDirection.direction -> JadeEmerald.copy(alpha = 0.28f)
                                sector.role.isAuspicious -> ChampagneGold.copy(alpha = 0.16f)
                                else -> Color.Transparent
                            }
                            if (wedgeColor != Color.Transparent) {
                                drawArc(
                                    color = wedgeColor,
                                    startAngle = startAngle,
                                    sweepAngle = 45f,
                                    useCenter = true,
                                    topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
                                    size = Size(radius * 1.76f, radius * 1.76f)
                                )
                            }
                        }

                        // Concentric astrolabe rings
                        drawCircle(ChampagneGold.copy(alpha = 0.55f), radius = radius, center = center, style = Stroke(2.dp.toPx()))
                        drawCircle(BorderGoldSubtle, radius = radius * 0.72f, center = center, style = Stroke(1.2.dp.toPx()))
                        drawCircle(BorderGoldSubtle.copy(alpha = 0.6f), radius = radius * 0.42f, center = center, style = Stroke(1.dp.toPx()))

                        // Degree tick marks every 15°
                        for (deg in 0 until 360 step 15) {
                            val rad = (deg - 90) * PI / 180.0
                            val isMajor = deg % 45 == 0
                            val innerR = radius * if (isMajor) 0.86f else 0.92f
                            drawLine(
                                color = if (deg == 0) RoseQuartz else ChampagneGold.copy(alpha = if (isMajor) 0.8f else 0.35f),
                                start = Offset(center.x + (innerR * cos(rad)).toFloat(), center.y + (innerR * sin(rad)).toFloat()),
                                end = Offset(center.x + (radius * cos(rad)).toFloat(), center.y + (radius * sin(rad)).toFloat()),
                                strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Sector labels + balancing element star
                        val labelPaint = AndroidPaint().apply {
                            isAntiAlias = true
                            textAlign = AndroidPaint.Align.CENTER
                            isFakeBoldText = true
                        }
                        sectors.forEach { sector ->
                            val rad = (sector.direction.centerDeg - 90.0) * PI / 180.0
                            val labelR = radius * 0.60f
                            val lx = center.x + (labelR * cos(rad)).toFloat()
                            val ly = center.y + (labelR * sin(rad)).toFloat() + 5.dp.toPx()

                            labelPaint.textSize = (if (sector.direction.code.length == 1) 14f else 11.5f) * density
                            labelPaint.color = when {
                                sector.direction == CompassDirection.NORTH -> RoseQuartz.toArgb()
                                sector.role.isAuspicious -> LuminousAmber.toArgb()
                                else -> MutedStarlight.toArgb()
                            }
                            drawContext.canvas.nativeCanvas.drawText(sector.direction.code, lx, ly, labelPaint)

                            if (sector.matchesBalancingElement) {
                                val starR = radius * 0.80f
                                val sx = center.x + (starR * cos(rad)).toFloat()
                                val sy = center.y + (starR * sin(rad)).toFloat()
                                drawCircle(color = JadeEmerald, radius = 4.5.dp.toPx(), center = Offset(sx, sy))
                            }
                        }

                        // Classic North/South magnetic needle
                        val northTip = Offset(center.x, center.y - radius * 0.34f)
                        val southTip = Offset(center.x, center.y + radius * 0.34f)
                        val needleHalfW = 6.dp.toPx()
                        val northPath = Path().apply {
                            moveTo(northTip.x, northTip.y)
                            lineTo(center.x - needleHalfW, center.y)
                            lineTo(center.x + needleHalfW, center.y)
                            close()
                        }
                        val southPath = Path().apply {
                            moveTo(southTip.x, southTip.y)
                            lineTo(center.x - needleHalfW, center.y)
                            lineTo(center.x + needleHalfW, center.y)
                            close()
                        }
                        drawPath(northPath, color = RoseQuartz)
                        drawPath(southPath, color = MutedStarlight.copy(alpha = 0.7f))
                        drawCircle(color = ChampagneGold, radius = 4.5.dp.toPx(), center = center)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Optional Manual Dial Toggle so users indoors or on flat desks can inspect any 360° heading
            if (hasSensorHardware) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (manualPreviewEnabled) "Manual Dial Preview" else "Live Magnetometer",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (manualPreviewEnabled) LuminousAmber else MutedStarlight
                    )
                    Surface(
                        color = if (manualPreviewEnabled) ChampagneGold.copy(alpha = 0.18f) else DeepCelestial,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (manualPreviewEnabled) ChampagneGold.copy(alpha = 0.7f) else BorderGoldSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (!manualPreviewEnabled) {
                                    manualSliderState.value = (reading.bestWealthDirection.direction.centerDeg / 359f).coerceIn(0f, 1f)
                                }
                                manualPreviewEnabled = !manualPreviewEnabled
                            }
                            .testTag("compass_manual_toggle")
                    ) {
                        Text(
                            text = if (manualPreviewEnabled) "Live Sensor" else "Explore 360°",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (manualPreviewEnabled) LuminousAmber else ChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (manualPreviewEnabled || !hasSensorHardware) {
                Slider(
                    state = manualSliderState,
                    onValueChange = { manualSliderState.value = it },
                    colors = SliderDefaults.colors(
                        thumbColor = LuminousAmber,
                        activeTrackColor = ChampagneGold,
                        inactiveTrackColor = BorderGoldSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compass_manual_slider")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Active Heading Interpretation Pill
            Surface(
                color = if (reading.currentSector.role.isAuspicious) JadeEmerald.copy(alpha = 0.14f) else DeepCelestial,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (reading.currentSector.role.isAuspicious) JadeEmerald.copy(alpha = 0.6f) else BorderGoldSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (reading.currentSector.role.isAuspicious) Icons.Rounded.Verified else Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.compass_facing, reading.currentSector.direction.label, reading.currentSector.direction.trigram),
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryInk
                        )
                    }
                    Text(
                        text = reading.currentSector.role.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusAccent
                    )
                    Text(
                        text = reading.currentSector.role.guidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                    if (reading.currentSector.direction != reading.bestWealthDirection.direction) {
                        val turnHint = if (reading.deltaToBestDeg >= 0f) {
                            "+${reading.deltaToBestDeg.roundToInt()}°"
                        } else {
                            "-${(-reading.deltaToBestDeg).roundToInt()}°"
                        }
                        Text(
                            text = "${reading.bestWealthDirection.direction.label}: $turnHint",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousAmber
                        )
                    }
                }
            }
        }

        // Complete 4 Auspicious Kua Directions Card
        CelestialCard {
            Text(
                text = stringResource(R.string.compass_auspicious_title),
                style = MaterialTheme.typography.headlineSmall,
                color = LuminousAmber
            )
            Text(
                text = "Balancing Element (Dụng Thần): ${bazi.balancingElement.label} (${bazi.balancingElement.viLabel}) · ${bazi.balancingElement.luckyColor}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedStarlight
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                sectors
                    .filter { it.role.isAuspicious }
                    .sortedBy { it.role.priorityRank }
                    .forEach { sector ->
                        val elColor = elementTint(sector.direction.element)
                        Surface(
                            color = DeepCelestial,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sector.matchesBalancingElement) JadeEmerald.copy(alpha = 0.7f) else BorderGoldSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(elColor.copy(alpha = 0.18f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sector.direction.code,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = elColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sector.direction.label} (${sector.direction.centerDeg.roundToInt()}°) · ${sector.role.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IvoryInk
                                    )
                                    Text(
                                        text = sector.role.guidance,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }
}

private fun elementTint(element: FiveElement): Color = when (element) {
    FiveElement.WOOD -> ElementWood
    FiveElement.FIRE -> ElementFire
    FiveElement.EARTH -> ElementEarth
    FiveElement.METAL -> ElementMetal
    FiveElement.WATER -> ElementWater
}
