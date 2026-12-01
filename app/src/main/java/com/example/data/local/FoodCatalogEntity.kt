package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.roundToInt

@Entity(tableName = "food_catalog")
data class FoodCatalogEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val searchTerms: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val defaultServingLabel: String,
    val defaultServingGrams: Double,
    val isUserCustom: Boolean = false
) {
    fun caloriesForGrams(grams: Double): Int =
        ((caloriesPer100g * grams.coerceAtLeast(0.0)) / 100.0).roundToInt()

    fun proteinForGrams(grams: Double): Double =
        round1((proteinPer100g * grams.coerceAtLeast(0.0)) / 100.0)

    fun carbsForGrams(grams: Double): Double =
        round1((carbsPer100g * grams.coerceAtLeast(0.0)) / 100.0)

    fun fatForGrams(grams: Double): Double =
        round1((fatPer100g * grams.coerceAtLeast(0.0)) / 100.0)

    val defaultServingCalories: Int
        get() = caloriesForGrams(defaultServingGrams)

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
