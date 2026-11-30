package com.example.domain.calculator

import com.example.data.local.FoodEntryEntity
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 100% offline automatic food calorie and macronutrient estimator.
 *
 * Resolves food names and natural-language portion/serving expressions (e.g., "2 boiled eggs",
 * "150g grilled chicken breast", "1.5 cups oatmeal", "2 eggs and 1 banana") into estimated
 * calories (kcal) and macronutrients (protein, carbs, fat in grams) using USDA/WHO-aligned
 * per-100g food reference tables and Atwater energy conversion factors.
 */
object FoodNutritionEstimator {

    enum class EstimationSource(val label: String) {
        EXACT_OR_ALIAS("Matched Nutrition Reference"),
        RECENT_HISTORY("Matched From Your Recent Foods"),
        MULTI_ITEM("Combined Meal Estimate"),
        KEYWORD_CATEGORY("Estimated From Food Type"),
        MACRO_ATWATER("Calculated From Macros (4/4/9 kcal/g)"),
        GENERAL_SERVING("General Portion Estimate")
    }

    data class FoodReferenceItem(
        val id: String,
        val displayName: String,
        val aliases: List<String>,
        val caloriesPer100g: Double,
        val proteinPer100g: Double,
        val carbsPer100g: Double,
        val fatPer100g: Double,
        val defaultServingLabel: String,
        val defaultServingGrams: Double,
        val countUnitNames: Set<String> = emptySet(),
        val countUnitGrams: Double = defaultServingGrams,
        val cupGrams: Double? = null,
        val bowlGrams: Double? = null,
        val tablespoonGrams: Double? = null
    )

    data class FoodNutritionEstimate(
        val matchedLabel: String,
        val suggestedServing: String,
        val estimatedGrams: Double,
        val calories: Int,
        val proteinGrams: Double,
        val carbsGrams: Double,
        val fatGrams: Double,
        val source: EstimationSource
    )

    private val numberWords = mapOf(
        "a" to 1.0,
        "an" to 1.0,
        "one" to 1.0,
        "two" to 2.0,
        "three" to 3.0,
        "four" to 4.0,
        "five" to 5.0,
        "six" to 6.0,
        "seven" to 7.0,
        "eight" to 8.0,
        "nine" to 9.0,
        "ten" to 10.0,
        "half" to 0.5,
        "quarter" to 0.25
    )

    private val sizeMultipliers = mapOf(
        "small" to 0.75,
        "mini" to 0.65,
        "medium" to 1.0,
        "regular" to 1.0,
        "large" to 1.35,
        "big" to 1.35,
        "extra large" to 1.6
    )

    // Comprehensive offline nutrition catalog (values per 100g edible portion, USDA/FAO/WHO reference)
    val foodCatalog: List<FoodReferenceItem> = listOf(
        // Eggs & Dairy
        FoodReferenceItem(
            id = "boiled_egg",
            displayName = "Boiled Egg",
            aliases = listOf("egg", "eggs", "boiled egg", "boiled eggs", "hard boiled egg", "soft boiled egg", "poached egg"),
            caloriesPer100g = 155.0, proteinPer100g = 12.6, carbsPer100g = 1.1, fatPer100g = 10.6,
            defaultServingLabel = "1 large egg (50 g)", defaultServingGrams = 50.0,
            countUnitNames = setOf("egg", "eggs", "piece", "pieces", "pcs"), countUnitGrams = 50.0
        ),
        FoodReferenceItem(
            id = "fried_egg",
            displayName = "Fried Egg",
            aliases = listOf("fried egg", "fried eggs", "sunny side up", "egg fry"),
            caloriesPer100g = 196.0, proteinPer100g = 13.6, carbsPer100g = 0.8, fatPer100g = 15.0,
            defaultServingLabel = "1 large egg (46 g)", defaultServingGrams = 46.0,
            countUnitNames = setOf("egg", "eggs", "piece", "pieces"), countUnitGrams = 46.0
        ),
        FoodReferenceItem(
            id = "scrambled_eggs",
            displayName = "Scrambled Eggs",
            aliases = listOf("scrambled egg", "scrambled eggs", "egg bhurji"),
            caloriesPer100g = 149.0, proteinPer100g = 10.0, carbsPer100g = 1.6, fatPer100g = 11.0,
            defaultServingLabel = "2 eggs (120 g)", defaultServingGrams = 120.0,
            countUnitNames = setOf("egg", "eggs"), countUnitGrams = 60.0, cupGrams = 220.0, bowlGrams = 200.0
        ),
        FoodReferenceItem(
            id = "omelette",
            displayName = "Omelette",
            aliases = listOf("omelette", "omelet", "egg omelette", "cheese omelette"),
            caloriesPer100g = 154.0, proteinPer100g = 10.6, carbsPer100g = 1.2, fatPer100g = 11.7,
            defaultServingLabel = "1 omelette (120 g)", defaultServingGrams = 120.0,
            countUnitNames = setOf("omelette", "omelet", "egg", "eggs")
        ),
        FoodReferenceItem(
            id = "milk_whole",
            displayName = "Whole Milk",
            aliases = listOf("milk", "whole milk", "cow milk", "full cream milk"),
            caloriesPer100g = 61.0, proteinPer100g = 3.2, carbsPer100g = 4.8, fatPer100g = 3.3,
            defaultServingLabel = "1 cup (240 ml)", defaultServingGrams = 244.0,
            countUnitNames = setOf("glass", "glasses", "cup", "cups"), countUnitGrams = 244.0,
            cupGrams = 244.0, tablespoonGrams = 15.0
        ),
        FoodReferenceItem(
            id = "skim_milk",
            displayName = "Skim Milk",
            aliases = listOf("skim milk", "low fat milk", "toned milk", "fat free milk"),
            caloriesPer100g = 35.0, proteinPer100g = 3.4, carbsPer100g = 5.0, fatPer100g = 0.2,
            defaultServingLabel = "1 cup (240 ml)", defaultServingGrams = 245.0,
            countUnitNames = setOf("glass", "glasses", "cup", "cups"), countUnitGrams = 245.0, cupGrams = 245.0
        ),
        FoodReferenceItem(
            id = "almond_milk",
            displayName = "Almond Milk (Unsweetened)",
            aliases = listOf("almond milk", "soy milk", "oat milk"),
            caloriesPer100g = 17.0, proteinPer100g = 0.6, carbsPer100g = 0.6, fatPer100g = 1.2,
            defaultServingLabel = "1 cup (240 ml)", defaultServingGrams = 240.0,
            countUnitNames = setOf("glass", "glasses", "cup", "cups"), countUnitGrams = 240.0, cupGrams = 240.0
        ),
        FoodReferenceItem(
            id = "greek_yogurt",
            displayName = "Greek Yogurt",
            aliases = listOf("greek yogurt", "hung curd"),
            caloriesPer100g = 73.0, proteinPer100g = 10.0, carbsPer100g = 3.6, fatPer100g = 1.9,
            defaultServingLabel = "1 cup (200 g)", defaultServingGrams = 200.0,
            cupGrams = 245.0, bowlGrams = 200.0, tablespoonGrams = 15.0
        ),
        FoodReferenceItem(
            id = "yogurt",
            displayName = "Plain Yogurt / Curd",
            aliases = listOf("yogurt", "yoghurt", "curd", "dahi", "plain yogurt"),
            caloriesPer100g = 61.0, proteinPer100g = 3.5, carbsPer100g = 4.7, fatPer100g = 3.3,
            defaultServingLabel = "1 bowl (200 g)", defaultServingGrams = 200.0,
            cupGrams = 245.0, bowlGrams = 200.0, tablespoonGrams = 15.0
        ),
        FoodReferenceItem(
            id = "cheese",
            displayName = "Cheddar Cheese",
            aliases = listOf("cheese", "cheddar", "cheddar cheese", "mozzarella", "cheese slice"),
            caloriesPer100g = 403.0, proteinPer100g = 24.9, carbsPer100g = 1.3, fatPer100g = 33.1,
            defaultServingLabel = "1 slice (28 g)", defaultServingGrams = 28.0,
            countUnitNames = setOf("slice", "slices", "cube", "cubes"), countUnitGrams = 28.0, cupGrams = 113.0
        ),
        FoodReferenceItem(
            id = "cottage_cheese",
            displayName = "Cottage Cheese",
            aliases = listOf("cottage cheese", "low fat cottage cheese"),
            caloriesPer100g = 98.0, proteinPer100g = 11.1, carbsPer100g = 3.4, fatPer100g = 4.3,
            defaultServingLabel = "1/2 cup (113 g)", defaultServingGrams = 113.0,
            cupGrams = 226.0, bowlGrams = 180.0
        ),
        FoodReferenceItem(
            id = "paneer",
            displayName = "Paneer",
            aliases = listOf("paneer", "indian cottage cheese", "paneer tikka", "kadai paneer"),
            caloriesPer100g = 265.0, proteinPer100g = 18.3, carbsPer100g = 3.6, fatPer100g = 20.8,
            defaultServingLabel = "100 g", defaultServingGrams = 100.0,
            countUnitNames = setOf("cube", "cubes", "piece", "pieces"), countUnitGrams = 20.0, bowlGrams = 180.0
        ),
        FoodReferenceItem(
            id = "butter",
            displayName = "Butter / Ghee",
            aliases = listOf("butter", "ghee", "clarified butter"),
            caloriesPer100g = 717.0, proteinPer100g = 0.9, carbsPer100g = 0.1, fatPer100g = 81.1,
            defaultServingLabel = "1 tbsp (14 g)", defaultServingGrams = 14.0,
            tablespoonGrams = 14.0
        ),

        // Grains, Breads & Breakfast
        FoodReferenceItem(
            id = "oatmeal",
            displayName = "Oatmeal (Cooked)",
            aliases = listOf("oatmeal", "oats", "rolled oats", "porridge", "oatmeal with berries"),
            caloriesPer100g = 71.0, proteinPer100g = 2.5, carbsPer100g = 12.0, fatPer100g = 1.5,
            defaultServingLabel = "1 bowl (240 g)", defaultServingGrams = 240.0,
            cupGrams = 234.0, bowlGrams = 240.0
        ),
        FoodReferenceItem(
            id = "white_rice",
            displayName = "Cooked White Rice",
            aliases = listOf("rice", "white rice", "steamed rice", "boiled rice", "basmati rice", "jasmine rice"),
            caloriesPer100g = 130.0, proteinPer100g = 2.7, carbsPer100g = 28.2, fatPer100g = 0.3,
            defaultServingLabel = "1 cup (158 g)", defaultServingGrams = 158.0,
            cupGrams = 158.0, bowlGrams = 200.0
        ),
        FoodReferenceItem(
            id = "brown_rice",
            displayName = "Cooked Brown Rice",
            aliases = listOf("brown rice", "whole grain rice"),
            caloriesPer100g = 112.0, proteinPer100g = 2.6, carbsPer100g = 23.5, fatPer100g = 0.9,
            defaultServingLabel = "1 cup (195 g)", defaultServingGrams = 195.0,
            cupGrams = 195.0, bowlGrams = 200.0
        ),
        FoodReferenceItem(
            id = "fried_rice",
            displayName = "Fried Rice",
            aliases = listOf("fried rice", "egg fried rice", "veg fried rice", "chicken fried rice"),
            caloriesPer100g = 163.0, proteinPer100g = 4.2, carbsPer100g = 21.0, fatPer100g = 6.8,
            defaultServingLabel = "1 bowl (220 g)", defaultServingGrams = 220.0,
            cupGrams = 166.0, bowlGrams = 220.0
        ),
        FoodReferenceItem(
            id = "quinoa",
            displayName = "Cooked Quinoa",
            aliases = listOf("quinoa"),
            caloriesPer100g = 120.0, proteinPer100g = 4.4, carbsPer100g = 21.3, fatPer100g = 1.9,
            defaultServingLabel = "1 cup (185 g)", defaultServingGrams = 185.0,
            cupGrams = 185.0, bowlGrams = 200.0
        ),
        FoodReferenceItem(
            id = "bread",
            displayName = "Bread / Toast",
            aliases = listOf("bread", "toast", "white bread", "whole wheat bread", "brown bread", "multigrain bread"),
            caloriesPer100g = 265.0, proteinPer100g = 9.0, carbsPer100g = 49.0, fatPer100g = 3.2,
            defaultServingLabel = "1 slice (30 g)", defaultServingGrams = 30.0,
            countUnitNames = setOf("slice", "slices", "piece", "pieces", "toast"), countUnitGrams = 30.0
        ),
        FoodReferenceItem(
            id = "avocado_toast",
            displayName = "Avocado Toast",
            aliases = listOf("avocado toast"),
            caloriesPer100g = 215.0, proteinPer100g = 5.5, carbsPer100g = 21.0, fatPer100g = 12.5,
            defaultServingLabel = "1 slice (110 g)", defaultServingGrams = 110.0,
            countUnitNames = setOf("slice", "slices", "piece", "pieces"), countUnitGrams = 110.0
        ),
        FoodReferenceItem(
            id = "bagel",
            displayName = "Bagel",
            aliases = listOf("bagel"),
            caloriesPer100g = 250.0, proteinPer100g = 10.0, carbsPer100g = 49.0, fatPer100g = 1.6,
            defaultServingLabel = "1 bagel (98 g)", defaultServingGrams = 98.0,
            countUnitNames = setOf("bagel", "bagels", "piece", "pieces"), countUnitGrams = 98.0
        ),
        FoodReferenceItem(
            id = "croissant",
            displayName = "Croissant",
            aliases = listOf("croissant"),
            caloriesPer100g = 406.0, proteinPer100g = 8.2, carbsPer100g = 45.8, fatPer100g = 21.0,
            defaultServingLabel = "1 croissant (67 g)", defaultServingGrams = 67.0,
            countUnitNames = setOf("croissant", "croissants", "piece", "pieces"), countUnitGrams = 67.0
        ),
        FoodReferenceItem(
            id = "pancakes",
            displayName = "Pancakes",
            aliases = listOf("pancake", "pancakes", "waffle", "waffles"),
            caloriesPer100g = 227.0, proteinPer100g = 6.4, carbsPer100g = 28.3, fatPer100g = 9.7,
            defaultServingLabel = "2 pancakes (150 g)", defaultServingGrams = 150.0,
            countUnitNames = setOf("pancake", "pancakes", "waffle", "waffles", "piece", "pieces"), countUnitGrams = 75.0
        ),
        FoodReferenceItem(
            id = "pasta",
            displayName = "Cooked Pasta / Spaghetti",
            aliases = listOf("pasta", "spaghetti", "macaroni", "penne", "noodles"),
            caloriesPer100g = 131.0, proteinPer100g = 5.0, carbsPer100g = 25.0, fatPer100g = 1.1,
            defaultServingLabel = "1 bowl (200 g)", defaultServingGrams = 200.0,
            cupGrams = 140.0, bowlGrams = 200.0
        ),
        FoodReferenceItem(
            id = "cereal",
            displayName = "Breakfast Cereal / Cornflakes",
            aliases = listOf("cereal", "cornflakes", "muesli", "granola"),
            caloriesPer100g = 375.0, proteinPer100g = 7.5, carbsPer100g = 82.0, fatPer100g = 2.0,
            defaultServingLabel = "1 bowl (45 g)", defaultServingGrams = 45.0,
            cupGrams = 35.0, bowlGrams = 45.0
        ),

        // Poultry, Meat, Fish & Plant Protein
        FoodReferenceItem(
            id = "chicken_breast",
            displayName = "Chicken Breast (Cooked)",
            aliases = listOf("chicken breast", "grilled chicken", "chicken", "boiled chicken", "roasted chicken"),
            caloriesPer100g = 165.0, proteinPer100g = 31.0, carbsPer100g = 0.0, fatPer100g = 3.6,
            defaultServingLabel = "1 breast (150 g)", defaultServingGrams = 150.0,
            countUnitNames = setOf("breast", "piece", "pieces"), countUnitGrams = 150.0, cupGrams = 140.0
        ),
        FoodReferenceItem(
            id = "fried_chicken",
            displayName = "Fried Chicken",
            aliases = listOf("fried chicken", "chicken wings", "chicken nuggets", "crispy chicken"),
            caloriesPer100g = 246.0, proteinPer100g = 19.0, carbsPer100g = 10.5, fatPer100g = 14.2,
            defaultServingLabel = "1 piece (120 g)", defaultServingGrams = 120.0,
            countUnitNames = setOf("piece", "pieces", "wing", "wings"), countUnitGrams = 120.0
        ),
        FoodReferenceItem(
            id = "turkey",
            displayName = "Turkey Breast",
            aliases = listOf("turkey", "turkey breast", "roast turkey"),
            caloriesPer100g = 135.0, proteinPer100g = 29.0, carbsPer100g = 0.1, fatPer100g = 1.5,
            defaultServingLabel = "120 g", defaultServingGrams = 120.0
        ),
        FoodReferenceItem(
            id = "beef_steak",
            displayName = "Beef Steak",
            aliases = listOf("steak", "beef", "beef steak", "sirloin", "ground beef"),
            caloriesPer100g = 250.0, proteinPer100g = 26.0, carbsPer100g = 0.0, fatPer100g = 15.0,
            defaultServingLabel = "1 steak (170 g)", defaultServingGrams = 170.0
        ),
        FoodReferenceItem(
            id = "pork_chop",
            displayName = "Pork Chop",
            aliases = listOf("pork", "pork chop", "ham"),
            caloriesPer100g = 231.0, proteinPer100g = 24.0, carbsPer100g = 0.0, fatPer100g = 14.0,
            defaultServingLabel = "1 chop (145 g)", defaultServingGrams = 145.0
        ),
        FoodReferenceItem(
            id = "bacon",
            displayName = "Cooked Bacon",
            aliases = listOf("bacon", "sausage"),
            caloriesPer100g = 468.0, proteinPer100g = 33.9, carbsPer100g = 1.4, fatPer100g = 35.1,
            defaultServingLabel = "2 slices (16 g)", defaultServingGrams = 16.0,
            countUnitNames = setOf("slice", "slices", "strip", "strips"), countUnitGrams = 8.0
        ),
        FoodReferenceItem(
            id = "salmon",
            displayName = "Cooked Salmon",
            aliases = listOf("salmon", "grilled salmon", "baked salmon"),
            caloriesPer100g = 208.0, proteinPer100g = 20.4, carbsPer100g = 0.0, fatPer100g = 13.4,
            defaultServingLabel = "1 fillet (150 g)", defaultServingGrams = 150.0,
            countUnitNames = setOf("fillet", "fillets", "piece", "pieces"), countUnitGrams = 150.0
        ),
        FoodReferenceItem(
            id = "tuna",
            displayName = "Tuna (Canned in Water)",
            aliases = listOf("tuna", "tuna fish"),
            caloriesPer100g = 116.0, proteinPer100g = 25.5, carbsPer100g = 0.0, fatPer100g = 0.8,
            defaultServingLabel = "1 can (140 g)", defaultServingGrams = 140.0,
            countUnitNames = setOf("can", "cans"), countUnitGrams = 140.0
        ),
        FoodReferenceItem(
            id = "fish",
            displayName = "White Fish / Tilapia / Cod",
            aliases = listOf("fish", "tilapia", "cod", "fish fillet", "grilled fish"),
            caloriesPer100g = 128.0, proteinPer100g = 26.0, carbsPer100g = 0.0, fatPer100g = 2.7,
            defaultServingLabel = "1 fillet (150 g)", defaultServingGrams = 150.0
        ),
        FoodReferenceItem(
            id = "shrimp",
            displayName = "Cooked Shrimp / Prawns",
            aliases = listOf("shrimp", "prawns", "prawn"),
            caloriesPer100g = 99.0, proteinPer100g = 24.0, carbsPer100g = 0.2, fatPer100g = 0.3,
            defaultServingLabel = "100 g", defaultServingGrams = 100.0
        ),
        FoodReferenceItem(
            id = "tofu",
            displayName = "Firm Tofu",
            aliases = listOf("tofu", "soya", "soy chunks"),
            caloriesPer100g = 144.0, proteinPer100g = 17.3, carbsPer100g = 2.8, fatPer100g = 8.7,
            defaultServingLabel = "120 g", defaultServingGrams = 120.0, cupGrams = 250.0
        ),

        // Fruits
        FoodReferenceItem(
            id = "banana",
            displayName = "Banana",
            aliases = listOf("banana", "bananas"),
            caloriesPer100g = 89.0, proteinPer100g = 1.1, carbsPer100g = 22.8, fatPer100g = 0.3,
            defaultServingLabel = "1 medium (118 g)", defaultServingGrams = 118.0,
            countUnitNames = setOf("banana", "bananas", "piece", "pieces"), countUnitGrams = 118.0
        ),
        FoodReferenceItem(
            id = "apple",
            displayName = "Apple",
            aliases = listOf("apple", "apples", "red apple", "green apple"),
            caloriesPer100g = 52.0, proteinPer100g = 0.3, carbsPer100g = 13.8, fatPer100g = 0.2,
            defaultServingLabel = "1 medium (182 g)", defaultServingGrams = 182.0,
            countUnitNames = setOf("apple", "apples", "piece", "pieces"), countUnitGrams = 182.0
        ),
        FoodReferenceItem(
            id = "orange",
            displayName = "Orange",
            aliases = listOf("orange", "oranges", "mandarin", "clementine"),
            caloriesPer100g = 47.0, proteinPer100g = 0.9, carbsPer100g = 11.8, fatPer100g = 0.1,
            defaultServingLabel = "1 medium (131 g)", defaultServingGrams = 131.0,
            countUnitNames = setOf("orange", "oranges", "piece", "pieces"), countUnitGrams = 131.0
        ),
        FoodReferenceItem(
            id = "avocado",
            displayName = "Avocado",
            aliases = listOf("avocado", "avocados"),
            caloriesPer100g = 160.0, proteinPer100g = 2.0, carbsPer100g = 8.5, fatPer100g = 14.7,
            defaultServingLabel = "1/2 avocado (75 g)", defaultServingGrams = 75.0,
            countUnitNames = setOf("avocado", "avocados", "piece", "pieces"), countUnitGrams = 150.0
        ),
        FoodReferenceItem(
            id = "berries",
            displayName = "Mixed Berries / Strawberries",
            aliases = listOf("berries", "strawberries", "strawberry", "blueberries", "blueberry", "raspberries"),
            caloriesPer100g = 43.0, proteinPer100g = 0.8, carbsPer100g = 10.5, fatPer100g = 0.3,
            defaultServingLabel = "1 cup (150 g)", defaultServingGrams = 150.0,
            cupGrams = 150.0, bowlGrams = 150.0
        ),
        FoodReferenceItem(
            id = "mango",
            displayName = "Mango",
            aliases = listOf("mango", "mangoes"),
            caloriesPer100g = 60.0, proteinPer100g = 0.8, carbsPer100g = 15.0, fatPer100g = 0.4,
            defaultServingLabel = "1 cup (165 g)", defaultServingGrams = 165.0,
            countUnitNames = setOf("mango", "mangoes"), countUnitGrams = 200.0, cupGrams = 165.0
        ),
        FoodReferenceItem(
            id = "grapes",
            displayName = "Grapes",
            aliases = listOf("grapes", "grape"),
            caloriesPer100g = 69.0, proteinPer100g = 0.7, carbsPer100g = 18.1, fatPer100g = 0.2,
            defaultServingLabel = "1 cup (151 g)", defaultServingGrams = 151.0, cupGrams = 151.0
        ),
        FoodReferenceItem(
            id = "watermelon",
            displayName = "Watermelon",
            aliases = listOf("watermelon"),
            caloriesPer100g = 30.0, proteinPer100g = 0.6, carbsPer100g = 7.6, fatPer100g = 0.2,
            defaultServingLabel = "1 bowl (200 g)", defaultServingGrams = 200.0,
            cupGrams = 152.0, bowlGrams = 200.0, countUnitNames = setOf("slice", "slices"), countUnitGrams = 280.0
        ),

        // Vegetables & Salads
        FoodReferenceItem(
            id = "potato",
            displayName = "Boiled / Baked Potato",
            aliases = listOf("potato", "potatoes", "baked potato", "boiled potato"),
            caloriesPer100g = 87.0, proteinPer100g = 1.9, carbsPer100g = 20.1, fatPer100g = 0.1,
            defaultServingLabel = "1 medium (173 g)", defaultServingGrams = 173.0,
            countUnitNames = setOf("potato", "potatoes", "piece", "pieces"), countUnitGrams = 173.0
        ),
        FoodReferenceItem(
            id = "sweet_potato",
            displayName = "Sweet Potato",
            aliases = listOf("sweet potato", "sweet potatoes", "yam"),
            caloriesPer100g = 90.0, proteinPer100g = 2.0, carbsPer100g = 20.7, fatPer100g = 0.2,
            defaultServingLabel = "1 medium (130 g)", defaultServingGrams = 130.0
        ),
        FoodReferenceItem(
            id = "french_fries",
            displayName = "French Fries",
            aliases = listOf("french fries", "fries", "chips potato"),
            caloriesPer100g = 312.0, proteinPer100g = 3.4, carbsPer100g = 41.4, fatPer100g = 14.7,
            defaultServingLabel = "1 medium serving (117 g)", defaultServingGrams = 117.0
        ),
        FoodReferenceItem(
            id = "broccoli",
            displayName = "Broccoli",
            aliases = listOf("broccoli", "steamed broccoli"),
            caloriesPer100g = 35.0, proteinPer100g = 2.4, carbsPer100g = 7.2, fatPer100g = 0.4,
            defaultServingLabel = "1 cup (156 g)", defaultServingGrams = 156.0, cupGrams = 156.0, bowlGrams = 156.0
        ),
        FoodReferenceItem(
            id = "spinach",
            displayName = "Spinach / Leafy Greens",
            aliases = listOf("spinach", "palak", "kale", "greens"),
            caloriesPer100g = 23.0, proteinPer100g = 2.9, carbsPer100g = 3.6, fatPer100g = 0.4,
            defaultServingLabel = "1 bowl (100 g)", defaultServingGrams = 100.0
        ),
        FoodReferenceItem(
            id = "mixed_vegetables",
            displayName = "Mixed Vegetables / Stir-Fry",
            aliases = listOf("vegetables", "veggies", "mixed vegetables", "sabzi", "stir fry vegetables"),
            caloriesPer100g = 65.0, proteinPer100g = 2.6, carbsPer100g = 11.0, fatPer100g = 1.5,
            defaultServingLabel = "1 bowl (180 g)", defaultServingGrams = 180.0, cupGrams = 160.0, bowlGrams = 180.0
        ),
        FoodReferenceItem(
            id = "green_salad",
            displayName = "Garden Green Salad",
            aliases = listOf("salad", "green salad", "vegetable salad", "greek salad"),
            caloriesPer100g = 58.0, proteinPer100g = 2.2, carbsPer100g = 5.5, fatPer100g = 3.2,
            defaultServingLabel = "1 bowl (220 g)", defaultServingGrams = 220.0, bowlGrams = 220.0
        ),
        FoodReferenceItem(
            id = "chicken_salad",
            displayName = "Grilled Chicken Salad",
            aliases = listOf("chicken salad", "grilled chicken salad", "caesar salad"),
            caloriesPer100g = 135.0, proteinPer100g = 11.5, carbsPer100g = 5.2, fatPer100g = 7.5,
            defaultServingLabel = "1 bowl (300 g)", defaultServingGrams = 300.0, bowlGrams = 300.0
        ),

        // Legumes, Nuts & Spreads
        FoodReferenceItem(
            id = "lentils_dal",
            displayName = "Lentils / Dal (Cooked)",
            aliases = listOf("dal", "daal", "lentils", "lentil", "yellow dal", "dal tadka", "sambar"),
            caloriesPer100g = 116.0, proteinPer100g = 8.0, carbsPer100g = 18.0, fatPer100g = 1.5,
            defaultServingLabel = "1 bowl (220 g)", defaultServingGrams = 220.0, cupGrams = 198.0, bowlGrams = 220.0
        ),
        FoodReferenceItem(
            id = "chickpeas",
            displayName = "Chickpeas / Chole",
            aliases = listOf("chickpeas", "chole", "chana", "rajma", "kidney beans", "black beans", "beans"),
            caloriesPer100g = 148.0, proteinPer100g = 8.4, carbsPer100g = 24.5, fatPer100g = 2.4,
            defaultServingLabel = "1 bowl (180 g)", defaultServingGrams = 180.0, cupGrams = 164.0, bowlGrams = 180.0
        ),
        FoodReferenceItem(
            id = "hummus",
            displayName = "Hummus",
            aliases = listOf("hummus"),
            caloriesPer100g = 166.0, proteinPer100g = 7.9, carbsPer100g = 14.3, fatPer100g = 9.6,
            defaultServingLabel = "2 tbsp (30 g)", defaultServingGrams = 30.0, tablespoonGrams = 15.0
        ),
        FoodReferenceItem(
            id = "peanut_butter",
            displayName = "Peanut Butter",
            aliases = listOf("peanut butter", "almond butter"),
            caloriesPer100g = 588.0, proteinPer100g = 25.0, carbsPer100g = 20.0, fatPer100g = 50.0,
            defaultServingLabel = "1 tbsp (16 g)", defaultServingGrams = 16.0, tablespoonGrams = 16.0
        ),
        FoodReferenceItem(
            id = "almonds",
            displayName = "Almonds / Mixed Nuts",
            aliases = listOf("almonds", "almond", "walnuts", "cashews", "peanuts", "nuts", "mixed nuts"),
            caloriesPer100g = 579.0, proteinPer100g = 21.2, carbsPer100g = 21.6, fatPer100g = 49.9,
            defaultServingLabel = "1 handful (28 g)", defaultServingGrams = 28.0,
            countUnitNames = setOf("handful", "handfuls", "oz"), countUnitGrams = 28.0, cupGrams = 140.0
        ),

        // Indian & Global Everyday Meals
        FoodReferenceItem(
            id = "chapati",
            displayName = "Chapati / Roti",
            aliases = listOf("chapati", "chapatis", "roti", "rotis", "phulka", "whole wheat roti"),
            caloriesPer100g = 297.0, proteinPer100g = 9.6, carbsPer100g = 55.8, fatPer100g = 3.7,
            defaultServingLabel = "1 chapati (40 g)", defaultServingGrams = 40.0,
            countUnitNames = setOf("chapati", "chapatis", "roti", "rotis", "piece", "pieces"), countUnitGrams = 40.0
        ),
        FoodReferenceItem(
            id = "paratha",
            displayName = "Paratha / Aloo Paratha",
            aliases = listOf("paratha", "parathas", "aloo paratha", "naan", "garlic naan"),
            caloriesPer100g = 295.0, proteinPer100g = 7.4, carbsPer100g = 44.0, fatPer100g = 10.2,
            defaultServingLabel = "1 paratha (90 g)", defaultServingGrams = 90.0,
            countUnitNames = setOf("paratha", "parathas", "naan", "piece", "pieces"), countUnitGrams = 90.0
        ),
        FoodReferenceItem(
            id = "idli",
            displayName = "Idli",
            aliases = listOf("idli", "idlis"),
            caloriesPer100g = 146.0, proteinPer100g = 4.6, carbsPer100g = 30.2, fatPer100g = 0.6,
            defaultServingLabel = "2 idlis (80 g)", defaultServingGrams = 80.0,
            countUnitNames = setOf("idli", "idlis", "piece", "pieces"), countUnitGrams = 40.0
        ),
        FoodReferenceItem(
            id = "dosa",
            displayName = "Dosa / Masala Dosa",
            aliases = listOf("dosa", "masala dosa", "plain dosa"),
            caloriesPer100g = 185.0, proteinPer100g = 4.2, carbsPer100g = 29.0, fatPer100g = 5.8,
            defaultServingLabel = "1 dosa (140 g)", defaultServingGrams = 140.0,
            countUnitNames = setOf("dosa", "dosas", "piece", "pieces"), countUnitGrams = 140.0
        ),
        FoodReferenceItem(
            id = "poha",
            displayName = "Poha / Upma",
            aliases = listOf("poha", "upma", "khichdi"),
            caloriesPer100g = 132.0, proteinPer100g = 3.0, carbsPer100g = 23.0, fatPer100g = 3.1,
            defaultServingLabel = "1 bowl (180 g)", defaultServingGrams = 180.0, bowlGrams = 180.0
        ),
        FoodReferenceItem(
            id = "biryani",
            displayName = "Biryani / Pulao",
            aliases = listOf("biryani", "chicken biryani", "veg biryani", "mutton biryani", "pulao"),
            caloriesPer100g = 165.0, proteinPer100g = 7.2, carbsPer100g = 20.5, fatPer100g = 6.0,
            defaultServingLabel = "1 plate (300 g)", defaultServingGrams = 300.0,
            bowlGrams = 250.0, countUnitNames = setOf("plate", "plates"), countUnitGrams = 300.0
        ),
        FoodReferenceItem(
            id = "samosa",
            displayName = "Samosa",
            aliases = listOf("samosa", "samosas"),
            caloriesPer100g = 262.0, proteinPer100g = 4.5, carbsPer100g = 31.0, fatPer100g = 13.5,
            defaultServingLabel = "1 piece (85 g)", defaultServingGrams = 85.0,
            countUnitNames = setOf("samosa", "samosas", "piece", "pieces"), countUnitGrams = 85.0
        ),
        FoodReferenceItem(
            id = "pizza",
            displayName = "Cheese / Pepperoni Pizza",
            aliases = listOf("pizza", "pizza slice", "cheese pizza", "pepperoni pizza"),
            caloriesPer100g = 266.0, proteinPer100g = 11.4, carbsPer100g = 33.3, fatPer100g = 9.7,
            defaultServingLabel = "1 slice (107 g)", defaultServingGrams = 107.0,
            countUnitNames = setOf("slice", "slices", "piece", "pieces"), countUnitGrams = 107.0
        ),
        FoodReferenceItem(
            id = "burger",
            displayName = "Burger / Cheeseburger",
            aliases = listOf("burger", "cheeseburger", "hamburger", "chicken burger", "veggie burger"),
            caloriesPer100g = 254.0, proteinPer100g = 13.5, carbsPer100g = 24.0, fatPer100g = 11.5,
            defaultServingLabel = "1 burger (180 g)", defaultServingGrams = 180.0,
            countUnitNames = setOf("burger", "burgers", "piece", "pieces"), countUnitGrams = 180.0
        ),
        FoodReferenceItem(
            id = "sandwich",
            displayName = "Sandwich / Wrap",
            aliases = listOf("sandwich", "chicken sandwich", "club sandwich", "grilled cheese", "wrap", "burrito", "taco"),
            caloriesPer100g = 225.0, proteinPer100g = 10.5, carbsPer100g = 26.5, fatPer100g = 8.4,
            defaultServingLabel = "1 sandwich (160 g)", defaultServingGrams = 160.0,
            countUnitNames = setOf("sandwich", "sandwiches", "wrap", "taco", "tacos", "piece", "pieces"), countUnitGrams = 160.0
        ),
        FoodReferenceItem(
            id = "soup",
            displayName = "Soup (Chicken / Vegetable / Lentil)",
            aliases = listOf("soup", "chicken soup", "tomato soup", "vegetable soup", "lentil soup"),
            caloriesPer100g = 48.0, proteinPer100g = 2.6, carbsPer100g = 6.2, fatPer100g = 1.4,
            defaultServingLabel = "1 bowl (250 g)", defaultServingGrams = 250.0, bowlGrams = 250.0, cupGrams = 240.0
        ),
        FoodReferenceItem(
            id = "sushi",
            displayName = "Sushi Roll",
            aliases = listOf("sushi", "sushi roll", "california roll"),
            caloriesPer100g = 143.0, proteinPer100g = 4.3, carbsPer100g = 27.6, fatPer100g = 1.6,
            defaultServingLabel = "6 pieces (180 g)", defaultServingGrams = 180.0,
            countUnitNames = setOf("piece", "pieces", "roll", "rolls"), countUnitGrams = 30.0
        ),

        // Beverages, Snacks & Sweets
        FoodReferenceItem(
            id = "black_coffee",
            displayName = "Black Coffee / Green Tea",
            aliases = listOf("coffee", "black coffee", "espresso", "americano", "green tea", "black tea", "tea"),
            caloriesPer100g = 2.0, proteinPer100g = 0.2, carbsPer100g = 0.0, fatPer100g = 0.0,
            defaultServingLabel = "1 cup (240 ml)", defaultServingGrams = 240.0,
            countUnitNames = setOf("cup", "cups", "mug", "mugs", "glass"), countUnitGrams = 240.0, cupGrams = 240.0
        ),
        FoodReferenceItem(
            id = "latte",
            displayName = "Latte / Cappuccino / Chai",
            aliases = listOf("latte", "cappuccino", "chai", "milk tea", "masala chai", "iced coffee"),
            caloriesPer100g = 52.0, proteinPer100g = 2.8, carbsPer100g = 5.4, fatPer100g = 2.0,
            defaultServingLabel = "1 cup (240 ml)", defaultServingGrams = 240.0,
            countUnitNames = setOf("cup", "cups", "mug", "glass"), countUnitGrams = 240.0, cupGrams = 240.0
        ),
        FoodReferenceItem(
            id = "protein_shake",
            displayName = "Protein Shake / Smoothie",
            aliases = listOf("protein shake", "whey protein", "smoothie", "protein smoothie", "fruit smoothie"),
            caloriesPer100g = 68.0, proteinPer100g = 8.5, carbsPer100g = 6.5, fatPer100g = 1.0,
            defaultServingLabel = "1 glass (300 ml)", defaultServingGrams = 300.0,
            countUnitNames = setOf("scoop", "scoops"), countUnitGrams = 180.0,
            cupGrams = 250.0
        ),
        FoodReferenceItem(
            id = "fruit_juice",
            displayName = "Orange / Apple Juice",
            aliases = listOf("juice", "orange juice", "apple juice", "mango juice"),
            caloriesPer100g = 45.0, proteinPer100g = 0.6, carbsPer100g = 10.4, fatPer100g = 0.1,
            defaultServingLabel = "1 glass (240 ml)", defaultServingGrams = 240.0, cupGrams = 240.0
        ),
        FoodReferenceItem(
            id = "soda",
            displayName = "Soda / Soft Drink",
            aliases = listOf("soda", "cola", "coke", "pepsi", "soft drink"),
            caloriesPer100g = 42.0, proteinPer100g = 0.0, carbsPer100g = 10.6, fatPer100g = 0.0,
            defaultServingLabel = "1 can (355 ml)", defaultServingGrams = 355.0,
            countUnitNames = setOf("can", "cans", "bottle", "glass"), countUnitGrams = 355.0
        ),
        FoodReferenceItem(
            id = "dark_chocolate",
            displayName = "Chocolate",
            aliases = listOf("chocolate", "dark chocolate", "milk chocolate", "chocolate bar"),
            caloriesPer100g = 546.0, proteinPer100g = 5.5, carbsPer100g = 59.0, fatPer100g = 31.0,
            defaultServingLabel = "1 bar / 3 squares (30 g)", defaultServingGrams = 30.0,
            countUnitNames = setOf("square", "squares", "piece", "pieces", "bar"), countUnitGrams = 15.0
        ),
        FoodReferenceItem(
            id = "cookie",
            displayName = "Cookie / Biscuit",
            aliases = listOf("cookie", "cookies", "biscuit", "biscuits"),
            caloriesPer100g = 480.0, proteinPer100g = 5.5, carbsPer100g = 64.0, fatPer100g = 22.0,
            defaultServingLabel = "2 cookies (30 g)", defaultServingGrams = 30.0,
            countUnitNames = setOf("cookie", "cookies", "biscuit", "biscuits", "piece", "pieces"), countUnitGrams = 15.0
        ),
        FoodReferenceItem(
            id = "cake",
            displayName = "Cake / Muffin / Donut",
            aliases = listOf("cake", "muffin", "donut", "doughnut", "pastry", "brownie"),
            caloriesPer100g = 370.0, proteinPer100g = 4.8, carbsPer100g = 52.0, fatPer100g = 16.0,
            defaultServingLabel = "1 slice / piece (85 g)", defaultServingGrams = 85.0,
            countUnitNames = setOf("slice", "slices", "piece", "pieces", "muffin", "donut"), countUnitGrams = 85.0
        ),
        FoodReferenceItem(
            id = "ice_cream",
            displayName = "Ice Cream",
            aliases = listOf("ice cream", "gelato"),
            caloriesPer100g = 207.0, proteinPer100g = 3.5, carbsPer100g = 24.0, fatPer100g = 11.0,
            defaultServingLabel = "1 scoop (66 g)", defaultServingGrams = 66.0,
            countUnitNames = setOf("scoop", "scoops"), countUnitGrams = 66.0, cupGrams = 132.0
        ),
        FoodReferenceItem(
            id = "protein_bar",
            displayName = "Protein / Energy Bar",
            aliases = listOf("protein bar", "granola bar", "energy bar"),
            caloriesPer100g = 365.0, proteinPer100g = 30.0, carbsPer100g = 38.0, fatPer100g = 10.5,
            defaultServingLabel = "1 bar (60 g)", defaultServingGrams = 60.0,
            countUnitNames = setOf("bar", "bars", "piece", "pieces"), countUnitGrams = 60.0
        ),
        FoodReferenceItem(
            id = "chips",
            displayName = "Potato Chips / Crisps",
            aliases = listOf("chips", "potato chips", "crisps", "nachos"),
            caloriesPer100g = 536.0, proteinPer100g = 7.0, carbsPer100g = 53.0, fatPer100g = 35.0,
            defaultServingLabel = "1 small bag (28 g)", defaultServingGrams = 28.0
        ),
        FoodReferenceItem(
            id = "popcorn",
            displayName = "Popcorn",
            aliases = listOf("popcorn"),
            caloriesPer100g = 387.0, proteinPer100g = 12.9, carbsPer100g = 77.8, fatPer100g = 4.5,
            defaultServingLabel = "3 cups (24 g)", defaultServingGrams = 24.0, cupGrams = 8.0, bowlGrams = 24.0
        )
    )

    private data class PortionParse(
        val grams: Double?,
        val quantity: Double?,
        val unit: String?,
        val sizeMultiplier: Double,
        val cleanedFoodText: String
    )

    fun calculateCaloriesFromMacros(
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double
    ): Int {
        return ((proteinGrams.coerceAtLeast(0.0) * 4.0) +
            (carbsGrams.coerceAtLeast(0.0) * 4.0) +
            (fatGrams.coerceAtLeast(0.0) * 9.0)).roundToInt()
    }

    fun searchSuggestions(query: String, limit: Int = 5): List<FoodReferenceItem> {
        val normalized = normalizeQuery(query)
        if (normalized.length < 2) return emptyList()
        val tokens = normalized.split(" ").filter { it.length >= 2 }
        return foodCatalog
            .mapNotNull { item ->
                val score = scoreMatch(normalized, tokens, item)
                if (score > 0) item to score else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun estimate(
        foodName: String,
        servingText: String = "",
        recentFoods: List<FoodEntryEntity> = emptyList()
    ): FoodNutritionEstimate? {
        val trimmedName = foodName.trim()
        if (trimmedName.isBlank()) return null

        val combinedFull = listOf(trimmedName, servingText.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")

        val parsedClean = normalizeQuery(parsePortion(trimmedName).cleanedFoodText.ifBlank { trimmedName })
        val isExactSingleAlias = foodCatalog.any { item ->
            val names = item.aliases + item.displayName.lowercase(Locale.US)
            names.any { it == parsedClean }
        }

        // 1. Check whole-phrase match first when it is an exact single dish/alias
        val directWhole = estimateSingleFragment(
            foodText = trimmedName,
            servingText = servingText,
            recentFoods = recentFoods
        )
        if (isExactSingleAlias && directWhole != null) {
            return directWhole
        }

        // 2. Check for multi-item meal (e.g. "2 boiled eggs and 2 slices bread", "rice + dal")
        val splitFragments = splitCompoundMeal(trimmedName)
        if (splitFragments.size >= 2) {
            val partEstimates = splitFragments.mapNotNull { frag ->
                estimateSingleFragment(frag, "", recentFoods)
            }
            val matchedParts = partEstimates.count {
                it.source == EstimationSource.EXACT_OR_ALIAS || it.source == EstimationSource.RECENT_HISTORY
            }
            if (partEstimates.size == splitFragments.size && matchedParts >= 2) {
                val totalCalories = partEstimates.sumOf { it.calories }
                val totalProtein = round1(partEstimates.sumOf { it.proteinGrams })
                val totalCarbs = round1(partEstimates.sumOf { it.carbsGrams })
                val totalFat = round1(partEstimates.sumOf { it.fatGrams })
                val totalGrams = partEstimates.sumOf { it.estimatedGrams }
                val labels = partEstimates.joinToString(" + ") { it.matchedLabel }
                return FoodNutritionEstimate(
                    matchedLabel = labels,
                    suggestedServing = servingText.trim().ifBlank { "${totalGrams.roundToInt()} g total" },
                    estimatedGrams = totalGrams,
                    calories = totalCalories,
                    proteinGrams = totalProtein,
                    carbsGrams = totalCarbs,
                    fatGrams = totalFat,
                    source = EstimationSource.MULTI_ITEM
                )
            }
        }

        // 3. Return direct single-fragment estimate (alias substring / recent / keyword)
        if (directWhole != null) return directWhole

        // 4. General portion fallback when user enters an unrecognized custom food name
        val parsed = parsePortion("$trimmedName $servingText")
        val grams = (parsed.grams ?: ((parsed.quantity ?: 1.0) * 140.0 * parsed.sizeMultiplier)).coerceIn(10.0, 2000.0)
        val factor = grams / 100.0
        return FoodNutritionEstimate(
            matchedLabel = trimmedName,
            suggestedServing = servingText.trim().ifBlank { "1 serving (~${grams.roundToInt()} g)" },
            estimatedGrams = grams,
            calories = (155.0 * factor).roundToInt(),
            proteinGrams = round1(7.0 * factor),
            carbsGrams = round1(19.0 * factor),
            fatGrams = round1(5.5 * factor),
            source = EstimationSource.GENERAL_SERVING
        )
    }

    private fun estimateSingleFragment(
        foodText: String,
        servingText: String,
        recentFoods: List<FoodEntryEntity>
    ): FoodNutritionEstimate? {
        val parsedFood = parsePortion(foodText)
        val parsedServing = parsePortion(servingText)

        val cleanQuery = parsedFood.cleanedFoodText.ifBlank { normalizeQuery(foodText) }
        val tokens = cleanQuery.split(" ").filter { it.isNotBlank() }

        // A. Exact or alias match against built-in USDA/WHO catalog
        val bestCatalog = foodCatalog
            .mapNotNull { item ->
                val score = scoreMatch(cleanQuery, tokens, item)
                if (score >= 40) item to score else null
            }
            .maxByOrNull { it.second }
            ?.first

        if (bestCatalog != null) {
            val (grams, servingLabel) = resolveGramsAndLabel(
                item = bestCatalog,
                parsedFood = parsedFood,
                parsedServing = parsedServing,
                explicitServingText = servingText.trim()
            )
            val factor = grams / 100.0
            return FoodNutritionEstimate(
                matchedLabel = bestCatalog.displayName,
                suggestedServing = servingLabel,
                estimatedGrams = grams,
                calories = (bestCatalog.caloriesPer100g * factor).roundToInt(),
                proteinGrams = round1(bestCatalog.proteinPer100g * factor),
                carbsGrams = round1(bestCatalog.carbsPer100g * factor),
                fatGrams = round1(bestCatalog.fatPer100g * factor),
                source = EstimationSource.EXACT_OR_ALIAS
            )
        }

        // B. Match user's recent logged foods if close match
        val recentMatch = recentFoods.firstOrNull { recent ->
            val rNorm = normalizeQuery(recent.name)
            rNorm == cleanQuery || (cleanQuery.length >= 3 && (rNorm.contains(cleanQuery) || cleanQuery.contains(rNorm)))
        }
        if (recentMatch != null && recentMatch.calories > 0) {
            val qty = parsedServing.quantity ?: parsedFood.quantity ?: 1.0
            val mult = qty * parsedServing.sizeMultiplier * parsedFood.sizeMultiplier
            return FoodNutritionEstimate(
                matchedLabel = recentMatch.name,
                suggestedServing = servingText.trim().ifBlank { recentMatch.serving },
                estimatedGrams = 100.0 * mult,
                calories = (recentMatch.calories * mult).roundToInt(),
                proteinGrams = round1(recentMatch.proteinGrams * mult),
                carbsGrams = round1(recentMatch.carbsGrams * mult),
                fatGrams = round1(recentMatch.fatGrams * mult),
                source = EstimationSource.RECENT_HISTORY
            )
        }

        // C. Keyword category match (e.g. "teriyaki tofu curry", "berry protein bowl", "veg wrap")
        val keywordItem = foodCatalog
            .mapNotNull { item ->
                val score = scoreMatch(cleanQuery, tokens, item)
                if (score >= 15) item to score else null
            }
            .maxByOrNull { it.second }
            ?.first

        if (keywordItem != null) {
            val (grams, servingLabel) = resolveGramsAndLabel(
                item = keywordItem,
                parsedFood = parsedFood,
                parsedServing = parsedServing,
                explicitServingText = servingText.trim()
            )
            val factor = grams / 100.0
            return FoodNutritionEstimate(
                matchedLabel = keywordItem.displayName,
                suggestedServing = servingLabel,
                estimatedGrams = grams,
                calories = (keywordItem.caloriesPer100g * factor).roundToInt(),
                proteinGrams = round1(keywordItem.proteinPer100g * factor),
                carbsGrams = round1(keywordItem.carbsPer100g * factor),
                fatGrams = round1(keywordItem.fatPer100g * factor),
                source = EstimationSource.KEYWORD_CATEGORY
            )
        }

        return null
    }

    private fun resolveGramsAndLabel(
        item: FoodReferenceItem,
        parsedFood: PortionParse,
        parsedServing: PortionParse,
        explicitServingText: String
    ): Pair<Double, String> {
        // Explicit weight/volume in serving field takes priority, then food field
        val explicitGrams = parsedServing.grams ?: parsedFood.grams
        if (explicitGrams != null && explicitGrams > 0.0) {
            val label = explicitServingText.ifBlank { "${explicitGrams.roundToInt()} g" }
            return explicitGrams.coerceIn(5.0, 2500.0) to label
        }

        val unit = parsedServing.unit ?: parsedFood.unit
        val quantity = parsedServing.quantity ?: parsedFood.quantity ?: 1.0
        val sizeMult = parsedServing.sizeMultiplier * parsedFood.sizeMultiplier

        val unitGrams = when (unit) {
            "cup", "cups" -> item.cupGrams ?: item.defaultServingGrams
            "bowl", "bowls" -> item.bowlGrams ?: item.defaultServingGrams
            "tbsp", "tablespoon", "tablespoons" -> item.tablespoonGrams ?: 15.0
            "tsp", "teaspoon", "teaspoons" -> (item.tablespoonGrams ?: 15.0) / 3.0
            in item.countUnitNames -> item.countUnitGrams
            "serving", "servings", "plate", "plates" -> item.defaultServingGrams
            else -> {
                if (parsedServing.quantity != null || parsedFood.quantity != null) {
                    if (item.countUnitNames.isNotEmpty()) item.countUnitGrams else item.defaultServingGrams
                } else {
                    item.defaultServingGrams
                }
            }
        }

        val finalGrams = (quantity * unitGrams * sizeMult).coerceIn(5.0, 2500.0)
        val label = when {
            explicitServingText.isNotBlank() -> explicitServingText
            parsedFood.quantity != null || parsedFood.unit != null || parsedFood.sizeMultiplier != 1.0 -> {
                val qtyStr = if (quantity % 1.0 == 0.0) quantity.roundToInt().toString() else String.format(Locale.US, "%.1f", quantity)
                val unitDisplay = unit ?: if (item.countUnitNames.isNotEmpty()) item.countUnitNames.first() else "serving"
                "$qtyStr $unitDisplay (~${finalGrams.roundToInt()} g)"
            }
            else -> item.defaultServingLabel
        }
        return finalGrams to label
    }

    private fun parsePortion(raw: String): PortionParse {
        var text = raw.lowercase(Locale.US).trim()
        if (text.isEmpty()) return PortionParse(null, null, null, 1.0, "")

        var sizeMult = 1.0
        for ((word, mult) in sizeMultipliers) {
            val regex = Regex("""\b${Regex.escape(word)}\b""")
            if (regex.containsMatchIn(text)) {
                sizeMult = mult
                text = text.replace(regex, " ")
            }
        }

        // Convert fraction like 1/2, 1/4, 3/4
        text = text.replace("1/2", "0.5").replace("1/4", "0.25").replace("3/4", "0.75")

        // Check explicit mass/volume e.g. "150 g", "150grams", "4 oz", "250 ml", "0.5 kg"
        val massRegex = Regex("""(\d+(?:\.\d+)?)\s*(kg|grams?|g|ounces?|oz|lbs?|lb|ml|liters?|l)\b""")
        val massMatch = massRegex.find(text)
        var grams: Double? = null
        if (massMatch != null) {
            val num = massMatch.groupValues[1].toDoubleOrNull()
            val unit = massMatch.groupValues[2]
            if (num != null && num > 0.0) {
                grams = when {
                    unit == "kg" -> num * 1000.0
                    unit == "l" || unit.startsWith("liter") -> num * 1000.0
                    unit.startsWith("oz") || unit.startsWith("ounce") -> num * 28.3495
                    unit.startsWith("lb") -> num * 453.592
                    else -> num // g, gram, grams, ml
                }
            }
            text = text.removeRange(massMatch.range)
        }

        // Replace number words ("two" -> "2", "half" -> "0.5")
        for ((word, num) in numberWords) {
            text = text.replace(Regex("""\b${Regex.escape(word)}\b"""), num.toString())
        }

        // Check quantity + count/container unit e.g. "2 cups", "1.5 bowls", "2 boiled eggs" -> quantity = 2
        val unitPattern = "cups?|bowls?|plates?|slices?|pieces?|pcs|eggs?|chapatis?|rotis?|parathas?|naan|idlis?|dosas?|tbsp|tablespoons?|tsp|teaspoons?|glass(?:es)?|mugs?|cans?|bottles?|scoops?|handfuls?|bars?|servings?|squares?|fillets?|wings?|burgers?|sandwiches?|wraps?|tacos?|rolls?|bagels?|croissants?|pancakes?|waffles?|muffins?|donuts?|samosas?|cookies?|biscuits?"
        val qtyUnitRegex = Regex("""(\d+(?:\.\d+)?)\s*($unitPattern)\b""")
        val qtyUnitMatch = qtyUnitRegex.find(text)
        var quantity: Double? = null
        var unit: String? = null
        if (qtyUnitMatch != null) {
            quantity = qtyUnitMatch.groupValues[1].toDoubleOrNull()
            unit = qtyUnitMatch.groupValues[2]
            text = text.removeRange(qtyUnitMatch.range)
        } else {
            val leadingNumRegex = Regex("""^\s*(\d+(?:\.\d+)?)\b""")
            val numMatch = leadingNumRegex.find(text)
            if (numMatch != null) {
                quantity = numMatch.groupValues[1].toDoubleOrNull()
                text = text.removeRange(numMatch.range)
            }
        }

        val cleaned = normalizeQuery(text)
        return PortionParse(
            grams = grams,
            quantity = quantity,
            unit = unit,
            sizeMultiplier = sizeMult,
            cleanedFoodText = cleaned
        )
    }

    private fun scoreMatch(
        cleanQuery: String,
        tokens: List<String>,
        item: FoodReferenceItem
    ): Int {
        if (cleanQuery.isBlank()) return 0
        var best = 0
        val candidates = item.aliases + item.displayName.lowercase(Locale.US)
        for (alias in candidates) {
            if (alias == cleanQuery) return 100
            if (cleanQuery.contains(alias) && alias.length >= 4) {
                best = maxOf(best, 75 + alias.length)
            } else if (alias.contains(cleanQuery) && cleanQuery.length >= 3) {
                best = maxOf(best, 60 + cleanQuery.length)
            } else {
                val aliasTokens = alias.split(" ").filter { it.length >= 3 }
                val overlap = tokens.count { t -> aliasTokens.any { it == t || (t.length >= 4 && it.startsWith(t)) } }
                if (overlap > 0) {
                    best = maxOf(best, overlap * 22)
                }
            }
        }
        return best
    }

    private fun splitCompoundMeal(raw: String): List<String> {
        return raw.split(Regex("""\s*(?:\+|&|,|\band\b|\bwith\b)\s*""", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun normalizeQuery(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace(Regex("""\b(?:of|the|fresh|cooked|steamed|boiled|grilled|roasted|baked|homemade|plain)\b"""), " ")
            .replace(Regex("""[^a-z0-9.\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
