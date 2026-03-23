package com.medicinetracker.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object DateUtils {
    /** Convert DatePicker UTC millis to LocalDate in system timezone */
    fun millisToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    /** Convert LocalDate to UTC millis at noon (safe for DatePicker) */
    fun localDateToMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()
    }
}
