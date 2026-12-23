package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.LocaleHelper
import com.example.core.platform.DeviceMonitorDataSource
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovanexRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `xiaomi style home renders orb and feature grid without menu bars or header noti history`() {
        composeRule.waitForIdle()

        // Home header must NOT have Notification or Scan History buttons
        composeRule.onNodeWithTag("dashboard_alert_button").assertDoesNotExist()
        composeRule.onNodeWithTag("dashboard_history_button").assertDoesNotExist()

        // Bottom/Rail menu bars must NOT exist
        composeRule.onNodeWithTag("nav_home").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_cleaner").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_apps").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_tools").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_settings").assertDoesNotExist()

        val list = composeRule.onNodeWithTag("dashboard_list")

        // Hero Orb & 2-column Xiaomi feature cards are displayed
        list.performScrollToNode(hasTestTag("smart_scan_orb_button"))
        composeRule.onNodeWithTag("smart_scan_orb_button").assertIsDisplayed()

        list.performScrollToNode(hasTestTag("dashboard_storage_card"))
        composeRule.onNodeWithTag("dashboard_storage_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_security_card").assertIsDisplayed()

        list.performScrollToNode(hasTestTag("dashboard_battery_card"))
        composeRule.onNodeWithTag("dashboard_battery_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_ram_card").assertIsDisplayed()

        list.performScrollToNode(hasTestTag("dashboard_apps_card"))
        composeRule.onNodeWithTag("dashboard_apps_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_deep_clean_card").assertIsDisplayed()

        // Common & Popular features preserve full toolkit access
        list.performScrollToNode(hasTestTag("common_features_card"))
        composeRule.onNodeWithTag("common_features_card").assertIsDisplayed()
        composeRule.onNodeWithTag("common_smart_scan").assertIsDisplayed()

        list.performScrollToNode(hasTestTag("popular_features_card"))
        composeRule.onNodeWithTag("popular_features_card").assertIsDisplayed()
        composeRule.onNodeWithTag("common_history").assertDoesNotExist()

        // Scroll back to header and open Settings via gear icon
        list.performScrollToNode(hasTestTag("dashboard_settings_button"))
        composeRule.onNodeWithTag("dashboard_settings_button").performClick()
        composeRule.waitForIdle()

        // Main Settings shows category links (General, Feature settings) and NO History link
        composeRule.onNodeWithTag("settings_general_link").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_features_link").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_permissions_link").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_about_link").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_history_link").assertDoesNotExist()

        // Drill into General settings
        composeRule.onNodeWithTag("settings_general_link").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_dark_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_my_chip").assertIsDisplayed()

        // Back to Settings, then back to Home
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_scan_orb_button").assertIsDisplayed()
    }

    @Test
    fun `burmese locale resolves Myanmar Unicode strings cleanly`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val myContext = LocaleHelper.localizedContext(base, "my")
        val optimiseMy = myContext.getString(R.string.home_optimise)
        val commonMy = myContext.getString(R.string.home_common_features)
        assertTrue(base.getString(R.string.app_name) == "Security")
        assertTrue(myContext.getString(R.string.app_name) == "Security")
        assertTrue(optimiseMy.isNotBlank())
        assertTrue(commonMy.isNotBlank())
        assertTrue(optimiseMy != "Optimise")
    }

    @Test
    fun `device monitor returns non-crashing device specs and storage info`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val monitor = DeviceMonitorDataSource(context)
        assertTrue(monitor.getDeviceDisplayName().isNotBlank())
        val ram = monitor.getRamOverview()
        assertTrue(ram.totalBytes >= 0L)
    }
}
