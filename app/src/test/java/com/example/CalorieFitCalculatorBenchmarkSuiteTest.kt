package com.example

import com.example.domain.calculator.BmiCalculatorModule
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.CalculatorInput
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.Sex
import com.example.domain.model.UnitSystem
import com.example.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Benchmark verification suite for CalorieFit metabolic, macronutrient, and WHO BMI calculations.
 *
 * Verifies:
 * - Mifflin-St Jeor (1990) BMR & TDEE across male/female reference profiles and activity factors
 * - Revised Harris-Benedict (Roza & Shizgal, 1984) BMR & TDEE across male/female reference profiles
 * - Atwater (4/4/9 kcal/g) macronutrient gram & energy targets across diverse splits
 * - WHO adult BMI classification, cutoffs, healthy weight ranges, BMI Prime, Ponderal Index, and unit parity
 */
class CalorieFitCalculatorBenchmarkSuiteTest {

    // -------------------------------------------------------------------------
    // 1. Mifflin-St Jeor (1990) Benchmarks
    // -------------------------------------------------------------------------

    @Test
    fun `mifflin st jeor male benchmarks match published equation`() {
        // Formula: 10*W + 6.25*H - 5*A + 5
        data class Benchmark(val age: Int, val heightCm: Double, val weightKg: Double, val expectedBmr: Double)

        val cases = listOf(
            // 10*70 + 6.25*175 - 5*28 + 5 = 700 + 1093.75 - 140 + 5 = 1658.75
            Benchmark(age = 28, heightCm = 175.0, weightKg = 70.0, expectedBmr = 1658.75),
            // 10*85 + 6.25*180 - 5*35 + 5 = 850 + 1125 - 175 + 5 = 1805.0
            Benchmark(age = 35, heightCm = 180.0, weightKg = 85.0, expectedBmr = 1805.0),
            // 10*95 + 6.25*182 - 5*52 + 5 = 950 + 1137.5 - 260 + 5 = 1832.5
            Benchmark(age = 52, heightCm = 182.0, weightKg = 95.0, expectedBmr = 1832.5),
            // 10*64 + 6.25*168 - 5*68 + 5 = 640 + 1050 - 340 + 5 = 1355.0
            Benchmark(age = 68, heightCm = 168.0, weightKg = 64.0, expectedBmr = 1355.0)
        )

        cases.forEach { case ->
            val actual = CalorieCalculator.calculateBmr(
                sex = Sex.MALE,
                age = case.age,
                heightCm = case.heightCm,
                weightKg = case.weightKg,
                formula = BmrFormula.MIFFLIN_ST_JEOR
            )
            assertEquals(
                "Mifflin male BMR mismatch for age=${case.age}, h=${case.heightCm}, w=${case.weightKg}",
                case.expectedBmr,
                actual,
                0.001
            )
        }
    }

    @Test
    fun `mifflin st jeor female benchmarks match published equation`() {
        // Formula: 10*W + 6.25*H - 5*A - 161
        data class Benchmark(val age: Int, val heightCm: Double, val weightKg: Double, val expectedBmr: Double)

        val cases = listOf(
            // 10*55 + 6.25*160 - 5*25 - 161 = 550 + 1000 - 125 - 161 = 1264.0
            Benchmark(age = 25, heightCm = 160.0, weightKg = 55.0, expectedBmr = 1264.0),
            // 10*60 + 6.25*165 - 5*30 - 161 = 600 + 1031.25 - 150 - 161 = 1320.25
            Benchmark(age = 30, heightCm = 165.0, weightKg = 60.0, expectedBmr = 1320.25),
            // 10*72 + 6.25*170 - 5*45 - 161 = 720 + 1062.5 - 225 - 161 = 1396.5
            Benchmark(age = 45, heightCm = 170.0, weightKg = 72.0, expectedBmr = 1396.5),
            // 10*62 + 6.25*158 - 5*70 - 161 = 620 + 987.5 - 350 - 161 = 1096.5
            Benchmark(age = 70, heightCm = 158.0, weightKg = 62.0, expectedBmr = 1096.5)
        )

        cases.forEach { case ->
            val actual = CalorieCalculator.calculateBmr(
                sex = Sex.FEMALE,
                age = case.age,
                heightCm = case.heightCm,
                weightKg = case.weightKg,
                formula = BmrFormula.MIFFLIN_ST_JEOR
            )
            assertEquals(
                "Mifflin female BMR mismatch for age=${case.age}, h=${case.heightCm}, w=${case.weightKg}",
                case.expectedBmr,
                actual,
                0.001
            )
        }
    }

    @Test
    fun `mifflin st jeor applies all activity multipliers and goal deltas accurately`() {
        // Base BMR = 1658.75 kcal (Male, 28, 175 cm, 70 kg)
        val expectedTdeeByLevel = mapOf(
            ActivityLevel.SEDENTARY to 1991,          // 1658.75 * 1.2 = 1990.5 -> 1991
            ActivityLevel.LIGHTLY_ACTIVE to 2281,     // 1658.75 * 1.375 = 2280.78 -> 2281
            ActivityLevel.MODERATELY_ACTIVE to 2571,  // 1658.75 * 1.55 = 2571.06 -> 2571
            ActivityLevel.VERY_ACTIVE to 2861,        // 1658.75 * 1.725 = 2861.34 -> 2861
            ActivityLevel.EXTRA_ACTIVE to 3152        // 1658.75 * 1.9 = 3151.625 -> 3152
        )

        expectedTdeeByLevel.forEach { (level, expectedTdee) ->
            val outcome = CalorieCalculator.calculate(
                CalculatorInput(
                    sex = Sex.MALE,
                    age = 28,
                    heightCm = 175.0,
                    weightKg = 70.0,
                    activityLevel = level,
                    weightGoal = WeightGoal.MAINTAIN,
                    formula = BmrFormula.MIFFLIN_ST_JEOR
                )
            ) as CalorieCalculator.CalculationOutcome.Success
            assertEquals(1659, outcome.result.bmr)
            assertEquals("TDEE mismatch for $level", expectedTdee, outcome.result.tdee)
            assertEquals(expectedTdee, outcome.result.dailyCalorieTarget)
        }

        // Verify Mild & Moderate gain deltas on Moderately Active (TDEE = 2571)
        val mildGain = CalorieCalculator.calculate(
            CalculatorInput(
                sex = Sex.MALE,
                age = 28,
                heightCm = 175.0,
                weightKg = 70.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                weightGoal = WeightGoal.GAIN,
                goalPace = GoalPace.MILD,
                formula = BmrFormula.MIFFLIN_ST_JEOR
            )
        ) as CalorieCalculator.CalculationOutcome.Success
        assertEquals(2821, mildGain.result.dailyCalorieTarget)
        assertEquals(250, mildGain.result.calorieDifference)

        val moderateGain = CalorieCalculator.calculate(
            CalculatorInput(
                sex = Sex.MALE,
                age = 28,
                heightCm = 175.0,
                weightKg = 70.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                weightGoal = WeightGoal.GAIN,
                goalPace = GoalPace.MODERATE,
                formula = BmrFormula.MIFFLIN_ST_JEOR
            )
        ) as CalorieCalculator.CalculationOutcome.Success
        assertEquals(2971, moderateGain.result.dailyCalorieTarget)
        assertEquals(400, moderateGain.result.calorieDifference)
    }

    // -------------------------------------------------------------------------
    // 2. Revised Harris-Benedict (Roza & Shizgal, 1984) Benchmarks
    // -------------------------------------------------------------------------

    @Test
    fun `revised harris benedict male benchmarks match roza and shizgal 1984 equation`() {
        // Male: 88.362 + (13.397 * W) + (4.799 * H) - (5.677 * A)
        data class Benchmark(val age: Int, val heightCm: Double, val weightKg: Double, val expectedBmr: Double)

        val cases = listOf(
            // 88.362 + 13.397*70 + 4.799*175 - 5.677*25 = 88.362 + 937.79 + 839.825 - 141.925 = 1724.052
            Benchmark(age = 25, heightCm = 175.0, weightKg = 70.0, expectedBmr = 1724.052),
            // 88.362 + 13.397*80 + 4.799*180 - 5.677*30 = 88.362 + 1071.76 + 863.82 - 170.31 = 1853.632
            Benchmark(age = 30, heightCm = 180.0, weightKg = 80.0, expectedBmr = 1853.632),
            // 88.362 + 13.397*92 + 4.799*185 - 5.677*48 = 88.362 + 1232.524 + 887.815 - 272.496 = 1936.205
            Benchmark(age = 48, heightCm = 185.0, weightKg = 92.0, expectedBmr = 1936.205)
        )

        cases.forEach { case ->
            val actual = CalorieCalculator.calculateBmr(
                sex = Sex.MALE,
                age = case.age,
                heightCm = case.heightCm,
                weightKg = case.weightKg,
                formula = BmrFormula.REVISED_HARRIS_BENEDICT
            )
            assertEquals(
                "Revised Harris-Benedict male BMR mismatch for age=${case.age}",
                case.expectedBmr,
                actual,
                0.001
            )
        }
    }

    @Test
    fun `revised harris benedict female benchmarks match roza and shizgal 1984 equation`() {
        // Female: 447.593 + (9.247 * W) + (3.098 * H) - (4.330 * A)
        data class Benchmark(val age: Int, val heightCm: Double, val weightKg: Double, val expectedBmr: Double)

        val cases = listOf(
            // 447.593 + 9.247*55 + 3.098*162 - 4.330*24 = 447.593 + 508.585 + 501.876 - 103.920 = 1354.134
            Benchmark(age = 24, heightCm = 162.0, weightKg = 55.0, expectedBmr = 1354.134),
            // 447.593 + 9.247*60 + 3.098*165 - 4.330*30 = 447.593 + 554.820 + 511.170 - 129.900 = 1383.683
            Benchmark(age = 30, heightCm = 165.0, weightKg = 60.0, expectedBmr = 1383.683),
            // 447.593 + 9.247*68 + 3.098*170 - 4.330*40 = 447.593 + 628.796 + 526.660 - 173.200 = 1429.849
            Benchmark(age = 40, heightCm = 170.0, weightKg = 68.0, expectedBmr = 1429.849),
            // 447.593 + 9.247*63 + 3.098*160 - 4.330*65 = 447.593 + 582.561 + 495.680 - 281.450 = 1244.384
            Benchmark(age = 65, heightCm = 160.0, weightKg = 63.0, expectedBmr = 1244.384)
        )

        cases.forEach { case ->
            val actual = CalorieCalculator.calculateBmr(
                sex = Sex.FEMALE,
                age = case.age,
                heightCm = case.heightCm,
                weightKg = case.weightKg,
                formula = BmrFormula.REVISED_HARRIS_BENEDICT
            )
            assertEquals(
                "Revised Harris-Benedict female BMR mismatch for age=${case.age}",
                case.expectedBmr,
                actual,
                0.001
            )
        }
    }

    @Test
    fun `revised harris benedict end to end calculation computes tdee target and macros`() {
        // Female, 30y, 165 cm, 60 kg, Moderately Active (1.55), Lose Mild (-250)
        // BMR = 1383.683 -> 1384; TDEE = 1383.683 * 1.55 = 2144.70865 -> 2145
        // Target = 2145 - 250 = 1895 kcal
        // Macros 30/40/30 of 1895: P = 568.5/4 = 142g, C = 758/4 = 190g, F = 568.5/9 = 63g
        val outcome = CalorieCalculator.calculate(
            CalculatorInput(
                sex = Sex.FEMALE,
                age = 30,
                heightCm = 165.0,
                weightKg = 60.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                weightGoal = WeightGoal.LOSE,
                goalPace = GoalPace.MILD,
                formula = BmrFormula.REVISED_HARRIS_BENEDICT,
                macroDistribution = MacroDistribution(30, 40, 30)
            )
        )
        assertTrue(outcome is CalorieCalculator.CalculationOutcome.Success)
        val result = (outcome as CalorieCalculator.CalculationOutcome.Success).result

        assertEquals(BmrFormula.REVISED_HARRIS_BENEDICT, result.formulaUsed)
        assertEquals(1384, result.bmr)
        assertEquals(2145, result.tdee)
        assertEquals(1895, result.dailyCalorieTarget)
        assertEquals(-250, result.calorieDifference)
        assertFalse(result.safeguardApplied)
        assertEquals(142, result.macroTargets.proteinGrams)
        assertEquals(190, result.macroTargets.carbsGrams)
        assertEquals(63, result.macroTargets.fatGrams)
    }

    // -------------------------------------------------------------------------
    // 3. Macronutrient Calculation Benchmarks (Atwater 4 / 4 / 9 kcal/g)
    // -------------------------------------------------------------------------

    @Test
    fun `macronutrient targets match atwater 4-4-9 conversion across standard splits`() {
        data class MacroBenchmark(
            val calories: Int,
            val split: MacroDistribution,
            val expectedP: Int,
            val expectedC: Int,
            val expectedF: Int
        )

        val benchmarks = listOf(
            // Balanced 30/40/30 @ 2000 kcal -> 600/4=150, 800/4=200, 600/9=66.67->67
            MacroBenchmark(2000, MacroDistribution(30, 40, 30), 150, 200, 67),
            // WHO-compliant balanced 20/55/25 @ 2400 kcal -> 480/4=120, 1320/4=330, 600/9=66.67->67
            MacroBenchmark(2400, MacroDistribution(20, 55, 25), 120, 330, 67),
            // High-protein cut 40/30/30 @ 1800 kcal -> 720/4=180, 540/4=135, 540/9=60
            MacroBenchmark(1800, MacroDistribution(40, 30, 30), 180, 135, 60),
            // Endurance carb-focused 15/65/20 @ 3000 kcal -> 450/4=112.5->113, 1950/4=487.5->488, 600/9=67
            MacroBenchmark(3000, MacroDistribution(15, 65, 20), 113, 488, 67),
            // Ketogenic split 25/5/70 @ 2000 kcal -> 500/4=125, 100/4=25, 1400/9=155.56->156
            MacroBenchmark(2000, MacroDistribution(25, 5, 70), 125, 25, 156),
            // Zero calories edge case
            MacroBenchmark(0, MacroDistribution(30, 40, 30), 0, 0, 0)
        )

        benchmarks.forEach { b ->
            val actual = CalorieCalculator.calculateMacros(b.calories, b.split)
            assertEquals("Protein mismatch at ${b.calories} kcal", b.expectedP, actual.proteinGrams)
            assertEquals("Carbs mismatch at ${b.calories} kcal", b.expectedC, actual.carbsGrams)
            assertEquals("Fat mismatch at ${b.calories} kcal", b.expectedF, actual.fatGrams)

            // Reconstructed Atwater energy must remain within +/- 15 kcal due to integer gram rounding
            val reconstructedKcal = (actual.proteinGrams * 4) + (actual.carbsGrams * 4) + (actual.fatGrams * 9)
            assertTrue(
                "Reconstructed energy $reconstructedKcal too far from ${b.calories}",
                abs(reconstructedKcal - b.calories) <= 15
            )
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `calculateMacros rejects distributions that do not sum to 100 percent`() {
        CalorieCalculator.calculateMacros(
            dailyCalories = 2000,
            distribution = MacroDistribution(35, 35, 25)
        )
    }

    @Test
    fun `calculator rejects over 100 percent and negative macro distributions`() {
        val over100 = CalorieCalculator.calculate(
            CalculatorInput(macroDistribution = MacroDistribution(40, 40, 30))
        )
        assertTrue(over100 is CalorieCalculator.CalculationOutcome.ValidationError)

        val negativeSplit = CalorieCalculator.calculate(
            CalculatorInput(macroDistribution = MacroDistribution(-10, 60, 50))
        )
        assertTrue(negativeSplit is CalorieCalculator.CalculationOutcome.ValidationError)
    }

    // -------------------------------------------------------------------------
    // 4. BMI & WHO Classification Benchmarks
    // -------------------------------------------------------------------------

    @Test
    fun `bmi calculation and who categories match analytical benchmarks`() {
        data class BmiBenchmark(
            val weightKg: Double,
            val heightCm: Double,
            val expectedBmi: Double,
            val expectedCategory: WhoGuidelinesAnalyzer.WhoBmiCategory,
            val expectedGroup: BmiCalculatorModule.BmiStatusGroup
        )

        val cases = listOf(
            // 50 / 1.70^2 = 17.301 -> Underweight
            BmiBenchmark(50.0, 170.0, 17.30, WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT, BmiCalculatorModule.BmiStatusGroup.UNDERWEIGHT),
            // 70 / 1.75^2 = 22.857 -> Normal
            BmiBenchmark(70.0, 175.0, 22.86, WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, BmiCalculatorModule.BmiStatusGroup.NORMAL),
            // 85 / 1.75^2 = 27.755 -> Overweight
            BmiBenchmark(85.0, 175.0, 27.76, WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT, BmiCalculatorModule.BmiStatusGroup.OVERWEIGHT),
            // 98 / 1.75^2 = 32.000 -> Obesity Class I
            BmiBenchmark(98.0, 175.0, 32.00, WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1, BmiCalculatorModule.BmiStatusGroup.OBESE),
            // 112 / 1.75^2 = 36.571 -> Obesity Class II
            BmiBenchmark(112.0, 175.0, 36.57, WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2, BmiCalculatorModule.BmiStatusGroup.OBESE),
            // 130 / 1.75^2 = 42.44898 -> Obesity Class III (rounds to 42.4)
            BmiBenchmark(130.0, 175.0, 42.449, WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3, BmiCalculatorModule.BmiStatusGroup.OBESE)
        )

        cases.forEach { case ->
            val outcome = BmiCalculatorModule.analyzeMetric(
                age = 32,
                heightCm = case.heightCm,
                weightKg = case.weightKg
            )
            assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
            val result = (outcome as BmiCalculatorModule.BmiOutcome.Success).result

            assertEquals(case.expectedBmi, result.bmi, 0.02)
            val heightMExact = case.heightCm / 100.0
            val exactRounded = ((case.weightKg / heightMExact.pow(2)) * 10.0).roundToInt() / 10.0
            assertEquals(exactRounded, result.bmiRounded, 0.001)
            assertEquals(case.expectedCategory, result.whoCategory)
            assertEquals(case.expectedGroup, result.statusGroup)

            val heightM = case.heightCm / 100.0
            val expectedMinKg = 18.5 * heightM.pow(2)
            val expectedMaxKg = 24.9 * heightM.pow(2)
            assertEquals(expectedMinKg, result.minHealthyWeightKg, 0.05)
            assertEquals(expectedMaxKg, result.maxHealthyWeightKg, 0.05)

            // Verify BMI Prime (BMI / 25.0) and Ponderal Index (kg / m^3)
            assertEquals(result.bmi / 25.0, result.bmiPrime, 0.001)
            assertEquals(case.weightKg / heightM.pow(3), result.ponderalIndex, 0.01)
        }
    }

    @Test
    fun `who bmi cutoff boundaries classify strictly at standard thresholds`() {
        val cutoffs = listOf(
            18.49 to WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT,
            18.50 to WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL,
            24.99 to WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL,
            25.00 to WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT,
            29.99 to WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT,
            30.00 to WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1,
            34.99 to WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1,
            35.00 to WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2,
            39.99 to WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2,
            40.00 to WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3
        )

        cutoffs.forEach { (bmi, expectedCategory) ->
            assertEquals(
                "Cutoff mismatch at BMI $bmi",
                expectedCategory,
                WhoGuidelinesAnalyzer.classifyBmi(bmi)
            )
        }
    }

    @Test
    fun `imperial and metric bmi calculations achieve parity and validate bounds`() {
        // 5 ft 10 in = 70 in = 177.8 cm; 180 lb = 81.6466 kg
        val imperial = BmiCalculatorModule.analyzeImperial(
            age = 36,
            heightFeet = 5,
            heightInches = 10.0,
            weightLb = 180.0
        ) as BmiCalculatorModule.BmiOutcome.Success

        val metric = BmiCalculatorModule.analyzeMetric(
            age = 36,
            heightCm = CalorieCalculator.feetInchesToCm(5, 10.0),
            weightKg = CalorieCalculator.lbToKg(180.0)
        ) as BmiCalculatorModule.BmiOutcome.Success

        assertEquals(UnitSystem.IMPERIAL, imperial.result.unitSystem)
        assertEquals(metric.result.bmi, imperial.result.bmi, 0.001)
        assertEquals(metric.result.whoCategory, imperial.result.whoCategory)
        assertEquals(25.83, imperial.result.bmi, 0.02)

        // Input validation boundary checks
        assertTrue(BmiCalculatorModule.analyzeMetric(17, 175.0, 70.0) is BmiCalculatorModule.BmiOutcome.ValidationError)
        assertTrue(BmiCalculatorModule.analyzeMetric(121, 175.0, 70.0) is BmiCalculatorModule.BmiOutcome.ValidationError)
        assertTrue(BmiCalculatorModule.analyzeMetric(30, 89.0, 70.0) is BmiCalculatorModule.BmiOutcome.ValidationError)
        assertTrue(BmiCalculatorModule.analyzeMetric(30, 175.0, 29.0) is BmiCalculatorModule.BmiOutcome.ValidationError)
        assertTrue(BmiCalculatorModule.analyzeImperial(30, 5, 12.0, 160.0) is BmiCalculatorModule.BmiOutcome.ValidationError)
    }
}
