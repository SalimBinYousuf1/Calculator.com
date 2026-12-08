package com.example.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HistoryEntity
import com.example.data.local.HistoryType
import com.example.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter {
    ALL,
    CALCULATIONS,
    CONVERSIONS
}

data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter.ALL,
    val entries: List<HistoryEntity> = emptyList()
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        filterFlow,
        historyRepository.observeHistory(null)
    ) { filter, allEntries ->
        val filtered = when (filter) {
            HistoryFilter.ALL -> allEntries
            HistoryFilter.CALCULATIONS -> allEntries.filter { it.type == HistoryType.CALCULATION }
            HistoryFilter.CONVERSIONS -> allEntries.filter { it.type == HistoryType.CONVERSION }
        }
        HistoryUiState(filter = filter, entries = filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun setFilter(filter: HistoryFilter) {
        filterFlow.value = filter
    }

    fun deleteEntry(entry: HistoryEntity) {
        viewModelScope.launch {
            historyRepository.deleteById(entry.id)
        }
    }

    fun restoreEntry(entry: HistoryEntity) {
        viewModelScope.launch {
            historyRepository.restoreEntry(entry)
        }
    }

    fun clearCurrentFilter() {
        val activeFilter = filterFlow.value
        viewModelScope.launch {
            when (activeFilter) {
                HistoryFilter.ALL -> historyRepository.clearAll()
                HistoryFilter.CALCULATIONS -> historyRepository.clearByType(HistoryType.CALCULATION)
                HistoryFilter.CONVERSIONS -> historyRepository.clearByType(HistoryType.CONVERSION)
            }
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    companion object {
        fun factory(historyRepository: HistoryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(historyRepository) as T
                }
            }
    }
}
