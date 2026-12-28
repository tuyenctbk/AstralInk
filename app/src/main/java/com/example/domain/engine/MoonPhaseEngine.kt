package com.example.domain.engine

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt

enum class MoonPhaseType(val key: String) {
    NEW_MOON("NEW_MOON"),
    WAXING_CRESCENT("WAXING_CRESCENT"),
    FIRST_QUARTER("FIRST_QUARTER"),
    WAXING_GIBBOUS("WAXING_GIBBOUS"),
    FULL_MOON("FULL_MOON"),
    WANING_GIBBOUS("WANING_GIBBOUS"),
    LAST_QUARTER("LAST_QUARTER"),
    WANING_CRESCENT("WANING_CRESCENT")
}

data class MoonPhaseInfo(
    val type: MoonPhaseType,
    val phaseFraction: Double, // 0.0 (New) .. 0.5 (Full) .. 1.0 (next New)
    val ageDays: Double,
    val illuminationPercent: Int,
    val isWaxing: Boolean,
    val daysToFullMoon: Int,
    val daysToNewMoon: Int
)

/**
 * Pure-Kotlin astronomical synodic moon phase calculator (0 API cost, offline-ready).
 * Uses mean synodic month (29.53058867 days) anchored to J2000 reference New Moon (2000-01-06 18:14 UTC).
 */
object MoonPhaseEngine {

    private const val SYNODIC_MONTH_DAYS = 29.53058867
    // 2000-01-06 18:14:00 UTC in epoch milliseconds
    private const val REF_NEW_MOON_MS = 947182440000L
    private const val MS_PER_DAY = 86_400_000.0

    fun calculate(epochMillis: Long = System.currentTimeMillis()): MoonPhaseInfo {
        val elapsedDays = (epochMillis - REF_NEW_MOON_MS) / MS_PER_DAY
        val rawAge = elapsedDays % SYNODIC_MONTH_DAYS
        val ageDays = if (rawAge < 0.0) rawAge + SYNODIC_MONTH_DAYS else rawAge
        val fraction = (ageDays / SYNODIC_MONTH_DAYS).coerceIn(0.0, 1.0)
        val illumination = ((1.0 - cos(2.0 * Math.PI * fraction)) * 50.0).roundToInt().coerceIn(0, 100)
        val isWaxing = fraction < 0.5

        val type = when {
            fraction < 0.033 || fraction >= 0.967 -> MoonPhaseType.NEW_MOON
            fraction < 0.217 -> MoonPhaseType.WAXING_CRESCENT
            fraction < 0.283 -> MoonPhaseType.FIRST_QUARTER
            fraction < 0.467 -> MoonPhaseType.WAXING_GIBBOUS
            fraction < 0.533 -> MoonPhaseType.FULL_MOON
            fraction < 0.717 -> MoonPhaseType.WANING_GIBBOUS
            fraction < 0.783 -> MoonPhaseType.LAST_QUARTER
            else -> MoonPhaseType.WANING_CRESCENT
        }

        val fullTarget = SYNODIC_MONTH_DAYS * 0.5
        val rawDaysToFull = if (ageDays <= fullTarget) {
            fullTarget - ageDays
        } else {
            (SYNODIC_MONTH_DAYS - ageDays) + fullTarget
        }
        val rawDaysToNew = SYNODIC_MONTH_DAYS - ageDays

        val daysToFull = if (type == MoonPhaseType.FULL_MOON) 0 else ceil(rawDaysToFull).toInt().coerceAtLeast(1)
        val daysToNew = if (type == MoonPhaseType.NEW_MOON) 0 else ceil(rawDaysToNew).toInt().coerceAtLeast(1)

        return MoonPhaseInfo(
            type = type,
            phaseFraction = fraction,
            ageDays = ageDays,
            illuminationPercent = illumination,
            isWaxing = isWaxing,
            daysToFullMoon = daysToFull,
            daysToNewMoon = daysToNew
        )
    }

    fun calculateForDate(year: Int, month: Int, day: Int): MoonPhaseInfo {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 12)
        }
        return calculate(cal.timeInMillis)
    }
}
