package com.medicinetracker.util

import com.medicinetracker.data.database.dao.MedicineDao
import com.medicinetracker.data.database.dao.MedicineScheduleDao
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import java.time.LocalDate

object DefaultDataSeeder {

    suspend fun seedDefaultData(
        medicineDao: MedicineDao,
        scheduleDao: MedicineScheduleDao
    ) {
        // 1. Milflodex (Moxifloxacin + Dex Amethasone)
        val milflodexId = medicineDao.insert(
            MedicineEntity(name = "Milflodex", genericName = "Moxifloxacin + Dexamethasone", type = "EYE_DROP")
        )

        // Right eye taper: 14/03 → 24/04
        insertSchedule(scheduleDao, milflodexId, "RIGHT", 6, "2026-03-14", "2026-03-27")
        insertSchedule(scheduleDao, milflodexId, "RIGHT", 4, "2026-03-28", "2026-04-03")
        insertSchedule(scheduleDao, milflodexId, "RIGHT", 3, "2026-04-04", "2026-04-10")
        insertSchedule(scheduleDao, milflodexId, "RIGHT", 2, "2026-04-11", "2026-04-17")
        insertSchedule(scheduleDao, milflodexId, "RIGHT", 1, "2026-04-18", "2026-04-24")

        // Left eye taper: 21/03 → 01/05
        insertSchedule(scheduleDao, milflodexId, "LEFT", 6, "2026-03-21", "2026-04-03")
        insertSchedule(scheduleDao, milflodexId, "LEFT", 4, "2026-04-04", "2026-04-10")
        insertSchedule(scheduleDao, milflodexId, "LEFT", 3, "2026-04-11", "2026-04-17")
        insertSchedule(scheduleDao, milflodexId, "LEFT", 2, "2026-04-18", "2026-04-24")
        insertSchedule(scheduleDao, milflodexId, "LEFT", 1, "2026-04-25", "2026-05-01")

        // 2. Eyemist Forte (Hydroxypropyl Methylcellulose) - 5x/day, 2 months
        val eyemistId = medicineDao.insert(
            MedicineEntity(name = "Eyemist Forte", genericName = "Hydroxypropyl Methylcellulose", type = "EYE_DROP")
        )
        insertSchedule(scheduleDao, eyemistId, "RIGHT", 5, "2026-03-14", "2026-05-13")
        insertSchedule(scheduleDao, eyemistId, "LEFT", 5, "2026-03-21", "2026-05-20")

        // 3. Accunac Duo (Nepafenac) - 2x/day, 1 month
        val accunacId = medicineDao.insert(
            MedicineEntity(name = "Accunac Duo", genericName = "Nepafenac + Carbomer", type = "EYE_DROP")
        )
        insertSchedule(scheduleDao, accunacId, "RIGHT", 2, "2026-03-14", "2026-04-13")
        insertSchedule(scheduleDao, accunacId, "LEFT", 2, "2026-03-21", "2026-04-20")

        // 4. Eye Wipes - 1x/day, Both eyes
        val wipesId = medicineDao.insert(
            MedicineEntity(name = "Eye Wipes", genericName = "Duvet", type = "WIPE")
        )
        insertSchedule(scheduleDao, wipesId, "BOTH", 1, "2026-03-14", "2026-05-13")

        // 5. Sterlium - 1x/day, Both eyes
        val sterliumId = medicineDao.insert(
            MedicineEntity(name = "Sterlium", genericName = "Hand Sanitizer", type = "OTHER")
        )
        insertSchedule(scheduleDao, sterliumId, "BOTH", 1, "2026-03-14", "2026-05-13")

        // TEST: Notification test at 7:20 PM
        val testNotifId = medicineDao.insert(
            MedicineEntity(name = "TEST Notif 7:20 PM", genericName = "Delete after testing", type = "EYE_DROP")
        )
        scheduleDao.insert(
            MedicineScheduleEntity(
                medicineId = testNotifId, eye = "BOTH", frequencyPerDay = 1,
                startDate = LocalDate.parse("2026-03-22").toEpochDay(),
                endDate = LocalDate.parse("2026-03-23").toEpochDay(),
                timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(listOf(19 * 60 + 20)) // 7:20 PM
            )
        )

        // TEST: Alarm test at 7:21 PM (alarm escalation at 7:31 PM)
        val testAlarmId = medicineDao.insert(
            MedicineEntity(name = "TEST Alarm 7:21 PM", genericName = "Delete after testing", type = "EYE_DROP")
        )
        scheduleDao.insert(
            MedicineScheduleEntity(
                medicineId = testAlarmId, eye = "BOTH", frequencyPerDay = 1,
                startDate = LocalDate.parse("2026-03-22").toEpochDay(),
                endDate = LocalDate.parse("2026-03-23").toEpochDay(),
                timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(listOf(19 * 60 + 21)) // 7:21 PM
            )
        )
    }

    private suspend fun insertSchedule(
        dao: MedicineScheduleDao,
        medicineId: Long,
        eye: String,
        frequency: Int,
        startDateStr: String,
        endDateStr: String
    ) {
        val startDate = LocalDate.parse(startDateStr)
        val endDate = LocalDate.parse(endDateStr)
        val timeSlots = TimeSlotCalculator.calculateTimeSlots(frequency)

        dao.insert(
            MedicineScheduleEntity(
                medicineId = medicineId,
                eye = eye,
                frequencyPerDay = frequency,
                startDate = startDate.toEpochDay(),
                endDate = endDate.toEpochDay(),
                timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(timeSlots)
            )
        )
    }
}
