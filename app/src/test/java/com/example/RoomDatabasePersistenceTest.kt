package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.FoodEntryEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightEntryEntity
import com.example.data.repository.CalorieFitRepository
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.MealType
import com.example.domain.model.Sex
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.domain.model.WeightGoal
import com.example.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDatabasePersistenceTest {

    private lateinit var context: Context
    private lateinit var database: CalorieFitDatabase
    private lateinit var repository: CalorieFitRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CalorieFitDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CalorieFitRepository(
            foodEntryDao = database.foodEntryDao(),
            weightEntryDao = database.weightEntryDao(),
            stepsDao = database.stepsDao(),
            preferencesRepository = UserPreferencesRepository(context),
            foodCatalogDao = database.foodCatalogDao(),
            userProfileDao = database.userProfileDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `FoodEntryDao inserts updates queries and deletes entries offline`() = runBlocking {
        val today = DateUtils.todayIso()
        val id = database.foodEntryDao().insert(
            FoodEntryEntity(
                dateIso = today,
                mealType = MealType.BREAKFAST,
                name = "Oatmeal & Berries",
                serving = "1 bowl",
                calories = 340,
                proteinGrams = 12.0,
                carbsGrams = 56.0,
                fatGrams = 7.0
            )
        )

        val entries = database.foodEntryDao().observeEntriesForDate(today).first()
        assertEquals(1, entries.size)
        assertEquals("Oatmeal & Berries", entries.first().name)
        assertEquals(340, database.foodEntryDao().getCaloriesForDate(today))

        database.foodEntryDao().update(entries.first().copy(calories = 410))
        assertEquals(410, database.foodEntryDao().getCaloriesForDate(today))
        assertEquals(1, database.foodEntryDao().observeAllEntries().first().size)

        database.foodEntryDao().deleteById(id)
        assertTrue(database.foodEntryDao().observeEntriesForDate(today).first().isEmpty())
    }

    @Test
    fun `WeightEntryDao inserts updates and deletes entries offline`() = runBlocking {
        val today = DateUtils.todayIso()
        val id = database.weightEntryDao().insert(
            WeightEntryEntity(dateIso = today, weightKg = 74.5, note = "Morning check-in")
        )

        val weights = database.weightEntryDao().observeAllWeights().first()
        assertEquals(1, weights.size)
        assertEquals(74.5, weights.first().weightKg, 0.001)

        database.weightEntryDao().update(weights.first().copy(weightKg = 74.2))
        assertEquals(74.2, database.weightEntryDao().getAllWeights().first().weightKg, 0.001)

        database.weightEntryDao().deleteById(id)
        assertTrue(database.weightEntryDao().getAllWeights().isEmpty())
    }

    @Test
    fun `UserProfileDao and repository persist UserProfile entity round-trip offline`() = runBlocking {
        val profile = UserProfile(
            hasCompletedOnboarding = true,
            hasConfiguredGoal = true,
            themeMode = ThemeMode.DARK,
            unitSystem = UnitSystem.IMPERIAL,
            sex = Sex.FEMALE,
            age = 31,
            heightCm = 168.0,
            currentWeightKg = 64.5,
            targetWeightKg = 60.0,
            bodyFatPercent = 22.5,
            activityLevel = ActivityLevel.VERY_ACTIVE,
            weightGoal = WeightGoal.LOSE,
            goalPace = GoalPace.MILD,
            formula = BmrFormula.WHO_FAO_UNU,
            macroDistribution = MacroDistribution(35, 40, 25),
            savedBmr = 1420,
            savedTdee = 2450,
            savedCalorieTarget = 2200,
            remindersEnabled = true,
            reminderHour = 8,
            reminderMinute = 30,
            dailyStepGoal = 12_000,
            walkingPace = WalkingPace.BRISK,
            backgroundStepTrackingEnabled = false
        )

        database.userProfileDao().upsert(UserProfileEntity.fromDomain(profile))
        val stored = database.userProfileDao().observeProfile().first()
        assertEquals(profile, stored?.toDomain())

        repository.updateThemeMode(ThemeMode.LIGHT)
        repository.updateDailyStepGoal(9_500)
        val updated = repository.userProfile.first()
        assertEquals(ThemeMode.LIGHT, updated.themeMode)
        assertEquals(9_500, updated.dailyStepGoal)

        repository.deleteAllData()
        assertNull(database.userProfileDao().getProfile())
    }
}
