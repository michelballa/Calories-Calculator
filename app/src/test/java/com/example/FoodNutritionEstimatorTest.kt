package com.example

import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.FoodNutritionEstimator
import com.example.domain.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodNutritionEstimatorTest {

    @Test
    fun `estimates calories and macros for counted food like 2 boiled eggs`() {
        val est = FoodNutritionEstimator.estimate("2 boiled eggs")
        assertNotNull(est)
        assertEquals(FoodNutritionEstimator.EstimationSource.EXACT_OR_ALIAS, est!!.source)
        assertEquals(155, est.calories) // 2 * 50g = 100g -> 155 kcal
        assertEquals(12.6, est.proteinGrams, 0.2)
    }

    @Test
    fun `estimates gram-based portion from serving field`() {
        val est = FoodNutritionEstimator.estimate(
            foodName = "Chicken breast",
            servingText = "200g"
        )
        assertNotNull(est)
        assertEquals(330, est!!.calories) // 165 kcal/100g * 2 = 330 kcal
        assertEquals(62.0, est.proteinGrams, 0.2)
    }

    @Test
    fun `estimates multi-item compound meal by summing components`() {
        val est = FoodNutritionEstimator.estimate("2 boiled eggs and 2 slices bread")
        assertNotNull(est)
        assertEquals(FoodNutritionEstimator.EstimationSource.MULTI_ITEM, est!!.source)
        // 2 eggs (155 kcal) + 2 slices bread (~159 kcal) = ~314 kcal
        assertTrue(est.calories in 300..330)
        assertTrue(est.proteinGrams >= 17.0)
    }

    @Test
    fun `scales from recent logged food history when matched`() {
        val recent = listOf(
            FoodEntryEntity(
                id = 1,
                dateIso = "2026-11-30",
                mealType = MealType.LUNCH,
                name = "Homemade Protein Bowl",
                serving = "1 bowl",
                calories = 450,
                proteinGrams = 35.0,
                carbsGrams = 48.0,
                fatGrams = 12.0
            )
        )
        val est = FoodNutritionEstimator.estimate(
            foodName = "Homemade Protein Bowl",
            servingText = "2 bowls",
            recentFoods = recent
        )
        assertNotNull(est)
        assertEquals(FoodNutritionEstimator.EstimationSource.RECENT_HISTORY, est!!.source)
        assertEquals(900, est.calories)
        assertEquals(70.0, est.proteinGrams, 0.1)
    }

    @Test
    fun `falls back gracefully for unknown custom food so user can always save`() {
        val est = FoodNutritionEstimator.estimate("Grandma's special casserole")
        assertNotNull(est)
        assertTrue(est!!.calories > 0)
    }

    @Test
    fun `calculates Atwater calories from protein carbs and fat grams`() {
        val kcal = FoodNutritionEstimator.calculateCaloriesFromMacros(
            proteinGrams = 30.0,
            carbsGrams = 40.0,
            fatGrams = 10.0
        )
        // 30*4 + 40*4 + 10*9 = 120 + 160 + 90 = 370
        assertEquals(370, kcal)
    }
}
