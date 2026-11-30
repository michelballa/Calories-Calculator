package com.example

import com.example.domain.calculator.CalorieCalculator
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.CalculatorInput
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.Sex
import com.example.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieCalculatorTest {

    @Test
    fun `mifflin st jeor male bmr and tdee match expected math`() {
        // 10*70 + 6.25*175 - 5*28 + 5 = 700 + 1093.75 - 140 + 5 = 1658.75 -> 1659
        // TDEE (Moderately Active 1.55) = 1658.75 * 1.55 = 2571.0625 -> 2571
        val input = CalculatorInput(
            sex = Sex.MALE,
            age = 28,
            heightCm = 175.0,
            weightKg = 70.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            weightGoal = WeightGoal.MAINTAIN,
            formula = BmrFormula.MIFFLIN_ST_JEOR
        )
        val outcome = CalorieCalculator.calculate(input)
        assertTrue(outcome is CalorieCalculator.CalculationOutcome.Success)
        val result = (outcome as CalorieCalculator.CalculationOutcome.Success).result

        assertEquals(1659, result.bmr)
        assertEquals(2571, result.tdee)
        assertEquals(2571, result.dailyCalorieTarget)
        assertEquals(0, result.calorieDifference)
        assertFalse(result.safeguardApplied)
    }

    @Test
    fun `mifflin st jeor female bmr and lose weight deficit`() {
        // 10*60 + 6.25*165 - 5*30 - 161 = 600 + 1031.25 - 150 - 161 = 1320.25 -> 1320
        // TDEE (Lightly Active 1.375) = 1320.25 * 1.375 = 1815.34 -> 1815
        // Moderate Lose (-500) = 1315
        val input = CalculatorInput(
            sex = Sex.FEMALE,
            age = 30,
            heightCm = 165.0,
            weightKg = 60.0,
            activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
            weightGoal = WeightGoal.LOSE,
            goalPace = GoalPace.MODERATE
        )
        val outcome = CalorieCalculator.calculate(input)
        assertTrue(outcome is CalorieCalculator.CalculationOutcome.Success)
        val result = (outcome as CalorieCalculator.CalculationOutcome.Success).result

        assertEquals(1320, result.bmr)
        assertEquals(1815, result.tdee)
        assertEquals(1315, result.dailyCalorieTarget)
        assertEquals(-500, result.calorieDifference)
        assertFalse(result.safeguardApplied)
    }

    @Test
    fun `revised harris benedict and katch mcardle formulas calculate accurately`() {
        val hbMale = CalorieCalculator.calculateBmr(
            sex = Sex.MALE,
            age = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            formula = BmrFormula.REVISED_HARRIS_BENEDICT
        )
        // 88.362 + (13.397*80) + (4.799*180) - (5.677*30) = 88.362 + 1071.76 + 863.82 - 170.31 = 1853.632
        assertEquals(1853.632, hbMale, 0.01)

        val katch = CalorieCalculator.calculateBmr(
            sex = Sex.FEMALE,
            age = 25,
            heightCm = 165.0,
            weightKg = 65.0,
            formula = BmrFormula.KATCH_MCARDLE,
            bodyFatPercent = 20.0
        )
        // LBM = 65 * 0.80 = 52; BMR = 370 + 21.6 * 52 = 1493.2
        assertEquals(1493.2, katch, 0.01)
    }

    @Test
    fun `katch mcardle without body fat returns validation error`() {
        val outcome = CalorieCalculator.calculate(
            CalculatorInput(
                formula = BmrFormula.KATCH_MCARDLE,
                bodyFatPercent = null
            )
        )
        assertTrue(outcome is CalorieCalculator.CalculationOutcome.ValidationError)
    }

    @Test
    fun `conservative safety floor prevents dangerously low female and male targets`() {
        val femaleLow = CalorieCalculator.calculate(
            CalculatorInput(
                sex = Sex.FEMALE,
                age = 45,
                heightCm = 152.0,
                weightKg = 48.0,
                activityLevel = ActivityLevel.SEDENTARY,
                weightGoal = WeightGoal.LOSE,
                goalPace = GoalPace.MODERATE
            )
        ) as CalorieCalculator.CalculationOutcome.Success

        assertTrue(femaleLow.result.safeguardApplied)
        assertTrue(femaleLow.result.dailyCalorieTarget >= CalorieCalculator.MIN_SAFE_CALORIES_FEMALE)

        val maleLow = CalorieCalculator.calculate(
            CalculatorInput(
                sex = Sex.MALE,
                age = 50,
                heightCm = 165.0,
                weightKg = 55.0,
                activityLevel = ActivityLevel.SEDENTARY,
                weightGoal = WeightGoal.LOSE,
                goalPace = GoalPace.MODERATE
            )
        ) as CalorieCalculator.CalculationOutcome.Success

        assertTrue(maleLow.result.safeguardApplied)
        assertTrue(maleLow.result.dailyCalorieTarget >= CalorieCalculator.MIN_SAFE_CALORIES_MALE)
    }

    @Test
    fun `underage user under 18 triggers adult calculator warning`() {
        val outcome = CalorieCalculator.calculate(
            CalculatorInput(age = 16)
        )
        assertTrue(outcome is CalorieCalculator.CalculationOutcome.ValidationError)
    }

    @Test
    fun `macro calculations follow 4-4-9 kcal per gram rules and enforce 100 percent sum`() {
        val macros = CalorieCalculator.calculateMacros(
            dailyCalories = 2000,
            distribution = MacroDistribution(30, 40, 30)
        )
        // P: 600/4 = 150g, C: 800/4 = 200g, F: 600/9 = 66.67 -> 67g
        assertEquals(150, macros.proteinGrams)
        assertEquals(200, macros.carbsGrams)
        assertEquals(67, macros.fatGrams)

        val invalidMacrosOutcome = CalorieCalculator.calculate(
            CalculatorInput(macroDistribution = MacroDistribution(30, 30, 30))
        )
        assertTrue(invalidMacrosOutcome is CalorieCalculator.CalculationOutcome.ValidationError)
    }

    @Test
    fun `metric and imperial unit conversions round trip accurately`() {
        val kg = CalorieCalculator.lbToKg(154.324)
        assertEquals(70.0, kg, 0.05)

        val lb = CalorieCalculator.kgToLb(70.0)
        assertEquals(154.324, lb, 0.05)

        val cm = CalorieCalculator.feetInchesToCm(5, 9.0)
        assertEquals(175.26, cm, 0.01)

        val (ft, inch) = CalorieCalculator.cmToFeetAndInches(175.26)
        assertEquals(5, ft)
        assertEquals(9.0, inch, 0.05)
    }
}
