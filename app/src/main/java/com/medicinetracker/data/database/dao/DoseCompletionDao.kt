package com.medicinetracker.data.database.dao

import androidx.room.*
import com.medicinetracker.data.database.entity.DoseCompletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseCompletionDao {
    @Query("SELECT * FROM dose_completion WHERE scheduledDate = :epochDay ORDER BY scheduledTimeMinutes")
    fun getDosesForDate(epochDay: Long): Flow<List<DoseCompletionEntity>>

    @Query("SELECT * FROM dose_completion WHERE scheduledDate = :epochDay ORDER BY scheduledTimeMinutes")
    suspend fun getDosesForDateList(epochDay: Long): List<DoseCompletionEntity>

    @Query("SELECT * FROM dose_completion WHERE id = :id")
    suspend fun getDoseById(id: Long): DoseCompletionEntity?

    @Query("UPDATE dose_completion SET status = 'DONE', completedAt = :completedAt WHERE id = :id")
    suspend fun markDone(id: Long, completedAt: Long)

    @Query("UPDATE dose_completion SET status = 'PENDING', completedAt = NULL WHERE id = :id")
    suspend fun markUndone(id: Long)

    @Query("UPDATE dose_completion SET status = 'MISSED' WHERE scheduledDate = :epochDay AND status = 'PENDING'")
    suspend fun markRemainingAsMissed(epochDay: Long)

    @Query("""
        SELECT COUNT(*) FROM dose_completion
        WHERE scheduledDate BETWEEN :startEpochDay AND :endEpochDay AND status = 'DONE'
    """)
    suspend fun getCompletedCount(startEpochDay: Long, endEpochDay: Long): Int

    @Query("""
        SELECT COUNT(*) FROM dose_completion
        WHERE scheduledDate BETWEEN :startEpochDay AND :endEpochDay
    """)
    suspend fun getTotalCount(startEpochDay: Long, endEpochDay: Long): Int

    @Query("""
        SELECT COUNT(*) FROM dose_completion
        WHERE scheduledDate BETWEEN :startEpochDay AND :endEpochDay AND status = 'MISSED'
    """)
    suspend fun getMissedCount(startEpochDay: Long, endEpochDay: Long): Int

    @Query("""
        SELECT dc.* FROM dose_completion dc
        WHERE dc.scheduledDate BETWEEN :startEpochDay AND :endEpochDay AND dc.status = 'MISSED'
        ORDER BY dc.scheduledDate DESC, dc.scheduledTimeMinutes
    """)
    suspend fun getMissedDoses(startEpochDay: Long, endEpochDay: Long): List<DoseCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(dose: DoseCompletionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(doses: List<DoseCompletionEntity>)

    @Query("""
        SELECT COUNT(*) FROM dose_completion
        WHERE scheduleId = :scheduleId AND scheduledDate = :epochDay AND scheduledTimeMinutes = :timeMinutes
    """)
    suspend fun doseExists(scheduleId: Long, epochDay: Long, timeMinutes: Int): Int

    @Query("""
        UPDATE dose_completion SET status = 'DONE', completedAt = :completedAt
        WHERE scheduledDate = :epochDay AND scheduledTimeMinutes = :timeMinutes AND status = 'PENDING'
    """)
    suspend fun markAllDoneAtTime(epochDay: Long, timeMinutes: Int, completedAt: Long)
}
