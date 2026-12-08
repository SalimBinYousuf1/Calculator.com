package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.math.AngleMode
import com.example.core.units.UnitCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calculator_settings")

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    OPTICAL_RAIN_GLASS,
    SOFT_NEUMORPHIC,
    SOFT_OFF_WHITE,
    CREAMY_OAT_MILK,
    WARM_SEPIA
}
enum class DisplayStyle { MODERN, CLASSIC }
enum class FontSizeOption(val scale: Float) {
    SMALL(0.85f),
    MEDIUM(1.0f),
    LARGE(1.15f),
    EXTRA_LARGE(1.3f)
}
enum class CalculatorMode { BASIC, SCIENTIFIC }
enum class DefaultCategorySetting { LENGTH, LAST_USED }
enum class AutoRefreshMode { NEVER, DAILY, WHEN_OPENED }

data class UserSettings(
    val theme: AppThemeMode = AppThemeMode.LIGHT,
    val displayStyle: DisplayStyle = DisplayStyle.MODERN,
    val fontSize: FontSizeOption = FontSizeOption.LARGE,
    val darkModeOverride: Boolean? = null,
    val saveHistory: Boolean = true,
    val angleMode: AngleMode = AngleMode.DEG,
    val precision: Int = 12,
    val precisionCustomized: Boolean = false,
    val digitGrouping: Boolean = true,
    val haptics: Boolean = true,
    val keepMode: Boolean = true,
    val defaultCategory: DefaultCategorySetting = DefaultCategorySetting.LENGTH,
    val autoRefresh: AutoRefreshMode = AutoRefreshMode.NEVER,
    val lastMode: CalculatorMode = CalculatorMode.BASIC,
    val lastCategory: UnitCategory = UnitCategory.LENGTH,
    val favouriteCurrencies: Set<String> = emptySet(),
    val lastFromCurrency: String = "USD",
    val lastToCurrency: String = "INR",
    val hasSeenGestureGuide: Boolean = false
) {
    val unitPrecision: Int
        get() = if (precisionCustomized) precision else 6
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DISPLAY_STYLE = stringPreferencesKey("display_style")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val ANGLE_MODE = stringPreferencesKey("angle_mode")
        val PRECISION = intPreferencesKey("precision")
        val PRECISION_CUSTOMIZED = booleanPreferencesKey("precision_customized")
        val DIGIT_GROUPING = booleanPreferencesKey("digit_grouping")
        val HAPTICS = booleanPreferencesKey("haptics")
        val KEEP_MODE = booleanPreferencesKey("keep_mode")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val AUTO_REFRESH = stringPreferencesKey("auto_refresh")
        val LAST_MODE = stringPreferencesKey("last_mode")
        val LAST_CATEGORY = stringPreferencesKey("last_category")
        val FAVOURITE_CURRENCIES = stringSetPreferencesKey("favourite_currencies")
        val LAST_FROM_CURRENCY = stringPreferencesKey("last_from_currency")
        val LAST_TO_CURRENCY = stringPreferencesKey("last_to_currency")
        val HAS_SEEN_GESTURE_GUIDE = booleanPreferencesKey("has_seen_gesture_guide")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            theme = prefs[Keys.THEME]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() } ?: AppThemeMode.LIGHT,
            displayStyle = prefs[Keys.DISPLAY_STYLE]?.let { runCatching { DisplayStyle.valueOf(it) }.getOrNull() } ?: DisplayStyle.MODERN,
            fontSize = prefs[Keys.FONT_SIZE]?.let { runCatching { FontSizeOption.valueOf(it) }.getOrNull() } ?: FontSizeOption.LARGE,
            darkModeOverride = when (prefs[Keys.DARK_MODE_OVERRIDE]) {
                "true" -> true
                "false" -> false
                else -> null
            },
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            angleMode = prefs[Keys.ANGLE_MODE]?.let { runCatching { AngleMode.valueOf(it) }.getOrNull() } ?: AngleMode.DEG,
            precision = prefs[Keys.PRECISION] ?: 12,
            precisionCustomized = prefs[Keys.PRECISION_CUSTOMIZED] ?: false,
            digitGrouping = prefs[Keys.DIGIT_GROUPING] ?: true,
            haptics = prefs[Keys.HAPTICS] ?: true,
            keepMode = prefs[Keys.KEEP_MODE] ?: true,
            defaultCategory = prefs[Keys.DEFAULT_CATEGORY]?.let { runCatching { DefaultCategorySetting.valueOf(it) }.getOrNull() } ?: DefaultCategorySetting.LENGTH,
            autoRefresh = prefs[Keys.AUTO_REFRESH]?.let { runCatching { AutoRefreshMode.valueOf(it) }.getOrNull() } ?: AutoRefreshMode.NEVER,
            lastMode = prefs[Keys.LAST_MODE]?.let { runCatching { CalculatorMode.valueOf(it) }.getOrNull() } ?: CalculatorMode.BASIC,
            lastCategory = prefs[Keys.LAST_CATEGORY]?.let { runCatching { UnitCategory.valueOf(it) }.getOrNull() } ?: UnitCategory.LENGTH,
            favouriteCurrencies = prefs[Keys.FAVOURITE_CURRENCIES] ?: emptySet(),
            lastFromCurrency = prefs[Keys.LAST_FROM_CURRENCY] ?: "USD",
            lastToCurrency = prefs[Keys.LAST_TO_CURRENCY] ?: "INR",
            hasSeenGestureGuide = prefs[Keys.HAS_SEEN_GESTURE_GUIDE] ?: false
        )
    }

    suspend fun setTheme(theme: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDisplayStyle(style: DisplayStyle) {
        context.dataStore.edit { it[Keys.DISPLAY_STYLE] = style.name }
    }

    suspend fun setFontSize(size: FontSizeOption) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = size.name }
    }

    suspend fun setDarkModeOverride(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE_OVERRIDE] = enabled.toString() }
    }

    suspend fun setSaveHistory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setAngleMode(mode: AngleMode) {
        context.dataStore.edit { it[Keys.ANGLE_MODE] = mode.name }
    }

    suspend fun setPrecision(precision: Int) {
        context.dataStore.edit {
            it[Keys.PRECISION] = precision
            it[Keys.PRECISION_CUSTOMIZED] = true
        }
    }

    suspend fun setDigitGrouping(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DIGIT_GROUPING] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setKeepMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_MODE] = enabled }
    }

    suspend fun setDefaultCategory(setting: DefaultCategorySetting) {
        context.dataStore.edit { it[Keys.DEFAULT_CATEGORY] = setting.name }
    }

    suspend fun setAutoRefresh(mode: AutoRefreshMode) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH] = mode.name }
    }

    suspend fun setLastMode(mode: CalculatorMode) {
        context.dataStore.edit { it[Keys.LAST_MODE] = mode.name }
    }

    suspend fun setLastCategory(category: UnitCategory) {
        context.dataStore.edit { it[Keys.LAST_CATEGORY] = category.name }
    }

    suspend fun toggleFavouriteCurrency(code: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVOURITE_CURRENCIES] ?: emptySet()
            prefs[Keys.FAVOURITE_CURRENCIES] = if (code in current) current - code else current + code
        }
    }

    suspend fun setLastCurrencies(from: String, to: String) {
        context.dataStore.edit {
            it[Keys.LAST_FROM_CURRENCY] = from
            it[Keys.LAST_TO_CURRENCY] = to
        }
    }

    suspend fun setGestureGuideSeen(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_GESTURE_GUIDE] = seen }
    }

    suspend fun resetDefaults() {
        context.dataStore.edit { prefs ->
            val favs = prefs[Keys.FAVOURITE_CURRENCIES]
            val guideSeen = prefs[Keys.HAS_SEEN_GESTURE_GUIDE]
            prefs.clear()
            if (favs != null) {
                prefs[Keys.FAVOURITE_CURRENCIES] = favs
            }
            if (guideSeen != null) {
                prefs[Keys.HAS_SEEN_GESTURE_GUIDE] = guideSeen
            }
        }
    }
}
