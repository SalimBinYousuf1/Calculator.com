package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.HistoryType
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.UserSettings
import com.example.ui.about.AboutScreen
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.components.BottomTabBar
import com.example.ui.components.MainTab
import com.example.ui.components.SilkGlassBackdrop
import com.example.ui.converter.ConverterScreen
import com.example.ui.converter.ConverterViewModel
import com.example.ui.converter.RatesScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.history.HistoryViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.CalculatorTheme

const val ROUTE_CALCULATOR = "calculator"
const val ROUTE_CONVERTER = "converter"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_RATES = "rates"
const val ROUTE_ABOUT = "about"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CalculatorApp).container
        setContent {
            val settings by container.settingsStore.settings.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (settings.theme) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> settings.darkModeOverride ?: systemDark
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
            }

            CalculatorTheme(
                themeMode = settings.theme,
                darkModeOverride = settings.darkModeOverride,
                displayStyle = settings.displayStyle,
                fontSizeOption = settings.fontSize
            ) {
                CalculatorAppContent(container = container, settings = settings)
            }
        }
    }
}

@Composable
fun CalculatorAppContent(
    container: com.example.di.AppContainer,
    settings: UserSettings
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_CALCULATOR

    val calculatorViewModel: CalculatorViewModel = viewModel(
        factory = CalculatorViewModel.factory(container.settingsStore, container.historyRepository)
    )
    val converterViewModel: ConverterViewModel = viewModel(
        factory = ConverterViewModel.factory(
            container.settingsStore,
            container.currencyRepository,
            container.historyRepository
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.factory(container.historyRepository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            container.settingsStore,
            container.historyRepository,
            container.currencyRepository
        )
    )

    var isPickerSheetOpen by remember { mutableStateOf(false) }

    val activeTab = when (currentRoute) {
        ROUTE_CONVERTER, ROUTE_RATES -> MainTab.CONVERTER
        ROUTE_HISTORY -> MainTab.HISTORY
        ROUTE_SETTINGS, ROUTE_ABOUT -> MainTab.SETTINGS
        else -> MainTab.CALCULATOR
    }

    val showMainBar = !isPickerSheetOpen && currentRoute != ROUTE_RATES && currentRoute != ROUTE_ABOUT

    fun navigateToTab(tab: MainTab) {
        val targetRoute = when (tab) {
            MainTab.CALCULATOR -> ROUTE_CALCULATOR
            MainTab.CONVERTER -> ROUTE_CONVERTER
            MainTab.HISTORY -> ROUTE_HISTORY
            MainTab.SETTINGS -> ROUTE_SETTINGS
        }
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        SilkGlassBackdrop()
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showMainBar) {
                    AdaptiveNavRail(
                        activeTab = activeTab,
                        onSelectTab = ::navigateToTab
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(if (showMainBar) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    AppNavHost(
                        navController = navController,
                        calculatorViewModel = calculatorViewModel,
                        converterViewModel = converterViewModel,
                        historyViewModel = historyViewModel,
                        settingsViewModel = settingsViewModel,
                        settings = settings,
                        bottomBarClearance = 0.dp,
                        onNavigateToTab = ::navigateToTab,
                        onSheetVisibilityChange = { isPickerSheetOpen = it }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AppNavHost(
                        navController = navController,
                        calculatorViewModel = calculatorViewModel,
                        converterViewModel = converterViewModel,
                        historyViewModel = historyViewModel,
                        settingsViewModel = settingsViewModel,
                        settings = settings,
                        bottomBarClearance = 0.dp,
                        onNavigateToTab = ::navigateToTab,
                        onSheetVisibilityChange = { isPickerSheetOpen = it }
                    )
                }
                if (showMainBar) {
                    BottomTabBar(
                        currentTab = activeTab,
                        onSelectTab = ::navigateToTab
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    calculatorViewModel: CalculatorViewModel,
    converterViewModel: ConverterViewModel,
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel,
    settings: UserSettings,
    bottomBarClearance: Dp,
    onNavigateToTab: (MainTab) -> Unit,
    onSheetVisibilityChange: (Boolean) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_CALCULATOR,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(ROUTE_CALCULATOR) {
            CalculatorScreen(
                viewModel = calculatorViewModel,
                settings = settings,
                bottomBarClearance = bottomBarClearance,
                onOpenSettings = { onNavigateToTab(MainTab.SETTINGS) }
            )
        }
        composable(ROUTE_CONVERTER) {
            ConverterScreen(
                viewModel = converterViewModel,
                bottomBarClearance = bottomBarClearance,
                onBack = { onNavigateToTab(MainTab.CALCULATOR) },
                onOpenSettings = { onNavigateToTab(MainTab.SETTINGS) },
                onOpenRates = { navController.navigate(ROUTE_RATES) },
                onSheetVisibilityChange = onSheetVisibilityChange
            )
        }
        composable(ROUTE_RATES) {
            RatesScreen(
                viewModel = converterViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_HISTORY) {
            HistoryScreen(
                viewModel = historyViewModel,
                bottomBarClearance = bottomBarClearance,
                onBack = { onNavigateToTab(MainTab.CALCULATOR) },
                onSelectEntry = { entry ->
                    if (entry.type == HistoryType.CALCULATION) {
                        calculatorViewModel.loadFromHistory(
                            expression = entry.expression,
                            storedResult = entry.result,
                            storedAngleMode = entry.angleMode
                        )
                        onNavigateToTab(MainTab.CALCULATOR)
                    } else {
                        onNavigateToTab(MainTab.CONVERTER)
                    }
                }
            )
        }
        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                viewModel = settingsViewModel,
                bottomBarClearance = bottomBarClearance,
                onBack = { onNavigateToTab(MainTab.CALCULATOR) },
                onOpenAbout = { navController.navigate(ROUTE_ABOUT) }
            )
        }
        composable(ROUTE_ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun AdaptiveNavRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val colors = CalcTheme.colors
    NavigationRail(
        containerColor = colors.surfaceTranslucent
    ) {
        val items = listOf(
            Triple(MainTab.CALCULATOR, Icons.Outlined.Calculate, R.string.tab_calculator),
            Triple(MainTab.CONVERTER, Icons.Outlined.SwapHoriz, R.string.tab_converter),
            Triple(MainTab.HISTORY, Icons.Outlined.History, R.string.tab_history),
            Triple(MainTab.SETTINGS, Icons.Outlined.Settings, R.string.tab_settings)
        )
        items.forEach { (tab, icon, labelRes) ->
            val label = stringResource(labelRes)
            NavigationRailItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.textPrimary,
                    selectedTextColor = colors.textPrimary,
                    unselectedIconColor = colors.textSecondary,
                    unselectedTextColor = colors.textSecondary,
                    indicatorColor = colors.pillGlassTop
                )
            )
        }
    }
}
