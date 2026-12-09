package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.core.sensors.LiftToPortraitDetector
import com.example.core.sensors.ShakeDetector
import com.example.data.local.HistoryType
import com.example.data.prefs.AppThemeMode
import com.example.ui.theme.CreamyOatMilkCalcColors
import com.example.ui.theme.CreamyOatMilkPopupCalcColors
import com.example.ui.theme.DarkCalcColors
import com.example.ui.theme.LightCalcColors
import com.example.ui.theme.OpticalRainGlassCalcColors
import com.example.ui.theme.OpticalRainGlassPopupCalcColors
import com.example.ui.theme.SoftNeumorphicCalcColors
import com.example.ui.theme.SoftNeumorphicPopupCalcColors
import com.example.ui.theme.SoftOffWhiteCalcColors
import com.example.ui.theme.SoftOffWhitePopupCalcColors
import com.example.ui.theme.WarmSepiaCalcColors
import com.example.ui.theme.WarmSepiaPopupCalcColors
import com.example.ui.theme.asPopup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetState() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking {
            app.container.settingsStore.resetDefaults()
            app.container.historyRepository.clearAll()
        }
    }

    private fun dismissGestureGuideIfPresent() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("gesture_guide_dismiss", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            composeRule.onNodeWithTag("gesture_guide_dismiss", useUnmergedTree = true).performClick()
            composeRule.waitForIdle()
        }
    }

    private fun ensureBasicMode() {
        dismissGestureGuideIfPresent()
        if (composeRule.onAllNodesWithTag("back_to_basic_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("back_to_basic_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("key_c").performTouchInput { longClick() }
        composeRule.waitForIdle()
    }

    @Test
    fun appName_isCalculator() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Calculator", appName)
    }

    @Test
    fun firstInstall_showsGestureGuideDialog_andDismisses() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking { app.container.settingsStore.setGestureGuideSeen(false) }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gesture_guide_dialog", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_guide_dismiss", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        assertEquals(true, runBlocking { app.container.settingsStore.settings.first().hasSeenGestureGuide })
    }

    @Test
    fun basicCalculation_125Times8_displays1000() {
        ensureBasicMode()
        composeRule.onNodeWithTag("key_1").performClick()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_mul").performClick()
        composeRule.onNodeWithTag("key_8").performClick()
        composeRule.onNodeWithTag("key_eq").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("1,000")
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("125 × 8")
    }

    @Test
    fun divideByZero_showsErrorAndClearsOnDigit() {
        ensureBasicMode()
        composeRule.onNodeWithTag("key_7").performClick()
        composeRule.onNodeWithTag("key_div").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_eq").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("Error")
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("Division by zero")

        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("5")
    }

    @Test
    fun scientificMode_swipeEntersScientific_sinPiOver2InRad_displays1_andBasicTabReturns() {
        ensureBasicMode()
        composeRule.onNodeWithTag("scientific_toggle_button").assertDoesNotExist()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calc_mode_segment_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("calc_mode_segment_1", useUnmergedTree = true).assertIsDisplayed()

        // Toggle DEG -> RAD
        composeRule.onNodeWithTag("key_deg_rad").performClick()
        composeRule.onNodeWithTag("key_sin").performClick()
        composeRule.onNodeWithTag("key_parens").performClick()
        composeRule.onNodeWithTag("key_pi").performClick()
        composeRule.onNodeWithTag("sci_key_div").performClick()
        composeRule.onNodeWithTag("sci_key_2").performClick()
        composeRule.onNodeWithTag("key_parens").performTouchInput { longClick() }
        composeRule.onNodeWithTag("sci_key_eq").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("1")

        // Tap "Basic" segmented tab to return
        composeRule.onNodeWithTag("calc_mode_segment_0", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()

        // Swipe right opens Scientific mode, and swiping left in Scientific mode returns to Basic
        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_to_basic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("calc_mode_segment_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()
    }

    @Test
    fun navigationTabs_andCleanedUpSettings_work() {
        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("converter_theme_toggle_button").assertDoesNotExist()
        composeRule.onNodeWithTag("unit_to_output", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("3.28084")

        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_dark_mode_switch", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("setting_currency_rates_row", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("setting_auto_refresh_row", useUnmergedTree = true).assertDoesNotExist()

        composeRule.onNodeWithTag("setting_theme_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_option_Light").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_theme_row").assertIsDisplayed()
    }

    @Test
    fun liveEvaluation_trailingOperator9x9x_andCopyButtonVisibilityAndNoSnackbar_work() {
        ensureBasicMode()
        // Copy button stays hidden until user enters input or calculates
        composeRule.onNodeWithTag("copy_result_button", useUnmergedTree = true).assertDoesNotExist()

        composeRule.onNodeWithTag("key_9").performClick()
        composeRule.onNodeWithTag("key_mul").performClick()
        composeRule.onNodeWithTag("key_9").performClick()
        composeRule.waitForIdle()

        // Shows live result without clicking '='
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("81")
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("9 × 9")

        // Entering trailing × (9×9×) remains error-free and shows 81
        composeRule.onNodeWithTag("key_mul").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("81")
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("9 × 9 ×")

        // Pressing '=' on 9×9× also produces 81 without error
        composeRule.onNodeWithTag("key_eq").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("81")

        // Copy button is shown, copies "81" to clipboard, and does not show app snackbar
        composeRule.onNodeWithTag("copy_result_button", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_snackbar", useUnmergedTree = true).assertDoesNotExist()
        val cm = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        assertEquals("81", cm.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun currencyConverter_allCountriesPicker_works() {
        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("converter_segment_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("currency_refresh_button", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("currency_to_picker", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // Filter to Africa region and scroll LazyColumn to pick NGN (Nigeria)
        composeRule.onNodeWithTag("currency_region_AFRICA").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("currency_picker_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("currency_option_NGN"))
        composeRule.onNodeWithTag("currency_option_NGN", useUnmergedTree = true)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("currency_to_output", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun longDigits_displayFullValueWithoutEllipsis_andScrolls() {
        ensureBasicMode()
        val digits = "1234567890123456"
        for (ch in digits) {
            composeRule.onNodeWithTag("key_$ch").performClick()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("1,234,567,890,123,456")
            .assertIsDisplayed()
    }

    @Test
    fun historyInsideSettings_opensAndNavigatesBack() {
        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("setting_open_history_row", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("setting_open_history_row", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun advancedTab_requestsLandscape_andExecutesComplexOpsAndMemory() {
        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_advanced").performClick()
        composeRule.waitForIdle()

        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            composeRule.activity.requestedOrientation
        )

        // 10 nCr 3 = 120
        composeRule.onNodeWithTag("adv_key_1").performClick()
        composeRule.onNodeWithTag("adv_key_0").performClick()
        composeRule.onNodeWithTag("adv_key_ncr_npr").performClick()
        composeRule.onNodeWithTag("adv_key_3").performClick()
        composeRule.onNodeWithTag("adv_key_eq").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adv_display_text", useUnmergedTree = true)
            .assertTextEquals("120")

        // Store 120 in memory (m+), clear, then recall (mr)
        composeRule.onNodeWithTag("adv_key_mplus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adv_memory_indicator", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("adv_key_c").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adv_key_mr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adv_display_text", useUnmergedTree = true)
            .assertTextEquals("120")

        // Switch to 2nd functions: sin⁻¹(0.5) = 30
        composeRule.onNodeWithTag("adv_key_c").performTouchInput { longClick() }
        composeRule.onNodeWithTag("adv_key_2nd").performClick()
        composeRule.onNodeWithTag("adv_key_sin_asin").performClick()
        composeRule.onNodeWithTag("adv_key_0").performClick()
        composeRule.onNodeWithTag("adv_key_dot").performClick()
        composeRule.onNodeWithTag("adv_key_5").performClick()
        composeRule.onNodeWithTag("adv_key_eq").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adv_display_text", useUnmergedTree = true)
            .assertTextEquals("30")

        // Switching back to Calculator restores orientation
        composeRule.onNodeWithTag("tab_calculator").performClick()
        composeRule.waitForIdle()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            composeRule.activity.requestedOrientation
        )
    }

    @Test
    fun converterShowsSevenEquivalenceRows_andSwipeUpTogglesTheme() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        ensureBasicMode()

        // Top bar theme icon is removed
        composeRule.onNodeWithTag("theme_toggle_button").assertDoesNotExist()

        // Swipe up on Calculator toggles Light -> Dark
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.DARK }
        }

        // Navigate to Converter tab and check expanded equivalence rows (6-7 visible, all scrollable)
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equiv_row_5", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("equiv_row_8", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Swipe up across the center of Unit Converter does NOT change theme (stays DARK)
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY * 0.85f, endY = centerY * 0.25f)
        }
        composeRule.waitForIdle()
        assertEquals(
            AppThemeMode.DARK,
            runBlocking { app.container.settingsStore.settings.first().theme }
        )

        // Swipe up in Scientific mode cycles Dark -> Optical Rain Glass (3rd theme)
        composeRule.onNodeWithTag("tab_calculator").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.OPTICAL_RAIN_GLASS }
        }
        composeRule.onNodeWithTag("optical_rain_glass_backdrop").assertExists()

        // Swipe up in Advanced mode cycles Optical Rain Glass -> Soft Neumorphic (4th theme)
        composeRule.onNodeWithTag("tab_advanced").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.SOFT_NEUMORPHIC }
        }

        // Swipe up again in Advanced mode cycles Soft Neumorphic -> Soft Off-White
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.SOFT_OFF_WHITE }
        }

        // Navigate to Settings: swiping up while scrolling Settings does NOT change theme
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_scroll_column").performTouchInput {
            swipeUp(startY = centerY * 0.85f, endY = centerY * 0.25f)
        }
        composeRule.waitForIdle()
        assertEquals(
            AppThemeMode.SOFT_OFF_WHITE,
            runBlocking { app.container.settingsStore.settings.first().theme }
        )

        // Scroll Settings all the way to the lowermost position, then swipe up to cycle remaining themes
        composeRule.onNodeWithTag("reset_settings_button").performScrollTo()
        composeRule.onNodeWithTag("settings_scroll_column").performTouchInput {
            swipeUp(startY = bottom * 0.8f, endY = top)
        }
        composeRule.waitForIdle()

        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.CREAMY_OAT_MILK }
        }
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.WARM_SEPIA }
        }
        composeRule.onRoot().performTouchInput {
            swipeUp(startY = centerY, endY = centerY * 0.4f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.LIGHT }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h460dp")
    fun minifiedWindow_displaysFullDigitsAboveKeypadWithoutClipping() {
        ensureBasicMode()
        composeRule.onNodeWithTag("key_9").performClick()
        composeRule.onNodeWithTag("key_9").performClick()
        composeRule.onNodeWithTag("key_9").performClick()
        composeRule.waitForIdle()

        val displayNode = composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
        displayNode.assertIsDisplayed().assertTextEquals("999")
        val displayBounds = displayNode.getUnclippedBoundsInRoot()
        val keyCBounds = composeRule.onNodeWithTag("key_c").getUnclippedBoundsInRoot()
        assertTrue(
            "Display bottom (${displayBounds.bottom}) must stay above keypad top (${keyCBounds.top})",
            displayBounds.bottom <= keyCBounds.top
        )
    }

    @Test
    fun keypadDeleteOneByOne_blueCClearsAll_andNoPlusMinusButton() {
        ensureBasicMode()

        // +/- button is removed and replaced with delete button
        composeRule.onNodeWithTag("key_plus_minus").assertDoesNotExist()
        composeRule.onNodeWithTag("key_backspace").assertIsDisplayed()

        // Enter 12 + 34, delete one by one: 34 -> 3 -> + -> 12
        composeRule.onNodeWithTag("key_1").performClick()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_add").performClick()
        composeRule.onNodeWithTag("key_3").performClick()
        composeRule.onNodeWithTag("key_4").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("key_backspace").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("12 + 3")

        composeRule.onNodeWithTag("key_backspace").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertTextEquals("12 +")

        // Single tap on 'C' deletes all at once
        composeRule.onNodeWithTag("key_c").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("0")
        composeRule.onNodeWithTag("calculator_expression_text", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun copyIconTokens_areLightBlueInLightAndDarkThemes() {
        assertEquals(Color(0xFF4BA8FF), LightCalcColors.copyButtonIcon)
        assertEquals(Color(0xFF6EC0FF), DarkCalcColors.copyButtonIcon)
    }

    @Test
    fun shakeDetector_ignoresSlowTiltAndSingleBump_triggersOnTwoPeaks() {
        var shakes = 0
        val detector = ShakeDetector(onShake = { shakes++ })

        // Slow orientation rotation (~1g total): no shake
        detector.onAcceleration(0f, 9.81f, 0f, 100L)
        detector.onAcceleration(9.81f, 0f, 0f, 300L)
        detector.onAcceleration(0f, 0f, 9.81f, 500L)
        assertEquals(0, shakes)

        // Two shake peaks >= 2g separated by >100ms within 750ms window -> triggers once
        detector.onAcceleration(22f, 0f, 0f, 1000L)
        assertEquals(0, shakes)
        detector.onAcceleration(-22f, 0f, 0f, 1180L)
        assertEquals(1, shakes)
    }

    @Test
    fun advancedMode_shakeLaunchesBasicCalculatorAndRestoresPortrait() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val shadowSm = Shadows.shadowOf(sensorManager)
        val accelSensor = ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER)
        shadowSm.addSensor(accelSensor)

        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_advanced").performClick()
        composeRule.waitForIdle()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            composeRule.activity.requestedOrientation
        )

        val event1 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_000_000_000L)
            .setValues(floatArrayOf(24f, 0f, 0f))
            .build()
        val event2 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_200_000_000L)
            .setValues(floatArrayOf(-24f, 0f, 0f))
            .build()

        composeRule.runOnUiThread {
            shadowSm.sendSensorEventToListeners(event1)
            shadowSm.sendSensorEventToListeners(event2)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("key_c").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            composeRule.activity.requestedOrientation
        )
    }

    @Test
    fun advancedMode_swipeLaunchesBasicCalculatorAndRestoresPortrait() {
        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_advanced").performClick()
        composeRule.waitForIdle()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            composeRule.activity.requestedOrientation
        )

        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("key_c").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            composeRule.activity.requestedOrientation
        )
    }

    @Test
    fun newThemes_resolveOpaquePopupPalettes() {
        assertEquals(OpticalRainGlassPopupCalcColors, OpticalRainGlassCalcColors.asPopup())
        assertEquals(SoftNeumorphicPopupCalcColors, SoftNeumorphicCalcColors.asPopup())
        assertEquals(SoftOffWhitePopupCalcColors, SoftOffWhiteCalcColors.asPopup())
        assertEquals(CreamyOatMilkPopupCalcColors, CreamyOatMilkCalcColors.asPopup())
        assertEquals(WarmSepiaPopupCalcColors, WarmSepiaCalcColors.asPopup())
    }

    @Test
    fun liftToPortraitDetector_ignoresInitialUpright_triggersWhenLiftedFromLandscape() {
        var lifts = 0
        val detector = LiftToPortraitDetector(onLiftToPortrait = { lifts++ })

        // Already upright before settling into landscape -> no false trigger
        detector.onAcceleration(0f, 9.6f, 1.5f, 100L)
        detector.onAcceleration(0f, 9.5f, 1.5f, 300L)
        assertEquals(0, lifts)

        // User holds phone in landscape/tilted posture
        detector.onAcceleration(9.4f, 1.0f, 2.5f, 500L)
        detector.onAcceleration(9.2f, 1.2f, 2.6f, 650L)
        assertEquals(0, lifts)

        // User lifts top of phone up toward upright portrait keeping base in hand
        detector.onAcceleration(1.2f, 8.8f, 3.8f, 820L)
        detector.onAcceleration(0.5f, 9.3f, 2.5f, 960L)
        assertEquals(1, lifts)
    }

    @Test
    fun advancedMode_liftUpToPortraitLaunchesBasicCalculator() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val shadowSm = Shadows.shadowOf(sensorManager)
        val accelSensor = ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER)
        shadowSm.addSensor(accelSensor)

        dismissGestureGuideIfPresent()
        composeRule.onNodeWithTag("tab_advanced").performClick()
        composeRule.waitForIdle()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            composeRule.activity.requestedOrientation
        )

        val landscape1 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_000_000_000L)
            .setValues(floatArrayOf(9.4f, 0.8f, 2.4f))
            .build()
        val landscape2 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_160_000_000L)
            .setValues(floatArrayOf(9.3f, 1.0f, 2.5f))
            .build()
        val lift1 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_340_000_000L)
            .setValues(floatArrayOf(0.8f, 9.0f, 3.6f))
            .build()
        val lift2 = SensorEventBuilder.newBuilder()
            .setSensor(accelSensor)
            .setTimestamp(1_500_000_000L)
            .setValues(floatArrayOf(0.4f, 9.4f, 2.4f))
            .build()

        composeRule.runOnUiThread {
            shadowSm.sendSensorEventToListeners(landscape1)
            shadowSm.sendSensorEventToListeners(landscape2)
            shadowSm.sendSensorEventToListeners(lift1)
            shadowSm.sendSensorEventToListeners(lift2)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("key_c").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()
        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            composeRule.activity.requestedOrientation
        )
    }

    @Test
    fun defaultTheme_isLight_andSwipesDarkThenOpticalRainGlass() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        val initialTheme = runBlocking { app.container.settingsStore.settings.first().theme }
        assertEquals(AppThemeMode.LIGHT, initialTheme)

        ensureBasicMode()
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.DARK }
        }
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking { app.container.settingsStore.settings.first().theme == AppThemeMode.OPTICAL_RAIN_GLASS }
        }
        composeRule.onNodeWithTag("optical_rain_glass_backdrop").assertExists()
    }

    @Test
    fun minifyButton_isRemovedFromCalculator() {
        ensureBasicMode()
        composeRule.onNodeWithTag("minify_calculator_button").assertDoesNotExist()
    }

    @Test
    fun swipeDownOnBasicAndScientific_opensHistory_andSwipeDownReturns_whileConverterDoesNot() {
        ensureBasicMode()

        // Swipe down in Basic mode opens History
        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("history_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_back_button").assertIsDisplayed()

        // Swipe down again on History returns to Calculator
        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("key_c").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_c").assertIsDisplayed()

        // Switch to Scientific mode and verify swipe down also opens History and swipe down returns
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_to_basic_button").assertIsDisplayed()

        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("history_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_back_button").assertIsDisplayed()

        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("back_to_basic_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Converter and verify swipe down does NOT open History
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_back_button").assertDoesNotExist()
    }

    @Test
    fun historyClear_isolatesCalculationsAndConversions_untilAllIsSelected() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking {
            app.container.historyRepository.saveCalculation(
                expression = "8 × 7",
                result = "56",
                displayResult = "56",
                angleMode = "DEG"
            )
            app.container.historyRepository.saveConversion(
                expression = "2 m → ft",
                result = "6.56168",
                displayResult = "6.56168"
            )
        }

        ensureBasicMode()
        composeRule.onRoot().performTouchInput {
            swipeDown(startY = centerY * 0.35f, endY = centerY * 0.85f)
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("history_filter_1", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Select Calculations filter (index 1) and clear
        composeRule.onNodeWithTag("history_filter_1", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("clear_history_bottom_button", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_top_clear_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_confirm_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking {
                app.container.historyRepository.observeHistory(HistoryType.CALCULATION).first().isEmpty()
            }
        }
        // Conversion entry must remain untouched
        val remainingAfterCalcClear = runBlocking {
            app.container.historyRepository.observeHistory(null).first()
        }
        assertEquals(1, remainingAfterCalcClear.size)
        assertEquals(HistoryType.CONVERSION, remainingAfterCalcClear.first().type)

        // Add another calculation, switch to Conversions filter (index 2) and clear Conversions
        runBlocking {
            app.container.historyRepository.saveCalculation(
                expression = "9 + 1",
                result = "10",
                displayResult = "10",
                angleMode = "DEG"
            )
        }
        composeRule.onNodeWithTag("history_filter_2", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("clear_history_bottom_button", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_top_clear_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_confirm_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking {
                app.container.historyRepository.observeHistory(HistoryType.CONVERSION).first().isEmpty()
            }
        }
        // Calculation entry must remain untouched
        val remainingAfterConvClear = runBlocking {
            app.container.historyRepository.observeHistory(null).first()
        }
        assertEquals(1, remainingAfterConvClear.size)
        assertEquals(HistoryType.CALCULATION, remainingAfterConvClear.first().type)

        // Add another conversion, switch to All filter (index 0), and clear both
        runBlocking {
            app.container.historyRepository.saveConversion(
                expression = "5 kg → lb",
                result = "11.0231",
                displayResult = "11.0231"
            )
        }
        composeRule.onNodeWithTag("history_filter_0", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("clear_history_bottom_button", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_top_clear_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_confirm_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runBlocking {
                app.container.historyRepository.observeHistory(null).first().isEmpty()
            }
        }
    }

    @Test
    fun gestureGuide_showsSwipeActionText_withinBounds_andReplaysFromSettings() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking { app.container.settingsStore.setGestureGuideSeen(false) }

        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Showcase stage, swipe explanation text, and 4 step dots are displayed
        composeRule.onNodeWithTag("gesture_demo_stage", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_step_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_step_title", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("Switch Themes")
        composeRule.onNodeWithTag("gesture_step_desc", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_step_dot_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_step_dot_3", useUnmergedTree = true).assertIsDisplayed()

        // Tapping dot 1 reveals Swipe Down explanation
        composeRule.onNodeWithTag("gesture_step_dot_1", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            runCatching {
                composeRule.onNodeWithTag("gesture_step_title", useUnmergedTree = true)
                    .assertTextEquals("Open & Close History")
            }.isSuccess
        }

        // Enter button stays inside root bounds, closes demo, and enters app
        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        val enterNode = composeRule.onNodeWithTag("gesture_guide_dismiss")
        val enterBounds = enterNode.getUnclippedBoundsInRoot()
        assertTrue("Enter left (${enterBounds.left}) must stay inside root", enterBounds.left >= rootBounds.left)
        assertTrue("Enter right (${enterBounds.right}) must stay inside root", enterBounds.right <= rootBounds.right)
        assertTrue("Enter bottom (${enterBounds.bottom}) must stay inside root", enterBounds.bottom <= rootBounds.bottom)

        enterNode.assertIsDisplayed().assertTextEquals("Enter").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }

        // Replay visual demo from Settings anytime
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_gesture_guide_row", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gesture_guide_dismiss", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h460dp")
    fun gestureGuide_compactWindow_keepsEnterAndTextWithinMargins() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking { app.container.settingsStore.setGestureGuideSeen(false) }

        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        val enterBounds = composeRule.onNodeWithTag("gesture_guide_dismiss").getUnclippedBoundsInRoot()
        assertTrue(
            "Enter button (${enterBounds.bottom}) must remain inside compact root bottom (${rootBounds.bottom})",
            enterBounds.bottom <= rootBounds.bottom
        )
        assertTrue(
            "Enter button left/right must remain inside compact root margins",
            enterBounds.left >= rootBounds.left && enterBounds.right <= rootBounds.right
        )
        composeRule.onNodeWithTag("gesture_step_title", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_guide_dismiss").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp")
    fun gestureGuide_landscapeWindow_keepsEnterWithinMargins() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        runBlocking { app.container.settingsStore.setGestureGuideSeen(false) }

        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("gesture_guide_dialog", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        val enterBounds = composeRule.onNodeWithTag("gesture_guide_dismiss").getUnclippedBoundsInRoot()
        assertTrue(
            "Enter button (${enterBounds.bottom}) must remain inside landscape bottom (${rootBounds.bottom})",
            enterBounds.bottom <= rootBounds.bottom && enterBounds.right <= rootBounds.right
        )
        composeRule.onNodeWithTag("gesture_step_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("gesture_guide_dismiss").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun largePowerAndLiveError_neverShowsOperandAsAnswer() {
        ensureBasicMode()
        // Division by zero live preview must show "—", never "0"
        composeRule.onNodeWithTag("key_7").performClick()
        composeRule.onNodeWithTag("key_div").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("—")

        // Switch to Scientific mode and compute 4^444 and 4^4444
        composeRule.onNodeWithTag("key_c").performClick()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.onNodeWithTag("key_pow").performClick()
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("2.06365051225e+267")

        // Adding another '4' -> 4^4444 computes cleanly (~e+2675), never showing "4,444"
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("3.58592714232e+2675")

        // Adding two more '4's -> 4^444444 overflows -> shows "Overflow", never "444,444"
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.onNodeWithTag("sci_key_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_text", useUnmergedTree = true)
            .assertTextEquals("Overflow")
    }
}
