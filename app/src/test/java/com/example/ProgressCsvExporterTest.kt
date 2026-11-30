package com.example

import com.example.data.local.DailyNutritionExportRow
import com.example.data.local.DailyStepsEntity
import com.example.data.local.WeightEntryEntity
import com.example.domain.export.ProgressCsvExporter
import com.example.domain.model.Sex
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressCsvExporterTest {

    @Test
    fun `empty history outputs header row and zero data rows`() {
        val payload = ProgressCsvExporter.buildCsv(
            profile = UserProfile(),
            nutritionRows = emptyList(),
            stepRows = emptyList(),
            weightRows = emptyList(),
            todayIso = "2026-11-28"
        )
        assertEquals("caloriefit_progress_2026-11-28.csv", payload.fileName)
        assertEquals(0, payload.rowCount)
        val lines = payload.csvContent.trim().lines()
        assertEquals(1, lines.size)
        assertTrue(lines.first().startsWith("Date,Weight,Weight Unit,Weight Note,Calories Consumed (kcal)"))
    }

    @Test
    fun `exports merged daily progress and weight history accurately in metric`() {
        val profile = UserProfile(
            unitSystem = UnitSystem.METRIC,
            sex = Sex.MALE,
            heightCm = 175.0,
            currentWeightKg = 70.0,
            savedCalorieTarget = 2100,
            walkingPace = WalkingPace.MODERATE
        )
        val nutrition = listOf(
            DailyNutritionExportRow(
                dateIso = "2026-11-27",
                totalCalories = 1850,
                totalProteinGrams = 130.0,
                totalCarbsGrams = 190.0,
                totalFatGrams = 60.0
            )
        )
        val steps = listOf(
            DailyStepsEntity(dateIso = "2026-11-27", steps = 10_000)
        )
        val weights = listOf(
            WeightEntryEntity(dateIso = "2026-11-26", weightKg = 70.5, note = "Morning, fasted"),
            WeightEntryEntity(dateIso = "2026-11-27", weightKg = 70.0, note = "Post workout")
        )

        val payload = ProgressCsvExporter.buildCsv(
            profile = profile,
            nutritionRows = nutrition,
            stepRows = steps,
            weightRows = weights,
            todayIso = "2026-11-28"
        )

        assertEquals(2, payload.rowCount)
        val lines = payload.csvContent.trim().lines()
        assertEquals(3, lines.size)

        // Day 1: weight only, quoted note with comma
        assertTrue(lines[1].startsWith("2026-11-26,70.5,kg,\"Morning, fasted\",0,0,0,2100,0.0,0.0,0.0,0,0.00,km"))

        // Day 2: 1850 consumed, 306 active step burn (10k moderate steps @ 70kg), net = 1544
        assertTrue(lines[2].startsWith("2026-11-27,70.0,kg,Post workout,1850,306,1544,2100,130.0,190.0,60.0,10000,7.26,km"))
    }

    @Test
    fun `converts units to imperial and escapes quotes and formula prefixes`() {
        val profile = UserProfile(
            unitSystem = UnitSystem.IMPERIAL,
            sex = Sex.FEMALE,
            heightCm = 165.0,
            currentWeightKg = 60.0,
            savedCalorieTarget = 0,
            walkingPace = WalkingPace.MODERATE
        )
        val weights = listOf(
            WeightEntryEntity(dateIso = "2026-11-28", weightKg = 60.0, note = "=SUM(A1) \"check\""),
            WeightEntryEntity(dateIso = "2026-11-28", weightKg = 60.2, note = "Evening")
        )

        val payload = ProgressCsvExporter.buildCsv(
            profile = profile,
            nutritionRows = emptyList(),
            stepRows = emptyList(),
            weightRows = weights,
            todayIso = "2026-11-28"
        )

        assertEquals(2, payload.rowCount)
        val lines = payload.csvContent.trim().lines()
        assertTrue(lines[1].contains("lb"))
        assertTrue(lines[1].contains("mi"))
        assertTrue(lines[1].contains("\"'=SUM(A1) \"\"check\"\"\""))
        assertTrue(lines[2].startsWith("2026-11-28,132.7,lb,Evening,"))
    }
}
