package com.example.domain.engine

import kotlin.math.abs

enum class CompassDirection(
    val code: String,
    val label: String,
    val viLabel: String,
    val centerDeg: Float,
    val element: FiveElement,
    val trigram: String
) {
    NORTH("N", "North", "Bắc", 0f, FiveElement.WATER, "☵ Kan"),
    NORTHEAST("NE", "Northeast", "Đông Bắc", 45f, FiveElement.EARTH, "☶ Gen"),
    EAST("E", "East", "Đông", 90f, FiveElement.WOOD, "☳ Zhen"),
    SOUTHEAST("SE", "Southeast", "Đông Nam", 135f, FiveElement.WOOD, "☴ Xun"),
    SOUTH("S", "South", "Nam", 180f, FiveElement.FIRE, "☲ Li"),
    SOUTHWEST("SW", "Southwest", "Tây Nam", 225f, FiveElement.EARTH, "☷ Kun"),
    WEST("W", "West", "Tây", 270f, FiveElement.METAL, "☱ Dui"),
    NORTHWEST("NW", "Northwest", "Tây Bắc", 315f, FiveElement.METAL, "☰ Qian")
}

enum class AuspiciousRole(
    val title: String,
    val viTitle: String,
    val guidance: String,
    val isAuspicious: Boolean,
    val priorityRank: Int
) {
    SHENG_QI(
        title = "Sheng Qi · Wealth & Momentum",
        viTitle = "Sinh Khí · Tài Lộc & Thăng Tiến",
        guidance = "Peak direction for career focus, negotiations, desk facing, and bold launches.",
        isAuspicious = true,
        priorityRank = 1
    ),
    TIAN_YI(
        title = "Tian Yi · Vitality & Mentors",
        viTitle = "Thiên Y · Sức Khỏe & Quý Nhân",
        guidance = "Restorative direction for recovery, learning, and welcoming supportive allies.",
        isAuspicious = true,
        priorityRank = 2
    ),
    YAN_NIAN(
        title = "Yan Nian · Harmony & Bonds",
        viTitle = "Diên Niên · Hòa Hợp & Quan Hệ",
        guidance = "Best for heartfelt talks, partnerships, long-term stability, and diplomacy.",
        isAuspicious = true,
        priorityRank = 3
    ),
    FU_WEI(
        title = "Fu Wei · Clarity & Deep Work",
        viTitle = "Phục Vị · Bình An & Tập Trung",
        guidance = "Ideal for calm reflection, meditation, journaling, and steady concentration.",
        isAuspicious = true,
        priorityRank = 4
    ),
    BALANCING_ELEMENT(
        title = "Dụng Thần · Element Balance",
        viTitle = "Phương Dụng Thần · Cân Bằng Ngũ Hành",
        guidance = "Directly nourishes your chart's balancing Five Element for inner equilibrium.",
        isAuspicious = true,
        priorityRank = 2
    ),
    CAUTIOUS(
        title = "Rest & Grounding Sector",
        viTitle = "Phương Tĩnh · Nên Tiết Chế",
        guidance = "Keep this sector tidy and uncluttered; prefer auspicious sectors for major desk work.",
        isAuspicious = false,
        priorityRank = 5
    )
}

data class CompassSectorGuidance(
    val direction: CompassDirection,
    val role: AuspiciousRole,
    val matchesBalancingElement: Boolean
)

data class LiveCompassReading(
    val azimuthDeg: Float,
    val currentSector: CompassSectorGuidance,
    val bestWealthDirection: CompassSectorGuidance,
    val balancingElementDirection: CompassSectorGuidance,
    val deltaToBestDeg: Float,
    val isLockedOnAuspicious: Boolean
)

/**
 * Pure-Kotlin deterministic Feng Shui Eight-Mansions (Bát Trạch / Kua) & Five-Element compass engine.
 * Works 100% offline with real magnetometer azimuth readings.
 */
object FengShuiCompassEngine {

    /**
     * Classical Eight Mansions (Ba Zhai) auspicious direction mapping per Kua number (1..9, 5 -> 2).
     * Order: [Sheng Qi (Wealth), Tian Yi (Health), Yan Nian (Harmony), Fu Wei (Clarity)]
     */
    private val kuaAuspiciousMap: Map<Int, List<CompassDirection>> = mapOf(
        1 to listOf(CompassDirection.SOUTHEAST, CompassDirection.EAST, CompassDirection.SOUTH, CompassDirection.NORTH),
        2 to listOf(CompassDirection.NORTHEAST, CompassDirection.WEST, CompassDirection.NORTHWEST, CompassDirection.SOUTHWEST),
        3 to listOf(CompassDirection.SOUTH, CompassDirection.NORTH, CompassDirection.SOUTHEAST, CompassDirection.EAST),
        4 to listOf(CompassDirection.NORTH, CompassDirection.SOUTH, CompassDirection.EAST, CompassDirection.SOUTHEAST),
        6 to listOf(CompassDirection.WEST, CompassDirection.NORTHEAST, CompassDirection.SOUTHWEST, CompassDirection.NORTHWEST),
        7 to listOf(CompassDirection.NORTHWEST, CompassDirection.SOUTHWEST, CompassDirection.NORTHEAST, CompassDirection.WEST),
        8 to listOf(CompassDirection.SOUTHWEST, CompassDirection.NORTHWEST, CompassDirection.WEST, CompassDirection.NORTHEAST),
        9 to listOf(CompassDirection.EAST, CompassDirection.SOUTHEAST, CompassDirection.NORTH, CompassDirection.SOUTH)
    )

    fun normalizeAzimuth(deg: Float): Float {
        val mod = deg % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /**
     * Shortest signed angular delta from [fromDeg] to [toDeg] in [-180, 180].
     */
    fun signedAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var diff = (normalizeAzimuth(toDeg) - normalizeAzimuth(fromDeg) + 540f) % 360f - 180f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun directionForAzimuth(azimuthDeg: Float): CompassDirection {
        val norm = normalizeAzimuth(azimuthDeg)
        val idx = (((norm + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return CompassDirection.entries[idx]
    }

    fun buildSectorMap(bazi: BaZiChart): List<CompassSectorGuidance> {
        val safeKua = if (bazi.kuaNumber == 5) 2 else bazi.kuaNumber.coerceIn(1, 9)
        val auspiciousList = kuaAuspiciousMap[safeKua] ?: kuaAuspiciousMap.getValue(1)

        return CompassDirection.entries.map { dir ->
            val matchesElement = dir.element == bazi.balancingElement
            val role = when (auspiciousList.indexOf(dir)) {
                0 -> AuspiciousRole.SHENG_QI
                1 -> AuspiciousRole.TIAN_YI
                2 -> AuspiciousRole.YAN_NIAN
                3 -> AuspiciousRole.FU_WEI
                else -> if (matchesElement) AuspiciousRole.BALANCING_ELEMENT else AuspiciousRole.CAUTIOUS
            }
            CompassSectorGuidance(
                direction = dir,
                role = role,
                matchesBalancingElement = matchesElement
            )
        }
    }

    fun evaluateHeading(azimuthDeg: Float, bazi: BaZiChart): LiveCompassReading {
        val norm = normalizeAzimuth(azimuthDeg)
        val sectors = buildSectorMap(bazi)
        val currentDir = directionForAzimuth(norm)
        val currentSector = sectors.first { it.direction == currentDir }
        val wealthSector = sectors.firstOrNull { it.role == AuspiciousRole.SHENG_QI } ?: sectors.first()
        val elementSector = sectors.firstOrNull { it.matchesBalancingElement && it.role.isAuspicious }
            ?: sectors.firstOrNull { it.matchesBalancingElement }
            ?: wealthSector

        val deltaToBest = signedAngleDelta(norm, wealthSector.direction.centerDeg)
        val isLocked = currentSector.role.isAuspicious &&
            abs(signedAngleDelta(norm, currentSector.direction.centerDeg)) <= 12f

        return LiveCompassReading(
            azimuthDeg = norm,
            currentSector = currentSector,
            bestWealthDirection = wealthSector,
            balancingElementDirection = elementSector,
            deltaToBestDeg = deltaToBest,
            isLockedOnAuspicious = isLocked
        )
    }
}
