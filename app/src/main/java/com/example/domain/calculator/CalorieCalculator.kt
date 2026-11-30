package com.example.domain.calculator

import com.example.domain.model.BmrFormula
import com.example.domain.model.CalculatorInput
import com.example.domain.model.CalorieCalculationResult
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.MacroTargets
import com.example.domain.model.Sex
import com.example.domain.model.WeightGoal
import kotlin.math.floor
import kotlin.math.roundToInt

object CalorieCalculator {

    const val MIN_ADULT_AGE = 18
    const val MAX_ADULT_AGE = 120
    const val MIN_HEIGHT_CM = 90.0
    const val MAX_HEIGHT_CM = 250.0
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 350.0
    const val MIN_BODY_FAT = 3.0
    const val MAX_BODY_FAT = 70.0

    const val MIN_SAFE_CALORIES_FEMALE = 1200
    const val MIN_SAFE_CALORIES_MALE = 1500

    private const val KG_PER_LB = 0.45359237
    private const val CM_PER_INCH = 2.54

    fun lbToKg(lb: Double): Double = lb * KG_PER_LB

    fun kgToLb(kg: Double): Double = kg / KG_PER_LB

    fun feetInchesToCm(feet: Int, inches: Double): Double =
        ((feet * 12.0) + inches) * CM_PER_INCH

    fun cmToFeetAndInches(cm: Double): Pair<Int, Double> {
        val totalInches = cm / CM_PER_INCH
        val feet = floor(totalInches / 12.0).toInt()
        val inches = totalInches - (feet * 12.0)
        return feet to inches
    }

    fun calculateBmr(
        sex: Sex,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        formula: BmrFormula,
        bodyFatPercent: Double? = null
    ): Double {
        return when (formula) {
            BmrFormula.MIFFLIN_ST_JEOR -> {
                val base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age)
                when (sex) {
                    Sex.MALE -> base + 5.0
                    Sex.FEMALE -> base - 161.0
                }
            }
            BmrFormula.WHO_FAO_UNU -> {
                // FAO/WHO/UNU (1985/2004) Schofield adult weight-only BMR equations
                when (sex) {
                    Sex.MALE -> when {
                        age < 30 -> (15.3 * weightKg) + 679.0
                        age < 60 -> (11.6 * weightKg) + 879.0
                        else -> (13.5 * weightKg) + 487.0
                    }
                    Sex.FEMALE -> when {
                        age < 30 -> (14.7 * weightKg) + 496.0
                        age < 60 -> (8.7 * weightKg) + 829.0
                        else -> (10.5 * weightKg) + 596.0
                    }
                }
            }
            BmrFormula.REVISED_HARRIS_BENEDICT -> {
                when (sex) {
                    Sex.MALE -> 88.362 + (13.397 * weightKg) + (4.799 * heightCm) - (5.677 * age)
                    Sex.FEMALE -> 447.593 + (9.247 * weightKg) + (3.098 * heightCm) - (4.330 * age)
                }
            }
            BmrFormula.KATCH_MCARDLE -> {
                val bf = requireNotNull(bodyFatPercent) {
                    "Body fat percentage is required for Katch-McArdle."
                }
                val leanBodyMassKg = weightKg * (1.0 - (bf / 100.0))
                370.0 + (21.6 * leanBodyMassKg)
            }
        }
    }

    fun calculateMacros(
        dailyCalories: Int,
        distribution: MacroDistribution = MacroDistribution()
    ): MacroTargets {
        require(distribution.isValid) {
            "Macronutrient percentages must sum to 100%."
        }
        val proteinCalories = dailyCalories * (distribution.proteinPercent / 100.0)
        val carbsCalories = dailyCalories * (distribution.carbsPercent / 100.0)
        val fatCalories = dailyCalories * (distribution.fatPercent / 100.0)

        return MacroTargets(
            proteinGrams = (proteinCalories / 4.0).roundToInt(),
            carbsGrams = (carbsCalories / 4.0).roundToInt(),
            fatGrams = (fatCalories / 9.0).roundToInt(),
            proteinPercent = distribution.proteinPercent,
            carbsPercent = distribution.carbsPercent,
            fatPercent = distribution.fatPercent
        )
    }

    fun calculate(input: CalculatorInput): CalculationOutcome {
        if (input.age < MIN_ADULT_AGE) {
            return CalculationOutcome.ValidationError(
                "CalorieFit uses adult metabolic formulas intended for ages 18 and older. " +
                    "Please consult a healthcare professional or pediatrician for youth nutrition guidance."
            )
        }
        if (input.age > MAX_ADULT_AGE) {
            return CalculationOutcome.ValidationError("Please enter a valid age between 18 and 120.")
        }
        if (input.heightCm !in MIN_HEIGHT_CM..MAX_HEIGHT_CM) {
            return CalculationOutcome.ValidationError("Please enter a realistic adult height.")
        }
        if (input.weightKg !in MIN_WEIGHT_KG..MAX_WEIGHT_KG) {
            return CalculationOutcome.ValidationError("Please enter a realistic adult weight.")
        }
        if (input.formula == BmrFormula.KATCH_MCARDLE) {
            val bf = input.bodyFatPercent
            if (bf == null || bf !in MIN_BODY_FAT..MAX_BODY_FAT) {
                return CalculationOutcome.ValidationError(
                    "Katch-McArdle requires a valid body fat percentage between 3% and 70%."
                )
            }
        }
        if (!input.macroDistribution.isValid) {
            return CalculationOutcome.ValidationError(
                "Macronutrient percentages must add up to exactly 100%."
            )
        }

        val rawBmr = calculateBmr(
            sex = input.sex,
            age = input.age,
            heightCm = input.heightCm,
            weightKg = input.weightKg,
            formula = input.formula,
            bodyFatPercent = input.bodyFatPercent
        )
        val bmr = rawBmr.roundToInt()
        val tdee = (rawBmr * input.activityLevel.multiplier).roundToInt()

        val desiredDelta = when (input.weightGoal) {
            WeightGoal.LOSE -> -input.goalPace.deltaKcal
            WeightGoal.MAINTAIN -> 0
            WeightGoal.GAIN -> when (input.goalPace) {
                GoalPace.MILD -> 250
                GoalPace.MODERATE -> 400
            }
        }

        val rawTarget = tdee + desiredDelta
        val safeFloor = when (input.sex) {
            Sex.MALE -> MIN_SAFE_CALORIES_MALE
            Sex.FEMALE -> MIN_SAFE_CALORIES_FEMALE
        }

        var safeguardApplied = false
        var safeguardReason: String? = null
        val finalTarget = if (input.weightGoal == WeightGoal.LOSE && rawTarget < safeFloor) {
            safeguardApplied = true
            safeguardReason = "Conservative safety floor applied: targets below $safeFloor kcal/day " +
                "are raised to protect nutritional adequacy."
            if (tdee < safeFloor) tdee else safeFloor
        } else if (rawTarget < safeFloor && input.weightGoal == WeightGoal.MAINTAIN && tdee < safeFloor) {
            safeguardApplied = true
            safeguardReason = "Your estimated maintenance is below standard adult minimums ($safeFloor kcal/day). " +
                "Verify your inputs or consult a healthcare provider."
            rawTarget.coerceAtLeast(1000)
        } else {
            rawTarget
        }

        val effectiveDifference = finalTarget - tdee
        val macroTargets = calculateMacros(finalTarget, input.macroDistribution)

        return CalculationOutcome.Success(
            CalorieCalculationResult(
                bmr = bmr,
                tdee = tdee,
                dailyCalorieTarget = finalTarget,
                calorieDifference = effectiveDifference,
                weightGoal = input.weightGoal,
                formulaUsed = input.formula,
                macroTargets = macroTargets,
                safeguardApplied = safeguardApplied,
                safeguardReason = safeguardReason,
                age = input.age,
                weightKg = input.weightKg,
                heightCm = input.heightCm,
                targetWeightKg = input.targetWeightKg
            )
        )
    }

    sealed interface CalculationOutcome {
        data class Success(val result: CalorieCalculationResult) : CalculationOutcome
        data class ValidationError(val message: String) : CalculationOutcome
    }
}
