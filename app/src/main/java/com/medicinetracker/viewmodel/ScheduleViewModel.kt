package com.medicinetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.medicinetracker.data.model.ScheduledDoseGroup
import com.medicinetracker.data.repository.MedicineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class ScheduleViewModel(private val repository: MedicineRepository) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    private val _doseGroups = MutableStateFlow<List<ScheduledDoseGroup>>(emptyList())
    val doseGroups: StateFlow<List<ScheduledDoseGroup>> = _doseGroups

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadSchedule()
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        loadSchedule()
    }

    fun previousDay() = selectDate(_selectedDate.value.minusDays(1))
    fun nextDay() = selectDate(_selectedDate.value.plusDays(1))
    fun goToToday() = selectDate(LocalDate.now())

    fun loadSchedule() {
        viewModelScope.launch {
            _isLoading.value = true
            _doseGroups.value = repository.getScheduleForDate(_selectedDate.value)
            _isLoading.value = false
        }
    }

    fun toggleDose(doseId: Long, currentlyDone: Boolean) {
        // Optimistic UI update — flip the status in memory immediately
        _doseGroups.value = _doseGroups.value.map { group ->
            group.copy(
                doses = group.doses.map { dose ->
                    if (dose.doseCompletionId == doseId) {
                        dose.copy(
                            status = if (currentlyDone) com.medicinetracker.data.model.DoseStatus.PENDING
                                     else com.medicinetracker.data.model.DoseStatus.DONE,
                            completedAt = if (currentlyDone) null else System.currentTimeMillis()
                        )
                    } else dose
                }
            )
        }

        // Persist to DB in the background (no loading spinner)
        viewModelScope.launch {
            if (currentlyDone) {
                repository.markDoseUndone(doseId)
            } else {
                repository.markDoseComplete(doseId)
            }
        }
    }

    class Factory(private val repository: MedicineRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScheduleViewModel(repository) as T
        }
    }
}
