package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.math.AngleMode
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.AutoRefreshMode
import com.example.data.prefs.DefaultCategorySetting
import com.example.data.prefs.DisplayStyle
import com.example.data.prefs.FontSizeOption
import com.example.data.prefs.SettingsStore
import com.example.data.prefs.UserSettings
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val ratesFetchedAt: Long = 0L,
    val isRefreshingRates: Boolean = false
)

sealed interface SettingsEvent {
    data object RatesUpdated : SettingsEvent
    data object RatesRefreshFailed : SettingsEvent
}

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val historyRepository: HistoryRepository,
    private val currencyRepository: CurrencyRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val _events = MutableSharedFlow<SettingsEvent>()
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settings,
        currencyRepository.rates,
        isRefreshing
    ) { settings, rates, refreshing ->
        SettingsUiState(
            settings = settings,
            ratesFetchedAt = rates.firstOrNull()?.fetchedAt ?: 0L,
            isRefreshingRates = refreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setTheme(theme: AppThemeMode) {
        viewModelScope.launch { settingsStore.setTheme(theme) }
    }

    fun setDisplayStyle(style: DisplayStyle) {
        viewModelScope.launch { settingsStore.setDisplayStyle(style) }
    }

    fun setFontSize(size: FontSizeOption) {
        viewModelScope.launch { settingsStore.setFontSize(size) }
    }

    fun setDarkModeOverride(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkModeOverride(enabled) }
    }

    fun setSaveHistory(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSaveHistory(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyRepository.clearAll() }
    }

    fun setAngleMode(mode: AngleMode) {
        viewModelScope.launch { settingsStore.setAngleMode(mode) }
    }

    fun setPrecision(precision: Int) {
        viewModelScope.launch { settingsStore.setPrecision(precision) }
    }

    fun setDigitGrouping(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDigitGrouping(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHaptics(enabled) }
    }

    fun setKeepMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setKeepMode(enabled) }
    }

    fun setDefaultCategory(setting: DefaultCategorySetting) {
        viewModelScope.launch { settingsStore.setDefaultCategory(setting) }
    }

    fun setAutoRefresh(mode: AutoRefreshMode) {
        viewModelScope.launch { settingsStore.setAutoRefresh(mode) }
    }

    fun refreshRatesNow() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            val res = currencyRepository.refreshRates()
            isRefreshing.value = false
            _events.emit(if (res.isSuccess) SettingsEvent.RatesUpdated else SettingsEvent.RatesRefreshFailed)
        }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsStore.resetDefaults() }
    }

    companion object {
        fun factory(
            settingsStore: SettingsStore,
            historyRepository: HistoryRepository,
            currencyRepository: CurrencyRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(settingsStore, historyRepository, currencyRepository) as T
            }
        }
    }
}
