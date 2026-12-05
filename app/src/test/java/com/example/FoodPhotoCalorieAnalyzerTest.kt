package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DetectedFoodComponent
import com.example.ai.FoodPhotoAnalysisParser
import com.example.ai.FoodPhotoAnalysisResult
import com.example.ai.FoodPhotoCalorieAnalyzer
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.domain.model.MealType
import com.example.domain.model.ThemeMode
import com.example.ui.components.FoodPhotoScannerSheet
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalorieFitViewModel
import com.example.ui.viewmodel.FoodPhotoAnalysisUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FoodPhotoCalorieAnalyzerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `parseAnalysisJson extracts dish calories macros and itemized breakdown`() {
        val rawJson = """
            {
              "isFoodDetected": true,
              "dishName": "Grilled Salmon & Quinoa Bowl",
              "portionDescription": "1 bowl (~360g)",
              "estimatedCalories": 540,
              "proteinGrams": 38.5,
              "carbsGrams": 46.0,
              "fatGrams": 21.0,
              "confidence": "HIGH",
              "healthNote": "Rich in lean protein and omega-3 fats with balanced complex carbs.",
              "detectedItems": [
                {
                  "name": "Grilled Salmon Fillet",
                  "portion": "150g",
                  "calories": 310,
                  "proteinGrams": 32.0,
                  "carbsGrams": 0.0,
                  "fatGrams": 19.0
                },
                {
                  "name": "Cooked Quinoa & Greens",
                  "portion": "210g",
                  "calories": 230,
                  "proteinGrams": 6.5,
                  "carbsGrams": 46.0,
                  "fatGrams": 2.0
                }
              ]
            }
        """.trimIndent()

        val result = FoodPhotoAnalysisParser.parseAnalysisJson(rawJson, modelUsed = "gemini-4-hydrogen")
        assertTrue(result.isFoodDetected)
        assertEquals("Grilled Salmon & Quinoa Bowl", result.dishName)
        assertEquals("1 bowl (~360g)", result.portionDescription)
        assertEquals(540, result.estimatedCalories)
        assertEquals(38.5, result.proteinGrams, 0.01)
        assertEquals(46.0, result.carbsGrams, 0.01)
        assertEquals(21.0, result.fatGrams, 0.01)
        assertEquals("HIGH", result.confidence)
        assertEquals(2, result.detectedItems.size)
        assertEquals("Grilled Salmon Fillet", result.detectedItems[0].name)
    }

    @Test
    fun `parseAnalysisJson sums item calories when top-level calories is zero and detects non-food`() {
        val summedJson = """
            {
              "isFoodDetected": true,
              "dishName": "Apple & Almonds",
              "portionDescription": "1 snack plate",
              "estimatedCalories": 0,
              "proteinGrams": 0,
              "carbsGrams": 0,
              "fatGrams": 0,
              "confidence": "MEDIUM",
              "healthNote": "Great fiber snack.",
              "detectedItems": [
                {"name": "Apple", "portion": "1 medium", "calories": 95, "proteinGrams": 0.5, "carbsGrams": 25.0, "fatGrams": 0.3},
                {"name": "Almonds", "portion": "20g", "calories": 115, "proteinGrams": 4.2, "carbsGrams": 4.3, "fatGrams": 10.0}
              ]
            }
        """.trimIndent()

        val summed = FoodPhotoAnalysisParser.parseAnalysisJson(summedJson)
        assertTrue(summed.isFoodDetected)
        assertEquals(210, summed.estimatedCalories)
        assertEquals(4.7, summed.proteinGrams, 0.01)

        val nonFoodJson = """
            {
              "isFoodDetected": false,
              "dishName": "Keyboard",
              "portionDescription": "N/A",
              "estimatedCalories": 0,
              "proteinGrams": 0,
              "carbsGrams": 0,
              "fatGrams": 0,
              "confidence": "LOW",
              "healthNote": "No food detected in this picture.",
              "detectedItems": []
            }
        """.trimIndent()
        val nonFood = FoodPhotoAnalysisParser.parseAnalysisJson(nonFoodJson)
        assertFalse(nonFood.isFoodDetected)
    }

    @Test
    fun `scaledBy adjusts calories macros and itemized breakdown proportionally`() {
        val base = sampleResult()
        val half = base.scaledBy(0.5)
        assertEquals(300, half.estimatedCalories)
        assertEquals(20.0, half.proteinGrams, 0.01)
        assertEquals(25.0, half.carbsGrams, 0.01)
        assertEquals(12.0, half.fatGrams, 0.01)
        assertTrue(half.portionDescription.startsWith("0.5x"))
        assertEquals(200, half.detectedItems[0].calories)

        val oneAndHalf = base.scaledBy(1.5)
        assertEquals(900, oneAndHalf.estimatedCalories)
        assertEquals(60.0, oneAndHalf.proteinGrams, 0.01)
    }

    @Test
    fun `isTransientServerMessage retries only transient errors and blocks 403 or 400`() {
        assertTrue(FoodPhotoAnalysisParser.isTransientServerMessage("HTTP 503 Service Unavailable"))
        assertTrue(FoodPhotoAnalysisParser.isTransientServerMessage("429 Resource Exhausted"))
        assertFalse(FoodPhotoAnalysisParser.isTransientServerMessage("403 App Check token missing"))
        assertFalse(FoodPhotoAnalysisParser.isTransientServerMessage("400 Invalid thinkingLevel"))
        assertFalse(FoodPhotoAnalysisParser.isTransientAiFailure(IllegalArgumentException("Bad input")))
    }

    @Test
    fun `viewModel analyzes food photo scales portion and propagates real errors`() {
        val testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, CalorieFitDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val viewModelStore = ViewModelStore()
        try {
            val repository = CalorieFitRepository(
                foodEntryDao = database.foodEntryDao(),
                weightEntryDao = database.weightEntryDao(),
                stepsDao = database.stepsDao(),
                preferencesRepository = UserPreferencesRepository(context),
                foodCatalogDao = database.foodCatalogDao(),
                userProfileDao = database.userProfileDao()
            )
            val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
            var shouldFail = false
            val fakeAnalyzer = object : FoodPhotoCalorieAnalyzer {
                override suspend fun analyzeFoodPhoto(bitmap: Bitmap): FoodPhotoAnalysisResult {
                    if (shouldFail) {
                        throw IllegalStateException("Network connection lost during AI scan")
                    }
                    return sampleResult()
                }
            }

            val factory = CalorieFitViewModel.Factory(
                repository = repository,
                stepTrackingCoordinator = null,
                foodPhotoAnalyzer = fakeAnalyzer
            )
            val viewModel = ViewModelProvider(viewModelStore, factory)[CalorieFitViewModel::class.java]
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(FoodPhotoAnalysisUiState.Idle, viewModel.foodPhotoState.value)

            viewModel.analyzeFoodPhoto(bitmap)
            testDispatcher.scheduler.advanceUntilIdle()

            val successState = viewModel.foodPhotoState.value as FoodPhotoAnalysisUiState.Success
            assertEquals("Chicken Avocado Salad", successState.scaledResult.dishName)
            assertEquals(600, successState.scaledResult.estimatedCalories)

            viewModel.updateAnalyzedPortionMultiplier(0.5)
            val scaledState = viewModel.foodPhotoState.value as FoodPhotoAnalysisUiState.Success
            assertEquals(300, scaledState.scaledResult.estimatedCalories)

            shouldFail = true
            viewModel.analyzeFoodPhoto(bitmap)
            testDispatcher.scheduler.advanceUntilIdle()
            val errorState = viewModel.foodPhotoState.value as FoodPhotoAnalysisUiState.Error
            assertTrue(errorState.message.contains("Network connection lost"))

            viewModel.clearFoodPhotoAnalysis()
            assertEquals(FoodPhotoAnalysisUiState.Idle, viewModel.foodPhotoState.value)
        } finally {
            viewModelStore.clear()
            testDispatcher.scheduler.advanceUntilIdle()
            database.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `FoodPhotoScannerSheet renders AI result calorie care check and logs meal`() {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        var savedName = ""
        var savedCalories = 0
        var savedMeal: MealType? = null

        val successState = FoodPhotoAnalysisUiState.Success(
            previewBitmap = bitmap,
            baseResult = sampleResult(),
            portionMultiplier = 1.0
        )

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.DARK) {
                FoodPhotoScannerSheet(
                    initialMealType = MealType.LUNCH,
                    editingEntry = null,
                    todayConsumedCalories = 1350,
                    calorieTarget = 2000,
                    photoAnalysisState = successState,
                    onAnalyzePhoto = {},
                    onPortionMultiplierChanged = {},
                    onPhotoError = { _, _ -> },
                    onClearAnalysis = {},
                    onDismiss = {},
                    onSave = { meal, name, _, cals, _, _, _ ->
                        savedMeal = meal
                        savedName = name
                        savedCalories = cals
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scanner_photo_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("scanner_result_dish_name").assertTextContains("Chicken Avocado Salad")
        composeRule.onNodeWithTag("scanner_result_calories").assertTextContains("600 kcal")
        composeRule.onNodeWithTag("scanner_calorie_impact_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1,950 / 2,000 kcal").assertIsDisplayed()
        composeRule.onNodeWithTag("food_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MealType.LUNCH, savedMeal)
        assertEquals("Chicken Avocado Salad", savedName)
        assertEquals(600, savedCalories)
    }

    private fun sampleResult() = FoodPhotoAnalysisResult(
        dishName = "Chicken Avocado Salad",
        portionDescription = "1 large bowl (~400g)",
        estimatedCalories = 600,
        proteinGrams = 40.0,
        carbsGrams = 50.0,
        fatGrams = 24.0,
        confidence = "HIGH",
        healthNote = "Balanced protein and healthy unsaturated fats from avocado.",
        detectedItems = listOf(
            DetectedFoodComponent("Grilled Chicken", "180g", 400, 35.0, 0.0, 12.0),
            DetectedFoodComponent("Avocado & Quinoa Greens", "220g", 200, 5.0, 50.0, 12.0)
        ),
        isFoodDetected = true,
        modelUsed = "gemini-4-hydrogen"
    )
}
