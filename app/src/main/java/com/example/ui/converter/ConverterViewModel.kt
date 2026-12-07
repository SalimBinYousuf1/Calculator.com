package com.example.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.currency.CrossRate
import com.example.core.currency.CurrencyInfo
import com.example.core.currency.RateRules
import com.example.core.format.NumberFormatter
import com.example.core.units.UnitCategory
import com.example.core.units.UnitConverter
import com.example.core.units.UnitDef
import com.example.core.units.UnitTable
import com.example.data.prefs.AutoRefreshMode
import com.example.data.prefs.DefaultCategorySetting
import com.example.data.prefs.SettingsStore
import com.example.data.prefs.UserSettings
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.HistoryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormat
import java.util.Date

enum class ConverterTab {
    UNIT,
    CURRENCY
}

data class EquivalenceRow(
    val text: String,
    val unitId: String
)

data class ConverterUiState(
    val activeTab: ConverterTab = ConverterTab.UNIT,
    val unitCategory: UnitCategory = UnitCategory.LENGTH,
    val unitInput: String = "1",
    val fromUnit: UnitDef = UnitTable.unitsFor(UnitCategory.LENGTH)[0],
    val toUnit: UnitDef = UnitTable.unitsFor(UnitCategory.LENGTH)[1],
    val unitOutput: String = "",
    val equivalenceRows: List<EquivalenceRow> = emptyList(),
    val currencyInput: String = "100",
    val fromCurrencyCode: String = "USD",
    val toCurrencyCode: String = "INR",
    val currencyOutput: String = "",
    val unitRateDisplay: String = "",
    val rates: List<CurrencyInfo> = emptyList(),
    val favouriteCurrencies: Set<String> = emptySet(),
    val isRefreshing: Boolean = false,
    val ratesFetchedAt: Long = 0L,
    val ratesAreBuiltIn: Boolean = true,
    val ratesAreStale: Boolean = false,
    val baseCurrency: String = "EUR"
)

sealed interface ConverterEvent {
    data class RefreshFailed(val lastDateText: String) : ConverterEvent
}

class ConverterViewModel(
    private val settingsStore: SettingsStore,
    private val currencyRepository: CurrencyRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConverterUiState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ConverterEvent>()
    val events: SharedFlow<ConverterEvent> = _events.asSharedFlow()

    private var currentSettings = UserSettings()
    private var historySaveJob: Job? = null

    init {
        viewModelScope.launch {
            currencyRepository.ensureSeeded()
            val initial = settingsStore.settings.first()
            currentSettings = initial
            val initialCategory = if (initial.defaultCategory == DefaultCategorySetting.LAST_USED) {
                initial.lastCategory
            } else {
                UnitCategory.LENGTH
            }
            val units = UnitTable.unitsFor(initialCategory)
            _uiState.update {
                it.copy(
                    unitCategory = initialCategory,
                    fromUnit = units.first(),
                    toUnit = units.getOrElse(1) { units.first() },
                    fromCurrencyCode = initial.lastFromCurrency,
                    toCurrencyCode = initial.lastToCurrency,
                    favouriteCurrencies = initial.favouriteCurrencies
                )
            }
            recomputeUnit()

            launch {
                settingsStore.settings.collect { settings ->
                    currentSettings = settings
                    _uiState.update { it.copy(favouriteCurrencies = settings.favouriteCurrencies) }
                    recomputeUnit()
                    recomputeCurrency()
                }
            }

            launch {
                currencyRepository.rates.collect { rateList ->
                    val first = rateList.firstOrNull()
                    val fetchedAt = first?.fetchedAt ?: 0L
                    val isBuiltIn = first?.isBuiltIn ?: true
                    val isStale = fetchedAt > 0L && (System.currentTimeMillis() - fetchedAt) > 24L * 60 * 60 * 1000
                    _uiState.update { state ->
                        val availableCodes = rateList.map { it.code }.toSet()
                        val safeFrom = if (state.fromCurrencyCode in availableCodes) state.fromCurrencyCode else rateList.firstOrNull()?.code ?: "USD"
                        val safeTo = if (state.toCurrencyCode in availableCodes) state.toCurrencyCode else rateList.getOrNull(1)?.code ?: safeFrom
                        state.copy(
                            rates = rateList,
                            fromCurrencyCode = safeFrom,
                            toCurrencyCode = safeTo,
                            ratesFetchedAt = fetchedAt,
                            ratesAreBuiltIn = isBuiltIn,
                            ratesAreStale = isStale,
                            baseCurrency = first?.base ?: "EUR"
                        )
                    }
                    recomputeCurrency()
                }
            }

            // Auto-refresh policy (Section 6.10)
            if (initial.autoRefresh == AutoRefreshMode.WHEN_OPENED || initial.autoRefresh == AutoRefreshMode.DAILY) {
                val currentRates = currencyRepository.rates.first()
                val fetchedAt = currentRates.firstOrNull()?.fetchedAt ?: 0L
                val isOlderThan24h = (System.currentTimeMillis() - fetchedAt) > 24L * 60 * 60 * 1000
                if (isOlderThan24h) {
                    refreshRates(silentOnError = true)
                }
            }
        }
    }

    fun selectTab(tab: ConverterTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectUnitCategory(category: UnitCategory) {
        val units = UnitTable.unitsFor(category)
        _uiState.update {
            it.copy(
                unitCategory = category,
                fromUnit = units.first(),
                toUnit = units.getOrElse(1) { units.first() }
            )
        }
        viewModelScope.launch {
            settingsStore.setLastCategory(category)
        }
        recomputeUnit()
    }

    fun onUnitInputChange(raw: String) {
        val sanitized = sanitizeNumericInput(raw) ?: return
        _uiState.update { it.copy(unitInput = sanitized) }
        recomputeUnit()
        scheduleUnitHistorySave()
    }

    fun selectFromUnit(unit: UnitDef) {
        _uiState.update { it.copy(fromUnit = unit) }
        recomputeUnit()
        scheduleUnitHistorySave(immediate = true)
    }

    fun selectToUnit(unit: UnitDef) {
        _uiState.update { it.copy(toUnit = unit) }
        recomputeUnit()
        scheduleUnitHistorySave(immediate = true)
    }

    fun selectToUnitById(unitId: String) {
        val unit = UnitTable.findById(unitId) ?: return
        if (unit.category == _uiState.value.unitCategory) {
            selectToUnit(unit)
        }
    }

    fun swapUnits() {
        val state = _uiState.value
        val newInput = if (state.unitOutput.isNotEmpty()) {
            state.unitOutput.replace(",", "").replace("−", "-")
        } else {
            state.unitInput
        }
        _uiState.update {
            it.copy(
                fromUnit = state.toUnit,
                toUnit = state.fromUnit,
                unitInput = newInput
            )
        }
        recomputeUnit()
        scheduleUnitHistorySave(immediate = true)
    }

    fun onCurrencyInputChange(raw: String) {
        val sanitized = sanitizeNumericInput(raw, allowNegative = false) ?: return
        _uiState.update { it.copy(currencyInput = sanitized) }
        recomputeCurrency()
        scheduleCurrencyHistorySave()
    }

    fun selectFromCurrency(code: String) {
        _uiState.update { it.copy(fromCurrencyCode = code) }
        viewModelScope.launch {
            settingsStore.setLastCurrencies(code, _uiState.value.toCurrencyCode)
        }
        recomputeCurrency()
        scheduleCurrencyHistorySave(immediate = true)
    }

    fun selectToCurrency(code: String) {
        _uiState.update { it.copy(toCurrencyCode = code) }
        viewModelScope.launch {
            settingsStore.setLastCurrencies(_uiState.value.fromCurrencyCode, code)
        }
        recomputeCurrency()
        scheduleCurrencyHistorySave(immediate = true)
    }

    fun swapCurrencies() {
        val state = _uiState.value
        val newInput = if (state.currencyOutput.isNotEmpty()) {
            state.currencyOutput.replace(",", "")
        } else {
            state.currencyInput
        }
        val newFrom = state.toCurrencyCode
        val newTo = state.fromCurrencyCode
        _uiState.update {
            it.copy(
                fromCurrencyCode = newFrom,
                toCurrencyCode = newTo,
                currencyInput = newInput
            )
        }
        viewModelScope.launch {
            settingsStore.setLastCurrencies(newFrom, newTo)
        }
        recomputeCurrency()
        scheduleCurrencyHistorySave(immediate = true)
    }

    fun toggleFavouriteCurrency(code: String) {
        viewModelScope.launch {
            settingsStore.toggleFavouriteCurrency(code)
        }
    }

    fun refreshRates(silentOnError: Boolean = false) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val result = currencyRepository.refreshRates()
            _uiState.update { it.copy(isRefreshing = false) }
            if (result.isFailure && !silentOnError) {
                val dateStr = formatDate(_uiState.value.ratesFetchedAt)
                _events.emit(ConverterEvent.RefreshFailed(dateStr))
            }
        }
    }

    private fun recomputeUnit() {
        val state = _uiState.value
        val inputBd = state.unitInput.toBigDecimalOrNull()
        val outputStr = if (inputBd != null) {
            val converted = UnitConverter.convert(inputBd, state.fromUnit, state.toUnit)
            NumberFormatter.formatResult(
                value = converted,
                precision = currentSettings.unitPrecision,
                digitGrouping = currentSettings.digitGrouping
            )
        } else {
            ""
        }

        val otherUnits = UnitTable.unitsFor(state.unitCategory)
            .filter { it.id != state.fromUnit.id }

        val eqRows = otherUnits.map { target ->
            val converted = UnitConverter.convert(BigDecimal.ONE, state.fromUnit, target)
            val formatted = NumberFormatter.formatResult(
                value = converted,
                precision = currentSettings.unitPrecision,
                digitGrouping = currentSettings.digitGrouping
            )
            EquivalenceRow(
                text = "1 ${state.fromUnit.name} = $formatted ${target.pluralName}",
                unitId = target.id
            )
        }

        _uiState.update {
            it.copy(
                unitOutput = outputStr,
                equivalenceRows = eqRows
            )
        }
    }

    private fun recomputeCurrency() {
        val state = _uiState.value
        val rateMap = state.rates.associateBy { it.code }
        val fromInfo = rateMap[state.fromCurrencyCode]
        val toInfo = rateMap[state.toCurrencyCode]

        if (fromInfo == null || toInfo == null) {
            _uiState.update { it.copy(currencyOutput = "", unitRateDisplay = "") }
            return
        }

        val unitRate = CrossRate.unitRate(fromInfo.rateToBase, toInfo.rateToBase)
        val unitRateScaled = unitRate.setScale(4, RoundingMode.HALF_EVEN).toPlainString()
        val unitRateLine = "1 ${fromInfo.code} = $unitRateScaled ${toInfo.code}"

        val inputBd = state.currencyInput.toBigDecimalOrNull()
        val outputStr = if (inputBd != null) {
            val rawConverted = CrossRate.convert(inputBd, fromInfo.rateToBase, toInfo.rateToBase)
            val decimals = RateRules.minorUnits(toInfo.code)
            NumberFormatter.formatFixedDecimal(
                value = rawConverted,
                decimalPlaces = decimals,
                digitGrouping = currentSettings.digitGrouping
            )
        } else {
            ""
        }

        _uiState.update {
            it.copy(
                currencyOutput = outputStr,
                unitRateDisplay = unitRateLine
            )
        }
    }

    private fun scheduleUnitHistorySave(immediate: Boolean = false) {
        if (!currentSettings.saveHistory) return
        historySaveJob?.cancel()
        historySaveJob = viewModelScope.launch {
            if (!immediate) delay(1200)
            val state = _uiState.value
            if (state.unitInput.toBigDecimalOrNull() != null && state.unitOutput.isNotEmpty()) {
                val expr = "${state.unitInput} ${state.fromUnit.name} → ${state.toUnit.pluralName}"
                historyRepository.saveConversion(
                    expression = expr,
                    result = state.unitOutput.replace(",", ""),
                    displayResult = "${state.unitOutput} ${state.toUnit.pluralName}"
                )
            }
        }
    }

    private fun scheduleCurrencyHistorySave(immediate: Boolean = false) {
        if (!currentSettings.saveHistory) return
        historySaveJob?.cancel()
        historySaveJob = viewModelScope.launch {
            if (!immediate) delay(1200)
            val state = _uiState.value
            if (state.currencyInput.toBigDecimalOrNull() != null && state.currencyOutput.isNotEmpty()) {
                val expr = "${state.currencyInput} ${state.fromCurrencyCode} → ${state.toCurrencyCode}"
                historyRepository.saveConversion(
                    expression = expr,
                    result = state.currencyOutput.replace(",", ""),
                    displayResult = "${state.currencyOutput} ${state.toCurrencyCode}"
                )
            }
        }
    }

    private fun sanitizeNumericInput(raw: String, allowNegative: Boolean = true): String? {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder()
        var hasDot = false
        for (i in raw.indices) {
            val c = raw[i]
            when {
                c.isDigit() -> sb.append(c)
                c == '.' && !hasDot -> {
                    if (sb.isEmpty() || sb.toString() == "-") sb.append("0")
                    sb.append('.')
                    hasDot = true
                }
                allowNegative && (c == '-' || c == '−') && i == 0 -> sb.append('-')
                c == ',' -> continue
                else -> return null
            }
        }
        return sb.toString()
    }

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return DateFormat.getDateInstance(DateFormat.MEDIUM)
            .format(Date(epochMs))
    }

    companion object {
        fun factory(
            settingsStore: SettingsStore,
            currencyRepository: CurrencyRepository,
            historyRepository: HistoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ConverterViewModel(settingsStore, currencyRepository, historyRepository) as T
            }
        }
    }
}
