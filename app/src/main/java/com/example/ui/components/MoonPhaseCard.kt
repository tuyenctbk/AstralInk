package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.MoonPhaseEngine
import com.example.domain.engine.MoonPhaseType
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import kotlin.math.abs
import kotlin.math.cos

@Composable
fun MoonPhaseCard(
    modifier: Modifier = Modifier
) {
    val moonInfo = remember { MoonPhaseEngine.calculate() }
    val phaseName = stringResource(moonPhaseNameRes(moonInfo.type))
    val phaseCue = stringResource(moonPhaseCueRes(moonInfo.type))

    CelestialCard(modifier = modifier.testTag("moon_phase_card")) {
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
                    imageVector = Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.moon_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousAmber
                )
            }
            Surface(
                color = DeepCelestial,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderGoldSubtle)
            ) {
                Text(
                    text = stringResource(R.string.moon_illumination_format, moonInfo.illuminationPercent),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ChampagneGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MoonDiscCanvas(
                phaseFraction = moonInfo.phaseFraction,
                modifier = Modifier.size(72.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = phaseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = IvoryInk
                )
                Text(
                    text = phaseCue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = LuminousAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LuminousAmber.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (moonInfo.daysToFullMoon == 0) {
                                stringResource(R.string.moon_tonight_full)
                            } else {
                                stringResource(R.string.moon_next_full_days, moonInfo.daysToFullMoon)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousAmber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = JadeEmerald.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (moonInfo.daysToNewMoon == 0) {
                                stringResource(R.string.moon_tonight_new)
                            } else {
                                stringResource(R.string.moon_next_new_days, moonInfo.daysToNewMoon)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = JadeEmerald,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoonDiscCanvas(
    phaseFraction: Double,
    modifier: Modifier = Modifier
) {
    val litTop = IvoryInk
    val litBottom = ChampagneGold
    val shadowColor = DeepCelestial
    val haloColor = ChampagneGold.copy(alpha = 0.25f)
    val ringColor = ChampagneGold.copy(alpha = 0.45f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.39f

        // Soft outer glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(haloColor, Color.Transparent),
                center = center,
                radius = radius * 1.38f
            ),
            radius = radius * 1.38f,
            center = center
        )

        val discPath = Path().apply {
            addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        }

        // Shadow base
        drawCircle(color = shadowColor, radius = radius, center = center)

        // Illuminated region clipped to moon disc
        clipPath(discPath) {
            val isWaxing = phaseFraction <= 0.5
            // Lit half (right side when waxing, left side when waning)
            val cosVal = cos(2.0 * Math.PI * phaseFraction)
            val litBrush = Brush.verticalGradient(
                colors = listOf(litTop, litBottom),
                startY = center.y - radius,
                endY = center.y + radius
            )

            // Draw full disc if near full moon
            if (cosVal <= -0.96) {
                drawCircle(brush = litBrush, radius = radius, center = center)
            } else if (cosVal < 0.96) {
                // Draw lit hemisphere
                drawRect(
                    brush = litBrush,
                    topLeft = Offset(if (isWaxing) center.x else center.x - radius, center.y - radius),
                    size = Size(radius, radius * 2f)
                )
                // Terminator ellipse: positive cos => crescent (dark overlay on lit side);
                // negative cos => gibbous (lit overlay on dark side)
                val rx = (abs(cosVal) * radius).toFloat().coerceAtLeast(1f)
                val isGibbous = cosVal < 0.0
                if (isGibbous) {
                    drawOval(
                        brush = litBrush,
                        topLeft = Offset(center.x - rx, center.y - radius),
                        size = Size(rx * 2f, radius * 2f)
                    )
                } else {
                    drawOval(
                        color = shadowColor,
                        topLeft = Offset(center.x - rx, center.y - radius),
                        size = Size(rx * 2f, radius * 2f)
                    )
                }
            }
        }

        // Delicate celestial rim ring
        drawCircle(
            color = ringColor,
            radius = radius,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f)
        )
    }
}

private fun moonPhaseNameRes(type: MoonPhaseType): Int = when (type) {
    MoonPhaseType.NEW_MOON -> R.string.moon_phase_new
    MoonPhaseType.WAXING_CRESCENT -> R.string.moon_phase_waxing_crescent
    MoonPhaseType.FIRST_QUARTER -> R.string.moon_phase_first_quarter
    MoonPhaseType.WAXING_GIBBOUS -> R.string.moon_phase_waxing_gibbous
    MoonPhaseType.FULL_MOON -> R.string.moon_phase_full
    MoonPhaseType.WANING_GIBBOUS -> R.string.moon_phase_waning_gibbous
    MoonPhaseType.LAST_QUARTER -> R.string.moon_phase_last_quarter
    MoonPhaseType.WANING_CRESCENT -> R.string.moon_phase_waning_crescent
}

private fun moonPhaseCueRes(type: MoonPhaseType): Int = when (type) {
    MoonPhaseType.NEW_MOON -> R.string.moon_cue_new
    MoonPhaseType.WAXING_CRESCENT -> R.string.moon_cue_waxing_crescent
    MoonPhaseType.FIRST_QUARTER -> R.string.moon_cue_first_quarter
    MoonPhaseType.WAXING_GIBBOUS -> R.string.moon_cue_waxing_gibbous
    MoonPhaseType.FULL_MOON -> R.string.moon_cue_full
    MoonPhaseType.WANING_GIBBOUS -> R.string.moon_cue_waning_gibbous
    MoonPhaseType.LAST_QUARTER -> R.string.moon_cue_last_quarter
    MoonPhaseType.WANING_CRESCENT -> R.string.moon_cue_waning_crescent
}
