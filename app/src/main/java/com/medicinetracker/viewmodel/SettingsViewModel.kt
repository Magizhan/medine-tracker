package com.medicinetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.util.TimeSlotCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MedicineWithSchedules(
    val medicine: MedicineEntity,
    val schedules: List<MedicineScheduleEntity>
)

class SettingsViewModel(private val repository: MedicineRepository) : ViewModel() {

    private val _medicines = MutableStateFlow<List<MedicineWithSchedules>>(emptyList())
    val medicines: StateFlow<List<MedicineWithSchedules>> = _medicines

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled

    init {
        loadMedicines()
    }

    fun loadMedicines() {
        viewModelScope.launch {
            repository.getAllMedicines().collect { meds ->
                val withSchedules = meds.map { med ->
                    MedicineWithSchedules(
                        medicine = med,
                        schedules = repository.getSchedulesForMedicineList(med.id)
                    )
                }
                _medicines.value = withSchedules
            }
        }
    }

    fun addMedicine(name: String, genericName: String, type: String) {
        viewModelScope.launch {
            repository.addMedicine(
                MedicineEntity(name = name, genericName = genericName, type = type)
            )
        }
    }

    fun addMedicineWithSchedule(
        name: String,
        genericName: String,
        type: String,
        eye: String,
        frequency: Int,
        startDate: LocalDate,
        endDate: LocalDate,
        customTimeSlots: List<Int>? = null
    ) {
        viewModelScope.launch {
            val medId = repository.addMedicine(
                MedicineEntity(name = name, genericName = genericName, type = type)
            )
            val timeSlots = customTimeSlots ?: TimeSlotCalculator.calculateTimeSlots(frequency)
            repository.addSchedule(
                MedicineScheduleEntity(
                    medicineId = medId,
                    eye = eye,
                    frequencyPerDay = frequency,
                    startDate = startDate.toEpochDay(),
                    endDate = endDate.toEpochDay(),
                    timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(timeSlots)
                )
            )
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            repository.deleteMedicine(medicine)
        }
    }

    fun addSchedule(
        medicineId: Long,
        eye: String,
        frequency: Int,
        startDate: LocalDate,
        endDate: LocalDate,
        customTimeSlots: List<Int>? = null
    ) {
        viewModelScope.launch {
            val timeSlots = customTimeSlots ?: TimeSlotCalculator.calculateTimeSlots(frequency)
            repository.addSchedule(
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

    fun deleteSchedule(schedule: MedicineScheduleEntity) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            loadMedicines()
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        _notificationsEnabled.value = enabled
    }

    class Factory(private val repository: MedicineRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
