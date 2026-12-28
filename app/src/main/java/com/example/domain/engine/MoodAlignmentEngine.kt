package com.example.domain.engine

import com.example.data.model.MoodCheckIn
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class DailyMood(val key: String, val score: Int) {
    RADIANT("RADIANT", 94),
    FOCUSED("FOCUSED", 80),
    BALANCED("BALANCED", 68),
    REFLECTIVE("REFLECTIVE", 52),
    DRAINED("DRAINED", 34);

    companion object {
        fun fromKey(key: String?): DailyMood =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BALANCED
    }
}

data class MoodTrendPoint(
    val dateIso: String,
    val shortLabel: String,
    val moodScore: Int?,
    val energyScore: Int?,
    val moodKey: String?
)

data class MoodAlignmentSummary(
    val todayEntry: MoodCheckIn?,
    val totalCheckIns: Int,
    val alignmentPercent: Int,
    val avgMoodScore: Int,
    val avgEnergyScore: Int,
    val currentStreakDays: Int,
    val recentSeven: List<MoodCheckIn>,
    val trendFourteen: List<MoodTrendPoint>
)

data class MonthlyMoodRecap(
    val daysLogged: Int,
    val topMoodKey: String?,
    val avgEnergyScore: Int,
    val avgMoodScore: Int,
    val avgAlignmentPercent: Int,
    val bestAlignedDateIso: String?
)

object MoodAlignmentEngine {

    fun todayIso(calendar: Calendar = Calendar.getInstance()): String {
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun parseIsoToCalendar(iso: String): Calendar? {
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
        }
    }

    fun buildFourteenDayTrend(
        entries: List<MoodCheckIn>,
        todayIso: String = todayIso()
    ): List<MoodTrendPoint> {
        val baseCal = parseIsoToCalendar(todayIso) ?: Calendar.getInstance()
        val byDate = entries.associateBy { it.dateIso }
        return (13 downTo 0).map { offset ->
            val cal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val iso = todayIso(cal)
            val entry = byDate[iso]
            val dayLabel = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))
            if (entry != null) {
                val mood = DailyMood.fromKey(entry.moodKey)
                MoodTrendPoint(
                    dateIso = iso,
                    shortLabel = dayLabel,
                    moodScore = mood.score,
                    energyScore = entry.energyScore.coerceIn(0, 100),
                    moodKey = mood.key
                )
            } else {
                MoodTrendPoint(
                    dateIso = iso,
                    shortLabel = dayLabel,
                    moodScore = null,
                    energyScore = null,
                    moodKey = null
                )
            }
        }
    }

    fun calculateStreakDays(
        entries: List<MoodCheckIn>,
        todayIso: String = todayIso()
    ): Int {
        if (entries.isEmpty()) return 0
        val loggedDates = entries.mapTo(mutableSetOf()) { it.dateIso }
        val baseCal = parseIsoToCalendar(todayIso) ?: Calendar.getInstance()
        // Allow streak to stay alive if user hasn't checked in yet today but logged yesterday
        if (!loggedDates.contains(todayIso)) {
            baseCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (loggedDates.contains(todayIso(baseCal))) {
            streak++
            baseCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun summarize(
        entries: List<MoodCheckIn>,
        todayIso: String = todayIso()
    ): MoodAlignmentSummary {
        val sorted = entries.sortedByDescending { it.dateIso }
        val todayEntry = sorted.firstOrNull { it.dateIso == todayIso }
        val trend = buildFourteenDayTrend(sorted, todayIso)
        if (sorted.isEmpty()) {
            return MoodAlignmentSummary(
                todayEntry = null,
                totalCheckIns = 0,
                alignmentPercent = 0,
                avgMoodScore = 0,
                avgEnergyScore = 0,
                currentStreakDays = 0,
                recentSeven = emptyList(),
                trendFourteen = trend
            )
        }
        val avgDiff = sorted.map { entry ->
            abs(DailyMood.fromKey(entry.moodKey).score - entry.energyScore.coerceIn(0, 100))
        }.average()
        val alignment = (100.0 - avgDiff * 1.15).toInt().coerceIn(20, 99)
        val avgMood = sorted.map { DailyMood.fromKey(it.moodKey).score }.average().toInt()
        val avgEnergy = sorted.map { it.energyScore.coerceIn(0, 100) }.average().toInt()
        val streak = calculateStreakDays(sorted, todayIso)

        return MoodAlignmentSummary(
            todayEntry = todayEntry,
            totalCheckIns = sorted.size,
            alignmentPercent = alignment,
            avgMoodScore = avgMood,
            avgEnergyScore = avgEnergy,
            currentStreakDays = streak,
            recentSeven = sorted.take(7),
            trendFourteen = trend
        )
    }

    fun calculateMonthlyRecap(
        entries: List<MoodCheckIn>,
        todayIso: String = todayIso()
    ): MonthlyMoodRecap {
        val baseCal = parseIsoToCalendar(todayIso) ?: Calendar.getInstance()
        val windowDates = (29 downTo 0).mapTo(mutableSetOf()) { offset ->
            val cal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            todayIso(cal)
        }
        val windowEntries = entries
            .filter { it.dateIso in windowDates }
            .distinctBy { it.dateIso }
            .sortedByDescending { it.dateIso }

        if (windowEntries.isEmpty()) {
            return MonthlyMoodRecap(
                daysLogged = 0,
                topMoodKey = null,
                avgEnergyScore = 0,
                avgMoodScore = 0,
                avgAlignmentPercent = 0,
                bestAlignedDateIso = null
            )
        }

        val topMoodKey = windowEntries
            .groupingBy { DailyMood.fromKey(it.moodKey).key }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val avgEnergy = windowEntries.map { it.energyScore.coerceIn(0, 100) }.average().toInt()
        val avgMood = windowEntries.map { DailyMood.fromKey(it.moodKey).score }.average().toInt()
        val avgDiff = windowEntries.map { entry ->
            abs(DailyMood.fromKey(entry.moodKey).score - entry.energyScore.coerceIn(0, 100))
        }.average()
        val avgAlignment = (100.0 - avgDiff * 1.15).toInt().coerceIn(20, 99)
        val bestAligned = windowEntries.minByOrNull { entry ->
            abs(DailyMood.fromKey(entry.moodKey).score - entry.energyScore.coerceIn(0, 100))
        }?.dateIso

        return MonthlyMoodRecap(
            daysLogged = windowEntries.size,
            topMoodKey = topMoodKey,
            avgEnergyScore = avgEnergy,
            avgMoodScore = avgMood,
            avgAlignmentPercent = avgAlignment,
            bestAlignedDateIso = bestAligned
        )
    }
}
