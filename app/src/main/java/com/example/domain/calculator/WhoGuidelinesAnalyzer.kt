package com.example.domain.calculator

import com.example.data.local.DailyStepsEntity
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroTargets
import com.example.domain.model.Sex
import com.example.domain.model.WalkingPace
import com.example.util.DateUtils
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * World Health Organization (WHO) health, nutrition, and physical activity reference standards:
 *
 * 1. Adult BMI Classification (WHO Global Database on BMI):
 *    - Underweight: < 18.5 kg/m²
 *    - Normal weight: 18.5 – 24.9 kg/m²
 *    - Overweight (Pre-obesity): 25.0 – 29.9 kg/m²
 *    - Obesity Class I: 30.0 – 34.9 kg/m²
 *    - Obesity Class II: 35.0 – 39.9 kg/m²
 *    - Obesity Class III: >= 40.0 kg/m²
 *
 * 2. WHO Healthy Diet & Protein Guidelines (WHO Healthy Diet Fact Sheet & WHO/FAO/UNU TRS 935):
 *    - Total Fat: <= 30% of total energy intake
 *    - Adult Safe Protein Minimum: >= 0.83 g/kg body weight/day
 *    - Balanced Energy Distribution: Carbohydrates 55–75% (free sugars < 10%), Protein >= 10%
 *
 * 3. WHO 2020 Guidelines on Physical Activity and Sedentary Behaviour:
 *    - Adults 18–64+: >= 150 minutes/week of moderate-intensity aerobic activity (>= 3.0 METs),
 *      with 300+ minutes/week associated with additional health benefits.
 */
object WhoGuidelinesAnalyzer {

    const val BMI_UNDERWEIGHT_MAX = 18.5
    const val BMI_NORMAL_MAX = 25.0
    const val BMI_OVERWEIGHT_MAX = 30.0
    const val BMI_OBESITY_1_MAX = 35.0
    const val BMI_OBESITY_2_MAX = 40.0

    const val WHO_HEALTHY_BMI_MIN = 18.5
    const val WHO_HEALTHY_BMI_MAX = 24.9

    const val WHO_MAX_FAT_ENERGY_PERCENT = 30.0
    const val WHO_MIN_PROTEIN_GRAMS_PER_KG = 0.83

    const val WHO_MODERATE_INTENSITY_MET_MIN = 3.0
    const val WHO_WEEKLY_MODERATE_MINUTES_MIN = 150
    const val WHO_WEEKLY_MODERATE_MINUTES_OPTIMAL = 300

    // FAO/WHO/UNU (2004) thermochemical kilocalorie to megajoule factor
    const val KCAL_TO_MEGAJOULES = 0.004184
    const val WHO_EQUILIBRIUM_TOLERANCE_KCAL = 100

    enum class WhoBmiCategory(
        val label: String,
        val rangeLabel: String
    ) {
        UNDERWEIGHT("Underweight", "< 18.5"),
        NORMAL("Normal weight", "18.5 – 24.9"),
        OVERWEIGHT("Overweight", "25.0 – 29.9"),
        OBESITY_CLASS_1("Obesity Class I", "30.0 – 34.9"),
        OBESITY_CLASS_2("Obesity Class II", "35.0 – 39.9"),
        OBESITY_CLASS_3("Obesity Class III", ">= 40.0")
    }

    enum class WhoActivityStatus(val label: String) {
        BELOW_TARGET("Below WHO 150 min/wk target"),
        MEETS_MINIMUM("Meets WHO 150+ min/wk goal"),
        OPTIMAL("Meets WHO 300+ min/wk optimal goal")
    }

    enum class WhoEnergyBalanceStatus(val label: String) {
        NO_TARGET("No daily target configured"),
        SEVERE_DEFICIT("Below WHO Safe Energy Floor"),
        MODERATE_DEFICIT("Negative Balance (Deficit)"),
        BALANCED("WHO Energy Equilibrium"),
        SURPLUS("Positive Balance (Surplus)")
    }

    data class WhoEnergyBalanceAssessment(
        val consumedCalories: Int,
        val activeBurnCalories: Int,
        val netCalories: Int,
        val dailyTargetCalories: Int,
        val consumedMegajoules: Double,
        val activeBurnMegajoules: Double,
        val netMegajoules: Double,
        val targetMegajoules: Double,
        val deltaFromTargetKcal: Int,
        val percentOfTarget: Int,
        val whoSafeFloorKcal: Int,
        val status: WhoEnergyBalanceStatus,
        val guidanceText: String
    )

    data class WhoBmiAssessment(
        val bmi: Double,
        val category: WhoBmiCategory,
        val minHealthyWeightKg: Double,
        val maxHealthyWeightKg: Double,
        val targetBmi: Double?,
        val targetCategory: WhoBmiCategory?,
        val isTargetBelowHealthyFloor: Boolean
    )

    data class WhoNutritionTargetAssessment(
        val fatPercent: Int,
        val meetsFatCap: Boolean,
        val proteinTargetGrams: Int,
        val proteinMinimumGrams: Int,
        val proteinGramsPerKg: Double,
        val meetsProteinMinimum: Boolean,
        val guidanceNotes: List<String>
    )

    data class WhoDailyIntakeAssessment(
        val hasLoggedMeals: Boolean,
        val actualEnergyKcal: Double,
        val fatPercentOfEnergy: Double,
        val carbsPercentOfEnergy: Double,
        val proteinPercentOfEnergy: Double,
        val meetsFatCap: Boolean,
        val proteinMinimumGrams: Int,
        val meetsProteinMinimum: Boolean
    )

    data class WhoWeeklyActivityAssessment(
        val weeklyStepsTotal: Int,
        val totalWalkingMinutes: Int,
        val moderateIntensityMinutes: Int,
        val walkingPaceUsed: WalkingPace,
        val countsTowardModerateTarget: Boolean,
        val minimumGoalMinutes: Int,
        val optimalGoalMinutes: Int,
        val progressFraction: Float,
        val status: WhoActivityStatus
    )

    fun calculateBmi(weightKg: Double, heightCm: Double): Double {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
        return weightKg.coerceAtLeast(1.0) / heightM.pow(2)
    }

    fun classifyBmi(bmi: Double): WhoBmiCategory {
        return when {
            bmi < BMI_UNDERWEIGHT_MAX -> WhoBmiCategory.UNDERWEIGHT
            bmi < BMI_NORMAL_MAX -> WhoBmiCategory.NORMAL
            bmi < BMI_OVERWEIGHT_MAX -> WhoBmiCategory.OVERWEIGHT
            bmi < BMI_OBESITY_1_MAX -> WhoBmiCategory.OBESITY_CLASS_1
            bmi < BMI_OBESITY_2_MAX -> WhoBmiCategory.OBESITY_CLASS_2
            else -> WhoBmiCategory.OBESITY_CLASS_3
        }
    }

    fun healthyWeightRangeKg(heightCm: Double): Pair<Double, Double> {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
        val h2 = heightM.pow(2)
        return (WHO_HEALTHY_BMI_MIN * h2) to (WHO_HEALTHY_BMI_MAX * h2)
    }

    fun assessBmi(
        weightKg: Double,
        heightCm: Double,
        targetWeightKg: Double? = null
    ): WhoBmiAssessment {
        val bmi = calculateBmi(weightKg, heightCm)
        val category = classifyBmi(bmi)
        val (minHealthyKg, maxHealthyKg) = healthyWeightRangeKg(heightCm)

        val targetBmi = targetWeightKg?.takeIf { it > 0.0 }?.let { calculateBmi(it, heightCm) }
        val targetCategory = targetBmi?.let { classifyBmi(it) }
        val isTargetBelowHealthyFloor = targetBmi != null && targetBmi < BMI_UNDERWEIGHT_MAX

        return WhoBmiAssessment(
            bmi = bmi,
            category = category,
            minHealthyWeightKg = minHealthyKg,
            maxHealthyWeightKg = maxHealthyKg,
            targetBmi = targetBmi,
            targetCategory = targetCategory,
            isTargetBelowHealthyFloor = isTargetBelowHealthyFloor
        )
    }

    fun assessTargetNutrition(
        macroTargets: MacroTargets,
        weightKg: Double
    ): WhoNutritionTargetAssessment {
        val safeWeightKg = weightKg.coerceAtLeast(30.0)
        val proteinMinimumGrams = (safeWeightKg * WHO_MIN_PROTEIN_GRAMS_PER_KG).roundToInt()
        val proteinGramsPerKg = macroTargets.proteinGrams / safeWeightKg
        val meetsProteinMinimum = macroTargets.proteinGrams >= proteinMinimumGrams
        val meetsFatCap = macroTargets.fatPercent <= WHO_MAX_FAT_ENERGY_PERCENT

        val notes = buildList {
            if (meetsFatCap) {
                add("Total fat target (${macroTargets.fatPercent}%) meets WHO <= 30% energy guidance.")
            } else {
                add("WHO Healthy Diet advises keeping total fat <= 30% of total energy (currently ${macroTargets.fatPercent}%).")
            }
            if (meetsProteinMinimum) {
                add("Protein target (${macroTargets.proteinGrams} g) meets WHO/FAO/UNU >= 0.83 g/kg ($proteinMinimumGrams g/day).")
            } else {
                add("WHO/FAO/UNU recommends at least $proteinMinimumGrams g/day protein (0.83 g/kg) for adults.")
            }
        }

        return WhoNutritionTargetAssessment(
            fatPercent = macroTargets.fatPercent,
            meetsFatCap = meetsFatCap,
            proteinTargetGrams = macroTargets.proteinGrams,
            proteinMinimumGrams = proteinMinimumGrams,
            proteinGramsPerKg = proteinGramsPerKg,
            meetsProteinMinimum = meetsProteinMinimum,
            guidanceNotes = notes
        )
    }

    fun assessDailyIntake(
        totals: DailyMacroTotals,
        weightKg: Double
    ): WhoDailyIntakeAssessment {
        val safeWeightKg = weightKg.coerceAtLeast(30.0)
        val proteinMinimumGrams = (safeWeightKg * WHO_MIN_PROTEIN_GRAMS_PER_KG).roundToInt()
        val proteinKcal = totals.proteinGrams * 4.0
        val carbsKcal = totals.carbsGrams * 4.0
        val fatKcal = totals.fatGrams * 9.0
        val macroKcalSum = proteinKcal + carbsKcal + fatKcal
        val energyDenominator = when {
            macroKcalSum > 0.0 -> macroKcalSum
            totals.calories > 0 -> totals.calories.toDouble()
            else -> 0.0
        }
        val hasLoggedMeals = totals.calories > 0 || macroKcalSum > 0.0

        val fatPct = if (energyDenominator > 0.0) (fatKcal / energyDenominator) * 100.0 else 0.0
        val carbsPct = if (energyDenominator > 0.0) (carbsKcal / energyDenominator) * 100.0 else 0.0
        val proteinPct = if (energyDenominator > 0.0) (proteinKcal / energyDenominator) * 100.0 else 0.0

        return WhoDailyIntakeAssessment(
            hasLoggedMeals = hasLoggedMeals,
            actualEnergyKcal = energyDenominator,
            fatPercentOfEnergy = fatPct,
            carbsPercentOfEnergy = carbsPct,
            proteinPercentOfEnergy = proteinPct,
            meetsFatCap = !hasLoggedMeals || fatPct <= WHO_MAX_FAT_ENERGY_PERCENT,
            proteinMinimumGrams = proteinMinimumGrams,
            meetsProteinMinimum = totals.proteinGrams >= safeWeightKg * WHO_MIN_PROTEIN_GRAMS_PER_KG
        )
    }

    fun assessWeeklyActivity(
        stepsHistory: List<DailyStepsEntity>,
        weightKg: Double,
        heightCm: Double,
        sex: Sex,
        pace: WalkingPace,
        referenceDateIso: String = DateUtils.todayIso()
    ): WhoWeeklyActivityAssessment {
        val windowStart = DateUtils.addDays(referenceDateIso, -6)
        val weekEntries = stepsHistory.filter { it.dateIso in windowStart..referenceDateIso }

        val totalSteps = weekEntries.sumOf { it.steps.coerceAtLeast(0) }
        val totalWalkingMinutes = StepCalorieCalculator.calculate(
            steps = totalSteps,
            weightKg = weightKg,
            heightCm = heightCm,
            sex = sex,
            pace = pace
        ).durationMinutes.roundToInt()

        val countsTowardModerate = pace.met >= WHO_MODERATE_INTENSITY_MET_MIN
        val moderateMinutes = if (countsTowardModerate) totalWalkingMinutes else 0

        val status = when {
            moderateMinutes >= WHO_WEEKLY_MODERATE_MINUTES_OPTIMAL -> WhoActivityStatus.OPTIMAL
            moderateMinutes >= WHO_WEEKLY_MODERATE_MINUTES_MIN -> WhoActivityStatus.MEETS_MINIMUM
            else -> WhoActivityStatus.BELOW_TARGET
        }

        return WhoWeeklyActivityAssessment(
            weeklyStepsTotal = totalSteps,
            totalWalkingMinutes = totalWalkingMinutes,
            moderateIntensityMinutes = moderateMinutes,
            walkingPaceUsed = pace,
            countsTowardModerateTarget = countsTowardModerate,
            minimumGoalMinutes = WHO_WEEKLY_MODERATE_MINUTES_MIN,
            optimalGoalMinutes = WHO_WEEKLY_MODERATE_MINUTES_OPTIMAL,
            progressFraction = (moderateMinutes.toFloat() / WHO_WEEKLY_MODERATE_MINUTES_MIN.toFloat()).coerceIn(0f, 1f),
            status = status
        )
    }

    fun kcalToMegajoules(kcal: Int): Double = kcal * KCAL_TO_MEGAJOULES

    fun assessEnergyBalance(
        consumedCalories: Int,
        activeBurnCalories: Int,
        dailyTargetCalories: Int,
        bmrCalories: Int = 0,
        sex: Sex = Sex.MALE
    ): WhoEnergyBalanceAssessment {
        val safeConsumed = consumedCalories.coerceAtLeast(0)
        val safeBurn = activeBurnCalories.coerceAtLeast(0)
        val netCalories = safeConsumed - safeBurn
        val whoSafeFloor = when (sex) {
            Sex.FEMALE -> CalorieCalculator.MIN_SAFE_CALORIES_FEMALE
            Sex.MALE -> CalorieCalculator.MIN_SAFE_CALORIES_MALE
        }
        val deltaFromTarget = if (dailyTargetCalories > 0) netCalories - dailyTargetCalories else 0
        val percentOfTarget = if (dailyTargetCalories > 0) {
            ((netCalories.toDouble() / dailyTargetCalories.toDouble()) * 100.0).roundToInt()
        } else {
            0
        }

        val status = when {
            dailyTargetCalories <= 0 -> WhoEnergyBalanceStatus.NO_TARGET
            safeConsumed > 0 && (
                netCalories < whoSafeFloor ||
                    (bmrCalories > 0 && netCalories < (bmrCalories * 0.85).roundToInt())
                ) -> WhoEnergyBalanceStatus.SEVERE_DEFICIT
            abs(deltaFromTarget) <= WHO_EQUILIBRIUM_TOLERANCE_KCAL -> WhoEnergyBalanceStatus.BALANCED
            deltaFromTarget < -WHO_EQUILIBRIUM_TOLERANCE_KCAL -> WhoEnergyBalanceStatus.MODERATE_DEFICIT
            else -> WhoEnergyBalanceStatus.SURPLUS
        }

        val guidanceText = when (status) {
            WhoEnergyBalanceStatus.NO_TARGET ->
                "Set a daily energy target in the Calculator to evaluate WHO energy balance (kcal & MJ)."
            WhoEnergyBalanceStatus.SEVERE_DEFICIT ->
                "Net energy ($netCalories kcal) is below the adult adequacy floor ($whoSafeFloor kcal). " +
                    "WHO/FAO guidelines advise avoiding severe energy restriction."
            WhoEnergyBalanceStatus.BALANCED ->
                "Net energy is within ±$WHO_EQUILIBRIUM_TOLERANCE_KCAL kcal of your target, matching WHO energy equilibrium."
            WhoEnergyBalanceStatus.MODERATE_DEFICIT ->
                if (safeConsumed == 0) {
                    "Log meals to evaluate your daily intake against active expenditure and target."
                } else {
                    "Net energy is ${abs(deltaFromTarget)} kcal below target while remaining above the $whoSafeFloor kcal floor."
                }
            WhoEnergyBalanceStatus.SURPLUS ->
                "Net energy exceeds your daily target by +$deltaFromTarget kcal (+${
                    String.format(java.util.Locale.US, "%.2f", kcalToMegajoules(deltaFromTarget))
                } MJ)."
        }

        return WhoEnergyBalanceAssessment(
            consumedCalories = safeConsumed,
            activeBurnCalories = safeBurn,
            netCalories = netCalories,
            dailyTargetCalories = dailyTargetCalories,
            consumedMegajoules = kcalToMegajoules(safeConsumed),
            activeBurnMegajoules = kcalToMegajoules(safeBurn),
            netMegajoules = kcalToMegajoules(netCalories),
            targetMegajoules = kcalToMegajoules(dailyTargetCalories),
            deltaFromTargetKcal = deltaFromTarget,
            percentOfTarget = percentOfTarget,
            whoSafeFloorKcal = whoSafeFloor,
            status = status,
            guidanceText = guidanceText
        )
    }
}
