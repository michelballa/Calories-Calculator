package com.example.domain.export

import com.example.data.local.DailyNutritionExportRow
import com.example.data.local.DailyStepsEntity
import com.example.data.local.WeightEntryEntity
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import java.util.Locale

data class CsvExportPayload(
    val fileName: String,
    val csvContent: String,
    val rowCount: Int
)

object ProgressCsvExporter {

    private val HEADERS = listOf(
        "Date",
        "Weight",
        "Weight Unit",
        "Weight Note",
        "Calories Consumed (kcal)",
        "Active Step Burn (kcal)",
        "Net Calories (kcal)",
        "Calorie Target (kcal)",
        "Protein (g)",
        "Carbs (g)",
        "Fat (g)",
        "Steps",
        "Distance",
        "Distance Unit"
    )

    fun buildCsv(
        profile: UserProfile,
        nutritionRows: List<DailyNutritionExportRow>,
        stepRows: List<DailyStepsEntity>,
        weightRows: List<WeightEntryEntity>,
        todayIso: String
    ): CsvExportPayload {
        val nutritionByDate = nutritionRows.associateBy { it.dateIso }
        val stepsByDate = stepRows.associateBy { it.dateIso }
        val weightsByDate = weightRows.groupBy { it.dateIso }

        val allDates = (nutritionByDate.keys + stepsByDate.keys + weightsByDate.keys)
            .distinct()
            .sorted()

        val weightUnit = if (profile.unitSystem == UnitSystem.METRIC) "kg" else "lb"
        val distanceUnit = if (profile.unitSystem == UnitSystem.METRIC) "km" else "mi"
        val targetStr = if (profile.savedCalorieTarget > 0) profile.savedCalorieTarget.toString() else ""

        val sb = StringBuilder()
        sb.appendLine(HEADERS.joinToString(","))

        var rowCount = 0
        for (dateIso in allDates) {
            val nutrition = nutritionByDate[dateIso]
            val stepsEntity = stepsByDate[dateIso]
            val dayWeights = weightsByDate[dateIso].orEmpty()

            val consumed = nutrition?.totalCalories ?: 0
            val steps = stepsEntity?.steps ?: 0
            val burnResult = StepCalorieCalculator.calculate(
                steps = steps,
                weightKg = dayWeights.lastOrNull()?.weightKg ?: profile.currentWeightKg,
                heightCm = profile.heightCm,
                sex = profile.sex,
                pace = profile.walkingPace
            )
            val burned = burnResult.netActiveCalories
            val net = consumed - burned
            val distanceValue = if (profile.unitSystem == UnitSystem.METRIC) {
                burnResult.distanceKm
            } else {
                burnResult.distanceMiles
            }

            if (dayWeights.isEmpty()) {
                sb.appendLine(
                    listOf(
                        dateIso,
                        "",
                        weightUnit,
                        "",
                        consumed.toString(),
                        burned.toString(),
                        net.toString(),
                        targetStr,
                        formatOneDecimal(nutrition?.totalProteinGrams ?: 0.0),
                        formatOneDecimal(nutrition?.totalCarbsGrams ?: 0.0),
                        formatOneDecimal(nutrition?.totalFatGrams ?: 0.0),
                        steps.toString(),
                        formatTwoDecimals(distanceValue),
                        distanceUnit
                    ).joinToString(",") { escapeCsv(it) }
                )
                rowCount++
            } else {
                dayWeights.forEachIndexed { index, weightEntry ->
                    val displayWeight = if (profile.unitSystem == UnitSystem.METRIC) {
                        weightEntry.weightKg
                    } else {
                        CalorieCalculator.kgToLb(weightEntry.weightKg)
                    }
                    val includeDailyTotals = index == 0
                    sb.appendLine(
                        listOf(
                            dateIso,
                            formatOneDecimal(displayWeight),
                            weightUnit,
                            sanitizeFormulaText(weightEntry.note),
                            if (includeDailyTotals) consumed.toString() else "",
                            if (includeDailyTotals) burned.toString() else "",
                            if (includeDailyTotals) net.toString() else "",
                            if (includeDailyTotals) targetStr else "",
                            if (includeDailyTotals) formatOneDecimal(nutrition?.totalProteinGrams ?: 0.0) else "",
                            if (includeDailyTotals) formatOneDecimal(nutrition?.totalCarbsGrams ?: 0.0) else "",
                            if (includeDailyTotals) formatOneDecimal(nutrition?.totalFatGrams ?: 0.0) else "",
                            if (includeDailyTotals) steps.toString() else "",
                            if (includeDailyTotals) formatTwoDecimals(distanceValue) else "",
                            distanceUnit
                        ).joinToString(",") { escapeCsv(it) }
                    )
                    rowCount++
                }
            }
        }

        return CsvExportPayload(
            fileName = "caloriefit_progress_$todayIso.csv",
            csvContent = sb.toString(),
            rowCount = rowCount
        )
    }

    private fun escapeCsv(value: String): String {
        val needsQuoting = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun sanitizeFormulaText(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        val first = trimmed.first()
        return if (first == '=' || first == '+' || first == '-' || first == '@') {
            "'$trimmed"
        } else {
            trimmed
        }
    }

    private fun formatOneDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value)

    private fun formatTwoDecimals(value: Double): String =
        String.format(Locale.US, "%.2f", value)
}
