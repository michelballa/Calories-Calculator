package com.example

import com.example.data.local.FoodCatalogSeed
import com.example.domain.calculator.WhoMacroFoodRecommender
import com.example.domain.calculator.WhoMacroFoodRecommender.RecommendationFocus
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroDistribution
import com.example.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhoMacroFoodRecommenderTest {

    private val fullCatalog = FoodCatalogSeed.buildSeedEntities()

    @Test
    fun `computeDailyGaps enforces WHO protein floor and flags fat above 30 percent`() {
        val profile = UserProfile(
            currentWeightKg = 80.0, // WHO min protein = round(80 * 0.83) = 66 g
            savedCalorieTarget = 1800,
            macroDistribution = MacroDistribution(proteinPercent = 12, carbsPercent = 58, fatPercent = 30)
        )
        // Macro protein target at 12% of 1800 = 54 g, which is below WHO 66 g floor
        val totals = DailyMacroTotals(
            calories = 1000,
            proteinGrams = 20.0,
            carbsGrams = 90.0,
            fatGrams = 55.0 // 55*9 = 495 kcal (~53% of macro energy -> >30% WHO fat cap)
        )

        val gaps = WhoMacroFoodRecommender.computeDailyGaps(profile, totals)

        assertEquals(66, gaps.whoProteinMinimumGrams)
        assertEquals(46.0, gaps.remainingProteinGrams, 0.1)
        assertEquals(800, gaps.remainingCalories)
        assertTrue(gaps.isOverWhoFatCap)
        assertTrue(gaps.isBelowWhoProteinFloor)
    }

    @Test
    fun `recommend excludes sugary fried and ultra-processed foods`() {
        val profile = UserProfile(
            currentWeightKg = 70.0,
            savedCalorieTarget = 2400,
            macroDistribution = MacroDistribution(30, 40, 30)
        )
        val summary = WhoMacroFoodRecommender.recommend(
            profile = profile,
            totals = DailyMacroTotals(calories = 400, proteinGrams = 15.0, carbsGrams = 40.0, fatGrams = 15.0),
            catalog = fullCatalog,
            maxResults = 12
        )

        val forbiddenIds = setOf(
            "soda", "cake", "cookie", "ice_cream", "chips",
            "french_fries", "samosa", "bacon", "butter",
            "fried_chicken", "pizza", "burger", "fruit_juice"
        )
        assertTrue(summary.recommendations.isNotEmpty())
        assertTrue(summary.recommendations.none { it.food.id in forbiddenIds })
    }

    @Test
    fun `recommend prioritizes lean low-fat WHO proteins when fat exceeds 30 percent and protein gap is high`() {
        val profile = UserProfile(
            currentWeightKg = 75.0,
            savedCalorieTarget = 2200,
            macroDistribution = MacroDistribution(30, 40, 30)
        )
        val totals = DailyMacroTotals(
            calories = 900,
            proteinGrams = 20.0,
            carbsGrams = 80.0,
            fatGrams = 50.0 // > 30% fat energy
        )

        val summary = WhoMacroFoodRecommender.recommend(
            profile = profile,
            totals = totals,
            catalog = fullCatalog,
            focus = RecommendationFocus.HIGH_PROTEIN,
            maxResults = 5
        )

        assertTrue(summary.gaps.isOverWhoFatCap)
        assertTrue(summary.recommendations.isNotEmpty())
        val top = summary.recommendations.first()
        assertTrue(top.proteinGrams >= 15.0)
        val topFatPct = (top.fatGrams * 9.0) / top.calories.toDouble() * 100.0
        assertTrue("Top pick should be low-fat WHO protein, was $topFatPct%", topFatPct <= 30.0)
    }

    @Test
    fun `recommend complex carbs focus highlights whole grains legumes and fruits`() {
        val profile = UserProfile(
            currentWeightKg = 70.0,
            savedCalorieTarget = 2100,
            macroDistribution = MacroDistribution(25, 50, 25)
        )
        val totals = DailyMacroTotals(
            calories = 700,
            proteinGrams = 70.0,
            carbsGrams = 40.0,
            fatGrams = 20.0
        )

        val summary = WhoMacroFoodRecommender.recommend(
            profile = profile,
            totals = totals,
            catalog = fullCatalog,
            focus = RecommendationFocus.COMPLEX_CARBS,
            maxResults = 5
        )

        val allowedCategories = setOf("Grains & Breads", "Legumes & Nuts", "Fruits", "Veggies & Salads")
        assertTrue(summary.recommendations.isNotEmpty())
        assertTrue(summary.recommendations.all { it.food.category in allowedCategories })
        assertTrue(summary.recommendations.all { it.carbsGrams >= 12.0 })
    }

    @Test
    fun `recommend light produce focus and tight calorie budget favor low-calorie fruits and vegetables`() {
        val profile = UserProfile(
            currentWeightKg = 68.0,
            savedCalorieTarget = 1800,
            macroDistribution = MacroDistribution(30, 40, 30)
        )
        val totals = DailyMacroTotals(
            calories = 1760,
            proteinGrams = 125.0,
            carbsGrams = 170.0,
            fatGrams = 55.0
        )

        val summary = WhoMacroFoodRecommender.recommend(
            profile = profile,
            totals = totals,
            catalog = fullCatalog,
            focus = RecommendationFocus.LIGHT_WHOLE_FOOD,
            maxResults = 5
        )

        assertTrue(summary.recommendations.isNotEmpty())
        assertTrue(summary.recommendations.all { it.calories <= 160 })
        assertFalse(summary.recommendations.any { it.food.id == "peanut_butter" })
    }
}
