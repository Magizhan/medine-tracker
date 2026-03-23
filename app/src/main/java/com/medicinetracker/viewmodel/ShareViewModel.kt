package com.medicinetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.medicinetracker.data.repository.MedicineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class ShareViewModel(private val repository: MedicineRepository) : ViewModel() {

    private val _scheduleText = MutableStateFlow("")
    val scheduleText: StateFlow<String> = _scheduleText

    private val _showTodayOnly = MutableStateFlow(true)
    val showTodayOnly: StateFlow<Boolean> = _showTodayOnly

    init {
        generateText()
    }

    fun toggleView() {
        _showTodayOnly.value = !_showTodayOnly.value
        generateText()
    }

    fun generateText() {
        viewModelScope.launch {
            if (_showTodayOnly.value) {
                _scheduleText.value = repository.generateScheduleText(LocalDate.now())
            } else {
                // Generate full week schedule
                val sb = StringBuilder()
                val today = LocalDate.now()
                for (i in 0..6) {
                    val date = today.plusDays(i.toLong())
                    sb.append(repository.generateScheduleText(date))
                    sb.appendLine()
                }
                _scheduleText.value = sb.toString()
            }
        }
    }

    class Factory(private val repository: MedicineRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShareViewModel(repository) as T
        }
    }
}
