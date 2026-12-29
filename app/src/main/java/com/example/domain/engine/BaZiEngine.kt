package com.example.domain.engine

import java.util.Calendar
import kotlin.math.floor

enum class FiveElement(val label: String, val viLabel: String, val luckyColor: String) {
    WOOD("Wood", "Mộc", "Emerald Jade"),
    FIRE("Fire", "Hỏa", "Warm Crimson & Amber"),
    EARTH("Earth", "Thổ", "Champagne Gold & Ochre"),
    METAL("Metal", "Kim", "Silver Ivory & Pearl"),
    WATER("Water", "Thủy", "Midnight Sapphire")
}

data class HeavenlyStem(
    val index: Int,
    val name: String,
    val viName: String,
    val hanzi: String,
    val element: FiveElement,
    val polarity: String
)

data class EarthlyBranch(
    val index: Int,
    val name: String,
    val viName: String,
    val hanzi: String,
    val animal: String,
    val element: FiveElement
)

data class BaZiPillar(
    val label: String,
    val stem: HeavenlyStem,
    val branch: EarthlyBranch
) {
    val title: String get() = "${stem.name} ${branch.animal}"
    val viTitle: String get() = "${stem.viName} ${branch.viName}"
    val hanziPair: String get() = "${stem.hanzi}${branch.hanzi}"
}

data class BaZiChart(
    val yearPillar: BaZiPillar,
    val monthPillar: BaZiPillar,
    val dayPillar: BaZiPillar,
    val hourPillar: BaZiPillar,
    val dayMaster: HeavenlyStem,
    val elementStrength: Map<FiveElement, Int>,
    val strongestElement: FiveElement,
    val balancingElement: FiveElement,
    val kuaNumber: Int,
    val kuaGroup: String,
    val luckyDirections: List<String>,
    val tuViMainStar: String,
    val tuViPalaceNote: String
) {
    val pillars: List<BaZiPillar> get() = listOf(yearPillar, monthPillar, dayPillar, hourPillar)
}

object BaZiEngine {

    val stems = listOf(
        HeavenlyStem(0, "Jia", "Giáp", "甲", FiveElement.WOOD, "Yang"),
        HeavenlyStem(1, "Yi", "Ất", "乙", FiveElement.WOOD, "Yin"),
        HeavenlyStem(2, "Bing", "Bính", "丙", FiveElement.FIRE, "Yang"),
        HeavenlyStem(3, "Ding", "Đinh", "丁", FiveElement.FIRE, "Yin"),
        HeavenlyStem(4, "Wu", "Mậu", "戊", FiveElement.EARTH, "Yang"),
        HeavenlyStem(5, "Ji", "Kỷ", "己", FiveElement.EARTH, "Yin"),
        HeavenlyStem(6, "Geng", "Canh", "庚", FiveElement.METAL, "Yang"),
        HeavenlyStem(7, "Xin", "Tân", "辛", FiveElement.METAL, "Yin"),
        HeavenlyStem(8, "Ren", "Nhâm", "壬", FiveElement.WATER, "Yang"),
        HeavenlyStem(9, "Gui", "Quý", "癸", FiveElement.WATER, "Yin")
    )

    val branches = listOf(
        EarthlyBranch(0, "Zi", "Tý", "子", "Rat", FiveElement.WATER),
        EarthlyBranch(1, "Chou", "Sửu", "丑", "Ox", FiveElement.EARTH),
        EarthlyBranch(2, "Yin", "Dần", "寅", "Tiger", FiveElement.WOOD),
        EarthlyBranch(3, "Mao", "Mão", "卯", "Rabbit", FiveElement.WOOD),
        EarthlyBranch(4, "Chen", "Thìn", "辰", "Dragon", FiveElement.EARTH),
        EarthlyBranch(5, "Si", "Tỵ", "巳", "Snake", FiveElement.FIRE),
        EarthlyBranch(6, "Wu", "Ngọ", "午", "Horse", FiveElement.FIRE),
        EarthlyBranch(7, "Wei", "Mùi", "未", "Goat", FiveElement.EARTH),
        EarthlyBranch(8, "Shen", "Thân", "申", "Monkey", FiveElement.METAL),
        EarthlyBranch(9, "You", "Dậu", "酉", "Rooster", FiveElement.METAL),
        EarthlyBranch(10, "Xu", "Tuất", "戌", "Dog", FiveElement.EARTH),
        EarthlyBranch(11, "Hai", "Hợi", "亥", "Pig", FiveElement.WATER)
    )

    private val tuViMainStars = listOf(
        "Tử Vi (Emperor Star)" to "Natural leadership, strategic authority, and dignified presence.",
        "Thiên Cơ (Advisor Star)" to "Quick intellect, systems thinking, and agile adaptability.",
        "Thái Dương (Sun Star)" to "Generous visibility, pioneering courage, and public influence.",
        "Vũ Khúc (Finance Star)" to "Disciplined execution, material mastery, and decisive action.",
        "Thiên Đồng (Harmony Star)" to "Creative enjoyment, emotional warmth, and renewal.",
        "Liêm Trinh (Visionary Star)" to "High standards, magnetic passion, and artistic ambition.",
        "Thiên Phủ (Treasury Star)" to "Steady stewardship, organizational grace, and resilience.",
        "Thái Âm (Moon Star)" to "Refined intuition, aesthetic depth, and quiet wealth.",
        "Tham Lang (Desire Star)" to "Charismatic curiosity, entrepreneurial drive, and versatility.",
        "Cự Môn (Orator Star)" to "Investigative depth, sharp speech, and persuasive clarity.",
        "Thiên Tướng (Chancellor Star)" to "Loyal diplomacy, fairness, and trusted counsel.",
        "Thất Sát (Commander Star)" to "Fearless independence, breakthroughs, and bold reinvention."
    )

    fun calculateChart(year: Int, month: Int, day: Int, birthHour: Int = 12): BaZiChart {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, 31)
        val safeHour = birthHour.coerceIn(0, 23)
        val jd = AstrologyEngine.toJulianDay(safeYear, safeMonth, safeDay, safeHour.toDouble())
        val sunLon = AstrologyEngine.sunLongitude(jd)

        // BaZi Year transitions strictly at LiChun (Lập Xuân, Sun longitude = 315° around Feb 4)
        val baziYear = if (safeMonth == 1 || (safeMonth == 2 && sunLon < 315.0 && sunLon > 270.0)) {
            safeYear - 1
        } else {
            safeYear
        }
        val yearStemIdx = ((baziYear - 4) % 10 + 10) % 10
        val yearBranchIdx = ((baziYear - 4) % 12 + 12) % 12
        val yearPillar = BaZiPillar("Year", stems[yearStemIdx], branches[yearBranchIdx])

        // BaZi Month transitions at every 30° solar term starting at 315° (Tiger / Dần = index 2)
        val shiftedLon = AstrologyEngine.normalizeDegrees(sunLon - 315.0)
        val solarMonthOffset = floor(shiftedLon / 30.0).toInt().coerceIn(0, 11)
        val monthBranchIdx = (2 + solarMonthOffset) % 12
        // Five Tigers Escaping (Ngũ Hổ Độn)
        val monthStemBase = (yearStemIdx % 5) * 2 + 2
        val monthStemIdx = (monthStemBase + solarMonthOffset) % 10
        val monthPillar = BaZiPillar("Month", stems[monthStemIdx], branches[monthBranchIdx])

        // Exact Day Pillar from Julian Day Number (Sexagenary Cycle)
        val jdn = floor(jd + 0.5).toLong()
        val dayStemIdx = (((jdn + 9) % 10 + 10) % 10).toInt()
        val dayBranchIdx = (((jdn + 1) % 12 + 12) % 12).toInt()
        val dayPillar = BaZiPillar("Day", stems[dayStemIdx], branches[dayBranchIdx])

        // Hour Pillar (Two-hour branch, Five Rats Escaping / Ngũ Thử Độn)
        // At 23:00 (Late Rat / 晚子時), advance day stem by 1 to maintain continuous 60-hour cycle
        val hourBranchIdx = ((safeHour + 1) / 2) % 12
        val hourDayStemIdx = if (safeHour == 23) (dayStemIdx + 1) % 10 else dayStemIdx
        val hourStemIdx = ((hourDayStemIdx % 5) * 2 + hourBranchIdx) % 10
        val hourPillar = BaZiPillar("Hour", stems[hourStemIdx], branches[hourBranchIdx])

        val pillars = listOf(yearPillar, monthPillar, dayPillar, hourPillar)
        val counts = FiveElement.entries.associateWith { el ->
            pillars.sumOf { p -> (if (p.stem.element == el) 1 else 0) + (if (p.branch.element == el) 1 else 0) }
        }
        val strongest = counts.maxByOrNull { it.value }?.key ?: dayPillar.stem.element
        val balancing = counts.minByOrNull { it.value }?.key ?: productiveParent(dayPillar.stem.element)

        // Kua Number (Mệnh Quái) simplified universal East/West group
        val sumDigits = baziYear.toString().map { it.digitToInt() }.sum().let { reduceToSingle(it) }
        val rawKua = (11 - sumDigits).let { if (it > 9) reduceToSingle(it) else it }.let { if (it == 5) 2 else it }
        val isEastGroup = rawKua in setOf(1, 3, 4, 9)
        // Ordered strictly by classical Eight Mansions priority: [Sheng Qi, Tian Yi, Yan Nian, Fu Wei]
        val luckyDirs = when (rawKua) {
            1 -> listOf("Southeast", "East", "South", "North")
            2 -> listOf("Northeast", "West", "Northwest", "Southwest")
            3 -> listOf("South", "North", "Southeast", "East")
            4 -> listOf("North", "South", "East", "Southeast")
            6 -> listOf("West", "Northeast", "Southwest", "Northwest")
            7 -> listOf("Northwest", "Southwest", "Northeast", "West")
            8 -> listOf("Southwest", "Northwest", "West", "Northeast")
            9 -> listOf("East", "Southeast", "North", "South")
            else -> listOf("Southeast", "East", "South", "North")
        }

        // Tử Vi Life Palace (Mệnh Cung) core archetype derived deterministically from solar month + hour branch
        val lifePalaceIdx = ((14 + solarMonthOffset - hourBranchIdx) % 12 + 12) % 12
        val (tuViStar, tuViNote) = tuViMainStars[lifePalaceIdx]

        return BaZiChart(
            yearPillar = yearPillar,
            monthPillar = monthPillar,
            dayPillar = dayPillar,
            hourPillar = hourPillar,
            dayMaster = dayPillar.stem,
            elementStrength = counts,
            strongestElement = strongest,
            balancingElement = balancing,
            kuaNumber = rawKua,
            kuaGroup = if (isEastGroup) "East Group (Đông Tứ Mệnh)" else "West Group (Tây Tứ Mệnh)",
            luckyDirections = luckyDirs,
            tuViMainStar = tuViStar,
            tuViPalaceNote = tuViNote
        )
    }

    fun todayDayPillar(cal: Calendar = Calendar.getInstance()): BaZiPillar {
        val jd = AstrologyEngine.toJulianDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            12.0
        )
        val jdn = floor(jd + 0.5).toLong()
        val stemIdx = (((jdn + 9) % 10 + 10) % 10).toInt()
        val branchIdx = (((jdn + 1) % 12 + 12) % 12).toInt()
        return BaZiPillar("Today", stems[stemIdx], branches[branchIdx])
    }

    fun productiveParent(el: FiveElement): FiveElement = when (el) {
        FiveElement.WOOD -> FiveElement.WATER
        FiveElement.FIRE -> FiveElement.WOOD
        FiveElement.EARTH -> FiveElement.FIRE
        FiveElement.METAL -> FiveElement.EARTH
        FiveElement.WATER -> FiveElement.METAL
    }

    fun elementHarmonyScore(a: FiveElement, b: FiveElement): Int {
        if (a == b) return 85
        if (productiveParent(a) == b || productiveParent(b) == a) return 94 // Tương Sinh
        return 66 // Tương Khắc (productive challenge)
    }

    fun zodiacHarmonyScore(branchA: Int, branchB: Int): Int {
        val diff = ((branchA - branchB) % 12 + 12) % 12
        return when (diff) {
            4, 8 -> 95 // Tam Hợp (Three Harmonies)
            0 -> 82 // Same animal
            6 -> 58 // Tương Xung (Direct Clash)
            else -> if ((branchA + branchB) % 12 == 1) 92 else 76 // Lục Hợp check
        }
    }

    private fun reduceToSingle(n: Int): Int {
        var x = n
        while (x > 9) {
            x = x.toString().map { it.digitToInt() }.sum()
        }
        return x
    }
}
