package com.medicinetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.medicinetracker.data.model.AdherenceStats
import com.medicinetracker.data.model.MissedDoseInfo
import com.medicinetracker.data.repository.MedicineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class TrendsViewModel(private val repository: MedicineRepository) : ViewModel() {

    private val _todayStats = MutableStateFlow(AdherenceStats(0, 0, 0, 0f))
    val todayStats: StateFlow<AdherenceStats> = _todayStats

    private val _weekStats = MutableStateFlow(AdherenceStats(0, 0, 0, 0f))
    val weekStats: StateFlow<AdherenceStats> = _weekStats

    private val _monthStats = MutableStateFlow(AdherenceStats(0, 0, 0, 0f))
    val monthStats: StateFlow<AdherenceStats> = _monthStats

    private val _missedDoses = MutableStateFlow<List<MissedDoseInfo>>(emptyList())
    val missedDoses: StateFlow<List<MissedDoseInfo>> = _missedDoses

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            val today = LocalDate.now()

            _todayStats.value = repository.getAdherenceStats(today, today)

            val weekStart = today.minusDays(6)
            _weekStats.value = repository.getAdherenceStats(weekStart, today)

            val monthStart = today.minusDays(29)
            _monthStats.value = repository.getAdherenceStats(monthStart, today)

            _missedDoses.value = repository.getMissedDoses(monthStart, today)
        }
    }

    class Factory(private val repository: MedicineRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrendsViewModel(repository) as T
        }
    }
}
