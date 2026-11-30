package com.example

import com.example.domain.calculator.BmiCalculatorModule
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BmiCalculatorModuleTest {

    @Test
    fun `underweight classification produces weight gain recommendation and positive healthy delta`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 24,
            heightCm = 175.0,
            weightKg = 52.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(BmiCalculatorModule.BmiStatusGroup.UNDERWEIGHT, res.statusGroup)
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT, res.whoCategory)
        assertEquals(WeightGoal.GAIN, res.recommendedGoal)
        assertTrue(res.weightDeltaToHealthyKg > 0.0)
        assertTrue(res.personalizedRecommendations.any { it.categoryTag == "Healthy Weight" })
        assertTrue(res.personalizedRecommendations.any { it.title.contains("Protein") })
    }

    @Test
    fun `normal weight classification produces maintenance recommendation and zero delta`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 30,
            heightCm = 175.0,
            weightKg = 70.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(BmiCalculatorModule.BmiStatusGroup.NORMAL, res.statusGroup)
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL, res.whoCategory)
        assertEquals(WeightGoal.MAINTAIN, res.recommendedGoal)
        assertEquals(0.0, res.weightDeltaToHealthyKg, 0.001)
        assertEquals(6, res.whoReferenceBands.size)
        assertTrue(res.whoReferenceBands.single { it.isCurrent }.category == WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL)
    }

    @Test
    fun `overweight classification produces gradual weight loss and negative healthy delta`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 42,
            heightCm = 170.0,
            weightKg = 80.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(BmiCalculatorModule.BmiStatusGroup.OVERWEIGHT, res.statusGroup)
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT, res.whoCategory)
        assertEquals(WeightGoal.LOSE, res.recommendedGoal)
        assertTrue(res.weightDeltaToHealthyKg < 0.0)
        assertTrue(
            res.personalizedRecommendations.any {
                it.title.contains("250–500 kcal/day") || it.detail.contains("250–500 kcal/day")
            }
        )
    }

    @Test
    fun `obese class II classification maps to OBESE group and includes clinical guidance`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 50,
            heightCm = 170.0,
            weightKg = 108.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(BmiCalculatorModule.BmiStatusGroup.OBESE, res.statusGroup)
        assertEquals(WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2, res.whoCategory)
        assertEquals(WeightGoal.LOSE, res.recommendedGoal)
        assertTrue(res.personalizedRecommendations.any { it.categoryTag == "Clinical Care" })
    }

    @Test
    fun `older adult age 65 plus receives balance and strength WHO recommendation`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 68,
            heightCm = 168.0,
            weightKg = 66.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(WhoGuidelinesAnalyzer.WhoAgeGroup.OLDER_ADULT, res.ageGroup)
        assertTrue(res.personalizedRecommendations.any { it.categoryTag == "Age 65+ Care" })
        assertTrue(res.personalizedRecommendations.any { it.detail.contains("balance and strength") })
    }

    @Test
    fun `imperial calculation converts height and weight accurately`() {
        // 5 ft 9 in = 175.26 cm; 190 lb ~= 86.18 kg -> BMI ~ 28.0 (Overweight)
        val outcome = BmiCalculatorModule.analyzeImperial(
            age = 35,
            heightFeet = 5,
            heightInches = 9.0,
            weightLb = 190.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.Success)
        val res = (outcome as BmiCalculatorModule.BmiOutcome.Success).result
        assertEquals(BmiCalculatorModule.BmiStatusGroup.OVERWEIGHT, res.statusGroup)
        assertEquals(28.1, res.bmiRounded, 0.2)
    }

    @Test
    fun `under 18 age returns validation error noting adult WHO BMI standards`() {
        val outcome = BmiCalculatorModule.analyzeMetric(
            age = 15,
            heightCm = 165.0,
            weightKg = 55.0
        )
        assertTrue(outcome is BmiCalculatorModule.BmiOutcome.ValidationError)
    }
}
