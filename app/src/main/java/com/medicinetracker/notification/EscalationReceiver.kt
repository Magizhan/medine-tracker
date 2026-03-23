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

class EscalationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timeMinutes = intent.getIntExtra("time_minutes", 0)
        val app = context.applicationContext as MedicineTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            val pendingDoses = app.repository.getPendingDosesForDateAndTime(LocalDate.now(), timeMinutes)

            if (pendingDoses.isNotEmpty()) {
                val schedules = app.repository.getSchedulesForDate(LocalDate.now())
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

                val timeStr = TimeSlotCalculator.formatMinutes(timeMinutes)

                // Use full-screen intent notification — works on lock screen
                NotificationHelper.showAlarmNotification(
                    context = context,
                    notificationId = timeMinutes + 40000,
                    title = "OVERDUE! Medicine was due at $timeStr",
                    body = "Please administer now:\n${dueNames.joinToString("\n")}",
                    timeMinutes = timeMinutes
                )
            }
        }
    }
}
