package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SevenDayForecastTest {

    @Test
    fun calculateSevenDayForecast_returnsSevenSequentialDaysWithValidScores() {
        val start = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 27, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val astro = AstrologyEngine.calculateChart(1992, 8, 15, 9, start)
        val bazi = BaZiEngine.calculateChart(1992, 8, 15, 9)
        val num = NumerologyEngine.calculateProfile("Alex Rivera", 1992, 8, 15, start)

        val forecast = NumerologyEngine.calculateSevenDayForecast(
            birthYear = 1992,
            birthMonth = 8,
            birthDay = 15,
            astrology = astro,
            bazi = bazi,
            numerology = num,
            startCalendar = start
        )

        assertEquals(7, forecast.size)
        assertEquals("2026-12-27", forecast.first().dateIso)
        assertEquals("2027-01-02", forecast.last().dateIso)
        assertTrue(forecast.all { it.forecast.overallScore in 32..98 })
        assertEquals(7, forecast.map { it.dateIso }.distinct().size)
        assertTrue(forecast.map { it.forecast.todayBaZiPillar.title }.distinct().size == 7)
    }
}
