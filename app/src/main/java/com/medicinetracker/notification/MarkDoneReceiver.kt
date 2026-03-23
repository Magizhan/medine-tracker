package com.medicinetracker.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medicinetracker.MedicineTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class MarkDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timeMinutes = intent.getIntExtra("time_minutes", 0)
        val app = context.applicationContext as MedicineTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            app.repository.markAllDoneAtTime(LocalDate.now(), timeMinutes)
        }

        // Dismiss both the reminder and alarm notifications
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(timeMinutes)                // reminder notification
        manager.cancel(timeMinutes + 40000)        // alarm notification

        // Also dismiss any specific alarm notification ID passed
        val alarmNotifId = intent.getIntExtra("dismiss_alarm_notif_id", -1)
        if (alarmNotifId >= 0) {
            manager.cancel(alarmNotifId)
        }
    }
}
