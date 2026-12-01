package com.example.data.local

import com.example.domain.calculator.FoodNutritionEstimator
import java.util.Locale

object FoodCatalogSeed {

    private val categoryById: Map<String, String> = mapOf(
        "boiled_egg" to "Dairy & Eggs",
        "fried_egg" to "Dairy & Eggs",
        "scrambled_eggs" to "Dairy & Eggs",
        "omelette" to "Dairy & Eggs",
        "milk_whole" to "Dairy & Eggs",
        "skim_milk" to "Dairy & Eggs",
        "almond_milk" to "Dairy & Eggs",
        "greek_yogurt" to "Dairy & Eggs",
        "yogurt" to "Dairy & Eggs",
        "cheese" to "Dairy & Eggs",
        "cottage_cheese" to "Dairy & Eggs",
        "paneer" to "Dairy & Eggs",
        "butter" to "Dairy & Eggs",

        "oatmeal" to "Grains & Breads",
        "white_rice" to "Grains & Breads",
        "brown_rice" to "Grains & Breads",
        "fried_rice" to "Meals & Dishes",
        "quinoa" to "Grains & Breads",
        "bread" to "Grains & Breads",
        "avocado_toast" to "Meals & Dishes",
        "bagel" to "Grains & Breads",
        "croissant" to "Grains & Breads",
        "pancakes" to "Grains & Breads",
        "pasta" to "Grains & Breads",
        "cereal" to "Grains & Breads",

        "chicken_breast" to "Protein & Meat",
        "fried_chicken" to "Protein & Meat",
        "turkey" to "Protein & Meat",
        "beef_steak" to "Protein & Meat",
        "pork_chop" to "Protein & Meat",
        "bacon" to "Protein & Meat",
        "salmon" to "Protein & Meat",
        "tuna" to "Protein & Meat",
        "fish" to "Protein & Meat",
        "shrimp" to "Protein & Meat",
        "tofu" to "Protein & Meat",

        "banana" to "Fruits",
        "apple" to "Fruits",
        "orange" to "Fruits",
        "avocado" to "Fruits",
        "berries" to "Fruits",
        "mango" to "Fruits",
        "grapes" to "Fruits",
        "watermelon" to "Fruits",

        "potato" to "Veggies & Salads",
        "sweet_potato" to "Veggies & Salads",
        "french_fries" to "Meals & Dishes",
        "broccoli" to "Veggies & Salads",
        "spinach" to "Veggies & Salads",
        "mixed_vegetables" to "Veggies & Salads",
        "green_salad" to "Veggies & Salads",
        "chicken_salad" to "Meals & Dishes",

        "lentils_dal" to "Legumes & Nuts",
        "chickpeas" to "Legumes & Nuts",
        "hummus" to "Legumes & Nuts",
        "peanut_butter" to "Legumes & Nuts",
        "almonds" to "Legumes & Nuts",

        "chapati" to "Grains & Breads",
        "paratha" to "Meals & Dishes",
        "idli" to "Meals & Dishes",
        "dosa" to "Meals & Dishes",
        "poha" to "Meals & Dishes",
        "biryani" to "Meals & Dishes",
        "samosa" to "Snacks & Drinks",
        "pizza" to "Meals & Dishes",
        "burger" to "Meals & Dishes",
        "sandwich" to "Meals & Dishes",
        "soup" to "Meals & Dishes",
        "sushi" to "Meals & Dishes",

        "black_coffee" to "Snacks & Drinks",
        "latte" to "Snacks & Drinks",
        "protein_shake" to "Snacks & Drinks",
        "fruit_juice" to "Snacks & Drinks",
        "soda" to "Snacks & Drinks",
        "dark_chocolate" to "Snacks & Drinks",
        "cookie" to "Snacks & Drinks",
        "cake" to "Snacks & Drinks",
        "ice_cream" to "Snacks & Drinks",
        "protein_bar" to "Snacks & Drinks",
        "chips" to "Snacks & Drinks",
        "popcorn" to "Snacks & Drinks"
    )

    fun buildSeedEntities(): List<FoodCatalogEntity> {
        return FoodNutritionEstimator.foodCatalog.map { item ->
            val category = categoryById[item.id] ?: "Meals & Dishes"
            val terms = (listOf(item.displayName.lowercase(Locale.US), category.lowercase(Locale.US)) + item.aliases)
                .distinct()
                .joinToString(", ")
            FoodCatalogEntity(
                id = item.id,
                name = item.displayName,
                category = category,
                searchTerms = terms,
                caloriesPer100g = item.caloriesPer100g,
                proteinPer100g = item.proteinPer100g,
                carbsPer100g = item.carbsPer100g,
                fatPer100g = item.fatPer100g,
                defaultServingLabel = item.defaultServingLabel,
                defaultServingGrams = item.defaultServingGrams,
                isUserCustom = false
            )
        }
    }
}
