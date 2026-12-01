package com.example.domain.calculator

import com.example.data.local.FoodCatalogEntity
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroTargets
import com.example.domain.model.MealType
import com.example.domain.model.UserProfile
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offline recommendation engine that suggests foods from the local Room food database
 * to close the user's remaining daily macronutrient gaps while enforcing existing WHO
 * dietary guidelines from [WhoGuidelinesAnalyzer]:
 * - Total fat <= 30% of daily energy intake
 * - Protein >= 0.83 g/kg body weight/day (WHO/FAO/UNU TRS 935)
 * - Priority for nutrient-dense whole foods (lean proteins, legumes, whole grains,
 *   vegetables, and whole fruits) while excluding sugary/fried/ultra-processed items.
 */
object WhoMacroFoodRecommender {

    enum class RecommendationFocus(val label: String) {
        BEST_MATCH("Best WHO Match"),
        HIGH_PROTEIN("Protein Gap"),
        COMPLEX_CARBS("Whole Carbs"),
        LIGHT_WHOLE_FOOD("Light Produce")
    }

    data class DailyMacroGaps(
        val effectiveCalorieTarget: Int,
        val hasConfiguredTarget: Boolean,
        val macroTargets: MacroTargets,
        val whoProteinMinimumGrams: Int,
        val remainingCalories: Int,
        val remainingProteinGrams: Double,
        val remainingCarbsGrams: Double,
        val remainingFatGrams: Double,
        val currentFatPercentOfEnergy: Double,
        val isOverWhoFatCap: Boolean,
        val isBelowWhoProteinFloor: Boolean
    )

    data class RecommendedFoodEntry(
        val food: FoodCatalogEntity,
        val servingGrams: Double,
        val servingLabel: String,
        val calories: Int,
        val proteinGrams: Double,
        val carbsGrams: Double,
        val fatGrams: Double,
        val suggestedMealType: MealType,
        val whoBadge: String,
        val reasonText: String,
        val score: Double
    )

    data class WhoRecommendationSummary(
        val gaps: DailyMacroGaps,
        val whoGuidanceBanner: String,
        val recommendations: List<RecommendedFoodEntry>
    )

    private val whoExcludedFoodIds = setOf(
        "soda",
        "cake",
        "cookie",
        "ice_cream",
        "chips",
        "french_fries",
        "samosa",
        "bacon",
        "butter",
        "fried_chicken",
        "croissant",
        "fruit_juice",
        "fried_rice",
        "pizza",
        "burger",
        "paratha",
        "pancakes"
    )

    private val whoBadgeById = mapOf(
        "chicken_breast" to "WHO Lean Protein",
        "turkey" to "WHO Lean Protein",
        "tofu" to "WHO Plant Protein",
        "boiled_egg" to "WHO Whole Egg",
        "greek_yogurt" to "WHO Low-Fat Dairy",
        "cottage_cheese" to "WHO Low-Fat Dairy",
        "skim_milk" to "WHO Low-Fat Dairy",
        "salmon" to "WHO Omega-3 Fish",
        "tuna" to "WHO Lean Fish",
        "fish" to "WHO Lean Fish",
        "shrimp" to "WHO Lean Seafood",
        "lentils_dal" to "WHO Legume",
        "chickpeas" to "WHO Legume",
        "hummus" to "WHO Legume",
        "almonds" to "WHO Unsaturated Fat",
        "avocado" to "WHO Unsaturated Fat",
        "oatmeal" to "WHO Whole Grain",
        "brown_rice" to "WHO Whole Grain",
        "quinoa" to "WHO Whole Grain",
        "chapati" to "WHO Whole Grain",
        "sweet_potato" to "WHO Complex Carb",
        "idli" to "WHO Steamed Grain",
        "broccoli" to "WHO Vegetable",
        "spinach" to "WHO Leafy Green",
        "mixed_vegetables" to "WHO Vegetables",
        "green_salad" to "WHO Fresh Salad",
        "chicken_salad" to "WHO Balanced Bowl",
        "berries" to "WHO Whole Fruit",
        "apple" to "WHO Whole Fruit",
        "banana" to "WHO Whole Fruit",
        "orange" to "WHO Whole Fruit",
        "mango" to "WHO Whole Fruit",
        "grapes" to "WHO Whole Fruit",
        "watermelon" to "WHO Whole Fruit"
    )

    private val whoPriorityWholeFoodIds = whoBadgeById.keys

    fun computeDailyGaps(
        profile: UserProfile,
        totals: DailyMacroTotals
    ): DailyMacroGaps {
        val hasConfigured = profile.savedCalorieTarget > 0
        val effectiveTarget = if (hasConfigured) profile.savedCalorieTarget else 2000
        val macroTargets = CalorieCalculator.calculateMacros(effectiveTarget, profile.macroDistribution)
        val intake = WhoGuidelinesAnalyzer.assessDailyIntake(totals, profile.currentWeightKg)
        val effectiveProteinTarget = maxOf(macroTargets.proteinGrams, intake.proteinMinimumGrams).toDouble()

        return DailyMacroGaps(
            effectiveCalorieTarget = effectiveTarget,
            hasConfiguredTarget = hasConfigured,
            macroTargets = macroTargets,
            whoProteinMinimumGrams = intake.proteinMinimumGrams,
            remainingCalories = (effectiveTarget - totals.calories).coerceAtLeast(0),
            remainingProteinGrams = (effectiveProteinTarget - totals.proteinGrams).coerceAtLeast(0.0),
            remainingCarbsGrams = (macroTargets.carbsGrams - totals.carbsGrams).coerceAtLeast(0.0),
            remainingFatGrams = (macroTargets.fatGrams - totals.fatGrams).coerceAtLeast(0.0),
            currentFatPercentOfEnergy = intake.fatPercentOfEnergy,
            isOverWhoFatCap = intake.hasLoggedMeals && !intake.meetsFatCap,
            isBelowWhoProteinFloor = !intake.meetsProteinMinimum
        )
    }

    fun recommend(
        profile: UserProfile,
        totals: DailyMacroTotals,
        catalog: List<FoodCatalogEntity>,
        focus: RecommendationFocus = RecommendationFocus.BEST_MATCH,
        alreadyLoggedNames: Set<String> = emptySet(),
        currentHour: Int = 12,
        maxResults: Int = 5
    ): WhoRecommendationSummary {
        val gaps = computeDailyGaps(profile, totals)
        val defaultMeal = defaultMealForHour(currentHour)
        val loggedLower = alreadyLoggedNames.map { it.trim().lowercase(Locale.US) }.toSet()

        val candidates = catalog
            .asSequence()
            .filter { item ->
                item.id !in whoExcludedFoodIds &&
                    item.caloriesPer100g > 1.0 &&
                    item.defaultServingGrams > 0.0
            }
            .mapNotNull { item ->
                scoreCandidate(
                    item = item,
                    totals = totals,
                    gaps = gaps,
                    focus = focus,
                    alreadyLoggedToday = item.name.trim().lowercase(Locale.US) in loggedLower,
                    defaultMeal = defaultMeal
                )
            }
            .sortedByDescending { it.score }
            .take(maxResults)
            .toList()

        val banner = buildGuidanceBanner(gaps, focus)
        return WhoRecommendationSummary(
            gaps = gaps,
            whoGuidanceBanner = banner,
            recommendations = candidates
        )
    }

    private fun scoreCandidate(
        item: FoodCatalogEntity,
        totals: DailyMacroTotals,
        gaps: DailyMacroGaps,
        focus: RecommendationFocus,
        alreadyLoggedToday: Boolean,
        defaultMeal: MealType
    ): RecommendedFoodEntry? {
        val baseCals = item.defaultServingCalories
        val useHalfPortion = gaps.remainingCalories in 40 until baseCals &&
            baseCals > (gaps.remainingCalories * 1.25).roundToInt() &&
            item.defaultServingGrams >= 60.0

        val servingGrams = if (useHalfPortion) item.defaultServingGrams * 0.5 else item.defaultServingGrams
        val servingLabel = if (useHalfPortion) "0.5x ${item.defaultServingLabel}" else item.defaultServingLabel

        val cals = item.caloriesForGrams(servingGrams)
        val p = item.proteinForGrams(servingGrams)
        val c = item.carbsForGrams(servingGrams)
        val f = item.fatForGrams(servingGrams)
        if (cals <= 0) return null

        val foodFatPct = ((f * 9.0) / cals.toDouble().coerceAtLeast(1.0)) * 100.0
        val projectedTotalFatKcal = (totals.fatGrams + f) * 9.0
        val projectedTotalMacroKcal = ((totals.proteinGrams + p) * 4.0) +
            ((totals.carbsGrams + c) * 4.0) +
            projectedTotalFatKcal
        val projectedFatPct = if (projectedTotalMacroKcal > 0.0) {
            (projectedTotalFatKcal / projectedTotalMacroKcal) * 100.0
        } else {
            foodFatPct
        }

        val isWhoPriority = item.id in whoPriorityWholeFoodIds
        val isProduceOrLegume = item.category in setOf("Veggies & Salads", "Fruits", "Legumes & Nuts")
        val whoBonus = when {
            isWhoPriority -> 32.0
            isProduceOrLegume -> 22.0
            item.isUserCustom -> 10.0
            else -> 4.0
        }

        // Macro gap coverage (capped to avoid overshooting remaining gaps)
        val proteinCovered = min(p, gaps.remainingProteinGrams)
        val carbsCovered = min(c, gaps.remainingCarbsGrams)
        val fatCovered = min(f, gaps.remainingFatGrams)

        val proteinNeedRatio = if (gaps.macroTargets.proteinGrams > 0) {
            (gaps.remainingProteinGrams / gaps.macroTargets.proteinGrams).coerceIn(0.1, 1.5)
        } else 1.0
        val carbsNeedRatio = if (gaps.macroTargets.carbsGrams > 0) {
            (gaps.remainingCarbsGrams / gaps.macroTargets.carbsGrams).coerceIn(0.1, 1.5)
        } else 1.0
        val fatNeedRatio = if (gaps.macroTargets.fatGrams > 0) {
            (gaps.remainingFatGrams / gaps.macroTargets.fatGrams).coerceIn(0.0, 1.2)
        } else 0.5

        val gapScore = when (focus) {
            RecommendationFocus.BEST_MATCH -> {
                val pWeight = if (gaps.isBelowWhoProteinFloor) 2.6 else 1.9
                (proteinCovered * pWeight * proteinNeedRatio) +
                    (carbsCovered * 0.9 * carbsNeedRatio) +
                    (fatCovered * (if (gaps.isOverWhoFatCap) 0.0 else 0.7 * fatNeedRatio))
            }
            RecommendationFocus.HIGH_PROTEIN -> {
                val pDensity = (p * 4.0) / cals.toDouble()
                (proteinCovered * 2.8) + (pDensity * 38.0) - (f * 1.1)
            }
            RecommendationFocus.COMPLEX_CARBS -> {
                val wholeCarbBonus = if (item.category in setOf("Grains & Breads", "Legumes & Nuts", "Fruits", "Veggies & Salads")) 26.0 else 0.0
                (carbsCovered * 1.8) + wholeCarbBonus + (proteinCovered * 0.6)
            }
            RecommendationFocus.LIGHT_WHOLE_FOOD -> {
                val lightBonus = if (cals <= 160) 35.0 else if (cals <= 260) 15.0 else -20.0
                val produceBonus = if (item.category in setOf("Veggies & Salads", "Fruits")) 30.0 else 0.0
                lightBonus + produceBonus + (proteinCovered * 0.8) + (carbsCovered * 0.4)
            }
        }

        // WHO <= 30% fat energy rule enforcement
        val whoFatAdjustment = when {
            gaps.isOverWhoFatCap && foodFatPct <= 20.0 -> 24.0
            gaps.isOverWhoFatCap && foodFatPct > 35.0 -> -45.0
            projectedFatPct <= WhoGuidelinesAnalyzer.WHO_MAX_FAT_ENERGY_PERCENT -> 14.0
            projectedFatPct > WhoGuidelinesAnalyzer.WHO_MAX_FAT_ENERGY_PERCENT + 4.0 -> -28.0
            else -> -10.0
        }

        // Calorie budget fit
        val calorieAdjustment = when {
            gaps.remainingCalories <= 50 -> {
                if (cals <= 130) 18.0 else -(cals - 130) * 0.15
            }
            cals <= gaps.remainingCalories -> {
                12.0 - (abs(gaps.remainingCalories - cals).toDouble() / gaps.effectiveCalorieTarget.coerceAtLeast(500)) * 4.0
            }
            else -> -((cals - gaps.remainingCalories) * 0.18)
        }

        // Encourage variety if user already logged this exact food today
        val varietyAdjustment = if (alreadyLoggedToday) -18.0 else 0.0

        val totalScore = whoBonus + gapScore + whoFatAdjustment + calorieAdjustment + varietyAdjustment

        val badge = whoBadgeById[item.id] ?: when (item.category) {
            "Protein & Meat" -> "WHO Lean Protein"
            "Dairy & Eggs" -> if (foodFatPct <= 25.0) "WHO Low-Fat Dairy" else "WHO Whole Dairy"
            "Legumes & Nuts" -> "WHO Plant & Fiber"
            "Grains & Breads" -> "WHO Grain Source"
            "Fruits" -> "WHO Whole Fruit"
            "Veggies & Salads" -> "WHO Produce"
            else -> "WHO Balanced Pick"
        }

        val reasonText = buildItemReason(
            p = p,
            c = c,
            f = f,
            cals = cals,
            foodFatPct = foodFatPct,
            gaps = gaps,
            focus = focus
        )

        val suggestedMeal = suggestMealForItem(item, defaultMeal)

        return RecommendedFoodEntry(
            food = item,
            servingGrams = servingGrams,
            servingLabel = servingLabel,
            calories = cals,
            proteinGrams = p,
            carbsGrams = c,
            fatGrams = f,
            suggestedMealType = suggestedMeal,
            whoBadge = badge,
            reasonText = reasonText,
            score = totalScore
        )
    }

    private fun buildGuidanceBanner(
        gaps: DailyMacroGaps,
        focus: RecommendationFocus
    ): String {
        return when {
            gaps.isOverWhoFatCap ->
                "WHO fat intake is currently ${gaps.currentFatPercentOfEnergy.roundToInt()}% (> 30% cap) — prioritizing low-fat, protein- & fiber-rich whole foods."
            gaps.isBelowWhoProteinFloor ->
                "Prioritizing nutrient-dense proteins toward your WHO ${gaps.whoProteinMinimumGrams}g/day minimum while keeping fat <= 30%."
            gaps.remainingCalories <= 50 ->
                "Calorie target nearly reached — prioritizing light WHO fruits and vegetables."
            focus == RecommendationFocus.HIGH_PROTEIN ->
                "Closing your ${gaps.remainingProteinGrams.roundToInt()}g protein gap with WHO-aligned lean & plant proteins."
            focus == RecommendationFocus.COMPLEX_CARBS ->
                "Closing your ${gaps.remainingCarbsGrams.roundToInt()}g carb gap with WHO whole grains, legumes & fruit."
            focus == RecommendationFocus.LIGHT_WHOLE_FOOD ->
                "Light WHO produce picks rich in micronutrients and fiber."
            else ->
                "WHO-prioritized whole foods tailored to your remaining ${gaps.remainingCalories} kcal and macro gaps."
        }
    }

    private fun buildItemReason(
        p: Double,
        c: Double,
        f: Double,
        cals: Int,
        foodFatPct: Double,
        gaps: DailyMacroGaps,
        focus: RecommendationFocus
    ): String {
        val parts = mutableListOf<String>()
        if ((focus == RecommendationFocus.HIGH_PROTEIN || gaps.remainingProteinGrams >= 10.0) && p >= 8.0) {
            parts.add("+${p.roundToInt()}g protein")
        } else if ((focus == RecommendationFocus.COMPLEX_CARBS || gaps.remainingCarbsGrams >= 15.0) && c >= 14.0) {
            parts.add("+${c.roundToInt()}g complex carbs")
        } else if (cals <= 130) {
            parts.add("Light ${cals} kcal whole food")
        } else {
            parts.add("Balanced ${p.roundToInt()}g P / ${c.roundToInt()}g C")
        }

        if (foodFatPct <= 25.0) {
            parts.add("Low fat (WHO <=30%)")
        } else if (f > 0.0 && gaps.remainingFatGrams >= f) {
            parts.add("Fits fat budget")
        }
        return parts.joinToString(" · ")
    }

    private fun defaultMealForHour(hour: Int): MealType = when (hour) {
        in 5..10 -> MealType.BREAKFAST
        in 11..15 -> MealType.LUNCH
        in 16..17 -> MealType.SNACKS
        in 18..22 -> MealType.DINNER
        else -> MealType.SNACKS
    }

    private fun suggestMealForItem(item: FoodCatalogEntity, defaultMeal: MealType): MealType {
        return when (item.id) {
            "oatmeal", "boiled_egg", "greek_yogurt" -> if (defaultMeal == MealType.BREAKFAST) MealType.BREAKFAST else defaultMeal
            "berries", "apple", "banana", "orange", "almonds", "hummus" -> MealType.SNACKS
            else -> defaultMeal
        }
    }
}
