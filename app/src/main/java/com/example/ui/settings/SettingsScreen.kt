package com.example.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.math.AngleMode
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.AutoRefreshMode
import com.example.data.prefs.DefaultCategorySetting
import com.example.data.prefs.DisplayStyle
import com.example.data.prefs.FontSizeOption
import com.example.ui.components.AppIconBadge
import com.example.ui.components.AppSnackbarHost
import com.example.ui.components.CircularIconButton
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.sleekGlassCard
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.PopupSurfaceTheme
import java.text.DateFormat
import java.util.Date

private enum class PickerType {
    THEME, DISPLAY_STYLE, FONT_SIZE, ANGLE_MODE, PRECISION, DEFAULT_CATEGORY, AUTO_REFRESH
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val colors = CalcTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val systemDark = isSystemInDarkTheme()

    var activePicker by remember { mutableStateOf<PickerType?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.RatesUpdated -> snackbarHostState.showSnackbar("Currency rates updated.")
                SettingsEvent.RatesRefreshFailed -> snackbarHostState.showSnackbar("Could not update rates offline.")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    testTag = "settings_back_button"
                )
                Text(
                    text = stringResource(R.string.settings_title),
                    style = CalcTheme.typography.screenTitle,
                    color = colors.textPrimary
                )
                CircularIconButton(
                    icon = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.cd_info),
                    onClick = onOpenAbout,
                    testTag = "settings_about_button"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // App Header Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .sleekGlassCard(RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(size = 64.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = CalcTheme.typography.appName,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_version),
                            style = CalcTheme.typography.caption,
                            color = colors.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = CalcTheme.typography.caption,
                            color = colors.textSecondary
                        )
                    }
                }

                // Appearance Section
                SettingsSection(title = stringResource(R.string.section_appearance)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.setting_theme),
                        value = when (settings.theme) {
                            AppThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                            AppThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            AppThemeMode.DARK -> stringResource(R.string.theme_dark)
                        },
                        onClick = { activePicker = PickerType.THEME },
                        testTag = "setting_theme_row"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.WbSunny,
                        title = stringResource(R.string.setting_display_style),
                        value = if (settings.displayStyle == DisplayStyle.MODERN) {
                            stringResource(R.string.style_modern)
                        } else {
                            stringResource(R.string.style_classic)
                        },
                        onClick = { activePicker = PickerType.DISPLAY_STYLE },
                        testTag = "setting_display_style_row"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.FormatSize,
                        title = stringResource(R.string.setting_font_size),
                        value = when (settings.fontSize) {
                            FontSizeOption.SMALL -> stringResource(R.string.font_small)
                            FontSizeOption.MEDIUM -> stringResource(R.string.font_medium)
                            FontSizeOption.LARGE -> stringResource(R.string.font_large)
                            FontSizeOption.EXTRA_LARGE -> stringResource(R.string.font_extra_large)
                        },
                        onClick = { activePicker = PickerType.FONT_SIZE },
                        testTag = "setting_font_size_row"
                    )
                    // Spec 6.10: Dark Mode switch ONLY shown when Theme is System
                    if (settings.theme == AppThemeMode.SYSTEM) {
                        SettingsInsetDivider()
                        SettingsSwitchRow(
                            icon = Icons.Outlined.DarkMode,
                            title = stringResource(R.string.setting_dark_mode),
                            checked = settings.darkModeOverride ?: systemDark,
                            onCheckedChange = { viewModel.setDarkModeOverride(it) },
                            testTag = "setting_dark_mode_switch"
                        )
                    }
                }

                // Calculation Section
                SettingsSection(
                    title = stringResource(R.string.section_calculation),
                    footer = stringResource(R.string.setting_history_limit_note)
                ) {
                    SettingsNavRow(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.setting_view_history),
                        value = null,
                        onClick = onOpenHistory,
                        testTag = "setting_open_history_row"
                    )
                    SettingsInsetDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.setting_save_history),
                        checked = settings.saveHistory,
                        onCheckedChange = { viewModel.setSaveHistory(it) },
                        testTag = "setting_save_history_switch"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.DeleteOutline,
                        title = stringResource(R.string.setting_clear_history),
                        value = null,
                        onClick = { showClearHistoryDialog = true },
                        testTag = "setting_clear_history_row"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Calculate,
                        title = stringResource(R.string.setting_angle_mode),
                        value = settings.angleMode.name,
                        onClick = { activePicker = PickerType.ANGLE_MODE },
                        testTag = "setting_angle_mode_row"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.FormatListNumbered,
                        title = stringResource(R.string.setting_precision),
                        value = stringResource(R.string.precision_digits, settings.precision),
                        onClick = { activePicker = PickerType.PRECISION },
                        testTag = "setting_precision_row"
                    )
                    SettingsInsetDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Tag,
                        title = stringResource(R.string.setting_digit_grouping),
                        checked = settings.digitGrouping,
                        onCheckedChange = { viewModel.setDigitGrouping(it) },
                        testTag = "setting_digit_grouping_switch"
                    )
                    SettingsInsetDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        title = stringResource(R.string.setting_haptics),
                        checked = settings.haptics,
                        onCheckedChange = { viewModel.setHaptics(it) },
                        testTag = "setting_haptics_switch"
                    )
                    SettingsInsetDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.setting_keep_mode),
                        checked = settings.keepMode,
                        onCheckedChange = { viewModel.setKeepMode(it) },
                        testTag = "setting_keep_mode_switch"
                    )
                }

                // Converter Section
                SettingsSection(title = stringResource(R.string.section_converter)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Category,
                        title = stringResource(R.string.setting_default_category),
                        value = if (settings.defaultCategory == DefaultCategorySetting.LENGTH) {
                            stringResource(R.string.cat_length)
                        } else {
                            "Last used"
                        },
                        onClick = { activePicker = PickerType.DEFAULT_CATEGORY },
                        testTag = "setting_default_category_row"
                    )
                    SettingsInsetDivider()
                    val rateSubtitle = if (state.isRefreshingRates) {
                        "Refreshing..."
                    } else if (state.ratesFetchedAt > 0L) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(state.ratesFetchedAt))
                    } else {
                        stringResource(R.string.setting_refresh_now)
                    }
                    SettingsNavRow(
                        icon = Icons.Outlined.CurrencyExchange,
                        title = stringResource(R.string.setting_currency_rates),
                        value = rateSubtitle,
                        onClick = { viewModel.refreshRatesNow() },
                        testTag = "setting_currency_rates_row"
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Sync,
                        title = stringResource(R.string.setting_auto_refresh),
                        value = when (settings.autoRefresh) {
                            AutoRefreshMode.NEVER -> stringResource(R.string.auto_refresh_never)
                            AutoRefreshMode.DAILY -> stringResource(R.string.auto_refresh_daily)
                            AutoRefreshMode.WHEN_OPENED -> stringResource(R.string.auto_refresh_when_opened)
                        },
                        onClick = { activePicker = PickerType.AUTO_REFRESH },
                        testTag = "setting_auto_refresh_row"
                    )
                }

                // About Section
                SettingsSection(title = stringResource(R.string.section_about)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.StarBorder,
                        title = stringResource(R.string.setting_rate_app),
                        value = null,
                        onClick = {
                            val url = context.getString(R.string.store_url)
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Share,
                        title = stringResource(R.string.setting_share_app),
                        value = null,
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${context.getString(R.string.share_text)} ${context.getString(R.string.store_url)}"
                                )
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        }
                    )
                    SettingsInsetDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.setting_about),
                        value = null,
                        onClick = onOpenAbout,
                        testTag = "setting_about_row"
                    )
                }

                // Reset Settings button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .sleekPillButton(CircleShape)
                        .clickable { showResetDialog = true }
                        .testTag("reset_settings_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.reset_settings_btn),
                        style = CalcTheme.typography.segmentLabel,
                        color = colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp + bottomBarClearance))
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomBarClearance)
        )
    }

    if (showClearHistoryDialog) {
        ConfirmDialog(
            message = stringResource(R.string.clear_history_confirm),
            confirmLabel = stringResource(R.string.clear),
            isDestructive = true,
            onConfirm = {
                viewModel.clearHistory()
                showClearHistoryDialog = false
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }

    if (showResetDialog) {
        ConfirmDialog(
            message = stringResource(R.string.reset_settings_confirm),
            confirmLabel = stringResource(R.string.reset),
            isDestructive = false,
            onConfirm = {
                viewModel.resetSettings()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    activePicker?.let { picker ->
        OptionPickerDialog(
            picker = picker,
            state = state,
            viewModel = viewModel,
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    footer: String? = null,
    content: @Composable () -> Unit
) {
    val colors = CalcTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = CalcTheme.typography.sectionHeader,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sleekGlassCard(RoundedCornerShape(20.dp))
        ) {
            content()
        }
        if (footer != null) {
            Text(
                text = footer,
                style = CalcTheme.typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String?,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = CalcTheme.typography.rowTitle,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                text = value,
                style = CalcTheme.typography.rowValue,
                color = colors.textSecondary,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = CalcTheme.typography.rowTitle,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.keyBorder,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp),
        thickness = 1.dp,
        color = CalcTheme.colors.divider
    )
}

@Composable
private fun OptionPickerDialog(
    picker: PickerType,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    val colors = CalcTheme.colors
    val settings = state.settings

    val (title, options) = when (picker) {
        PickerType.THEME -> stringResource(R.string.setting_theme) to listOf(
            Triple(stringResource(R.string.theme_system), settings.theme == AppThemeMode.SYSTEM) { viewModel.setTheme(AppThemeMode.SYSTEM) },
            Triple(stringResource(R.string.theme_light), settings.theme == AppThemeMode.LIGHT) { viewModel.setTheme(AppThemeMode.LIGHT) },
            Triple(stringResource(R.string.theme_dark), settings.theme == AppThemeMode.DARK) { viewModel.setTheme(AppThemeMode.DARK) }
        )
        PickerType.DISPLAY_STYLE -> stringResource(R.string.setting_display_style) to listOf(
            Triple(stringResource(R.string.style_modern), settings.displayStyle == DisplayStyle.MODERN) { viewModel.setDisplayStyle(DisplayStyle.MODERN) },
            Triple(stringResource(R.string.style_classic), settings.displayStyle == DisplayStyle.CLASSIC) { viewModel.setDisplayStyle(DisplayStyle.CLASSIC) }
        )
        PickerType.FONT_SIZE -> stringResource(R.string.setting_font_size) to listOf(
            Triple(stringResource(R.string.font_small), settings.fontSize == FontSizeOption.SMALL) { viewModel.setFontSize(FontSizeOption.SMALL) },
            Triple(stringResource(R.string.font_medium), settings.fontSize == FontSizeOption.MEDIUM) { viewModel.setFontSize(FontSizeOption.MEDIUM) },
            Triple(stringResource(R.string.font_large), settings.fontSize == FontSizeOption.LARGE) { viewModel.setFontSize(FontSizeOption.LARGE) },
            Triple(stringResource(R.string.font_extra_large), settings.fontSize == FontSizeOption.EXTRA_LARGE) { viewModel.setFontSize(FontSizeOption.EXTRA_LARGE) }
        )
        PickerType.ANGLE_MODE -> stringResource(R.string.setting_angle_mode) to listOf(
            Triple("DEG", settings.angleMode == AngleMode.DEG) { viewModel.setAngleMode(AngleMode.DEG) },
            Triple("RAD", settings.angleMode == AngleMode.RAD) { viewModel.setAngleMode(AngleMode.RAD) }
        )
        PickerType.PRECISION -> stringResource(R.string.setting_precision) to listOf(6, 8, 10, 12).map { p ->
            Triple(stringResource(R.string.precision_digits, p), settings.precision == p) { viewModel.setPrecision(p) }
        }
        PickerType.DEFAULT_CATEGORY -> stringResource(R.string.setting_default_category) to listOf(
            Triple(stringResource(R.string.cat_length), settings.defaultCategory == DefaultCategorySetting.LENGTH) { viewModel.setDefaultCategory(DefaultCategorySetting.LENGTH) },
            Triple("Last used", settings.defaultCategory == DefaultCategorySetting.LAST_USED) { viewModel.setDefaultCategory(DefaultCategorySetting.LAST_USED) }
        )
        PickerType.AUTO_REFRESH -> stringResource(R.string.setting_auto_refresh) to listOf(
            Triple(stringResource(R.string.auto_refresh_never), settings.autoRefresh == AutoRefreshMode.NEVER) { viewModel.setAutoRefresh(AutoRefreshMode.NEVER) },
            Triple(stringResource(R.string.auto_refresh_daily), settings.autoRefresh == AutoRefreshMode.DAILY) { viewModel.setAutoRefresh(AutoRefreshMode.DAILY) },
            Triple(stringResource(R.string.auto_refresh_when_opened), settings.autoRefresh == AutoRefreshMode.WHEN_OPENED) { viewModel.setAutoRefresh(AutoRefreshMode.WHEN_OPENED) }
        )
    }

    PopupSurfaceTheme { popupColors ->
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = popupColors.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = title,
                    style = CalcTheme.typography.screenTitle,
                    color = popupColors.textPrimary
                )
            },
            text = {
                Column {
                    options.forEach { (label, selected, onSelect) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelect()
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                                .testTag("picker_option_$label"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = CalcTheme.typography.rowTitle,
                                color = popupColors.textPrimary
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = popupColors.accent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.close), color = popupColors.textSecondary)
                }
            }
        )
    }
}
