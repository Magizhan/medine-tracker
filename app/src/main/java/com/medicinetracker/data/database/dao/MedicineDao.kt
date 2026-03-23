package com.medicinetracker.data.database.dao

import androidx.room.*
import com.medicinetracker.data.database.entity.MedicineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicine ORDER BY name")
    fun getAllMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicine ORDER BY name")
    suspend fun getAllMedicinesList(): List<MedicineEntity>

    @Query("SELECT * FROM medicine WHERE id = :id")
    suspend fun getMedicineById(id: Long): MedicineEntity?

    @Insert
    suspend fun insert(medicine: MedicineEntity): Long

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Delete
    suspend fun delete(medicine: MedicineEntity)
}
