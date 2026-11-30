package com.example.data.repository

import com.example.data.local.DailyCalorieSummary
import com.example.data.local.DailyNutritionExportRow
import com.example.data.local.DailyStepsEntity
import com.example.data.local.FoodEntryDao
import com.example.data.local.FoodEntryEntity
import com.example.data.local.StepsDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WeightEntryDao
import com.example.data.local.WeightEntryEntity
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CalorieFitRepository(
    private val foodEntryDao: FoodEntryDao,
    private val weightEntryDao: WeightEntryDao,
    private val stepsDao: StepsDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val stepsMutex = Mutex()
    val userProfile: Flow<UserProfile> = preferencesRepository.userProfile

    fun observeFoodEntriesForDate(dateIso: String): Flow<List<FoodEntryEntity>> =
        foodEntryDao.observeEntriesForDate(dateIso)

    fun observeRecentFoods(): Flow<List<FoodEntryEntity>> =
        foodEntryDao.observeRecentFoods()

    fun observeDailyCaloriesSince(startDateIso: String): Flow<List<DailyCalorieSummary>> =
        foodEntryDao.observeDailyCaloriesSince(startDateIso)

    val allWeightEntries: Flow<List<WeightEntryEntity>> =
        weightEntryDao.observeAllWeights()

    fun observeWeightsSince(startDateIso: String): Flow<List<WeightEntryEntity>> =
        weightEntryDao.observeWeightsSince(startDateIso)

    fun observeStepsForDate(dateIso: String): Flow<DailyStepsEntity?> =
        stepsDao.observeStepsForDate(dateIso)

    fun observeStepsSince(startDateIso: String): Flow<List<DailyStepsEntity>> =
        stepsDao.observeStepsSince(startDateIso)

    suspend fun recordSensorStepsTotal(dateIso: String, totalSinceReboot: Long) {
        stepsMutex.withLock {
            val existing = stepsDao.getStepsForDate(dateIso)
            if (existing == null) {
                val yesterdayIso = DateUtils.addDays(dateIso, -1)
                val prev = stepsDao.getLatestStepsBefore(dateIso)
                val initialSteps = if (prev != null && prev.dateIso == yesterdayIso && prev.lastSensorTotal != null) {
                    if (totalSinceReboot >= prev.lastSensorTotal) {
                        (totalSinceReboot - prev.lastSensorTotal).toInt().coerceAtLeast(0)
                    } else {
                        totalSinceReboot.toInt().coerceAtLeast(0)
                    }
                } else {
                    0
                }
                stepsDao.upsert(
                    DailyStepsEntity(
                        dateIso = dateIso,
                        steps = initialSteps,
                        lastSensorTotal = totalSinceReboot
                    )
                )
                return
            }

            val lastTotal = existing.lastSensorTotal
            val delta = when {
                lastTotal == null -> 0L
                totalSinceReboot >= lastTotal -> totalSinceReboot - lastTotal
                else -> totalSinceReboot // Device rebooted since last reading
            }
            val updatedSteps = (existing.steps + delta.toInt()).coerceAtLeast(0)
            stepsDao.upsert(
                existing.copy(
                    steps = updatedSteps,
                    lastSensorTotal = totalSinceReboot,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun recordDetectedSteps(dateIso: String, deltaSteps: Int) {
        if (deltaSteps <= 0) return
        stepsMutex.withLock {
            val existing = stepsDao.getStepsForDate(dateIso)
            val updatedSteps = ((existing?.steps ?: 0) + deltaSteps).coerceAtLeast(0)
            stepsDao.upsert(
                DailyStepsEntity(
                    dateIso = dateIso,
                    steps = updatedSteps,
                    lastSensorTotal = existing?.lastSensorTotal,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun setManualStepsForDate(dateIso: String, steps: Int) {
        stepsMutex.withLock {
            val existing = stepsDao.getStepsForDate(dateIso)
            stepsDao.upsert(
                DailyStepsEntity(
                    dateIso = dateIso,
                    steps = steps.coerceAtLeast(0),
                    lastSensorTotal = existing?.lastSensorTotal,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateDailyStepGoal(goal: Int) =
        preferencesRepository.updateDailyStepGoal(goal)

    suspend fun updateWalkingPace(pace: WalkingPace) =
        preferencesRepository.updateWalkingPace(pace)

    suspend fun updateBackgroundStepTracking(enabled: Boolean) =
        preferencesRepository.updateBackgroundStepTracking(enabled)

    suspend fun addFoodEntry(entry: FoodEntryEntity): Long =
        foodEntryDao.insert(entry)

    suspend fun updateFoodEntry(entry: FoodEntryEntity) =
        foodEntryDao.update(entry)

    suspend fun deleteFoodEntry(id: Long) =
        foodEntryDao.deleteById(id)

    suspend fun addWeightEntry(dateIso: String, weightKg: Double, note: String = "") {
        weightEntryDao.insert(
            WeightEntryEntity(
                dateIso = dateIso,
                weightKg = weightKg,
                note = note
            )
        )
        if (dateIso >= DateUtils.todayIso()) {
            preferencesRepository.updateCurrentWeightKg(weightKg)
        }
    }

    suspend fun deleteWeightEntry(id: Long) =
        weightEntryDao.deleteById(id)

    suspend fun saveGoalConfiguration(profile: UserProfile, logInitialWeightIfEmpty: Boolean = true) {
        preferencesRepository.saveGoalConfiguration(profile)
        if (logInitialWeightIfEmpty) {
            weightEntryDao.insert(
                WeightEntryEntity(
                    dateIso = DateUtils.todayIso(),
                    weightKg = profile.currentWeightKg,
                    note = "Goal baseline"
                )
            )
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) =
        preferencesRepository.setOnboardingCompleted(completed)

    suspend fun updateThemeMode(mode: ThemeMode) =
        preferencesRepository.updateThemeMode(mode)

    suspend fun updateUnitSystem(unitSystem: UnitSystem) =
        preferencesRepository.updateUnitSystem(unitSystem)

    suspend fun updateTargetWeightKg(targetWeightKg: Double?) =
        preferencesRepository.updateTargetWeightKg(targetWeightKg)

    suspend fun updateReminders(enabled: Boolean, hour: Int = 9, minute: Int = 0) =
        preferencesRepository.updateReminders(enabled, hour, minute)

    suspend fun getAllDailyNutritionForExport(): List<DailyNutritionExportRow> =
        foodEntryDao.getAllDailyNutrition()

    suspend fun getAllWeightsForExport(): List<WeightEntryEntity> =
        weightEntryDao.getAllWeights()

    suspend fun getAllStepsForExport(): List<DailyStepsEntity> =
        stepsDao.getAllSteps()

    suspend fun deleteAllData() {
        foodEntryDao.deleteAll()
        weightEntryDao.deleteAll()
        stepsDao.deleteAll()
        preferencesRepository.clearAll()
    }
}
