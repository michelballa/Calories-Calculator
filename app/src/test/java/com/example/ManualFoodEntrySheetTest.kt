package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FoodEntryEntity
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MealType
import com.example.domain.model.StepBurnResult
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.sensors.StepCounterManager
import com.example.ui.components.ManualFoodEntrySheet
import com.example.ui.screens.FoodDiaryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.theme.CalorieFitTheme
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ManualFoodEntrySheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `entering food name and gram quantity auto-calculates calories and saves`() {
        var savedMealType: MealType? = null
        var savedName: String? = null
        var savedServing: String? = null
        var savedCalories: Int? = null
        var savedProtein: Double? = null

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                ManualFoodEntrySheet(
                    initialMealType = MealType.LUNCH,
                    editingEntry = null,
                    todayConsumedCalories = 450,
                    calorieTarget = 2000,
                    onDismiss = {},
                    onSave = { mealType, name, serving, calories, protein, _, _, _, _ ->
                        savedMealType = mealType
                        savedName = name
                        savedServing = serving
                        savedCalories = calories
                        savedProtein = protein
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_name_input").performTextInput("Chicken breast")
        composeRule.onNodeWithTag("food_quantity_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_quantity_input").performTextInput("200")
        composeRule.onNodeWithTag("food_unit_chip_g").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_serving_preview").performScrollTo().assertTextContains("200 g")
        composeRule.onNodeWithTag("food_calories_input").performScrollTo().assertTextContains("330")

        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MealType.LUNCH, savedMealType)
        assertEquals("Chicken breast", savedName)
        assertEquals("200 g", savedServing)
        assertEquals(330, savedCalories)
        assertEquals(62.0, savedProtein ?: 0.0, 0.2)
    }

    @Test
    fun `manual calorie and macro override with size unit saves exact user values`() {
        var savedName: String? = null
        var savedServing: String? = null
        var savedCalories: Int? = null
        var savedProtein: Double? = null
        var savedCarbs: Double? = null
        var savedFat: Double? = null
        var savedToCatalog = false

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                ManualFoodEntrySheet(
                    initialMealType = MealType.BREAKFAST,
                    editingEntry = null,
                    todayConsumedCalories = 0,
                    calorieTarget = 2100,
                    onDismiss = {},
                    onSave = { _, name, serving, calories, protein, carbs, fat, toCatalog, _ ->
                        savedName = name
                        savedServing = serving
                        savedCalories = calories
                        savedProtein = protein
                        savedCarbs = carbs
                        savedFat = fat
                        savedToCatalog = toCatalog
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_name_input").performTextInput("Homemade Granola")
        composeRule.onNodeWithTag("food_quantity_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_quantity_input").performTextInput("1.5")
        composeRule.onNodeWithTag("food_unit_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_unit_input").performTextInput("large cup")

        composeRule.onNodeWithTag("food_calories_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_calories_input").performTextInput("420")
        composeRule.onNodeWithTag("food_protein_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_protein_input").performTextInput("12")
        composeRule.onNodeWithTag("food_carbs_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_carbs_input").performTextInput("54")
        composeRule.onNodeWithTag("food_fat_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("food_fat_input").performTextInput("16")

        composeRule.onNodeWithTag("food_save_to_catalog_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Homemade Granola", savedName)
        assertEquals("1.5 large cup", savedServing)
        assertEquals(420, savedCalories)
        assertEquals(12.0, savedProtein ?: 0.0, 0.1)
        assertEquals(54.0, savedCarbs ?: 0.0, 0.1)
        assertEquals(16.0, savedFat ?: 0.0, 0.1)
        assertTrue(savedToCatalog)
    }

    @Test
    fun `blank food name displays validation error and blocks save`() {
        var saveCalled = false

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                ManualFoodEntrySheet(
                    initialMealType = MealType.SNACKS,
                    editingEntry = null,
                    todayConsumedCalories = 100,
                    calorieTarget = 2000,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _, _, _ -> saveCalled = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertFalse(saveCalled)
        composeRule.onNodeWithTag("food_validation_error").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `editing existing entry pre-fills name size calories and supports delete`() {
        val existing = FoodEntryEntity(
            id = 42L,
            dateIso = DateUtils.todayIso(),
            mealType = MealType.DINNER,
            name = "Grilled Salmon",
            serving = "150 g",
            calories = 312,
            proteinGrams = 30.6,
            carbsGrams = 0.0,
            fatGrams = 20.1
        )
        var deleted = false

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                ManualFoodEntrySheet(
                    initialMealType = MealType.DINNER,
                    editingEntry = existing,
                    todayConsumedCalories = 312,
                    calorieTarget = 2000,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _, _, _ -> },
                    onDelete = { deleted = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_name_input").assertTextContains("Grilled Salmon")
        composeRule.onNodeWithTag("food_quantity_input").assertTextContains("150")
        composeRule.onNodeWithTag("food_unit_input").assertTextContains("g")
        composeRule.onNodeWithTag("food_calories_input").assertTextContains("312")

        composeRule.onNodeWithTag("food_delete_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(deleted)
    }

    @Test
    fun `HomeDashboardScreen hides camera buttons and opens manual entry sheet`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stepCounterManager = StepCounterManager(context)

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                HomeDashboardScreen(
                    profile = UserProfile(hasCompletedOnboarding = true, savedCalorieTarget = 2000),
                    todayTotals = DailyMacroTotals(),
                    recentFoods = emptyList(),
                    stepBurn = StepBurnResult(5200, 3.9, 2.4, 52.0, 210, 275, WalkingPace.MODERATE),
                    liveCadenceSpm = 0,
                    stepCounterManager = stepCounterManager,
                    onSensorStepsReceived = {},
                    onLiveStepsDetected = {},
                    onLiveCadenceChanged = {},
                    onSetManualSteps = {},
                    onUpdateWalkingPace = {},
                    onOpenSettings = {},
                    onOpenCalculator = {},
                    onQuickSaveFood = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        assertTrue(composeRule.onAllNodesWithTag("home_scan_hero_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_scan_food_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_pick_photo_button").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_add_food_button"))
        composeRule.onNodeWithTag("home_add_food_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("food_quantity_input").assertIsDisplayed()
        composeRule.onNodeWithTag("food_unit_input").assertIsDisplayed()
    }

    @Test
    fun `FoodDiaryScreen hides camera buttons and opens manual entry sheet`() {
        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                FoodDiaryScreen(
                    selectedDateIso = DateUtils.todayIso(),
                    entries = emptyList(),
                    totals = DailyMacroTotals(),
                    calorieTarget = 2000,
                    recentFoods = emptyList(),
                    onBack = {},
                    onPreviousDay = {},
                    onNextDay = {},
                    onJumpToday = {},
                    onSaveFood = { _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteFood = {}
                )
            }
        }
        composeRule.waitForIdle()

        assertTrue(composeRule.onAllNodesWithTag("meals_scan_hero_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("diary_scan_food_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("diary_pick_photo_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("diary_add_food_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("food_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("food_quantity_input").assertIsDisplayed()
        composeRule.onNodeWithTag("food_unit_input").assertIsDisplayed()
    }
}
