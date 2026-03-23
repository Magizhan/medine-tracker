package com.medicinetracker

import android.app.Application
import com.medicinetracker.data.database.AppDatabase
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.notification.NotificationHelper

class MedicineTrackerApp : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        MedicineRepository(
            database.medicineDao(),
            database.scheduleDao(),
            database.doseCompletionDao()
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
