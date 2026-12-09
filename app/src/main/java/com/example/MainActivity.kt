package com.example

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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
import com.example.data.prefs.CalculatorMode
import com.example.data.prefs.UserSettings
import com.example.ui.about.AboutScreen
import com.example.ui.calculator.AdvancedCalculatorScreen
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.components.BottomTabBar
import com.example.ui.components.GestureGuideDialog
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
import kotlinx.coroutines.launch
import kotlin.math.abs

const val ROUTE_CALCULATOR = "calculator"
const val ROUTE_CONVERTER = "converter"
const val ROUTE_ADVANCED = "advanced"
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
            val loadedSettings by container.settingsStore.settings.collectAsStateWithLifecycle(
                initialValue = null
            )
            val settings = loadedSettings ?: UserSettings(hasSeenGestureGuide = true)
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (settings.theme) {
                AppThemeMode.DARK,
                AppThemeMode.OPTICAL_RAIN_GLASS -> true
                AppThemeMode.SYSTEM -> settings.darkModeOverride ?: systemDark
                AppThemeMode.LIGHT,
                AppThemeMode.SOFT_NEUMORPHIC,
                AppThemeMode.SOFT_OFF_WHITE,
                AppThemeMode.CREAMY_OAT_MILK,
                AppThemeMode.WARM_SEPIA -> false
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
                CalculatorAppContent(
                    container = container,
                    settings = settings,
                    showFirstInstallGuide = loadedSettings != null && !settings.hasSeenGestureGuide,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

@Composable
fun CalculatorAppContent(
    container: com.example.di.AppContainer,
    settings: UserSettings,
    showFirstInstallGuide: Boolean = false,
    isDarkTheme: Boolean
) {
    val coroutineScope = rememberCoroutineScope()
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
    var isSettingsAtBottom by remember { mutableStateOf(false) }
    var isHistoryAtTop by remember { mutableStateOf(true) }
    var replayGestureGuide by remember { mutableStateOf(false) }
    val showGuideOverlay = showFirstInstallGuide || replayGestureGuide

    val context = LocalContext.current
    DisposableEffect(currentRoute) {
        val activity = context as? Activity
        if (activity != null) {
            val desired = if (currentRoute == ROUTE_ADVANCED) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            if (activity.requestedOrientation != desired) {
                activity.requestedOrientation = desired
            }
        }
        onDispose { }
    }

    val activeTab = when (currentRoute) {
        ROUTE_CONVERTER, ROUTE_RATES -> MainTab.CONVERTER
        ROUTE_ADVANCED -> MainTab.ADVANCED
        ROUTE_SETTINGS, ROUTE_ABOUT, ROUTE_HISTORY -> MainTab.SETTINGS
        else -> MainTab.CALCULATOR
    }

    val showMainBar = !isPickerSheetOpen &&
        currentRoute != ROUTE_RATES &&
        currentRoute != ROUTE_ABOUT &&
        currentRoute != ROUTE_HISTORY

    fun navigateToTab(tab: MainTab) {
        val targetRoute = when (tab) {
            MainTab.CALCULATOR -> ROUTE_CALCULATOR
            MainTab.CONVERTER -> ROUTE_CONVERTER
            MainTab.ADVANCED -> ROUTE_ADVANCED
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

    fun nextThemeFor(current: AppThemeMode, dark: Boolean): AppThemeMode = when (current) {
        AppThemeMode.SYSTEM -> if (dark) AppThemeMode.LIGHT else AppThemeMode.DARK
        AppThemeMode.LIGHT -> AppThemeMode.DARK
        AppThemeMode.DARK -> AppThemeMode.OPTICAL_RAIN_GLASS
        AppThemeMode.OPTICAL_RAIN_GLASS -> AppThemeMode.SOFT_NEUMORPHIC
        AppThemeMode.SOFT_NEUMORPHIC -> AppThemeMode.SOFT_OFF_WHITE
        AppThemeMode.SOFT_OFF_WHITE -> AppThemeMode.CREAMY_OAT_MILK
        AppThemeMode.CREAMY_OAT_MILK -> AppThemeMode.WARM_SEPIA
        AppThemeMode.WARM_SEPIA -> AppThemeMode.LIGHT
    }

    val latestRoute by rememberUpdatedState(currentRoute)
    val latestSettingsAtBottom by rememberUpdatedState(isSettingsAtBottom)
    val latestHistoryAtTop by rememberUpdatedState(isHistoryAtTop)
    val latestPickerOpen by rememberUpdatedState(isPickerSheetOpen)
    val latestGuideOpen by rememberUpdatedState(showGuideOverlay)
    val latestTheme by rememberUpdatedState(settings.theme)
    val latestIsDark by rememberUpdatedState(isDarkTheme)

    var actualScrolledVerticalPx by remember { mutableFloatStateOf(0f) }
    val themeNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                actualScrolledVerticalPx += abs(consumed.y)
                return Offset.Zero
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(themeNestedScroll)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        actualScrolledVerticalPx = 0f
                        val wasSettingsAtBottomOnDown = latestSettingsAtBottom
                        val wasHistoryAtTopOnDown = latestHistoryAtTop
                        val routeAtDown = latestRoute
                        val pointerId = down.id
                        val startPos = down.position
                        var prevPos = startPos
                        var totalDx = 0f
                        var totalDy = 0f

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Final)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            totalDx += change.position.x - prevPos.x
                            totalDy += change.position.y - prevPos.y
                            prevPos = change.position
                        }

                        val minSwipePx = 48.dp.toPx()
                        val startedNearEdge =
                            startPos.y >= size.height - 96.dp.toPx() || startPos.y <= 96.dp.toPx()
                        val didNotActuallyScroll = actualScrolledVerticalPx < abs(totalDy) * 0.25f
                        val routeAllowedForThemeSwipe = when (routeAtDown) {
                            ROUTE_CALCULATOR, ROUTE_ADVANCED -> didNotActuallyScroll || startedNearEdge
                            ROUTE_SETTINGS -> wasSettingsAtBottomOnDown && actualScrolledVerticalPx < 8.dp.toPx()
                            else -> false
                        }
                        if (!latestPickerOpen && !latestGuideOpen && abs(totalDy) > abs(totalDx) * 1.25f) {
                            if (totalDy < -minSwipePx && routeAllowedForThemeSwipe) {
                                val next = nextThemeFor(latestTheme, latestIsDark)
                                coroutineScope.launch {
                                    container.settingsStore.setTheme(next)
                                }
                            } else if (totalDy > minSwipePx) {
                                when (routeAtDown) {
                                    ROUTE_CALCULATOR -> if (didNotActuallyScroll) {
                                        navController.navigate(ROUTE_HISTORY) {
                                            launchSingleTop = true
                                        }
                                    }
                                    ROUTE_HISTORY -> if (wasHistoryAtTopOnDown && actualScrolledVerticalPx < 8.dp.toPx()) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            SilkGlassBackdrop()
            val useRail = maxWidth >= 600.dp
            val compactBottomBar = maxHeight < 460.dp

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
                            onSheetVisibilityChange = { isPickerSheetOpen = it },
                            onSettingsAtBottomChange = { isSettingsAtBottom = it },
                            onHistoryAtTopChange = { isHistoryAtTop = it },
                            onOpenGestureGuide = { replayGestureGuide = true }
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
                            onSheetVisibilityChange = { isPickerSheetOpen = it },
                            onSettingsAtBottomChange = { isSettingsAtBottom = it },
                            onHistoryAtTopChange = { isHistoryAtTop = it },
                            onOpenGestureGuide = { replayGestureGuide = true }
                        )
                    }
                    if (showMainBar) {
                        BottomTabBar(
                            currentTab = activeTab,
                            onSelectTab = ::navigateToTab,
                            compactHeight = compactBottomBar
                        )
                    }
                }
            }
        }

        if (showGuideOverlay) {
            GestureGuideDialog(
                onDismiss = {
                    replayGestureGuide = false
                    if (showFirstInstallGuide) {
                        coroutineScope.launch {
                            container.settingsStore.setGestureGuideSeen(true)
                        }
                    }
                }
            )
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
    onSheetVisibilityChange: (Boolean) -> Unit,
    onSettingsAtBottomChange: (Boolean) -> Unit,
    onHistoryAtTopChange: (Boolean) -> Unit,
    onOpenGestureGuide: () -> Unit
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
                bottomBarClearance = bottomBarClearance
            )
        }
        composable(ROUTE_CONVERTER) {
            ConverterScreen(
                viewModel = converterViewModel,
                bottomBarClearance = bottomBarClearance,
                onBack = { onNavigateToTab(MainTab.CALCULATOR) },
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
        composable(ROUTE_ADVANCED) {
            AdvancedCalculatorScreen(
                viewModel = calculatorViewModel,
                settings = settings,
                bottomBarClearance = bottomBarClearance,
                onShakeToBasic = {
                    calculatorViewModel.setMode(CalculatorMode.BASIC)
                    onNavigateToTab(MainTab.CALCULATOR)
                }
            )
        }
        composable(ROUTE_HISTORY) {
            HistoryScreen(
                viewModel = historyViewModel,
                bottomBarClearance = bottomBarClearance,
                onBack = { navController.popBackStack() },
                onAtTopChange = onHistoryAtTopChange,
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
                onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                onOpenAbout = { navController.navigate(ROUTE_ABOUT) },
                onOpenGestureGuide = onOpenGestureGuide,
                onAtBottomChange = onSettingsAtBottomChange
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
            Triple(MainTab.CALCULATOR, Icons.Outlined.Calculate, R.string.tab_calculator to "tab_calculator"),
            Triple(MainTab.CONVERTER, Icons.Outlined.SwapHoriz, R.string.tab_converter to "tab_converter"),
            Triple(MainTab.ADVANCED, Icons.Outlined.Science, R.string.tab_advanced to "tab_advanced"),
            Triple(MainTab.SETTINGS, Icons.Outlined.Settings, R.string.tab_settings to "tab_settings")
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { (tab, icon, labelPair) ->
                val (labelRes, tag) = labelPair
                val label = stringResource(labelRes)
                NavigationRailItem(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(icon, contentDescription = label) },
                    label = { Text(label) },
                    modifier = Modifier.testTag(tag),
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
}
