package com.medicinetracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.medicinetracker.data.database.dao.DoseCompletionDao
import com.medicinetracker.data.database.dao.MedicineDao
import com.medicinetracker.data.database.dao.MedicineScheduleDao
import com.medicinetracker.data.database.entity.DoseCompletionEntity
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import com.medicinetracker.util.DefaultDataSeeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MedicineEntity::class,
        MedicineScheduleEntity::class,
        DoseCompletionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun scheduleDao(): MedicineScheduleDao
    abstract fun doseCompletionDao(): DoseCompletionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medicine_tracker.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    DefaultDataSeeder.seedDefaultData(
                                        database.medicineDao(),
                                        database.scheduleDao()
                                    )
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
