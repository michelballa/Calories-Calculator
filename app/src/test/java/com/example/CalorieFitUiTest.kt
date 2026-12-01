package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
        composeRule.onNodeWithTag("onboarding_moving_orbs").assertIsDisplayed()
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
        composeRule.onNodeWithTag("personal_who_bmi_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("personal_details_next_button").performClick()
        composeRule.waitForIdle()

        // Goal Selection screen
        composeRule.onNodeWithText("Your Goal").assertIsDisplayed()
        composeRule.onNodeWithTag("goal_who_recommendation_card").assertIsDisplayed()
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
        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_moving_orbs_canvas"))
        composeRule.onNodeWithTag("home_moving_orbs_canvas").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_steps_card"))
        composeRule.onNodeWithTag("home_steps_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_steps_circular_progress").assertIsDisplayed()
        composeRule.onNodeWithTag("steps_moving_runner_track").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_steps_count").assertIsDisplayed()

        // Navigate to Meals & verify WHO macro gap recommendations + automatic calorie calculation
        composeRule.onNodeWithTag("nav_meals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diary_lazy_column")
            .performScrollToNode(hasTestTag("diary_who_recommendations_card"))
        composeRule.onNodeWithTag("diary_who_recommendations_card").assertIsDisplayed()
        composeRule.onNodeWithTag("who_rec_gaps_row").assertIsDisplayed()
        composeRule.onNodeWithTag("who_rec_focus_high_protein").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diary_lazy_column")
            .performScrollToNode(hasTestTag("meals_voice_hero_card"))
        composeRule.onNodeWithTag("who_rec_carousel").assertIsDisplayed()
        composeRule.onNodeWithTag("meals_voice_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_add_food_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_add_food_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_name_input").performScrollTo().performTextInput("2 boiled eggs")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_calories_input").performScrollTo().assertTextContains("155")
        composeRule.onNodeWithTag("food_auto_estimate_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("food_save_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("diary_lazy_column").performScrollToNode(hasText("2 boiled eggs"))
        composeRule.onNodeWithText("2 boiled eggs").assertIsDisplayed()

        // Search and select food from offline Room food catalog with portion scaling
        composeRule.onNodeWithTag("diary_add_food_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_catalog_search_input").performScrollTo().performTextInput("banana")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("food_catalog_item_banana").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("food_catalog_item_banana").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_selected_catalog_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("food_portion_mult_2x").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_calories_input").performScrollTo().assertTextContains("210")
        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("food_save_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("diary_lazy_column").performScrollToNode(hasText("Banana"))
        composeRule.onNodeWithText("Banana").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_export_csv_button").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_weight").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_who_bmi_card").assertIsDisplayed()

        // Open dedicated WHO BMI Calculator module from Progress Weight tab
        composeRule.onNodeWithTag("progress_who_bmi_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bmi_input_card").assertIsDisplayed()
        composeRule.onNodeWithTag("bmi_input_weight").performTextClearance()
        composeRule.onNodeWithTag("bmi_input_weight").performTextInput("92")
        composeRule.onNodeWithTag("bmi_calculate_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bmi_lazy_column").performScrollToNode(hasTestTag("bmi_result_card"))
        composeRule.onNodeWithTag("bmi_result_card").assertIsDisplayed()
        composeRule.onNodeWithTag("bmi_status_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("bmi_lazy_column").performScrollToNode(hasTestTag("bmi_recommendations_card"))
        composeRule.onNodeWithTag("bmi_recommendations_card").assertIsDisplayed()
        composeRule.onNodeWithTag("bmi_lazy_column").performScrollToNode(hasTestTag("bmi_reference_card"))
        composeRule.onNodeWithTag("bmi_reference_card").assertIsDisplayed()
        composeRule.onNodeWithTag("bmi_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("progress_tab_calories").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_steps").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_tab_steps").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_steps_circular_progress").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_who_activity_card").assertIsDisplayed()

        // Open separate Daily Summary page from Progress
        composeRule.onNodeWithTag("progress_daily_summary_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_summary_net_card").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_mj_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_who_balance_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("daily_summary_lazy_column")
            .performScrollToNode(hasTestTag("daily_summary_steps_circle"))
        composeRule.onNodeWithTag("daily_summary_steps_circle").assertIsDisplayed()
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
        composeRule.onNodeWithTag("settings_bmi_calculator").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_step_goal").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_background_steps_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_pin_widget").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_csv").performScrollTo().assertIsDisplayed()
    }
}
