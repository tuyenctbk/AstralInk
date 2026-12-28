package com.example.domain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyBriefingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            DailyBriefingReminderManager.ACTION_DAILY_BRIEFING_REMINDER -> {
                if (DailyBriefingReminderManager.getConfig(context).enabled) {
                    DailyBriefingReminderManager.postDailyBriefingNotification(context)
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                DailyBriefingReminderManager.rescheduleIfEnabled(context)
            }
        }
    }
}
