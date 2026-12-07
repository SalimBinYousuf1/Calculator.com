package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.AppThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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

    private fun ensureBasicMode() {
        composeRule.waitForIdle()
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
    fun scientificMode_sinPiOver2InRad_displays1() {
        ensureBasicMode()
        composeRule.onNodeWithTag("scientific_toggle_button").performClick()
        composeRule.waitForIdle()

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
    }

    @Test
    fun navigationTabs_andSettingsDarkModeRule_work() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unit_to_output", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("3.28084")

        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        // When Theme is System (default), Dark Mode switch is visible
        composeRule.onNodeWithTag("setting_dark_mode_switch", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("setting_theme_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_option_Light").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("setting_dark_mode_switch", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("setting_dark_mode_switch", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun liveEvaluation_trailingOperator9x9x_andCopyButton_work() {
        ensureBasicMode()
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

        // Copy button at result copies "81" to clipboard
        composeRule.onNodeWithTag("copy_result_button", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        val cm = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        assertEquals("81", cm.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun currencyConverter_allCountriesPicker_works() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("converter_segment_1").performClick()
        composeRule.waitForIdle()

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
        composeRule.waitForIdle()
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
        composeRule.waitForIdle()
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
    fun converterShowsAllEquivalenceRows_andThemeToggleSwitchesDarkAndLight() {
        val app = ApplicationProvider.getApplicationContext<CalculatorApp>()
        ensureBasicMode()

        // Top-right theme toggle on main Calculator screen switches Light -> Dark -> Light
        composeRule.onNodeWithTag("theme_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasContentDescription("Switch to light theme"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Switch to light theme").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasContentDescription("Switch to dark theme"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Converter tab and check expanded equivalence rows (more than 4)
        composeRule.onNodeWithTag("tab_converter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equiv_row_8", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Top-right theme toggle on Converter screen switches Light -> Dark
        composeRule.onNodeWithTag("converter_theme_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasContentDescription("Switch to light theme"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(AppThemeMode.DARK, runBlocking { app.container.settingsStore.settings.first().theme })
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
            .assertTextEquals("")
    }
}
