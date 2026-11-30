package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalorieFitUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `splash advances to onboarding and completes calculator flow to home dashboard`() {
        // Wait for Splash screen auto-navigation to Onboarding
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("onboarding_skip_button")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Step through Onboarding (3 pages) or click Continue until Get Started -> Personal Details
        composeRule.onNodeWithText("Know Your Calories").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_hero_image_0").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeRule.waitForIdle()

        // Personal Details screen
        composeRule.onNodeWithText("Your Details").assertIsDisplayed()
        composeRule.onNodeWithTag("input_age").performTextClearance()
        composeRule.onNodeWithTag("input_age").performTextInput("28")
        composeRule.onNodeWithTag("personal_details_next_button").performClick()
        composeRule.waitForIdle()

        // Goal Selection screen
        composeRule.onNodeWithText("Your Goal").assertIsDisplayed()
        composeRule.onNodeWithTag("goal_card_lose").performClick()
        composeRule.onNodeWithTag("goal_next_button").performClick()
        composeRule.waitForIdle()

        // Activity Level screen
        composeRule.onNodeWithText("Activity Level").assertIsDisplayed()
        composeRule.onNodeWithTag("activity_card_moderately_active").performClick()
        composeRule.onNodeWithTag("activity_calculate_button").performClick()
        composeRule.waitForIdle()

        // Calculation Results screen
        composeRule.onNodeWithText("Your Results").assertIsDisplayed()
        composeRule.onNodeWithTag("result_calorie_target").assertIsDisplayed()
        composeRule.onNodeWithTag("results_who_analysis_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("results_save_goal_button").performClick()
        composeRule.waitForIdle()

        // Home Dashboard
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_meals")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("CalorieFit").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_steps_card"))
        composeRule.onNodeWithTag("home_steps_card").assertIsDisplayed()

        // Navigate to Meals & Progress & Settings
        composeRule.onNodeWithTag("nav_meals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("meals_voice_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_add_food_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_export_csv_button").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_weight").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_who_bmi_card").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_calories").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_steps").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_steps").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_who_activity_card").assertIsDisplayed()

        // Open separate Daily Summary page from Progress
        composeRule.onNodeWithTag("progress_daily_summary_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_summary_net_card").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_mj_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_who_balance_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_step_goal").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_background_steps_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_csv").performScrollTo().assertIsDisplayed()
    }
}
