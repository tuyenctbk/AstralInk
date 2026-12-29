package com.example.domain.engine

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class NumerologyProfile(
    val lifePath: Int,
    val lifePathTitle: String,
    val destinyNumber: Int,
    val soulUrge: Int,
    val personalityNumber: Int,
    val chaldeanCompound: Int,
    val chaldeanRoot: Int,
    val personalYear: Int,
    val personalMonth: Int,
    val personalDay: Int
)

data class DailyEnergyForecast(
    val overallScore: Int,
    val physicalBio: Int,
    val emotionalBio: Int,
    val intellectualBio: Int,
    val deepWorkWindow: String,
    val negotiationAdvice: String,
    val luckyColor: String,
    val focusHeadline: String,
    val todayBaZiPillar: BaZiPillar,
    val personalDayNumber: Int
)

data class ForecastDayEntry(
    val dayOffset: Int,
    val dateIso: String,
    val weekdayShort: String,
    val forecast: DailyEnergyForecast
)

object NumerologyEngine {

    private val pythagoreanMap = mapOf(
        'A' to 1, 'J' to 1, 'S' to 1,
        'B' to 2, 'K' to 2, 'T' to 2,
        'C' to 3, 'L' to 3, 'U' to 3,
        'D' to 4, 'M' to 4, 'V' to 4,
        'E' to 5, 'N' to 5, 'W' to 5,
        'F' to 6, 'O' to 6, 'X' to 6,
        'G' to 7, 'P' to 7, 'Y' to 7,
        'H' to 8, 'Q' to 8, 'Z' to 8,
        'I' to 9, 'R' to 9
    )

    private val chaldeanMap = mapOf(
        'A' to 1, 'I' to 1, 'J' to 1, 'Q' to 1, 'Y' to 1,
        'B' to 2, 'K' to 2, 'R' to 2,
        'C' to 3, 'G' to 3, 'L' to 3, 'S' to 3,
        'D' to 4, 'M' to 4, 'T' to 4,
        'E' to 5, 'H' to 5, 'N' to 5, 'X' to 5,
        'U' to 6, 'V' to 6, 'W' to 6,
        'O' to 7, 'Z' to 7,
        'F' to 8, 'P' to 8
    )

    private val vowels = setOf('A', 'E', 'I', 'O', 'U')

    private val lifePathTitles = mapOf(
        1 to "The Pioneer",
        2 to "The Diplomat",
        3 to "The Expressive Creator",
        4 to "The Master Builder",
        5 to "The Catalyst",
        6 to "The Harmonizer",
        7 to "The Seeker",
        8 to "The Strategist",
        9 to "The Humanitarian",
        11 to "The Illuminator (Master 11)",
        22 to "The Master Architect (Master 22)",
        33 to "The Compassionate Guide (Master 33)"
    )

    fun reduce(value: Int, preserveMaster: Boolean = true): Int {
        var n = value.coerceAtLeast(0)
        while (n > 9) {
            if (preserveMaster && (n == 11 || n == 22 || n == 33)) return n
            var sum = 0
            var temp = n
            while (temp > 0) {
                sum += temp % 10
                temp /= 10
            }
            n = sum
        }
        return if (n == 0) 1 else n
    }

    fun normalizeNameToAsciiLetters(fullName: String): String {
        val replaced = fullName.replace('Đ', 'D').replace('đ', 'd')
        val decomposed = java.text.Normalizer.normalize(replaced, java.text.Normalizer.Form.NFD)
        return decomposed.uppercase(java.util.Locale.US).filter { it in 'A'..'Z' }.ifBlank { "ASTRAL" }
    }

    fun calculateProfile(
        fullName: String,
        year: Int,
        month: Int,
        day: Int,
        today: Calendar = Calendar.getInstance()
    ): NumerologyProfile {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, 31)
        val mRed = reduce(safeMonth, preserveMaster = true)
        val dRed = reduce(safeDay, preserveMaster = true)
        val yRed = reduce(safeYear.toString().sumOf { it.digitToInt() }, preserveMaster = true)
        val lifePath = reduce(mRed + dRed + yRed, preserveMaster = true)

        val clean = normalizeNameToAsciiLetters(fullName)
        val destinySum = clean.sumOf { pythagoreanMap[it] ?: 0 }
        val vowelSum = clean.filter { it in vowels }.sumOf { pythagoreanMap[it] ?: 0 }.coerceAtLeast(1)
        val consonantSum = clean.filter { it !in vowels }.sumOf { pythagoreanMap[it] ?: 0 }.coerceAtLeast(1)
        val chaldeanCompound = clean.sumOf { chaldeanMap[it] ?: 0 }.coerceAtLeast(1)

        val curYear = today.get(Calendar.YEAR)
        val curMonth = today.get(Calendar.MONTH) + 1
        val curDay = today.get(Calendar.DAY_OF_MONTH)

        val personalYear = reduce(reduce(safeMonth, false) + reduce(safeDay, false) + reduce(curYear, false), false)
        val personalMonth = reduce(personalYear + curMonth, false)
        val personalDay = reduce(personalMonth + curDay, false)

        return NumerologyProfile(
            lifePath = lifePath,
            lifePathTitle = lifePathTitles[lifePath] ?: "The Seeker",
            destinyNumber = reduce(destinySum, true),
            soulUrge = reduce(vowelSum, true),
            personalityNumber = reduce(consonantSum, true),
            chaldeanCompound = chaldeanCompound,
            chaldeanRoot = reduce(chaldeanCompound, false),
            personalYear = personalYear,
            personalMonth = personalMonth,
            personalDay = personalDay
        )
    }

    fun calculateDailyEnergy(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        astrology: WesternAstrologyChart,
        bazi: BaZiChart,
        numerology: NumerologyProfile,
        today: Calendar = Calendar.getInstance()
    ): DailyEnergyForecast {
        val birthJd = AstrologyEngine.toJulianDay(birthYear, birthMonth, birthDay, 12.0)
        val todayJd = AstrologyEngine.toJulianDay(
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH) + 1,
            today.get(Calendar.DAY_OF_MONTH),
            12.0
        )
        val daysAlive = (todayJd - birthJd).coerceAtLeast(1.0)

        val physical = ((sin(2.0 * PI * daysAlive / 23.0) + 1.0) * 50.0).roundToInt().coerceIn(5, 100)
        val emotional = ((sin(2.0 * PI * daysAlive / 28.0) + 1.0) * 50.0).roundToInt().coerceIn(5, 100)
        val intellectual = ((sin(2.0 * PI * daysAlive / 33.0) + 1.0) * 50.0).roundToInt().coerceIn(5, 100)

        val todayPillar = BaZiEngine.todayDayPillar(today)
        val baziHarmony = BaZiEngine.elementHarmonyScore(bazi.dayMaster.element, todayPillar.stem.element)
        val dayTransit = AstrologyEngine.computeKeyTransit(todayJd, astrology.sun, astrology.moon)
        val transitBonus = if (dayTransit.harmonious) 86 else 62

        val overall = ((physical * 0.22) + (emotional * 0.20) + (intellectual * 0.23) + (baziHarmony * 0.20) + (transitBonus * 0.15))
            .roundToInt().coerceIn(32, 98)

        val deepWork = when {
            intellectual >= 75 -> "09:00 – 11:30 (Peak Analytical Flow)"
            physical >= 70 -> "14:00 – 16:30 (High Execution Sprint)"
            else -> "10:00 – 11:30 (Steady Focus Blocks)"
        }

        val negotiation = when {
            overall >= 80 -> "Strong alignment for negotiations, pitches, and decisive agreements."
            overall >= 65 -> "Balanced day—gather commitments, refine terms, avoid rushing edge cases."
            else -> "Reflective cycle—favor deep solo strategy and postpone high-stakes confrontation."
        }

        val focusHeadline = when (numerology.personalDay) {
            1 -> "Day 1 Cycle · Launch New Initiatives"
            2 -> "Day 2 Cycle · Diplomacy & Strategic Listening"
            3 -> "Day 3 Cycle · Creative Expression & Visibility"
            4 -> "Day 4 Cycle · Systems, Craft & Foundations"
            5 -> "Day 5 Cycle · Adaptive Pivot & Exploration"
            6 -> "Day 6 Cycle · Stewardship & Key Relationships"
            7 -> "Day 7 Cycle · Deep Research & Quiet Clarity"
            8 -> "Day 8 Cycle · Leverage, Value & Leadership"
            else -> "Day 9 Cycle · Completion & Release"
        }

        return DailyEnergyForecast(
            overallScore = overall,
            physicalBio = physical,
            emotionalBio = emotional,
            intellectualBio = intellectual,
            deepWorkWindow = deepWork,
            negotiationAdvice = negotiation,
            luckyColor = bazi.balancingElement.luckyColor,
            focusHeadline = focusHeadline,
            todayBaZiPillar = todayPillar,
            personalDayNumber = numerology.personalDay
        )
    }

    fun calculateSevenDayForecast(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        astrology: WesternAstrologyChart,
        bazi: BaZiChart,
        numerology: NumerologyProfile,
        startCalendar: Calendar = Calendar.getInstance()
    ): List<ForecastDayEntry> {
        val weekdayFormat = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).apply {
            timeZone = startCalendar.timeZone
        }
        return (0 until 7).map { offset ->
            val dayCal = (startCalendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val year = dayCal.get(Calendar.YEAR)
            val month = dayCal.get(Calendar.MONTH) + 1
            val day = dayCal.get(Calendar.DAY_OF_MONTH)
            val personalYear = reduce(birthMonth + birthDay + reduce(year, false), false)
            val personalMonth = reduce(personalYear + month, false)
            val personalDay = reduce(personalMonth + day, false)
            val dayNumerology = numerology.copy(
                personalYear = personalYear,
                personalMonth = personalMonth,
                personalDay = personalDay
            )
            val forecast = calculateDailyEnergy(
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay,
                astrology = astrology,
                bazi = bazi,
                numerology = dayNumerology,
                today = dayCal
            )
            val dateIso = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
            ForecastDayEntry(
                dayOffset = offset,
                dateIso = dateIso,
                weekdayShort = weekdayFormat.format(dayCal.time),
                forecast = forecast
            )
        }
    }

    fun lifePathCompatibility(lpA: Int, lpB: Int): Int {
        val a = if (lpA > 9) reduce(lpA, false) else lpA
        val b = if (lpB > 9) reduce(lpB, false) else lpB
        val naturalPairs = setOf(
            setOf(1, 3), setOf(1, 5), setOf(2, 4), setOf(2, 8),
            setOf(3, 6), setOf(3, 9), setOf(4, 8), setOf(5, 7),
            setOf(6, 9), setOf(2, 6), setOf(1, 9)
        )
        return when {
            a == b -> 86
            setOf(a, b) in naturalPairs -> 92
            kotlin.math.abs(a - b) == 1 -> 72
            else -> 78
        }
    }
}
