package com.example.domain.reminder

import com.example.data.ai.AiLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DailyBriefingReminderManagerTest {

    @Test
    fun computeNextTriggerMillis_schedulesSameDayWhenTargetIsInFuture() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 27, 7, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = DailyBriefingReminderManager.computeNextTriggerMillis(now, hour = 8, minute = 0, timeZone = tz)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = next }
        assertEquals(27, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun computeNextTriggerMillis_rollsOverToNextDayWhenTargetAlreadyPassed() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 27, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = DailyBriefingReminderManager.computeNextTriggerMillis(now, hour = 8, minute = 0, timeZone = tz)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = next }
        assertEquals(28, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun aiLanguage_coversAllTwentySupportedAppLocales() {
        assertEquals(20, AiLanguage.entries.size)
        assertEquals(AiLanguage.JA, AiLanguage.fromBcp47Tag("ja-JP"))
        assertEquals(AiLanguage.ZH_TW, AiLanguage.fromBcp47Tag("zh-Hant-TW"))
        assertEquals(AiLanguage.ZH_CN, AiLanguage.fromBcp47Tag("zh-CN"))
        assertEquals(AiLanguage.ID, AiLanguage.fromBcp47Tag("in"))
        assertEquals(AiLanguage.VI, AiLanguage.fromBcp47Tag("vi-VN"))
        assertEquals(AiLanguage.EN, AiLanguage.fromBcp47Tag("", fallbackSystemTag = "en-US"))
        assertTrue(AiLanguage.entries.all { it.promptInstruction.isNotBlank() && it.ttsLocaleTag.isNotBlank() })
    }
}
