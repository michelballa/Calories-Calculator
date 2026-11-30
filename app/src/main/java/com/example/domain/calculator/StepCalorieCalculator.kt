package com.example.domain.calculator

import com.example.domain.model.Sex
import com.example.domain.model.StepBurnResult
import com.example.domain.model.WalkingPace
import kotlin.math.roundToInt

/**
 * Calculates distance and walking energy expenditure using international
 * ACSM (American College of Sports Medicine) metabolic equations and
 * the Adult Compendium of Physical Activities (MET values).
 *
 * Gross kcal/min = (MET * 3.5 * bodyWeightKg) / 200
 * Net active kcal/min = ((MET - 1.0) * 3.5 * bodyWeightKg) / 200
 */
object StepCalorieCalculator {

    private const val MALE_STRIDE_RATIO = 0.415
    private const val FEMALE_STRIDE_RATIO = 0.413
    private const val KM_TO_MILES = 0.621371

    fun strideLengthMeters(heightCm: Double, sex: Sex): Double {
        val ratio = when (sex) {
            Sex.MALE -> MALE_STRIDE_RATIO
            Sex.FEMALE -> FEMALE_STRIDE_RATIO
        }
        return (heightCm.coerceAtLeast(90.0) * ratio) / 100.0
    }

    fun paceFromCadence(stepsPerMinute: Int): WalkingPace {
        return when {
            stepsPerMinute <= 0 -> WalkingPace.MODERATE
            stepsPerMinute < 90 -> WalkingPace.CASUAL
            stepsPerMinute <= 110 -> WalkingPace.MODERATE
            else -> WalkingPace.BRISK
        }
    }

    fun calculate(
        steps: Int,
        weightKg: Double,
        heightCm: Double,
        sex: Sex,
        pace: WalkingPace = WalkingPace.MODERATE
    ): StepBurnResult {
        val safeSteps = steps.coerceAtLeast(0)
        if (safeSteps == 0) {
            return StepBurnResult(
                steps = 0,
                distanceKm = 0.0,
                distanceMiles = 0.0,
                durationMinutes = 0.0,
                netActiveCalories = 0,
                grossCalories = 0,
                pace = pace
            )
        }

        val safeWeightKg = weightKg.coerceAtLeast(30.0)
        val strideMeters = strideLengthMeters(heightCm, sex)
        val distanceKm = (safeSteps * strideMeters) / 1000.0
        val distanceMiles = distanceKm * KM_TO_MILES
        val durationMinutes = safeSteps / pace.stepsPerMinute

        val grossKcalPerMin = (pace.met * 3.5 * safeWeightKg) / 200.0
        val netKcalPerMin = ((pace.met - 1.0).coerceAtLeast(0.0) * 3.5 * safeWeightKg) / 200.0

        return StepBurnResult(
            steps = safeSteps,
            distanceKm = distanceKm,
            distanceMiles = distanceMiles,
            durationMinutes = durationMinutes,
            netActiveCalories = (netKcalPerMin * durationMinutes).roundToInt(),
            grossCalories = (grossKcalPerMin * durationMinutes).roundToInt(),
            pace = pace
        )
    }
}
