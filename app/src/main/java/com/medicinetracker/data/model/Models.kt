package com.medicinetracker.data.model

import java.time.LocalDate
import java.time.LocalTime

enum class Eye(val display: String) {
    LEFT("Left"), RIGHT("Right"), BOTH("Both"), NA("N/A")
}

enum class DoseStatus {
    PENDING, DONE, MISSED
}

enum class MedicineType(val display: String) {
    EYE_DROP("Eye Drop"), TABLET("Tablet"), WIPE("Wipe"), OTHER("Other")
}

data class ScheduledDose(
    val doseCompletionId: Long,
    val scheduleId: Long,
    val medicineName: String,
    val genericName: String,
    val medicineType: MedicineType,
    val eye: Eye,
    val scheduledTime: LocalTime,
    val status: DoseStatus,
    val completedAt: Long?
)

data class ScheduledDoseGroup(
    val time: LocalTime,
    val doses: List<ScheduledDose>
)

data class AdherenceStats(
    val totalDoses: Int,
    val completedDoses: Int,
    val missedDoses: Int,
    val percentage: Float
)

data class MissedDoseInfo(
    val date: LocalDate,
    val time: LocalTime,
    val medicineName: String,
    val eye: Eye
)
