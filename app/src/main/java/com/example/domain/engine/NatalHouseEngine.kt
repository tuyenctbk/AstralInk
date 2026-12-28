package com.example.domain.engine

import kotlin.math.abs

enum class NatalAspectType(
    val key: String,
    val exactDegrees: Double,
    val maxOrb: Double,
    val harmonious: Boolean
) {
    CONJUNCTION("CONJUNCTION", 0.0, 8.0, true),
    SEXTILE("SEXTILE", 60.0, 6.0, true),
    SQUARE("SQUARE", 90.0, 7.0, false),
    TRINE("TRINE", 120.0, 8.0, true),
    OPPOSITION("OPPOSITION", 180.0, 8.0, false)
}

data class NatalAspect(
    val bodyA: PlanetaryPlacement,
    val bodyB: PlanetaryPlacement,
    val type: NatalAspectType,
    val orbDegrees: Double
)

data class NatalHouse(
    val number: Int, // 1..12
    val romanNumeral: String,
    val sign: ZodiacSign,
    val cuspLongitude: Double,
    val placements: List<PlanetaryPlacement>,
    val aspectCount: Int
)

/**
 * Pure-Kotlin Whole-Sign 12-House & natal aspect calculator anchored to the Ascendant (Rising sign).
 * Zero API cost, deterministic, and offline-ready.
 */
object NatalHouseEngine {

    private val ROMAN_NUMERALS = listOf(
        "I", "II", "III", "IV", "V", "VI",
        "VII", "VIII", "IX", "X", "XI", "XII"
    )

    fun houseForSign(sign: ZodiacSign, risingSign: ZodiacSign): Int {
        val diff = (sign.ordinal - risingSign.ordinal + 12) % 12
        return diff + 1
    }

    fun calculateAspects(chart: WesternAstrologyChart): List<NatalAspect> {
        val bodies = chart.allPlacements.filter { it.body != "Rising" }
        val result = mutableListOf<NatalAspect>()
        for (i in bodies.indices) {
            for (j in i + 1 until bodies.size) {
                val a = bodies[i]
                val b = bodies[j]
                val rawDiff = abs(AstrologyEngine.normalizeDegrees(a.eclipticLongitude - b.eclipticLongitude))
                val sep = if (rawDiff > 180.0) 360.0 - rawDiff else rawDiff
                val matched = NatalAspectType.entries
                    .map { type -> type to abs(sep - type.exactDegrees) }
                    .filter { (type, orb) -> orb <= type.maxOrb }
                    .minByOrNull { it.second }
                if (matched != null) {
                    result.add(
                        NatalAspect(
                            bodyA = a,
                            bodyB = b,
                            type = matched.first,
                            orbDegrees = matched.second
                        )
                    )
                }
            }
        }
        return result.sortedBy { it.orbDegrees }
    }

    fun buildHouses(
        chart: WesternAstrologyChart,
        aspects: List<NatalAspect> = calculateAspects(chart)
    ): List<NatalHouse> {
        val risingIndex = chart.rising.sign.ordinal
        val grouped = chart.allPlacements.groupBy { houseForSign(it.sign, chart.rising.sign) }
        return (1..12).map { number ->
            val sign = ZodiacSign.entries[(risingIndex + number - 1) % 12]
            val placements = grouped[number].orEmpty()
            val bodyNames = placements.map { it.body }.toSet()
            val aspectCount = aspects.count { it.bodyA.body in bodyNames || it.bodyB.body in bodyNames }
            NatalHouse(
                number = number,
                romanNumeral = ROMAN_NUMERALS[number - 1],
                sign = sign,
                cuspLongitude = sign.ordinal * 30.0,
                placements = placements,
                aspectCount = aspectCount
            )
        }
    }

    fun romanNumeral(houseNumber: Int): String =
        ROMAN_NUMERALS.getOrElse((houseNumber - 1).coerceIn(0, 11)) { "I" }
}
