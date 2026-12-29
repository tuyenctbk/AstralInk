package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.CosmicCalendarEngine
import com.example.domain.engine.MoonPhaseType
import com.example.ui.viewmodel.HolisticChartBundle
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.MutedStarlight
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

@Composable
fun CosmicCalendarCard(
    bundle: HolisticChartBundle,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val now = remember { Calendar.getInstance() }
    var visibleYear by rememberSaveable { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var visibleMonth by rememberSaveable { mutableIntStateOf(now.get(Calendar.MONTH) + 1) }
    var selectedDayOfMonth by rememberSaveable { mutableIntStateOf(now.get(Calendar.DAY_OF_MONTH)) }

    val monthData = remember(
        visibleYear,
        visibleMonth,
        bundle.profile.birthYear,
        bundle.profile.birthMonth,
        bundle.profile.birthDay,
        bundle.bazi.dayMaster.name
    ) {
        CosmicCalendarEngine.calculateMonth(
            year = visibleYear,
            month = visibleMonth,
            birthYear = bundle.profile.birthYear,
            birthMonth = bundle.profile.birthMonth,
            birthDay = bundle.profile.birthDay,
            astrology = bundle.astrology,
            bazi = bundle.bazi,
            numerology = bundle.numerology
        )
    }

    val safeSelectedDay = monthData.days.firstOrNull { it.dayOfMonth == selectedDayOfMonth }
        ?: monthData.days.firstOrNull { it.isToday }
        ?: monthData.days.first()

    val currentLocale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val monthLabel = remember(visibleYear, visibleMonth, currentLocale) {
        val monthName = DateFormatSymbols(currentLocale).months
            .getOrNull(visibleMonth - 1)
            ?.replaceFirstChar { it.uppercase(currentLocale) } ?: "$visibleMonth"
        "$monthName $visibleYear"
    }

    val weekdayLabels = remember(currentLocale) {
        val syms = DateFormatSymbols(currentLocale).shortWeekdays
        // Order Monday..Sunday (Calendar.MONDAY=2 .. Calendar.SATURDAY=7, Calendar.SUNDAY=1)
        listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        ).map { syms[it].take(2) }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightColor = MaterialTheme.colorScheme.onPrimaryContainer
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    CelestialCard(modifier = modifier, highlighted = true) {
        // Header & month switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cosmic_cal_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = highlightColor
                )
                Text(
                    text = stringResource(
                        R.string.cosmic_cal_subtitle_format,
                        monthData.auspiciousCount,
                        monthData.averageScore
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val (ny, nm) = CosmicCalendarEngine.shiftMonth(visibleYear, visibleMonth, -1)
                        visibleYear = ny
                        visibleMonth = nm
                        selectedDayOfMonth = 1
                    },
                    modifier = Modifier.testTag("cosmic_cal_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cosmic_cal_prev_month),
                        tint = highlightColor
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val (ny, nm) = CosmicCalendarEngine.shiftMonth(visibleYear, visibleMonth, 1)
                        visibleYear = ny
                        visibleMonth = nm
                        selectedDayOfMonth = 1
                    },
                    modifier = Modifier.testTag("cosmic_cal_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cosmic_cal_next_month),
                        tint = highlightColor
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = monthLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { wd ->
                Text(
                    text = wd,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStarlight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        // Calendar grid rows
        val totalSlots = monthData.firstDayOffsetMonday + monthData.days.size
        val rowCount = (totalSlots + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val slot = row * 7 + col
                        val dayIndex = slot - monthData.firstDayOffsetMonday
                        if (dayIndex !in monthData.days.indices) {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        } else {
                            val dayItem = monthData.days[dayIndex]
                            val isSelected = dayItem.dayOfMonth == safeSelectedDay.dayOfMonth
                            val isNewMoon = dayItem.dayOfMonth in monthData.newMoonDays
                            val isFullMoon = dayItem.dayOfMonth in monthData.fullMoonDays
                            val cellBg = when {
                                isSelected -> primaryColor.copy(alpha = 0.24f)
                                dayItem.isAuspicious -> JadeEmerald.copy(alpha = 0.14f)
                                else -> surfaceColor.copy(alpha = 0.5f)
                            }
                            val borderColor = when {
                                isSelected -> highlightColor
                                dayItem.isToday -> primaryColor
                                dayItem.isAuspicious -> JadeEmerald.copy(alpha = 0.45f)
                                else -> outlineColor.copy(alpha = 0.28f)
                            }

                            Surface(
                                color = cellBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected || dayItem.isToday) 1.3.dp else 0.7.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedDayOfMonth = dayItem.dayOfMonth
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .testTag("cosmic_cal_day_${dayItem.dayOfMonth}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${dayItem.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || dayItem.isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSelected -> highlightColor
                                            dayItem.isAuspicious -> JadeEmerald
                                            else -> IvoryInk
                                        }
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        when {
                                            isFullMoon -> Icon(
                                                imageVector = Icons.Rounded.LightMode,
                                                contentDescription = stringResource(R.string.moon_phase_full),
                                                tint = highlightColor,
                                                modifier = Modifier.size(9.dp)
                                            )
                                            isNewMoon -> Icon(
                                                imageVector = Icons.Rounded.DarkMode,
                                                contentDescription = stringResource(R.string.moon_phase_new),
                                                tint = MutedStarlight,
                                                modifier = Modifier.size(9.dp)
                                            )
                                            dayItem.isAuspicious -> Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(JadeEmerald)
                                            )
                                            else -> Spacer(Modifier.height(5.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // Legend strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(JadeEmerald))
                Text(stringResource(R.string.cosmic_cal_legend_peak), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.LightMode, null, tint = highlightColor, modifier = Modifier.size(11.dp))
                Text(stringResource(R.string.moon_phase_full), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.DarkMode, null, tint = MutedStarlight, modifier = Modifier.size(11.dp))
                Text(stringResource(R.string.moon_phase_new), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
            }
        }

        Spacer(Modifier.height(12.dp))
        // Selected Day Detail Panel
        Surface(
            color = surfaceColor,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cosmic_cal_detail_panel")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = safeSelectedDay.dateIso,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = highlightColor
                    )
                    Text(
                        text = "${safeSelectedDay.energyScore}/100",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (safeSelectedDay.isAuspicious) JadeEmerald else primaryColor
                    )
                }
                Text(
                    text = "${safeSelectedDay.pillarTitle} (${safeSelectedDay.pillarElement}) · ${stringResource(R.string.forecast_day_num, safeSelectedDay.personalDay)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor
                )
                val phaseLabelRes = when (safeSelectedDay.moonPhase.type) {
                    MoonPhaseType.NEW_MOON -> R.string.moon_phase_new
                    MoonPhaseType.WAXING_CRESCENT -> R.string.moon_phase_waxing_crescent
                    MoonPhaseType.FIRST_QUARTER -> R.string.moon_phase_first_quarter
                    MoonPhaseType.WAXING_GIBBOUS -> R.string.moon_phase_waxing_gibbous
                    MoonPhaseType.FULL_MOON -> R.string.moon_phase_full
                    MoonPhaseType.WANING_GIBBOUS -> R.string.moon_phase_waning_gibbous
                    MoonPhaseType.LAST_QUARTER -> R.string.moon_phase_last_quarter
                    MoonPhaseType.WANING_CRESCENT -> R.string.moon_phase_waning_crescent
                }
                Text(
                    text = "${stringResource(phaseLabelRes)} (${safeSelectedDay.moonPhase.illuminationPercent}%) · ${safeSelectedDay.luckyColor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                Text(
                    text = safeSelectedDay.deepWorkWindow,
                    style = MaterialTheme.typography.labelSmall,
                    color = JadeEmerald
                )
            }
        }
    }
}
