package com.example.domain.engine

import kotlin.math.roundToInt

enum class BondType(val label: String) {
    ROMANTIC("Romantic Partner"),
    COFOUNDER("Co-Founder / Business"),
    FRIENDSHIP("Close Friend"),
    FAMILY("Parent / Child")
}

data class MultiLayerCompatibility(
    val partnerName: String,
    val partnerBirthYear: Int,
    val partnerBirthMonth: Int,
    val partnerBirthDay: Int,
    val bondType: BondType,
    val overallScore: Int,
    val astrologyScore: Int,
    val baziScore: Int,
    val numerologyScore: Int,
    val partnerSunSign: String,
    val partnerBaZiAnimal: String,
    val partnerLifePath: Int,
    val resonanceTitle: String,
    val highlights: List<String>
)

object CompatibilityEngine {

    fun evaluate(
        userName: String,
        userYear: Int,
        userMonth: Int,
        userDay: Int,
        partnerName: String,
        partnerYear: Int,
        partnerMonth: Int,
        partnerDay: Int,
        bondType: BondType
    ): MultiLayerCompatibility {
        val userAstro = AstrologyEngine.calculateChart(userYear, userMonth, userDay)
        val partnerAstro = AstrologyEngine.calculateChart(partnerYear, partnerMonth, partnerDay)

        val userBaZi = BaZiEngine.calculateChart(userYear, userMonth, userDay)
        val partnerBaZi = BaZiEngine.calculateChart(partnerYear, partnerMonth, partnerDay)

        val userNum = NumerologyEngine.calculateProfile(userName, userYear, userMonth, userDay)
        val partnerNum = NumerologyEngine.calculateProfile(partnerName, partnerYear, partnerMonth, partnerDay)

        val sunHarmony = AstrologyEngine.aspectScoreBetween(userAstro.sun.sign, partnerAstro.sun.sign)
        val moonHarmony = AstrologyEngine.aspectScoreBetween(userAstro.moon.sign, partnerAstro.moon.sign)
        val astrologyScore = ((sunHarmony * 0.55) + (moonHarmony * 0.45)).roundToInt()

        val elemHarmony = BaZiEngine.elementHarmonyScore(userBaZi.dayMaster.element, partnerBaZi.dayMaster.element)
        val zodiacHarmony = BaZiEngine.zodiacHarmonyScore(userBaZi.yearPillar.branch.index, partnerBaZi.yearPillar.branch.index)
        val baziScore = ((elemHarmony * 0.6) + (zodiacHarmony * 0.4)).roundToInt()

        val numScore = NumerologyEngine.lifePathCompatibility(userNum.lifePath, partnerNum.lifePath)

        // Tailor weights by bond type
        val overall = when (bondType) {
            BondType.ROMANTIC -> (astrologyScore * 0.40 + baziScore * 0.35 + numScore * 0.25)
            BondType.COFOUNDER -> (baziScore * 0.40 + numScore * 0.35 + astrologyScore * 0.25)
            BondType.FRIENDSHIP -> (astrologyScore * 0.35 + numScore * 0.35 + baziScore * 0.30)
            BondType.FAMILY -> (baziScore * 0.40 + astrologyScore * 0.35 + numScore * 0.25)
        }.roundToInt().coerceIn(50, 99)

        val title = when {
            overall >= 90 -> "Celestial Catalysts"
            overall >= 82 -> "Harmonic Counterparts"
            overall >= 74 -> "Dynamic Growth Alliance"
            else -> "Contrasting Mirrors"
        }

        val highlights = listOf(
            "Astrology: ${userAstro.sun.sign.displayName} ${userAstro.sun.sign.symbol} × ${partnerAstro.sun.sign.displayName} ${partnerAstro.sun.sign.symbol} ($astrologyScore%)",
            "BaZi Elements: ${userBaZi.dayMaster.element.label} × ${partnerBaZi.dayMaster.element.label} · ${userBaZi.yearPillar.branch.animal} & ${partnerBaZi.yearPillar.branch.animal} ($baziScore%)",
            "Numerology: Life Path ${userNum.lifePath} × Life Path ${partnerNum.lifePath} ($numScore%)"
        )

        return MultiLayerCompatibility(
            partnerName = partnerName.ifBlank { "Partner" },
            partnerBirthYear = partnerYear,
            partnerBirthMonth = partnerMonth,
            partnerBirthDay = partnerDay,
            bondType = bondType,
            overallScore = overall,
            astrologyScore = astrologyScore,
            baziScore = baziScore,
            numerologyScore = numScore,
            partnerSunSign = "${partnerAstro.sun.sign.displayName} ${partnerAstro.sun.sign.symbol}",
            partnerBaZiAnimal = "${partnerBaZi.yearPillar.stem.element.label} ${partnerBaZi.yearPillar.branch.animal}",
            partnerLifePath = partnerNum.lifePath,
            resonanceTitle = title,
            highlights = highlights
        )
    }
}
