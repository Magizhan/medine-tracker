package com.medicinetracker.data.database.dao

import androidx.room.*
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import kotlinx.coroutines.flow.Flow

data class ScheduleWithMedicine(
    val scheduleId: Long,
    val medicineId: Long,
    val medicineName: String,
    val genericName: String,
    val medicineType: String,
    val eye: String,
    val frequencyPerDay: Int,
    val startDate: Long,
    val endDate: Long,
    val timeSlotMinutes: String
)

@Dao
interface MedicineScheduleDao {
    @Query("""
        SELECT s.id as scheduleId, s.medicineId, m.name as medicineName,
               m.genericName, m.type as medicineType, s.eye, s.frequencyPerDay,
               s.startDate, s.endDate, s.timeSlotMinutes
        FROM medicine_schedule s
        INNER JOIN medicine m ON m.id = s.medicineId
        WHERE s.startDate <= :epochDay AND s.endDate >= :epochDay
        ORDER BY s.timeSlotMinutes
    """)
    suspend fun getSchedulesForDate(epochDay: Long): List<ScheduleWithMedicine>

    @Query("SELECT * FROM medicine_schedule WHERE medicineId = :medicineId ORDER BY startDate")
    fun getSchedulesForMedicine(medicineId: Long): Flow<List<MedicineScheduleEntity>>

    @Query("SELECT * FROM medicine_schedule WHERE medicineId = :medicineId ORDER BY startDate")
    suspend fun getSchedulesForMedicineList(medicineId: Long): List<MedicineScheduleEntity>

    @Query("SELECT * FROM medicine_schedule WHERE id = :id")
    suspend fun getScheduleById(id: Long): MedicineScheduleEntity?

    @Insert
    suspend fun insert(schedule: MedicineScheduleEntity): Long

    @Update
    suspend fun update(schedule: MedicineScheduleEntity)

    @Delete
    suspend fun delete(schedule: MedicineScheduleEntity)

    @Query("DELETE FROM medicine_schedule WHERE medicineId = :medicineId")
    suspend fun deleteByMedicineId(medicineId: Long)
}
