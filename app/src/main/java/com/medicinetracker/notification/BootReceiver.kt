package com.medicinetracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medicinetracker.MedicineTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as MedicineTrackerApp
            CoroutineScope(Dispatchers.IO).launch {
                app.repository.markYesterdayMissed()
                AlarmScheduler.scheduleAlarmsForToday(context, app.repository)
            }
        }
    }
}
