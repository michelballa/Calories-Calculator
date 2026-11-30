package com.example.domain.voice

import com.example.domain.model.MealType
import java.util.Locale

data class ParsedVoiceMeal(
    val mealType: MealType?,
    val foodName: String,
    val serving: String?,
    val calories: Int?,
    val proteinGrams: Double?,
    val carbsGrams: Double?,
    val fatGrams: Double?
)

object VoiceMealParser {

    private val mealRegex = Regex(
        """\b(breakfast|lunch|dinner|supper|snacks?)\b""",
        RegexOption.IGNORE_CASE
    )

    private val caloriesRegex = Regex(
        """\b(\d{1,5})\s*(?:kcal|calories|calorie|cals|cal)\b""",
        RegexOption.IGNORE_CASE
    )

    private val proteinRegex = Regex(
        """(?:\b(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\s*(?:of\s+)?protein\b|\bprotein\s*(?:of\s+)?(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val carbsRegex = Regex(
        """(?:\b(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\s*(?:of\s+)?(?:carbs|carbohydrate|carbohydrates)\b|\b(?:carbs|carbohydrate|carbohydrates)\s*(?:of\s+)?(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val fatRegex = Regex(
        """(?:\b(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\s*(?:of\s+)?fats?\b|\bfats?\s*(?:of\s+)?(\d+(?:\.\d+)?)\s*(?:g|grams|gram)?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val servingRegex = Regex(
        """\b(\d+(?:\.\d+)?\s*(?:cup|cups|bowl|bowls|slice|slices|piece|pieces|serving|servings|oz|ounce|ounces|g|gram|grams|ml|tbsp|tsp|egg|eggs))\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawTranscript: String): ParsedVoiceMeal {
        var working = rawTranscript.trim()

        val mealMatch = mealRegex.find(working)
        val mealType = mealMatch?.groupValues?.get(1)?.lowercase(Locale.US)?.let { word ->
            when {
                word == "breakfast" -> MealType.BREAKFAST
                word == "lunch" -> MealType.LUNCH
                word == "dinner" || word == "supper" -> MealType.DINNER
                word.startsWith("snack") -> MealType.SNACKS
                else -> null
            }
        }
        if (mealMatch != null) {
            working = working.removeRange(mealMatch.range)
        }

        val calMatch = caloriesRegex.find(working)
        val calories = calMatch?.groupValues?.get(1)?.toIntOrNull()
        if (calMatch != null) {
            working = working.removeRange(calMatch.range)
        }

        val proteinMatch = proteinRegex.find(working)
        val protein = proteinMatch?.let { m ->
            (m.groupValues[1].ifEmpty { m.groupValues[2] }).toDoubleOrNull()
        }
        if (proteinMatch != null) {
            working = working.removeRange(proteinMatch.range)
        }

        val carbsMatch = carbsRegex.find(working)
        val carbs = carbsMatch?.let { m ->
            (m.groupValues[1].ifEmpty { m.groupValues[2] }).toDoubleOrNull()
        }
        if (carbsMatch != null) {
            working = working.removeRange(carbsMatch.range)
        }

        val fatMatch = fatRegex.find(working)
        val fat = fatMatch?.let { m ->
            (m.groupValues[1].ifEmpty { m.groupValues[2] }).toDoubleOrNull()
        }
        if (fatMatch != null) {
            working = working.removeRange(fatMatch.range)
        }

        val servingMatch = servingRegex.find(working)
        val serving = servingMatch?.groupValues?.get(1)?.trim()

        // Clean leftover filler connectors & punctuation
        val cleanedName = working
            .replace(Regex("""\b(?:for|with|about|around|has|having|contains|containing|and)\s*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^(?:for|add|log|record|had|ate|eat)\b\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[,;]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

        return ParsedVoiceMeal(
            mealType = mealType,
            foodName = cleanedName,
            serving = serving,
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatGrams = fat
        )
    }
}
