package com.medicinetracker.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dose_completion",
    foreignKeys = [
        ForeignKey(
            entity = MedicineScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scheduleId"), Index("scheduledDate")]
)
data class DoseCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val scheduledDate: Long, // epoch day
    val scheduledTimeMinutes: Int, // minutes from midnight
    val completedAt: Long? = null, // epoch millis, null = not done
    val status: String = "PENDING" // PENDING, DONE, MISSED
)
