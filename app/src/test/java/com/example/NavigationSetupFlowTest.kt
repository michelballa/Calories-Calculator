package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.domain.model.ActivityLevel
import com.example.domain.model.Sex
import com.example.domain.model.WeightGoal
import com.example.sensors.StepCounterManager
import com.example.ui.navigation.CalorieFitNavGraph
import com.example.ui.navigation.CalorieFitRoute
import com.example.ui.navigation.Routes
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalorieFitViewModel
import com.example.ui.viewmodel.SetupStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavigationSetupFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `type safe CalorieFitRoute maps widget deep links accurately`() {
        assertEquals(CalorieFitRoute.Welcome, CalorieFitRoute.fromDeepLinkString(Routes.WELCOME))
        assertEquals(CalorieFitRoute.Welcome, CalorieFitRoute.fromDeepLinkString(Routes.ONBOARDING))
        assertEquals(CalorieFitRoute.PersonalDetails, CalorieFitRoute.fromDeepLinkString(Routes.PERSONAL_DETAILS))
        assertEquals(CalorieFitRoute.GoalSelection, CalorieFitRoute.fromDeepLinkString(Routes.GOAL_SELECTION))
        assertEquals(CalorieFitRoute.ActivityLevel, CalorieFitRoute.fromDeepLinkString(Routes.ACTIVITY_LEVEL))
        assertEquals(CalorieFitRoute.Home, CalorieFitRoute.fromDeepLinkString(Routes.HOME))
        assertEquals(CalorieFitRoute.Diary, CalorieFitRoute.fromDeepLinkString(Routes.DIARY))
        assertEquals(CalorieFitRoute.DailySummary, CalorieFitRoute.fromDeepLinkString(Routes.DAILY_SUMMARY))
    }

    @Test
    fun `navigation setup flow retains shared ViewModel progress across Welcome Personal Details Goal and Activity`() {
        val testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        val database = Room.inMemoryDatabaseBuilder(context, CalorieFitDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val viewModel = CalorieFitViewModel(
            repository = CalorieFitRepository(
                foodEntryDao = database.foodEntryDao(),
                weightEntryDao = database.weightEntryDao(),
                stepsDao = database.stepsDao(),
                preferencesRepository = UserPreferencesRepository(context),
                foodCatalogDao = database.foodCatalogDao(),
                userProfileDao = database.userProfileDao()
            )
        )
        val stepCounterManager = StepCounterManager(context)

        try {
            composeRule.setContent {
                CalorieFitTheme {
                    CalorieFitNavGraph(
                        viewModel = viewModel,
                        stepCounterManager = stepCounterManager,
                        startDestination = CalorieFitRoute.Welcome
                    )
                }
            }
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // 1. Welcome screen (3 pager pages -> Get Started)
            composeRule.onNodeWithTag("welcome_title").assertIsDisplayed()
            composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // 2. Personal Details screen - test validation gating & state retention
            composeRule.onNodeWithText("Your Details").assertIsDisplayed()
            assertEquals(SetupStep.PERSONAL_DETAILS, viewModel.setupProgress.value.currentStep)

            composeRule.onNodeWithTag("sex_toggle_female").performClick()
            composeRule.onNodeWithTag("input_age").performTextClearance()
            composeRule.onNodeWithTag("input_age").performTextInput("15")
            composeRule.onNodeWithTag("personal_details_next_button").performClick()
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // Must stay on Personal Details and show validation error for age < 18
            composeRule.onNodeWithText("Your Details").assertIsDisplayed()
            assertFalse(viewModel.setupProgress.value.isPersonalDetailsCompleted)

            composeRule.onNodeWithTag("input_age").performTextClearance()
            composeRule.onNodeWithTag("input_age").performTextInput("29")
            composeRule.onNodeWithTag("personal_details_next_button").performClick()
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // 3. Goal Selection screen - verify shared ViewModel progress persisted
            composeRule.onNodeWithText("Your Goal").assertIsDisplayed()
            assertTrue(viewModel.setupProgress.value.isPersonalDetailsCompleted)
            assertEquals(Sex.FEMALE, viewModel.calculatorDraft.value.sex)
            assertEquals("29", viewModel.calculatorDraft.value.ageText)

            composeRule.onNodeWithTag("goal_card_gain").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("input_target_weight").performScrollTo()
            composeRule.onNodeWithTag("input_target_weight").performTextClearance()
            composeRule.onNodeWithTag("input_target_weight").performTextInput("75")
            composeRule.onNodeWithTag("goal_next_button").performClick()
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // 4. Activity Level screen - verify live calorie preview & shared progress
            composeRule.onNodeWithText("Activity Level").assertIsDisplayed()
            assertTrue(viewModel.setupProgress.value.isGoalSelectionCompleted)
            assertEquals(WeightGoal.GAIN, viewModel.calculatorDraft.value.weightGoal)
            assertEquals("75", viewModel.calculatorDraft.value.targetWeightText)
            assertNotNull(viewModel.setupProgress.value.liveEstimatedCalories)
            composeRule.onNodeWithTag("activity_live_calorie_preview").assertIsDisplayed()

            composeRule.onNodeWithTag("activity_card_very_active").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(ActivityLevel.VERY_ACTIVE, viewModel.calculatorDraft.value.activityLevel)

            composeRule.onNodeWithTag("activity_calculate_button").performClick()
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.waitForIdle()

            // 5. Results screen reached & calculationResult stored in shared ViewModel
            composeRule.onNodeWithText("Your Results").assertIsDisplayed()
            assertTrue(viewModel.setupProgress.value.isActivityLevelCompleted)
            assertNotNull(viewModel.calculatorDraft.value.calculationResult)
        } finally {
            testDispatcher.scheduler.advanceUntilIdle()
            database.close()
            Dispatchers.resetMain()
        }
    }
}
