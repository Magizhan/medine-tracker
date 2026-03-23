package com.medicinetracker.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.util.TimeSlotCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmScheduler {

    suspend fun scheduleAlarmsForToday(context: Context, repository: MedicineRepository) {
        val today = LocalDate.now()
        val schedules = repository.getSchedulesForDate(today)

        // Collect unique time slots
        val timeSlots = mutableSetOf<Int>()
        for (schedule in schedules) {
            val slots = TimeSlotCalculator.jsonToTimeSlots(schedule.timeSlotMinutes)
            timeSlots.addAll(slots)
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()

        for (timeMinute in timeSlots) {
            val hour = timeMinute / 60
            val minute = timeMinute % 60
            val alarmTime = today.atTime(hour, minute)
            val millis = alarmTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            // Skip if time passed more than 2 minutes ago (allow grace period)
            if (millis < nowMillis - 2 * 60 * 1000) continue

            // If within the grace window (just passed), fire in 5 seconds
            val scheduledMillis = if (millis < nowMillis) nowMillis + 5000 else millis

            // Schedule initial notification
            val notifIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("time_minutes", timeMinute)
                putExtra("type", "reminder")
            }
            val notifPending = PendingIntent.getBroadcast(
                context, timeMinute,
                notifIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, scheduledMillis, notifPending)
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, scheduledMillis, notifPending)
            }

            // Schedule escalation alarm at +10 minutes
            val escalationTime = scheduledMillis + 10 * 60 * 1000
            val escalationIntent = Intent(context, EscalationReceiver::class.java).apply {
                putExtra("time_minutes", timeMinute)
            }
            val escalationPending = PendingIntent.getBroadcast(
                context, timeMinute + 50000,
                escalationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, escalationTime, escalationPending)
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, escalationTime, escalationPending)
            }
        }
    }
}
