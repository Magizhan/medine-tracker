package com.medicinetracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medicinetracker.MedicineTrackerApp
import com.medicinetracker.util.TimeSlotCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timeMinutes = intent.getIntExtra("time_minutes", 0)
        val app = context.applicationContext as MedicineTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            val today = LocalDate.now()
            val schedules = app.repository.getSchedulesForDate(today)

            // Find medicines due at this time
            val dueNames = mutableListOf<String>()
            for (schedule in schedules) {
                val slots = TimeSlotCalculator.jsonToTimeSlots(schedule.timeSlotMinutes)
                if (timeMinutes in slots) {
                    val eyeStr = when (schedule.eye) {
                        "LEFT" -> " (Left)"
                        "RIGHT" -> " (Right)"
                        "BOTH" -> " (Both)"
                        else -> ""
                    }
                    dueNames.add("${schedule.medicineName}$eyeStr")
                }
            }

            if (dueNames.isNotEmpty()) {
                val timeStr = TimeSlotCalculator.formatMinutes(timeMinutes)
                NotificationHelper.showReminderNotification(
                    context = context,
                    notificationId = timeMinutes,
                    title = "Eye Drop Reminder - $timeStr",
                    body = dueNames.joinToString("\n"),
                    timeMinutes = timeMinutes
                )
            }
        }
    }
}
