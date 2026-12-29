package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.data.model.UserProfile
import com.example.domain.engine.AstrologyEngine
import com.example.domain.engine.BaZiEngine
import com.example.domain.engine.DailyEnergyForecast
import com.example.domain.engine.NumerologyEngine

data class WidgetProfileSnapshot(
    val displayName: String,
    val birthYear: Int,
    val birthMonth: Int,
    val birthDay: Int,
    val birthHour: Int,
    val lastMoodKey: String = "",
    val streakDays: Int = 0
)

/**
 * Device-local snapshot shared between the app and the Home Screen Daily Energy Widget.
 * Allows the widget to recompute fresh deterministic daily scores every morning with $0 API cost.
 */
object DailyEnergyWidgetStore {
    private const val PREFS_NAME = "astral_ink_daily_widget_v1"
    private const val KEY_NAME = "display_name"
    private const val KEY_YEAR = "birth_year"
    private const val KEY_MONTH = "birth_month"
    private const val KEY_DAY = "birth_day"
    private const val KEY_HOUR = "birth_hour"
    private const val KEY_LAST_MOOD = "last_mood_key"
    private const val KEY_STREAK_DAYS = "streak_days"

    fun saveProfileAndNotifyWidget(context: Context, profile: UserProfile) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NAME, profile.displayName.ifBlank { "Celestial Seeker" })
            .putInt(KEY_YEAR, profile.birthYear)
            .putInt(KEY_MONTH, profile.birthMonth)
            .putInt(KEY_DAY, profile.birthDay)
            .putInt(KEY_HOUR, profile.birthHour)
            .apply()

        requestWidgetRefresh(appCtx)
    }

    fun saveMoodSnapshotAndNotifyWidget(
        context: Context,
        moodKey: String,
        streakDays: Int
    ) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_MOOD, moodKey)
            .putInt(KEY_STREAK_DAYS, streakDays.coerceAtLeast(0))
            .apply()

        requestWidgetRefresh(appCtx)
    }

    fun loadSnapshot(context: Context): WidgetProfileSnapshot? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val year = prefs.getInt(KEY_YEAR, 0)
        val month = prefs.getInt(KEY_MONTH, 0)
        val day = prefs.getInt(KEY_DAY, 0)
        val hour = prefs.getInt(KEY_HOUR, -1)
        if (year !in 1900..2100 || month !in 1..12 || day !in 1..31 || hour !in 0..23) {
            return null
        }
        return WidgetProfileSnapshot(
            displayName = prefs.getString(KEY_NAME, "").orEmpty().trim(),
            birthYear = year,
            birthMonth = month,
            birthDay = day,
            birthHour = hour,
            lastMoodKey = prefs.getString(KEY_LAST_MOOD, "").orEmpty(),
            streakDays = prefs.getInt(KEY_STREAK_DAYS, 0)
        )
    }

    fun computeTodaySummary(snapshot: WidgetProfileSnapshot): DailyEnergyForecast {
        val astro = AstrologyEngine.calculateChart(
            year = snapshot.birthYear,
            month = snapshot.birthMonth,
            day = snapshot.birthDay,
            birthHour = snapshot.birthHour
        )
        val bazi = BaZiEngine.calculateChart(
            year = snapshot.birthYear,
            month = snapshot.birthMonth,
            day = snapshot.birthDay,
            birthHour = snapshot.birthHour
        )
        val numerology = NumerologyEngine.calculateProfile(
            fullName = snapshot.displayName,
            year = snapshot.birthYear,
            month = snapshot.birthMonth,
            day = snapshot.birthDay
        )
        return NumerologyEngine.calculateDailyEnergy(
            birthYear = snapshot.birthYear,
            birthMonth = snapshot.birthMonth,
            birthDay = snapshot.birthDay,
            astrology = astro,
            bazi = bazi,
            numerology = numerology
        )
    }

    fun clearAll(context: Context) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        requestWidgetRefresh(appCtx)
    }

    fun requestWidgetRefresh(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, DailyEnergyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(appCtx, DailyEnergyWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appCtx.sendBroadcast(intent)
            }
        }
    }
}
