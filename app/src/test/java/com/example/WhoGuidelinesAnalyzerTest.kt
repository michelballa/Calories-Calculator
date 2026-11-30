package com.example

import com.example.data.local.DailyStepsEntity
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.BmrFormula
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroTargets
import com.example.domain.model.Sex
import com.example.domain.model.WalkingPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhoGuidelinesAnalyzerTest {

    @Test
    fun `who adult bmi classification and healthy weight range match standards`() {
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT, WhoGuidelinesAnalyzer.classifyBmi(18.4))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, WhoGuidelinesAnalyzer.classifyBmi(18.5))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, WhoGuidelinesAnalyzer.classifyBmi(24.9))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT, WhoGuidelinesAnalyzer.classifyBmi(25.0))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1, WhoGuidelinesAnalyzer.classifyBmi(30.0))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2, WhoGuidelinesAnalyzer.classifyBmi(35.0))
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3, WhoGuidelinesAnalyzer.classifyBmi(40.0))

        // 175 cm -> heightM^2 = 3.0625 -> healthy range 56.66..76.26 kg
        val assessment = WhoGuidelinesAnalyzer.assessBmi(
            weightKg = 70.0,
            heightCm = 175.0,
            targetWeightKg = 52.0 // BMI = 16.98 < 18.5
        )
        assertEquals(22.86, assessment.bmi, 0.05)
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, assessment.category)
        assertEquals(56.66, assessment.minHealthyWeightKg, 0.1)
        assertEquals(76.26, assessment.maxHealthyWeightKg, 0.1)
        assertTrue(assessment.isTargetBelowHealthyFloor)
    }

    @Test
    fun `who fao unu schofield bmr equations compute expected values across age brackets`() {
        val male25 = CalorieCalculator.calculateBmr(
            sex = Sex.MALE,
            age = 25,
            heightCm = 175.0,
            weightKg = 70.0,
            formula = BmrFormula.WHO_FAO_UNU
        )
        // 15.3 * 70 + 679 = 1750.0
        assertEquals(1750.0, male25, 0.01)

        val female40 = CalorieCalculator.calculateBmr(
            sex = Sex.FEMALE,
            age = 40,
            heightCm = 165.0,
            weightKg = 60.0,
            formula = BmrFormula.WHO_FAO_UNU
        )
        // 8.7 * 60 + 829 = 1351.0
        assertEquals(1351.0, female40, 0.01)

        val male65 = CalorieCalculator.calculateBmr(
            sex = Sex.MALE,
            age = 65,
            heightCm = 172.0,
            weightKg = 75.0,
            formula = BmrFormula.WHO_FAO_UNU
        )
        // 13.5 * 75 + 487 = 1499.5
        assertEquals(1499.5, male65, 0.01)
    }

    @Test
    fun `who nutrition assessment checks 30 percent fat cap and 0_83 g per kg protein floor`() {
        val compliant = WhoGuidelinesAnalyzer.assessTargetNutrition(
            macroTargets = MacroTargets(
                proteinGrams = 100,
                carbsGrams = 275,
                fatGrams = 56,
                proteinPercent = 20,
                carbsPercent = 55,
                fatPercent = 25
            ),
            weightKg = 70.0 // protein floor = 58g
        )
        assertTrue(compliant.meetsFatCap)
        assertTrue(compliant.meetsProteinMinimum)
        assertEquals(58, compliant.proteinMinimumGrams)

        val nonCompliant = WhoGuidelinesAnalyzer.assessTargetNutrition(
            macroTargets = MacroTargets(
                proteinGrams = 45,
                carbsGrams = 225,
                fatGrams = 100,
                proteinPercent = 10,
                carbsPercent = 45,
                fatPercent = 45
            ),
            weightKg = 70.0
        )
        assertFalse(nonCompliant.meetsFatCap)
        assertFalse(nonCompliant.meetsProteinMinimum)
    }

    @Test
    fun `who daily intake assessment checks actual logged fat percentage and protein minimum`() {
        // 100g protein (400 kcal), 250g carbs (1000 kcal), 50g fat (450 kcal) => 1850 kcal, fat = 24.3%
        val okDaily = WhoGuidelinesAnalyzer.assessDailyIntake(
            totals = DailyMacroTotals(
                calories = 1850,
                proteinGrams = 100.0,
                carbsGrams = 250.0,
                fatGrams = 50.0
            ),
            weightKg = 70.0
        )
        assertTrue(okDaily.hasLoggedMeals)
        assertTrue(okDaily.meetsFatCap)
        assertTrue(okDaily.meetsProteinMinimum)
        assertEquals(24.3, okDaily.fatPercentOfEnergy, 0.2)

        // High fat (90g * 9 = 810 kcal out of 1810 = 44.7%) & low protein (40g < 58g)
        val highFatDaily = WhoGuidelinesAnalyzer.assessDailyIntake(
            totals = DailyMacroTotals(
                calories = 1810,
                proteinGrams = 40.0,
                carbsGrams = 210.0,
                fatGrams = 90.0
            ),
            weightKg = 70.0
        )
        assertFalse(highFatDaily.meetsFatCap)
        assertFalse(highFatDaily.meetsProteinMinimum)
    }

    @Test
    fun `who 2020 weekly physical activity classifies 150 and 300 moderate minute thresholds`() {
        // Moderate pace = 100 steps/min @ 3.5 MET (>= 3.0 MET).
        // 15,000 steps over 7 days = 150 moderate minutes -> MEETS_MINIMUM
        val week150 = listOf(
            DailyStepsEntity("2026-11-24", 5_000),
            DailyStepsEntity("2026-11-26", 5_000),
            DailyStepsEntity("2026-11-28", 5_000),
            DailyStepsEntity("2026-11-10", 20_000) // outside 7-day window ending 2026-11-28
        )
        val meetsMin = WhoGuidelinesAnalyzer.assessWeeklyActivity(
            stepsHistory = week150,
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.MODERATE,
            referenceDateIso = "2026-11-28"
        )
        assertEquals(150, meetsMin.moderateIntensityMinutes)
        assertEquals(WhoGuidelinesAnalyzer.WhoActivityStatus.MEETS_MINIMUM, meetsMin.status)

        // Casual pace (2.8 MET < 3.0 MET) does not count toward moderate-intensity WHO threshold
        val casualResult = WhoGuidelinesAnalyzer.assessWeeklyActivity(
            stepsHistory = listOf(DailyStepsEntity("2026-11-28", 16_000)),
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.CASUAL,
            referenceDateIso = "2026-11-28"
        )
        assertFalse(casualResult.countsTowardModerateTarget)
        assertEquals(0, casualResult.moderateIntensityMinutes)
        assertEquals(WhoGuidelinesAnalyzer.WhoActivityStatus.BELOW_TARGET, casualResult.status)

        // 30,000 moderate steps = 300 min -> OPTIMAL
        val optimalResult = WhoGuidelinesAnalyzer.assessWeeklyActivity(
            stepsHistory = listOf(DailyStepsEntity("2026-11-28", 30_000)),
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.MODERATE,
            referenceDateIso = "2026-11-28"
        )
        assertEquals(300, optimalResult.moderateIntensityMinutes)
        assertEquals(WhoGuidelinesAnalyzer.WhoActivityStatus.OPTIMAL, optimalResult.status)
    }

    @Test
    fun `who energy balance formats megajoules and classifies equilibrium, deficit, surplus, and severe floor`() {
        // 2000 kcal * 0.004184 = 8.368 MJ
        assertEquals(8.368, WhoGuidelinesAnalyzer.kcalToMegajoules(2000), 0.001)

        // Equilibrium: 2300 intake - 300 active burn = 2000 net vs 2050 target (within +-100 kcal)
        val balanced = WhoGuidelinesAnalyzer.assessEnergyBalance(
            consumedCalories = 2300,
            activeBurnCalories = 300,
            dailyTargetCalories = 2050,
            bmrCalories = 1650,
            sex = Sex.MALE
        )
        assertEquals(2000, balanced.netCalories)
        assertEquals(8.368, balanced.netMegajoules, 0.001)
        assertEquals(WhoGuidelinesAnalyzer.WhoEnergyBalanceStatus.BALANCED, balanced.status)
        assertEquals(98, balanced.percentOfTarget)

        // Moderate deficit: 1900 - 250 = 1650 net vs 2000 target (above 1500 male safe floor)
        val moderateDeficit = WhoGuidelinesAnalyzer.assessEnergyBalance(
            consumedCalories = 1900,
            activeBurnCalories = 250,
            dailyTargetCalories = 2000,
            bmrCalories = 1650,
            sex = Sex.MALE
        )
        assertEquals(1650, moderateDeficit.netCalories)
        assertEquals(WhoGuidelinesAnalyzer.WhoEnergyBalanceStatus.MODERATE_DEFICIT, moderateDeficit.status)

        // Severe deficit: 1100 - 200 = 900 net (< 1200 female safe floor)
        val severeDeficit = WhoGuidelinesAnalyzer.assessEnergyBalance(
            consumedCalories = 1100,
            activeBurnCalories = 200,
            dailyTargetCalories = 1600,
            bmrCalories = 1320,
            sex = Sex.FEMALE
        )
        assertEquals(900, severeDeficit.netCalories)
        assertEquals(WhoGuidelinesAnalyzer.WhoEnergyBalanceStatus.SEVERE_DEFICIT, severeDeficit.status)

        // Surplus: 2600 - 200 = 2400 net vs 2000 target
        val surplus = WhoGuidelinesAnalyzer.assessEnergyBalance(
            consumedCalories = 2600,
            activeBurnCalories = 200,
            dailyTargetCalories = 2000,
            bmrCalories = 1650,
            sex = Sex.MALE
        )
        assertEquals(2400, surplus.netCalories)
        assertEquals(WhoGuidelinesAnalyzer.WhoEnergyBalanceStatus.SURPLUS, surplus.status)
        assertEquals(400, surplus.deltaFromTargetKcal)
    }

    @Test
    fun `who profile recommendations classify overweight, underweight, normal, obesity and older adult 65 plus`() {
        // Overweight adult (age 32, 85 kg, 175 cm -> BMI 27.76) -> recommends LOSE
        val overweight = WhoGuidelinesAnalyzer.recommendForProfile(
            weightKg = 85.0,
            heightCm = 175.0,
            age = 32,
            selectedGoal = com.example.domain.model.WeightGoal.GAIN
        )
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT, overweight.bmiAssessment.category)
        assertEquals(WhoGuidelinesAnalyzer.WhoAgeGroup.ADULT, overweight.ageGroup)
        assertEquals(com.example.domain.model.WeightGoal.LOSE, overweight.recommendedGoal)
        assertTrue(overweight.summary.contains("Overweight"))
        assertTrue(overweight.goalAlignmentNote != null)
        assertTrue(overweight.recommendations.any { it.contains("150–300") })

        // Underweight adult (age 24, 48 kg, 170 cm -> BMI 16.61) -> recommends GAIN
        val underweight = WhoGuidelinesAnalyzer.recommendForProfile(
            weightKg = 48.0,
            heightCm = 170.0,
            age = 24,
            selectedGoal = com.example.domain.model.WeightGoal.LOSE
        )
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT, underweight.bmiAssessment.category)
        assertEquals(com.example.domain.model.WeightGoal.GAIN, underweight.recommendedGoal)
        assertTrue(underweight.goalAlignmentNote != null)

        // Older adult 65+ with Normal weight (age 68, 66 kg, 170 cm -> BMI 22.84) -> recommends MAINTAIN + 65+ balance/strength
        val olderAdult = WhoGuidelinesAnalyzer.recommendForProfile(
            weightKg = 66.0,
            heightCm = 170.0,
            age = 68,
            selectedGoal = com.example.domain.model.WeightGoal.MAINTAIN
        )
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, olderAdult.bmiAssessment.category)
        assertEquals(WhoGuidelinesAnalyzer.WhoAgeGroup.OLDER_ADULT, olderAdult.ageGroup)
        assertEquals(com.example.domain.model.WeightGoal.MAINTAIN, olderAdult.recommendedGoal)
        assertEquals(null, olderAdult.goalAlignmentNote)
        assertTrue(olderAdult.recommendations.any { it.contains("65+") && it.contains("balance") })

        // Obesity Class II (age 45, 110 kg, 175 cm -> BMI 35.92) -> clinical guidance + LOSE
        val obesity2 = WhoGuidelinesAnalyzer.recommendForProfile(
            weightKg = 110.0,
            heightCm = 175.0,
            age = 45
        )
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2, obesity2.bmiAssessment.category)
        assertEquals(com.example.domain.model.WeightGoal.LOSE, obesity2.recommendedGoal)
        assertTrue(obesity2.recommendations.any { it.contains("healthcare professional") })
    }
}
