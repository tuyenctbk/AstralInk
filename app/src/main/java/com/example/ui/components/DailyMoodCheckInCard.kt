package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MoodCheckIn
import com.example.domain.engine.DailyMood
import com.example.domain.engine.MonthlyMoodRecap
import com.example.domain.engine.MoodAlignmentEngine
import com.example.domain.engine.MoodTrendPoint
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyMoodCheckInCard(
    energyScore: Int,
    checkIns: List<MoodCheckIn>,
    onSaveMoodCheckIn: (moodKey: String, energyScore: Int, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { MoodAlignmentEngine.todayIso() }
    val summary = remember(checkIns, todayIso) {
        MoodAlignmentEngine.summarize(checkIns, todayIso)
    }
    val monthlyRecap = remember(checkIns, todayIso) {
        MoodAlignmentEngine.calculateMonthlyRecap(checkIns, todayIso)
    }
    val todayEntry = summary.todayEntry

    var selectedMoodKey by rememberSaveable(todayEntry?.moodKey) {
        mutableStateOf(todayEntry?.moodKey ?: DailyMood.BALANCED.key)
    }
    var reflectionNote by rememberSaveable(todayEntry?.note) {
        mutableStateOf(todayEntry?.note ?: "")
    }
    var isEditing by rememberSaveable(todayEntry == null) {
        mutableStateOf(todayEntry == null)
    }

    CelestialCard(modifier = modifier.testTag("daily_mood_checkin_card")) {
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
                    imageVector = Icons.Rounded.Mood,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.mood_checkin_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousAmber
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (summary.currentStreakDays > 0) {
                    Surface(
                        color = LuminousAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LuminousAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("mood_streak_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = LuminousAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.mood_streak_badge, summary.currentStreakDays),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LuminousAmber
                            )
                        }
                    }
                }
                if (summary.totalCheckIns > 0) {
                    Surface(
                        color = JadeEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("mood_alignment_badge")
                    ) {
                        Text(
                            text = stringResource(R.string.mood_alignment_badge, summary.alignmentPercent),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = JadeEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.mood_checkin_desc, energyScore),
            style = MaterialTheme.typography.bodySmall,
            color = MutedStarlight
        )

        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DailyMood.entries.forEach { mood ->
                val isSelected = selectedMoodKey == mood.key
                val accent = moodColor(mood)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedMoodKey = mood.key
                        isEditing = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = moodIcon(mood),
                            contentDescription = null,
                            tint = if (isSelected) accent else MutedStarlight,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(moodLabelRes(mood)),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.20f),
                        selectedLabelColor = IvoryInk
                    ),
                    modifier = Modifier.testTag("mood_chip_${mood.key.lowercase()}")
                )
            }
        }

        if (isEditing) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = reflectionNote,
                onValueChange = { if (it.length <= 200) reflectionNote = it },
                placeholder = { Text(stringResource(R.string.mood_note_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mood_note_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    onSaveMoodCheckIn(selectedMoodKey, energyScore, reflectionNote)
                    if (todayEntry != null) {
                        isEditing = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = ObsidianNight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_mood_checkin_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(if (todayEntry == null) R.string.mood_save_cta else R.string.mood_update_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (todayEntry != null) {
            Spacer(Modifier.height(8.dp))
            val savedMood = DailyMood.fromKey(todayEntry.moodKey)
            Surface(
                color = DeepCelestial,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderGoldSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = stringResource(
                            R.string.mood_logged_summary,
                            stringResource(moodLabelRes(savedMood)),
                            todayEntry.energyScore
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = moodColor(savedMood)
                    )
                    if (todayEntry.note.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = todayEntry.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryInk.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // 14-day Energy vs Mood Trend Chart
        Spacer(Modifier.height(14.dp))
        MoodEnergyTrendChart(
            points = summary.trendFourteen,
            avgEnergy = summary.avgEnergyScore,
            avgMood = summary.avgMoodScore,
            loggedCount = summary.totalCheckIns
        )

        if (monthlyRecap.daysLogged > 0) {
            Spacer(Modifier.height(10.dp))
            MonthlyMoodRecapStrip(recap = monthlyRecap)
        }

        if (summary.recentSeven.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.mood_recent_days, summary.totalCheckIns),
                style = MaterialTheme.typography.labelSmall,
                color = MutedStarlight
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                summary.recentSeven.forEach { entry ->
                    val mood = DailyMood.fromKey(entry.moodKey)
                    val accent = moodColor(mood)
                    val shortDate = entry.dateIso.takeLast(5) // MM-DD
                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = moodIcon(mood),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$shortDate · ${entry.energyScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodEnergyTrendChart(
    points: List<MoodTrendPoint>,
    avgEnergy: Int,
    avgMood: Int,
    loggedCount: Int
) {
    Surface(
        color = DeepCelestial.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderGoldSubtle.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mood_energy_trend_chart")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.mood_trend_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LuminousAmber
                    )
                }
                if (loggedCount > 0) {
                    Text(
                        text = stringResource(R.string.mood_trend_avg_format, avgEnergy, avgMood),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedStarlight
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val hasData = points.any { it.energyScore != null && it.moodScore != null }
            if (!hasData) {
                Text(
                    text = stringResource(R.string.mood_trend_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                // Legend row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrendLegendDot(
                        color = LuminousAmber,
                        label = stringResource(R.string.mood_trend_energy_label)
                    )
                    TrendLegendDot(
                        color = JadeEmerald,
                        label = stringResource(R.string.mood_trend_mood_label)
                    )
                }

                Spacer(Modifier.height(8.dp))

                val energyLineColor = LuminousAmber
                val moodLineColor = JadeEmerald
                val gridColor = MutedStarlight.copy(alpha = 0.2f)
                val emptyDotColor = MutedStarlight.copy(alpha = 0.24f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                ) {
                    val leftPad = 12f
                    val rightPad = 12f
                    val topPad = 14f
                    val bottomPad = 14f
                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Subtle horizontal dashed gridlines at 25 / 50 / 75 / 100
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { pct ->
                        val y = topPad + chartH * (1f - pct)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1.5f,
                            pathEffect = dashEffect
                        )
                    }

                    val stepX = if (points.size > 1) chartW / (points.size - 1) else 0f
                    val energyOffsets = mutableListOf<Offset>()
                    val moodOffsets = mutableListOf<Offset>()

                    points.forEachIndexed { idx, pt ->
                        val x = leftPad + idx * stepX
                        val energyVal = pt.energyScore
                        val moodVal = pt.moodScore
                        if (energyVal != null && moodVal != null) {
                            val ey = topPad + chartH * (1f - (energyVal.coerceIn(0, 100) / 100f))
                            val my = topPad + chartH * (1f - (moodVal.coerceIn(0, 100) / 100f))
                            energyOffsets.add(Offset(x, ey))
                            moodOffsets.add(Offset(x, my))
                        } else {
                            // Tiny anchor tick along baseline for unlogged days
                            drawCircle(
                                color = emptyDotColor,
                                radius = 3f,
                                center = Offset(x, topPad + chartH)
                            )
                        }
                    }

                    // Soft area fill under Energy curve
                    if (energyOffsets.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(energyOffsets.first().x, topPad + chartH)
                            energyOffsets.forEach { lineTo(it.x, it.y) }
                            lineTo(energyOffsets.last().x, topPad + chartH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    energyLineColor.copy(alpha = 0.22f),
                                    energyLineColor.copy(alpha = 0.02f)
                                ),
                                startY = topPad,
                                endY = topPad + chartH
                            )
                        )
                    }

                    // Energy line
                    if (energyOffsets.size >= 2) {
                        val energyPath = Path().apply {
                            moveTo(energyOffsets.first().x, energyOffsets.first().y)
                            for (i in 1 until energyOffsets.size) {
                                lineTo(energyOffsets[i].x, energyOffsets[i].y)
                            }
                        }
                        drawPath(
                            path = energyPath,
                            color = energyLineColor,
                            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Mood line
                    if (moodOffsets.size >= 2) {
                        val moodPath = Path().apply {
                            moveTo(moodOffsets.first().x, moodOffsets.first().y)
                            for (i in 1 until moodOffsets.size) {
                                lineTo(moodOffsets[i].x, moodOffsets[i].y)
                            }
                        }
                        drawPath(
                            path = moodPath,
                            color = moodLineColor,
                            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Data point nodes
                    energyOffsets.forEach { pt ->
                        drawCircle(color = ObsidianNight, radius = 7f, center = pt)
                        drawCircle(color = energyLineColor, radius = 4.5f, center = pt)
                    }
                    moodOffsets.forEach { pt ->
                        drawCircle(color = ObsidianNight, radius = 7f, center = pt)
                        drawCircle(color = moodLineColor, radius = 4.5f, center = pt)
                    }
                }

                // Start / mid / today date labels
                if (points.size >= 14) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = points.first().dateIso.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                        Text(
                            text = points[6].dateIso.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                        Text(
                            text = stringResource(R.string.mood_trend_today),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IvoryInk.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun MonthlyMoodRecapStrip(recap: MonthlyMoodRecap) {
    val topMood = DailyMood.fromKey(recap.topMoodKey)
    val accent = moodColor(topMood)
    Surface(
        color = DeepCelestial.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_mood_recap_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.mood_recap_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LuminousAmber
                    )
                }
                Text(
                    text = stringResource(R.string.mood_recap_days, recap.daysLogged),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStarlight
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecapMetricPill(
                    label = stringResource(R.string.mood_recap_top_mood),
                    value = stringResource(moodLabelRes(topMood)),
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
                RecapMetricPill(
                    label = stringResource(R.string.mood_recap_avg_energy),
                    value = "${recap.avgEnergyScore}%",
                    accent = LuminousAmber,
                    modifier = Modifier.weight(1f)
                )
                RecapMetricPill(
                    label = stringResource(R.string.mood_recap_alignment),
                    value = "${recap.avgAlignmentPercent}%",
                    accent = JadeEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
            recap.bestAlignedDateIso?.let { bestDate ->
                Text(
                    text = stringResource(R.string.mood_recap_best_day, bestDate.takeLast(5)),
                    style = MaterialTheme.typography.labelSmall,
                    color = JadeEmerald.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun RecapMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedStarlight,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

private fun moodLabelRes(mood: DailyMood): Int = when (mood) {
    DailyMood.RADIANT -> R.string.mood_radiant
    DailyMood.FOCUSED -> R.string.mood_focused
    DailyMood.BALANCED -> R.string.mood_balanced
    DailyMood.REFLECTIVE -> R.string.mood_reflective
    DailyMood.DRAINED -> R.string.mood_drained
}

private fun moodIcon(mood: DailyMood): ImageVector = when (mood) {
    DailyMood.RADIANT -> Icons.Rounded.WbSunny
    DailyMood.FOCUSED -> Icons.Rounded.Bolt
    DailyMood.BALANCED -> Icons.Rounded.Balance
    DailyMood.REFLECTIVE -> Icons.Rounded.NightsStay
    DailyMood.DRAINED -> Icons.Rounded.Battery2Bar
}

private fun moodColor(mood: DailyMood): Color = when (mood) {
    DailyMood.RADIANT -> LuminousAmber
    DailyMood.FOCUSED -> JadeEmerald
    DailyMood.BALANCED -> ChampagneGold
    DailyMood.REFLECTIVE -> AstralViolet
    DailyMood.DRAINED -> RoseQuartz
}
