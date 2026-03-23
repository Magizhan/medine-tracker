package com.medicinetracker.data.repository

import com.medicinetracker.data.database.dao.DoseCompletionDao
import com.medicinetracker.data.database.dao.MedicineDao
import com.medicinetracker.data.database.dao.MedicineScheduleDao
import com.medicinetracker.data.database.entity.DoseCompletionEntity
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import com.medicinetracker.data.model.*
import com.medicinetracker.util.TimeSlotCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

class MedicineRepository(
    private val medicineDao: MedicineDao,
    private val scheduleDao: MedicineScheduleDao,
    private val doseCompletionDao: DoseCompletionDao
) {
    fun getAllMedicines(): Flow<List<MedicineEntity>> = medicineDao.getAllMedicines()

    suspend fun getScheduleForDate(date: LocalDate): List<ScheduledDoseGroup> {
        val epochDay = date.toEpochDay()
        val schedules = scheduleDao.getSchedulesForDate(epochDay)

        // Ensure dose completion records exist for this date
        for (schedule in schedules) {
            val timeSlots = TimeSlotCalculator.jsonToTimeSlots(schedule.timeSlotMinutes)
            for (timeMinute in timeSlots) {
                if (doseCompletionDao.doseExists(schedule.scheduleId, epochDay, timeMinute) == 0) {
                    doseCompletionDao.insert(
                        DoseCompletionEntity(
                            scheduleId = schedule.scheduleId,
                            scheduledDate = epochDay,
                            scheduledTimeMinutes = timeMinute,
                            status = "PENDING"
                        )
                    )
                }
            }
        }

        // Now fetch all dose completions for this date
        val completions = doseCompletionDao.getDosesForDateList(epochDay)

        // Build ScheduledDose objects by joining completions with schedule info
        val scheduleDoses = mutableListOf<ScheduledDose>()

        for (completion in completions) {
            val schedule = schedules.find { it.scheduleId == completion.scheduleId } ?: continue
            scheduleDoses.add(
                ScheduledDose(
                    doseCompletionId = completion.id,
                    scheduleId = completion.scheduleId,
                    medicineName = schedule.medicineName,
                    genericName = schedule.genericName,
                    medicineType = try { MedicineType.valueOf(schedule.medicineType) } catch (_: Exception) { MedicineType.OTHER },
                    eye = try { Eye.valueOf(schedule.eye) } catch (_: Exception) { Eye.NA },
                    scheduledTime = TimeSlotCalculator.minutesToLocalTime(completion.scheduledTimeMinutes),
                    status = try { DoseStatus.valueOf(completion.status) } catch (_: Exception) { DoseStatus.PENDING },
                    completedAt = completion.completedAt
                )
            )
        }

        // Group by time
        return scheduleDoses
            .groupBy { it.scheduledTime }
            .entries
            .sortedBy { it.key }
            .map { (time, doses) ->
                ScheduledDoseGroup(
                    time = time,
                    doses = doses.sortedWith(compareBy({ it.medicineName }, { it.eye.ordinal }))
                )
            }
    }

    suspend fun markDoseComplete(doseId: Long) {
        doseCompletionDao.markDone(doseId, System.currentTimeMillis())
    }

    suspend fun markDoseUndone(doseId: Long) {
        doseCompletionDao.markUndone(doseId)
    }

    suspend fun markAllDoneAtTime(date: LocalDate, timeMinutes: Int) {
        doseCompletionDao.markAllDoneAtTime(date.toEpochDay(), timeMinutes, System.currentTimeMillis())
    }

    suspend fun getAdherenceStats(startDate: LocalDate, endDate: LocalDate): AdherenceStats {
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()
        val total = doseCompletionDao.getTotalCount(startEpoch, endEpoch)
        val completed = doseCompletionDao.getCompletedCount(startEpoch, endEpoch)
        val missed = doseCompletionDao.getMissedCount(startEpoch, endEpoch)
        val percentage = if (total > 0) (completed.toFloat() / total * 100) else 0f
        return AdherenceStats(total, completed, missed, percentage)
    }

    suspend fun getMissedDoses(startDate: LocalDate, endDate: LocalDate): List<MissedDoseInfo> {
        val missedEntities = doseCompletionDao.getMissedDoses(startDate.toEpochDay(), endDate.toEpochDay())
        return missedEntities.map { dose ->
            val schedule = scheduleDao.getScheduleById(dose.scheduleId)
            val medicine = schedule?.let { medicineDao.getMedicineById(it.medicineId) }
            MissedDoseInfo(
                date = LocalDate.ofEpochDay(dose.scheduledDate),
                time = TimeSlotCalculator.minutesToLocalTime(dose.scheduledTimeMinutes),
                medicineName = medicine?.name ?: "Unknown",
                eye = try { Eye.valueOf(schedule?.eye ?: "NA") } catch (_: Exception) { Eye.NA }
            )
        }
    }

    suspend fun markYesterdayMissed() {
        val yesterday = LocalDate.now().minusDays(1).toEpochDay()
        doseCompletionDao.markRemainingAsMissed(yesterday)
    }

    // Settings operations
    suspend fun addMedicine(medicine: MedicineEntity): Long = medicineDao.insert(medicine)

    suspend fun updateMedicine(medicine: MedicineEntity) = medicineDao.update(medicine)

    suspend fun deleteMedicine(medicine: MedicineEntity) = medicineDao.delete(medicine)

    suspend fun getMedicineById(id: Long) = medicineDao.getMedicineById(id)

    fun getSchedulesForMedicine(medicineId: Long) = scheduleDao.getSchedulesForMedicine(medicineId)

    suspend fun getSchedulesForMedicineList(medicineId: Long) = scheduleDao.getSchedulesForMedicineList(medicineId)

    suspend fun addSchedule(schedule: MedicineScheduleEntity): Long = scheduleDao.insert(schedule)

    suspend fun updateSchedule(schedule: MedicineScheduleEntity) = scheduleDao.update(schedule)

    suspend fun deleteSchedule(schedule: MedicineScheduleEntity) = scheduleDao.delete(schedule)

    suspend fun deleteSchedulesByMedicine(medicineId: Long) = scheduleDao.deleteByMedicineId(medicineId)

    // For notifications
    suspend fun getSchedulesForDate(date: LocalDate) = scheduleDao.getSchedulesForDate(date.toEpochDay())

    suspend fun getPendingDosesForDateAndTime(date: LocalDate, timeMinutes: Int): List<DoseCompletionEntity> {
        val allDoses = doseCompletionDao.getDosesForDateList(date.toEpochDay())
        return allDoses.filter { it.scheduledTimeMinutes == timeMinutes && it.status == "PENDING" }
    }

    // Share
    suspend fun generateScheduleText(date: LocalDate): String {
        val groups = getScheduleForDate(date)
        val sb = StringBuilder()
        sb.appendLine("Medicine Schedule - ${date}")
        sb.appendLine("=" .repeat(30))
        sb.appendLine()
        for (group in groups) {
            sb.appendLine(TimeSlotCalculator.formatMinutes(TimeSlotCalculator.localTimeToMinutes(group.time)))
            for (dose in group.doses) {
                val statusMark = when (dose.status) {
                    DoseStatus.DONE -> "[x]"
                    DoseStatus.MISSED -> "[!]"
                    DoseStatus.PENDING -> "[ ]"
                }
                val eyeStr = if (dose.eye != Eye.NA) " - ${dose.eye.display} Eye" else ""
                sb.appendLine("  $statusMark ${dose.medicineName}$eyeStr")
            }
            sb.appendLine()
        }
        return sb.toString()
    }
}
