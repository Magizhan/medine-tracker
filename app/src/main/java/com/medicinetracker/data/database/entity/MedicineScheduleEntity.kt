package com.medicinetracker.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medicine_schedule",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("medicineId")]
)
data class MedicineScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val eye: String, // LEFT, RIGHT, BOTH, NA
    val frequencyPerDay: Int,
    val startDate: Long, // epoch day
    val endDate: Long,   // epoch day
    val timeSlotMinutes: String = "" // JSON array of minutes from midnight, e.g. "[360,540,720]"
)
