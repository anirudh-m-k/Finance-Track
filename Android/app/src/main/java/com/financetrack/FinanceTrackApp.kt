package com.financetrack

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class FinanceTrackApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createChannels()
        com.financetrack.update.UpdateScheduler.schedule(this)
    }

    private fun createChannels() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        listOf(
            Triple("budget_alerts", "Budget alerts", NotificationManager.IMPORTANCE_HIGH),
            Triple("recurring_reminders", "Recurring reminders", NotificationManager.IMPORTANCE_DEFAULT),
            Triple("summaries", "Summaries", NotificationManager.IMPORTANCE_LOW),
        ).forEach { (id, name, importance) ->
            manager.createNotificationChannel(NotificationChannel(id, name, importance))
        }
    }
}
