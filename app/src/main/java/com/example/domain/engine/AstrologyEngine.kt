package com.example.domain.engine

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class ZodiacElement(val label: String) {
    FIRE("Fire"), EARTH("Earth"), AIR("Air"), WATER("Water")
}

enum class ZodiacModality(val label: String) {
    CARDINAL("Cardinal"), FIXED("Fixed"), MUTABLE("Mutable")
}

enum class ZodiacSign(
    val displayName: String,
    val symbol: String,
    val element: ZodiacElement,
    val modality: ZodiacModality,
    val rulingPlanet: String,
    val traits: String
) {
    ARIES("Aries", "♈\uFE0E", ZodiacElement.FIRE, ZodiacModality.CARDINAL, "Mars", "Bold, pioneering, decisive"),
    TAURUS("Taurus", "♉\uFE0E", ZodiacElement.EARTH, ZodiacModality.FIXED, "Venus", "Grounded, sensual, enduring"),
    GEMINI("Gemini", "♊\uFE0E", ZodiacElement.AIR, ZodiacModality.MUTABLE, "Mercury", "Curious, agile, articulate"),
    CANCER("Cancer", "♋\uFE0E", ZodiacElement.WATER, ZodiacModality.CARDINAL, "Moon", "Intuitive, protective, nurturing"),
    LEO("Leo", "♌\uFE0E", ZodiacElement.FIRE, ZodiacModality.FIXED, "Sun", "Radiant, creative, magnanimous"),
    VIRGO("Virgo", "♍\uFE0E", ZodiacElement.EARTH, ZodiacModality.MUTABLE, "Mercury", "Analytical, discerning, devoted"),
    LIBRA("Libra", "♎\uFE0E", ZodiacElement.AIR, ZodiacModality.CARDINAL, "Venus", "Diplomatic, aesthetic, balanced"),
    SCORPIO("Scorpio", "♏\uFE0E", ZodiacElement.WATER, ZodiacModality.FIXED, "Pluto", "Penetrating, magnetic, resilient"),
    SAGITTARIUS("Sagittarius", "♐\uFE0E", ZodiacElement.FIRE, ZodiacModality.MUTABLE, "Jupiter", "Expansive, philosophical, candid"),
    CAPRICORN("Capricorn", "♑\uFE0E", ZodiacElement.EARTH, ZodiacModality.CARDINAL, "Saturn", "Strategic, disciplined, enduring"),
    AQUARIUS("Aquarius", "♒\uFE0E", ZodiacElement.AIR, ZodiacModality.FIXED, "Uranus", "Visionary, independent, inventive"),
    PISCES("Pisces", "♓\uFE0E", ZodiacElement.WATER, ZodiacModality.MUTABLE, "Neptune", "Empathic, imaginative, transcendent")
}

data class PlanetaryPlacement(
    val body: String,
    val glyph: String,
    val sign: ZodiacSign,
    val degreeInSign: Double,
    val eclipticLongitude: Double
) {
    val formattedDegree: String
        get() {
            val deg = floor(degreeInSign).toInt()
            val min = floor((degreeInSign - deg) * 60.0).toInt()
            return "${deg}°${min.toString().padStart(2, '0')}'"
        }
}

data class TransitAspect(
    val transitBody: String,
    val natalBody: String,
    val aspectName: String,
    val orbDegrees: Double,
    val harmonious: Boolean,
    val summary: String
)

data class WesternAstrologyChart(
    val sun: PlanetaryPlacement,
    val moon: PlanetaryPlacement,
    val rising: PlanetaryPlacement,
    val mercury: PlanetaryPlacement,
    val venus: PlanetaryPlacement,
    val mars: PlanetaryPlacement,
    val jupiter: PlanetaryPlacement,
    val saturn: PlanetaryPlacement,
    val moonPhaseName: String,
    val elementCounts: Map<ZodiacElement, Int>,
    val modalityCounts: Map<ZodiacModality, Int>,
    val dominantElement: ZodiacElement,
    val todayTransit: TransitAspect
) {
    val allPlacements: List<PlanetaryPlacement>
        get() = listOf(sun, moon, rising, mercury, venus, mars, jupiter, saturn)
}

object AstrologyEngine {

    private const val DEG_TO_RAD = PI / 180.0

    fun toJulianDay(year: Int, month: Int, day: Int, hourUtc: Double = 12.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + hourUtc / 24.0 + b - 1524.5
    }

    fun normalizeDegrees(deg: Double): Double {
        val m = deg % 360.0
        return if (m < 0.0) m + 360.0 else m
    }

    fun sunLongitude(jd: Double): Double {
        val n = jd - 2451545.0
        val l = normalizeDegrees(280.460 + 0.9856474 * n)
        val g = normalizeDegrees(357.528 + 0.9856003 * n) * DEG_TO_RAD
        return normalizeDegrees(l + 1.915 * sin(g) + 0.020 * sin(2.0 * g))
    }

    fun moonLongitude(jd: Double): Double {
        val d = jd - 2451545.0
        val l0 = normalizeDegrees(218.316 + 13.176396 * d)
        val mMoon = normalizeDegrees(134.963 + 13.064993 * d) * DEG_TO_RAD
        val mSun = normalizeDegrees(357.529 + 0.98560028 * d) * DEG_TO_RAD
        val dElong = normalizeDegrees(297.850 + 12.190749 * d) * DEG_TO_RAD
        val f = normalizeDegrees(93.272 + 13.229350 * d) * DEG_TO_RAD
        val lon = l0 +
            6.289 * sin(mMoon) +
            1.274 * sin(2.0 * dElong - mMoon) +
            0.658 * sin(2.0 * dElong) +
            0.214 * sin(2.0 * mMoon) -
            0.186 * sin(mSun) -
            0.114 * sin(2.0 * f)
        return normalizeDegrees(lon)
    }

    private fun geocentricPlanetLongitude(
        jd: Double,
        semiMajorAu: Double,
        eccentricity: Double,
        l0Deg: Double,
        dailyMotionDeg: Double,
        m0Deg: Double,
        mRateDeg: Double
    ): Double {
        val d = jd - 2451545.0
        val mRad = normalizeDegrees(m0Deg + mRateDeg * d) * DEG_TO_RAD
        // Equation of center (2-term elliptic approximation)
        val e1 = 2.0 * eccentricity * sin(mRad) + 1.25 * eccentricity * eccentricity * sin(2.0 * mRad)
        val lHelioRad = normalizeDegrees(l0Deg + dailyMotionDeg * d + e1 / DEG_TO_RAD) * DEG_TO_RAD
        val rHelio = semiMajorAu * (1.0 - eccentricity * cos(mRad))

        // Earth heliocentric longitude is Sun geocentric longitude + 180°
        val lEarthRad = normalizeDegrees(sunLongitude(jd) + 180.0) * DEG_TO_RAD
        val dx = rHelio * cos(lHelioRad) - cos(lEarthRad)
        val dy = rHelio * sin(lHelioRad) - sin(lEarthRad)
        return normalizeDegrees(atan2(dy, dx) / DEG_TO_RAD)
    }

    private fun mercuryLongitude(jd: Double, @Suppress("UNUSED_PARAMETER") sunLon: Double): Double =
        geocentricPlanetLongitude(jd, 0.387098, 0.205630, 252.251, 4.09233445, 174.7948, 4.09233445)

    private fun venusLongitude(jd: Double, @Suppress("UNUSED_PARAMETER") sunLon: Double): Double =
        geocentricPlanetLongitude(jd, 0.723332, 0.006772, 181.979, 1.60213034, 50.4161, 1.60213034)

    private fun marsLongitude(jd: Double): Double =
        geocentricPlanetLongitude(jd, 1.523679, 0.093405, 355.433, 0.52403295, 19.373, 0.52402068)

    private fun jupiterLongitude(jd: Double): Double =
        geocentricPlanetLongitude(jd, 5.2044, 0.0489, 34.351, 0.08309121, 20.020, 0.08308529)

    private fun saturnLongitude(jd: Double): Double =
        geocentricPlanetLongitude(jd, 9.5826, 0.0565, 50.077, 0.03345965, 317.020, 0.03344414)

    fun longitudeToPlacement(body: String, glyph: String, lon: Double): PlanetaryPlacement {
        val normalized = normalizeDegrees(lon)
        val signIndex = (floor(normalized / 30.0).toInt()).coerceIn(0, 11)
        val degInSign = normalized - signIndex * 30.0
        return PlanetaryPlacement(
            body = body,
            glyph = glyph,
            sign = ZodiacSign.entries[signIndex],
            degreeInSign = degInSign,
            eclipticLongitude = normalized
        )
    }

    fun calculateChart(
        year: Int,
        month: Int,
        day: Int,
        birthHour: Int = 12,
        todayCalendar: Calendar = Calendar.getInstance()
    ): WesternAstrologyChart {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, 31)
        val safeHour = birthHour.coerceIn(0, 23).toDouble()
        val jd = toJulianDay(safeYear, safeMonth, safeDay, safeHour)
        val sunLon = sunLongitude(jd)
        val moonLon = moonLongitude(jd)

        // Rising sign advances ~15° per hour relative to Sunrise (~06:00 local)
        val risingLon = normalizeDegrees(sunLon + (safeHour - 6.0) * 15.0)

        val sun = longitudeToPlacement("Sun", "☉", sunLon)
        val moon = longitudeToPlacement("Moon", "☽", moonLon)
        val rising = longitudeToPlacement("Rising", "AC", risingLon)
        val mercury = longitudeToPlacement("Mercury", "☿", mercuryLongitude(jd, sunLon))
        val venus = longitudeToPlacement("Venus", "♀", venusLongitude(jd, sunLon))
        val mars = longitudeToPlacement("Mars", "♂", marsLongitude(jd))
        val jupiter = longitudeToPlacement("Jupiter", "♃", jupiterLongitude(jd))
        val saturn = longitudeToPlacement("Saturn", "♄", saturnLongitude(jd))

        val placements = listOf(sun, moon, rising, mercury, venus, mars, jupiter, saturn)
        val elementCounts = ZodiacElement.entries.associateWith { el ->
            placements.count { it.sign.element == el }
        }
        val modalityCounts = ZodiacModality.entries.associateWith { mod ->
            placements.count { it.sign.modality == mod }
        }
        val dominantElement = elementCounts.maxByOrNull { it.value }?.key ?: ZodiacElement.FIRE

        val phaseAngle = normalizeDegrees(moonLon - sunLon)
        val moonPhaseName = when {
            phaseAngle < 22.5 || phaseAngle >= 337.5 -> "New Moon"
            phaseAngle < 67.5 -> "Waxing Crescent"
            phaseAngle < 112.5 -> "First Quarter"
            phaseAngle < 157.5 -> "Waxing Gibbous"
            phaseAngle < 202.5 -> "Full Moon"
            phaseAngle < 247.5 -> "Waning Gibbous"
            phaseAngle < 292.5 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        val todayJd = toJulianDay(
            todayCalendar.get(Calendar.YEAR),
            todayCalendar.get(Calendar.MONTH) + 1,
            todayCalendar.get(Calendar.DAY_OF_MONTH),
            12.0
        )
        val todayTransit = computeKeyTransit(todayJd, sun, moon)

        return WesternAstrologyChart(
            sun = sun,
            moon = moon,
            rising = rising,
            mercury = mercury,
            venus = venus,
            mars = mars,
            jupiter = jupiter,
            saturn = saturn,
            moonPhaseName = moonPhaseName,
            elementCounts = elementCounts,
            modalityCounts = modalityCounts,
            dominantElement = dominantElement,
            todayTransit = todayTransit
        )
    }

    internal fun computeKeyTransit(
        todayJd: Double,
        natalSun: PlanetaryPlacement,
        natalMoon: PlanetaryPlacement
    ): TransitAspect {
        val tSun = sunLongitude(todayJd)
        val tMoon = moonLongitude(todayJd)

        val candidates = listOf(
            evaluateAspect("Transit Moon", "Natal Sun", tMoon, natalSun.eclipticLongitude),
            evaluateAspect("Transit Moon", "Natal Moon", tMoon, natalMoon.eclipticLongitude),
            evaluateAspect("Transit Sun", "Natal Sun", tSun, natalSun.eclipticLongitude),
            evaluateAspect("Transit Sun", "Natal Moon", tSun, natalMoon.eclipticLongitude)
        )
        return candidates.minByOrNull { it.orbDegrees } ?: candidates.first()
    }

    private fun evaluateAspect(tName: String, nName: String, lonA: Double, lonB: Double): TransitAspect {
        val rawDiff = abs(normalizeDegrees(lonA - lonB))
        val sep = if (rawDiff > 180.0) 360.0 - rawDiff else rawDiff

        val aspects = listOf(
            Triple(0.0, "Conjunction", true),
            Triple(60.0, "Sextile", true),
            Triple(90.0, "Square", false),
            Triple(120.0, "Trine", true),
            Triple(180.0, "Opposition", false)
        )
        val best = aspects.minByOrNull { abs(sep - it.first) }!!
        val orb = abs(sep - best.first)
        val summary = when (best.second) {
            "Conjunction" -> "Focused alignment amplifying intuition and direct initiative."
            "Sextile" -> "Supportive creative opening—ideal for outreach and collaborative moves."
            "Trine" -> "Effortless momentum and clarity across decisions and communication."
            "Square" -> "Constructive friction inviting patience before committing to major negotiations."
            else -> "Polarity awareness—balance competing priorities before finalizing agreements."
        }
        return TransitAspect(
            transitBody = tName,
            natalBody = nName,
            aspectName = best.second,
            orbDegrees = orb,
            harmonious = best.third,
            summary = summary
        )
    }

    fun aspectScoreBetween(signA: ZodiacSign, signB: ZodiacSign): Int {
        val dist = abs(signA.ordinal - signB.ordinal).let { if (it > 6) 12 - it else it }
        return when (dist) {
            0 -> 88 // Conjunction
            4 -> 94 // Trine (same element)
            2 -> 86 // Sextile (complementary element)
            6 -> 78 // Opposition (magnetic polarity)
            3 -> 64 // Square (dynamic tension)
            else -> 70 // Semi-sextile / Quincunx
        }
    }
}
