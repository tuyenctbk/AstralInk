package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Zero-API-cost Home Screen Widget displaying today's deterministic Energy Score,
 * BaZi Day Pillar, Deep-Work Window, and Lucky Color computed locally on-device.
 */
class DailyEnergyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = DailyEnergyWidgetStore.loadSnapshot(context)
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

        val refreshIntent = Intent(context, DailyEnergyWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_daily_energy).apply {
                if (forecast != null) {
                    setTextViewText(R.id.widget_energy_score, forecast.overallScore.toString())
                    setTextViewText(R.id.widget_focus_headline, forecast.focusHeadline)
                    setTextViewText(R.id.widget_deep_work, "Peak: ${forecast.deepWorkWindow}")
                    setTextViewText(
                        R.id.widget_lucky_color,
                        "Color: ${forecast.luckyColor} · Day #${forecast.personalDayNumber}"
                    )
                    setTextViewText(R.id.widget_pillar_badge, forecast.todayBaZiPillar.title)
                } else {
                    setTextViewText(R.id.widget_energy_score, "—")
                    setTextViewText(R.id.widget_focus_headline, context.getString(R.string.today_personalize_title))
                    setTextViewText(R.id.widget_deep_work, context.getString(R.string.today_personalize_desc))
                    setTextViewText(R.id.widget_lucky_color, "")
                    setTextViewText(R.id.widget_pillar_badge, "")
                }
                setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
                setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
