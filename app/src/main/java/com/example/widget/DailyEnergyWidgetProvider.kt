package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.locale.AppLocaleManager
import com.example.domain.engine.DailyMood

/**
 * Zero-API-cost Home Screen Widget displaying today's deterministic Energy Score,
 * BaZi Day Pillar, Deep-Work Window, Lucky Color, and optional Mood / Streak status.
 */
class DailyEnergyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val localizedContext = AppLocaleManager.wrapContext(context)
        val snapshot = DailyEnergyWidgetStore.loadSnapshot(localizedContext)
        val forecast = snapshot?.let { DailyEnergyWidgetStore.computeTodaySummary(it) }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val moodStreakLabel = if (snapshot != null) {
            buildMoodStreakText(localizedContext, snapshot.lastMoodKey, snapshot.streakDays)
        } else {
            ""
        }

        appWidgetIds.forEach { widgetId ->
            val refreshIntent = Intent(context, DailyEnergyWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                widgetId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_daily_energy).apply {
                setTextViewText(R.id.widget_energy_label, localizedContext.getString(R.string.widget_energy_label))
                if (forecast != null) {
                    setTextViewText(R.id.widget_energy_score, forecast.overallScore.toString())
                    setTextViewText(R.id.widget_focus_headline, forecast.focusHeadline)
                    setTextViewText(
                        R.id.widget_deep_work,
                        localizedContext.getString(R.string.widget_peak_format, forecast.deepWorkWindow)
                    )
                    setTextViewText(
                        R.id.widget_lucky_color,
                        localizedContext.getString(
                            R.string.widget_color_day_format,
                            forecast.luckyColor,
                            forecast.personalDayNumber
                        )
                    )
                    setTextViewText(R.id.widget_pillar_badge, forecast.todayBaZiPillar.title)
                    if (moodStreakLabel.isNotBlank()) {
                        setTextViewText(R.id.widget_mood_streak, moodStreakLabel)
                        setViewVisibility(R.id.widget_mood_streak, View.VISIBLE)
                    } else {
                        setViewVisibility(R.id.widget_mood_streak, View.GONE)
                    }
                } else {
                    setTextViewText(R.id.widget_energy_score, "—")
                    setTextViewText(R.id.widget_focus_headline, localizedContext.getString(R.string.today_personalize_title))
                    setTextViewText(R.id.widget_deep_work, localizedContext.getString(R.string.today_personalize_desc))
                    setTextViewText(R.id.widget_lucky_color, "")
                    setTextViewText(R.id.widget_pillar_badge, "")
                    setViewVisibility(R.id.widget_mood_streak, View.GONE)
                }
                setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
                setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun buildMoodStreakText(context: Context, moodKey: String, streakDays: Int): String {
        val parts = mutableListOf<String>()
        if (streakDays > 0) {
            parts.add(context.getString(R.string.mood_streak_badge, streakDays))
        }
        if (moodKey.isNotBlank()) {
            val moodRes = when (DailyMood.fromKey(moodKey)) {
                DailyMood.RADIANT -> R.string.mood_radiant
                DailyMood.FOCUSED -> R.string.mood_focused
                DailyMood.BALANCED -> R.string.mood_balanced
                DailyMood.REFLECTIVE -> R.string.mood_reflective
                DailyMood.DRAINED -> R.string.mood_drained
            }
            parts.add(context.getString(R.string.widget_mood_prefix, context.getString(moodRes)))
        }
        return parts.joinToString(" · ")
    }
}
