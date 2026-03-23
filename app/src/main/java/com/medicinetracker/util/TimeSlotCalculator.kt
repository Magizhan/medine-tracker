package com.medicinetracker.util

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalTime

object TimeSlotCalculator {

    /**
     * Calculate time slots based on frequency.
     * - 6x/day: every 3 hours from 6 AM → 6:00, 9:00, 12:00, 15:00, 18:00, 21:00
     * - 5x/day: 15 min offset, every 3 hours → 6:15, 9:15, 12:15, 15:15, 18:15
     * - 4x/day: spread across day → 6:00, 10:00, 14:00, 18:00
     * - 3x/day: spread → 6:00, 12:00, 18:00
     * - 2x/day: morning + evening → 6:00, 18:00
     * - 1x/day: morning → 6:00
     */
    fun calculateTimeSlots(frequency: Int): List<Int> {
        return when (frequency) {
            6 -> listOf(360, 540, 720, 900, 1080, 1260) // 6:00, 9:00, 12:00, 15:00, 18:00, 21:00
            5 -> listOf(375, 555, 735, 915, 1095)        // 6:15, 9:15, 12:15, 15:15, 18:15
            4 -> listOf(360, 600, 840, 1080)              // 6:00, 10:00, 14:00, 18:00
            3 -> listOf(360, 720, 1080)                    // 6:00, 12:00, 18:00
            2 -> listOf(360, 1080)                         // 6:00, 18:00
            1 -> listOf(360)                               // 6:00
            else -> {
                // For custom frequencies, spread evenly between 6 AM and 10 PM
                val startMinute = 360  // 6:00 AM
                val endMinute = 1320   // 10:00 PM
                if (frequency <= 1) return listOf(startMinute)
                val interval = (endMinute - startMinute) / (frequency - 1)
                (0 until frequency).map { i -> startMinute + i * interval }
            }
        }
    }

    fun minutesToLocalTime(minutes: Int): LocalTime {
        return LocalTime.of(minutes / 60, minutes % 60)
    }

    fun localTimeToMinutes(time: LocalTime): Int {
        return time.hour * 60 + time.minute
    }

    fun timeSlotsToJson(slots: List<Int>): String {
        return Gson().toJson(slots)
    }

    fun jsonToTimeSlots(json: String): List<Int> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<Int>>() {}.type
        return Gson().fromJson(json, type)
    }

    fun formatMinutes(minutes: Int): String {
        val time = minutesToLocalTime(minutes)
        val hour = if (time.hour == 0) 12 else if (time.hour > 12) time.hour - 12 else time.hour
        val amPm = if (time.hour < 12) "AM" else "PM"
        return if (time.minute == 0) "$hour:00 $amPm"
        else String.format("%d:%02d %s", hour, time.minute, amPm)
    }
}
