package com.example

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DailyStepsEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.MealType
import com.example.domain.model.Sex
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.util.DateUtils
import com.example.widget.CalorieFitWidgetReceiver
import com.example.widget.CalorieFitWidgetSnapshotLoader
import com.example.widget.RefreshCalorieFitWidgetAction
import com.example.widget.WidgetRingBitmapRenderer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalorieFitWidgetTest {

    @Test
    fun `computeSnapshot calculates calorie remaining progress and active burn accurately`() {
        val profile = UserProfile(
            sex = Sex.MALE,
            heightCm = 175.0,
            currentWeightKg = 70.0,
            savedCalorieTarget = 2000,
            dailyStepGoal = 10_000,
            walkingPace = WalkingPace.MODERATE
        )
        val expectedBurn = StepCalorieCalculator.calculate(
            steps = 5000,
            weightKg = 70.0,
            heightCm = 175.0,
            sex = Sex.MALE,
            pace = WalkingPace.MODERATE
        ).netActiveCalories

        val snapshot = CalorieFitWidgetSnapshotLoader.computeSnapshot(
            profile = profile,
            consumedCalories = 1250,
            steps = 5000,
            dateIso = "2026-12-01"
        )

        assertEquals(1250, snapshot.consumedCalories)
        assertEquals(2000, snapshot.calorieTarget)
        assertEquals(750, snapshot.remainingCalories)
        assertFalse(snapshot.isOverCalorieTarget)
        assertEquals(0.625f, snapshot.calorieProgressFraction, 0.001f)
        assertEquals(5000, snapshot.steps)
        assertEquals(10_000, snapshot.stepGoal)
        assertEquals(0.5f, snapshot.stepProgressFraction, 0.001f)
        assertEquals(expectedBurn, snapshot.activeBurnCalories)
        assertEquals(1250 - expectedBurn, snapshot.netCalories)
    }

    @Test
    fun `computeSnapshot handles over target calories and unset goal fallback`() {
        val overProfile = UserProfile(savedCalorieTarget = 1800, dailyStepGoal = 8000)
        val overSnapshot = CalorieFitWidgetSnapshotLoader.computeSnapshot(
            profile = overProfile,
            consumedCalories = 2150,
            steps = 12_000
        )

        assertTrue(overSnapshot.isOverCalorieTarget)
        assertEquals(350, overSnapshot.remainingCalories)
        assertEquals(1.0f, overSnapshot.calorieProgressFraction, 0.0001f)
        assertEquals(1.0f, overSnapshot.stepProgressFraction, 0.0001f)

        val unsetProfile = UserProfile(savedCalorieTarget = 0, dailyStepGoal = 10_000)
        val unsetSnapshot = CalorieFitWidgetSnapshotLoader.computeSnapshot(
            profile = unsetProfile,
            consumedCalories = 600,
            steps = 2500
        )

        assertFalse(unsetSnapshot.isOverCalorieTarget)
        assertEquals(0, unsetSnapshot.calorieTarget)
        assertEquals(0, unsetSnapshot.remainingCalories)
        assertEquals(0.0f, unsetSnapshot.calorieProgressFraction, 0.0001f)
        assertEquals(0.25f, unsetSnapshot.stepProgressFraction, 0.0001f)
    }

    @Test
    fun `loadCurrent reads today calories steps and profile offline from Room and DataStore`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        val today = DateUtils.todayIso()

        app.database.foodEntryDao().deleteAll()
        app.database.stepsDao().deleteAll()
        app.database.userProfileDao().deleteAll()
        app.preferencesRepository.clearAll()

        try {
            app.preferencesRepository.saveGoalConfiguration(
                UserProfile(
                    sex = Sex.FEMALE,
                    age = 30,
                    heightCm = 165.0,
                    currentWeightKg = 60.0,
                    savedBmr = 1350,
                    savedTdee = 2000,
                    savedCalorieTarget = 1750
                )
            )
            app.preferencesRepository.updateDailyStepGoal(8000)

            app.database.foodEntryDao().insert(
                FoodEntryEntity(
                    dateIso = today,
                    mealType = MealType.BREAKFAST,
                    name = "Oatmeal",
                    serving = "1 bowl",
                    calories = 420,
                    proteinGrams = 14.0,
                    carbsGrams = 68.0,
                    fatGrams = 8.0
                )
            )
            app.database.foodEntryDao().insert(
                FoodEntryEntity(
                    dateIso = today,
                    mealType = MealType.LUNCH,
                    name = "Grilled Chicken Salad",
                    serving = "1 plate",
                    calories = 530,
                    proteinGrams = 42.0,
                    carbsGrams = 20.0,
                    fatGrams = 24.0
                )
            )
            app.database.stepsDao().upsert(
                DailyStepsEntity(dateIso = today, steps = 6400)
            )

            val snapshot = CalorieFitWidgetSnapshotLoader.loadCurrent(app)

            assertEquals(today, snapshot.dateIso)
            assertEquals(950, snapshot.consumedCalories)
            assertEquals(1750, snapshot.calorieTarget)
            assertEquals(800, snapshot.remainingCalories)
            assertFalse(snapshot.isOverCalorieTarget)
            assertEquals(6400, snapshot.steps)
            assertEquals(8000, snapshot.stepGoal)
            assertEquals(0.8f, snapshot.stepProgressFraction, 0.001f)
            assertTrue(snapshot.activeBurnCalories > 0)
        } finally {
            app.database.foodEntryDao().deleteAll()
            app.database.stepsDao().deleteAll()
            app.database.userProfileDao().deleteAll()
            app.preferencesRepository.clearAll()
        }
    }

    @Test
    fun `renderRingBitmap produces lightweight valid bitmap and formats percentages`() {
        val bitmap = WidgetRingBitmapRenderer.renderRingBitmap(
            progressFraction = 0.725f,
            centerLabel = "73%",
            progressColorInt = Color.parseColor("#10B981")
        )

        assertEquals(WidgetRingBitmapRenderer.DEFAULT_RING_PX, bitmap.width)
        assertEquals(WidgetRingBitmapRenderer.DEFAULT_RING_PX, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
        assertTrue(bitmap.allocationByteCount <= 64 * 1024)
        assertEquals("73%", WidgetRingBitmapRenderer.formatPercentLabel(0.725f))
        assertEquals("0%", WidgetRingBitmapRenderer.formatPercentLabel(-0.2f))
    }

    @Test
    fun `widget receiver is registered in manifest and action callback has zero-arg constructor`() {
        val app = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(app.packageName)
        @Suppress("DEPRECATION")
        val receivers = app.packageManager.queryBroadcastReceivers(intent, 0)

        assertTrue(
            receivers.any { it.activityInfo.name == CalorieFitWidgetReceiver::class.java.name }
        )

        val action = RefreshCalorieFitWidgetAction::class.java.getDeclaredConstructor().newInstance()
        assertNotNull(action)
    }
}
