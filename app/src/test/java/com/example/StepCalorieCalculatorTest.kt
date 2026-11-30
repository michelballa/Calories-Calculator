package com.example

import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.Sex
import com.example.domain.model.WalkingPace
import com.example.sensors.AccelerometerStepDetector
import com.example.sensors.StepCadenceTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepCalorieCalculatorTest {

    @Test
    fun `zero steps returns zero distance duration and calories`() {
        val result = StepCalorieCalculator.calculate(
            steps = 0,
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.MODERATE
        )
        assertEquals(0, result.steps)
        assertEquals(0.0, result.distanceKm, 0.001)
        assertEquals(0.0, result.distanceMiles, 0.001)
        assertEquals(0.0, result.durationMinutes, 0.001)
        assertEquals(0, result.netActiveCalories)
        assertEquals(0, result.grossCalories)
    }

    @Test
    fun `stride length uses sex-specific anthropometric ratios`() {
        // Male: 180 * 0.415 / 100 = 0.747 m
        assertEquals(0.747, StepCalorieCalculator.strideLengthMeters(180.0, Sex.MALE), 0.0001)
        // Female: 165 * 0.413 / 100 = 0.68145 m
        assertEquals(0.68145, StepCalorieCalculator.strideLengthMeters(165.0, Sex.FEMALE), 0.0001)
    }

    @Test
    fun `ten thousand moderate steps match ACSM and Compendium MET equations`() {
        // 10,000 steps at 100 spm = 100 min
        // Gross kcal/min = (3.5 * 3.5 * 70) / 200 = 4.2875 -> 429 kcal
        // Net kcal/min = (2.5 * 3.5 * 70) / 200 = 3.0625 -> 306 kcal
        // Distance km = 10,000 * (175 * 0.415 / 100) / 1000 = 7.2625 km
        val result = StepCalorieCalculator.calculate(
            steps = 10_000,
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.MODERATE
        )
        assertEquals(10_000, result.steps)
        assertEquals(100.0, result.durationMinutes, 0.01)
        assertEquals(7.2625, result.distanceKm, 0.001)
        assertEquals(7.2625 * 0.621371, result.distanceMiles, 0.001)
        assertEquals(429, result.grossCalories)
        assertEquals(306, result.netActiveCalories)
    }

    @Test
    fun `casual and brisk paces scale MET and cadence correctly`() {
        val casual = StepCalorieCalculator.calculate(
            steps = 8_000,
            weightKg = 65.0,
            heightCm = 165.0,
            sex = Sex.FEMALE,
            pace = WalkingPace.CASUAL
        )
        val brisk = StepCalorieCalculator.calculate(
            steps = 8_000,
            weightKg = 65.0,
            heightCm = 165.0,
            sex = Sex.FEMALE,
            pace = WalkingPace.BRISK
        )
        assertEquals(205, casual.netActiveCalories)
        assertEquals(254, brisk.netActiveCalories)
        assertTrue(brisk.netActiveCalories > casual.netActiveCalories)
        assertTrue(brisk.durationMinutes < casual.durationMinutes)
    }

    @Test
    fun `live cadence maps accurately to walking pace tiers`() {
        assertEquals(WalkingPace.CASUAL, StepCalorieCalculator.paceFromCadence(75))
        assertEquals(WalkingPace.MODERATE, StepCalorieCalculator.paceFromCadence(100))
        assertEquals(WalkingPace.BRISK, StepCalorieCalculator.paceFromCadence(124))
    }

    @Test
    fun `cadence tracker computes live steps per minute and clears when idle`() {
        val tracker = StepCadenceTracker(windowMs = 15_000L, staleMs = 5_000L)
        // 1 step every 500ms = 120 spm
        assertEquals(0, tracker.recordSteps(1, 1_000L))
        val spm = tracker.recordSteps(1, 1_500L)
        assertTrue(spm in 60..130)
        // Stale after 6 seconds idle
        assertEquals(0, tracker.currentCadence(8_000L))
    }

    @Test
    fun `accelerometer detector ignores gravity baseline and detects rhythmic walking peaks`() {
        val detector = AccelerometerStepDetector()
        // Stationary gravity ~9.81 m/s^2 produces zero steps
        var detected = 0
        for (i in 0..20) {
            detected += detector.processSample(0f, 9.81f, 0f, i * 50L)
        }
        assertEquals(0, detected)

        // Simulate 4 rhythmic walking strides (550ms apart, peaks > 14 m/s^2 alternating with rest 9.81)
        var t = 2_000L
        repeat(4) {
            repeat(4) {
                detected += detector.processSample(0f, 14.5f, 0f, t)
                t += 30L
            }
            repeat(6) {
                detected += detector.processSample(0f, 9.5f, 0f, t)
                t += 70L
            }
        }
        assertEquals(4, detected)
    }
}
