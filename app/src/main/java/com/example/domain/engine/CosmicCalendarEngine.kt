package com.example.domain.engine

import java.util.Calendar

data class CosmicCalendarDay(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int,
    val dateIso: String,
    val energyScore: Int,
    val personalDay: Int,
    val pillarTitle: String,
    val pillarElement: String,
    val deepWorkWindow: String,
    val luckyColor: String,
    val moonPhase: MoonPhaseInfo,
    val isAuspicious: Boolean,
    val isToday: Boolean
)

data class CosmicCalendarMonth(
    val year: Int,
    val month: Int, // 1..12
    val firstDayOffsetMonday: Int, // 0 = Monday .. 6 = Sunday
    val days: List<CosmicCalendarDay>,
    val peakDay: CosmicCalendarDay?,
    val averageScore: Int,
    val auspiciousCount: Int,
    val newMoonDays: List<Int>,
    val fullMoonDays: List<Int>
)

/**
 * Pure-Kotlin monthly cosmic energy and lunar phase calendar engine (offline, 0 API cost).
 */
object CosmicCalendarEngine {

    private const val AUSPICIOUS_THRESHOLD = 78

    fun calculateMonth(
        year: Int,
        month: Int, // 1..12
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        astrology: WesternAstrologyChart,
        bazi: BaZiChart,
        numerology: NumerologyProfile,
        todayCalendar: Calendar = Calendar.getInstance()
    ): CosmicCalendarMonth {
        val safeMonth = month.coerceIn(1, 12)
        val firstCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffsetMonday = (firstCal.get(Calendar.DAY_OF_WEEK) + 5) % 7

        val todayY = todayCalendar.get(Calendar.YEAR)
        val todayM = todayCalendar.get(Calendar.MONTH) + 1
        val todayD = todayCalendar.get(Calendar.DAY_OF_MONTH)

        val days = (1..daysInMonth).map { day ->
            val cal = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, safeMonth - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 12)
            }
            val personalYear = NumerologyEngine.reduce(birthMonth + birthDay + NumerologyEngine.reduce(year, false), false)
            val personalMonth = NumerologyEngine.reduce(personalYear + safeMonth, false)
            val personalDay = NumerologyEngine.reduce(personalMonth + day, false)
            val dayNumerology = numerology.copy(
                personalYear = personalYear,
                personalMonth = personalMonth,
                personalDay = personalDay
            )
            val forecast = NumerologyEngine.calculateDailyEnergy(
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay,
                astrology = astrology,
                bazi = bazi,
                numerology = dayNumerology,
                today = cal
            )
            val moonInfo = MoonPhaseEngine.calculateForDate(year, safeMonth, day)
            val iso = "$year-${safeMonth.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
            CosmicCalendarDay(
                year = year,
                month = safeMonth,
                dayOfMonth = day,
                dateIso = iso,
                energyScore = forecast.overallScore,
                personalDay = forecast.personalDayNumber,
                pillarTitle = forecast.todayBaZiPillar.title,
                pillarElement = forecast.todayBaZiPillar.stem.element.label,
                deepWorkWindow = forecast.deepWorkWindow,
                luckyColor = forecast.luckyColor,
                moonPhase = moonInfo,
                isAuspicious = forecast.overallScore >= AUSPICIOUS_THRESHOLD,
                isToday = (year == todayY && safeMonth == todayM && day == todayD)
            )
        }

        // Deduplicate consecutive days that share the NEW_MOON or FULL_MOON phase bucket by choosing peak day.
        val newMoonDays = findPhasePeakDays(days, MoonPhaseType.NEW_MOON) { it.moonPhase.illuminationPercent }
        val fullMoonDays = findPhasePeakDays(days, MoonPhaseType.FULL_MOON) { 100 - it.moonPhase.illuminationPercent }

        return CosmicCalendarMonth(
            year = year,
            month = safeMonth,
            firstDayOffsetMonday = firstDayOffsetMonday,
            days = days,
            peakDay = days.maxByOrNull { it.energyScore },
            averageScore = if (days.isNotEmpty()) days.map { it.energyScore }.average().toInt() else 0,
            auspiciousCount = days.count { it.isAuspicious },
            newMoonDays = newMoonDays,
            fullMoonDays = fullMoonDays
        )
    }

    private fun findPhasePeakDays(
        days: List<CosmicCalendarDay>,
        targetType: MoonPhaseType,
        distanceScore: (CosmicCalendarDay) -> Int
    ): List<Int> {
        val result = mutableListOf<Int>()
        var cluster = mutableListOf<CosmicCalendarDay>()
        for (d in days) {
            if (d.moonPhase.type == targetType) {
                cluster.add(d)
            } else if (cluster.isNotEmpty()) {
                cluster.minByOrNull(distanceScore)?.let { result.add(it.dayOfMonth) }
                cluster = mutableListOf()
            }
        }
        if (cluster.isNotEmpty()) {
            cluster.minByOrNull(distanceScore)?.let { result.add(it.dayOfMonth) }
        }
        return result
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = (year * 12 + (month - 1)) + deltaMonths
        val nextYear = total / 12
        val nextMonth = (total % 12) + 1
        return if (nextMonth <= 0) {
            (nextYear - 1) to (nextMonth + 12)
        } else {
            nextYear to nextMonth
        }
    }
}
