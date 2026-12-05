package com.example.data.repository

import com.example.data.local.DailyCalorieSummary
import com.example.data.local.DailyNutritionExportRow
import com.example.data.local.DailyStepsEntity
import com.example.data.local.FoodCatalogDao
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodCatalogSeed
import com.example.data.local.FoodEntryDao
import com.example.data.local.FoodEntryEntity
import com.example.data.local.StepsDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserProfileDao
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeightEntryDao
import com.example.data.local.WeightEntryEntity
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

class CalorieFitRepository(
    private val foodEntryDao: FoodEntryDao,
    private val weightEntryDao: WeightEntryDao,
    private val stepsDao: StepsDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val foodCatalogDao: FoodCatalogDao? = null,
    private val userProfileDao: UserProfileDao? = null,
    private val onWidgetDataChanged: (() -> Unit)? = null
) {
    private val stepsMutex = Mutex()
    private val profileMutex = Mutex()
    val userProfile: Flow<UserProfile> = if (userProfileDao != null) {
        combine(
            userProfileDao.observeProfile(),
            preferencesRepository.userProfile
        ) { entity, prefsProfile ->
            entity?.toDomain() ?: prefsProfile
        }
    } else {
        preferencesRepository.userProfile
    }

    val allCatalogFoods: Flow<List<FoodCatalogEntity>> =
        foodCatalogDao?.observeAllCatalogFoods() ?: flowOf(FoodCatalogSeed.buildSeedEntities())

    fun searchFoodCatalog(query: String): Flow<List<FoodCatalogEntity>> {
        val trimmed = query.trim()
        val dao = foodCatalogDao ?: return flowOf(
            FoodCatalogSeed.buildSeedEntities().filter { item ->
                trimmed.isEmpty() ||
                    item.name.contains(trimmed, ignoreCase = true) ||
                    item.searchTerms.contains(trimmed, ignoreCase = true) ||
                    item.category.contains(trimmed, ignoreCase = true)
            }
        )
        return if (trimmed.isEmpty()) {
            dao.observeAllCatalogFoods()
        } else {
            dao.searchCatalogFoods(trimmed)
        }
    }

    suspend fun ensureFoodCatalogSeeded() {
        val dao = foodCatalogDao ?: return
        if (dao.count() == 0) {
            dao.insertAll(FoodCatalogSeed.buildSeedEntities())
        }
    }

    suspend fun saveCustomFoodToCatalog(
        name: String,
        servingLabel: String,
        servingGrams: Double,
        calories: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double
    ) {
        val dao = foodCatalogDao ?: return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val safeGrams = servingGrams.coerceAtLeast(10.0)
        val factor = 100.0 / safeGrams
        val slug = cleanName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { System.currentTimeMillis().toString() }
        dao.upsert(
            FoodCatalogEntity(
                id = "custom_$slug",
                name = cleanName,
                category = "Custom",
                searchTerms = "${cleanName.lowercase(Locale.US)}, custom",
                caloriesPer100g = calories.coerceAtLeast(0) * factor,
                proteinPer100g = proteinGrams.coerceAtLeast(0.0) * factor,
                carbsPer100g = carbsGrams.coerceAtLeast(0.0) * factor,
                fatPer100g = fatGrams.coerceAtLeast(0.0) * factor,
                defaultServingLabel = servingLabel.ifBlank { "1 serving (${safeGrams.toInt()} g)" },
                defaultServingGrams = safeGrams,
                isUserCustom = true
            )
        )
    }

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
                onWidgetDataChanged?.invoke()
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
            onWidgetDataChanged?.invoke()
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
            onWidgetDataChanged?.invoke()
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
        onWidgetDataChanged?.invoke()
    }

    suspend fun updateDailyStepGoal(goal: Int) {
        val normalized = goal.coerceIn(1000, 100_000)
        preferencesRepository.updateDailyStepGoal(normalized)
        syncUserProfileInRoom { it.copy(dailyStepGoal = normalized) }
        onWidgetDataChanged?.invoke()
    }

    suspend fun updateWalkingPace(pace: WalkingPace) {
        preferencesRepository.updateWalkingPace(pace)
        syncUserProfileInRoom { it.copy(walkingPace = pace) }
        onWidgetDataChanged?.invoke()
    }

    suspend fun updateBackgroundStepTracking(enabled: Boolean) {
        preferencesRepository.updateBackgroundStepTracking(enabled)
        syncUserProfileInRoom { it.copy(backgroundStepTrackingEnabled = enabled) }
    }

    suspend fun getCaloriesForDate(dateIso: String): Int =
        foodEntryDao.getCaloriesForDate(dateIso)

    suspend fun getStepsCountForDate(dateIso: String): Int =
        stepsDao.getStepsForDate(dateIso)?.steps ?: 0

    suspend fun addFoodEntry(entry: FoodEntryEntity): Long =
        foodEntryDao.insert(entry).also { onWidgetDataChanged?.invoke() }

    suspend fun updateFoodEntry(entry: FoodEntryEntity) {
        foodEntryDao.update(entry)
        onWidgetDataChanged?.invoke()
    }

    suspend fun deleteFoodEntry(id: Long) {
        foodEntryDao.deleteById(id)
        onWidgetDataChanged?.invoke()
    }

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
            syncUserProfileInRoom { it.copy(currentWeightKg = weightKg) }
        }
    }

    suspend fun deleteWeightEntry(id: Long) =
        weightEntryDao.deleteById(id)

    suspend fun saveGoalConfiguration(profile: UserProfile, logInitialWeightIfEmpty: Boolean = true) {
        preferencesRepository.saveGoalConfiguration(profile)
        syncUserProfileInRoom { current ->
            current.copy(
                hasCompletedOnboarding = true,
                hasConfiguredGoal = true,
                sex = profile.sex,
                age = profile.age,
                heightCm = profile.heightCm,
                currentWeightKg = profile.currentWeightKg,
                targetWeightKg = profile.targetWeightKg,
                bodyFatPercent = profile.bodyFatPercent,
                activityLevel = profile.activityLevel,
                weightGoal = profile.weightGoal,
                goalPace = profile.goalPace,
                formula = profile.formula,
                macroDistribution = profile.macroDistribution,
                savedBmr = profile.savedBmr,
                savedTdee = profile.savedTdee,
                savedCalorieTarget = profile.savedCalorieTarget
            )
        }
        if (logInitialWeightIfEmpty) {
            weightEntryDao.insert(
                WeightEntryEntity(
                    dateIso = DateUtils.todayIso(),
                    weightKg = profile.currentWeightKg,
                    note = "Goal baseline"
                )
            )
        }
        onWidgetDataChanged?.invoke()
    }

    suspend fun saveSetupDraftProgress(
        sex: com.example.domain.model.Sex,
        unitSystem: UnitSystem,
        age: Int,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double?,
        weightGoal: com.example.domain.model.WeightGoal,
        goalPace: com.example.domain.model.GoalPace,
        activityLevel: com.example.domain.model.ActivityLevel,
        formula: com.example.domain.model.BmrFormula,
        bodyFatPercent: Double?,
        macroDistribution: com.example.domain.model.MacroDistribution
    ) {
        syncUserProfileInRoom { current ->
            current.copy(
                sex = sex,
                unitSystem = unitSystem,
                age = age,
                heightCm = heightCm,
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg,
                weightGoal = weightGoal,
                goalPace = goalPace,
                activityLevel = activityLevel,
                formula = formula,
                bodyFatPercent = bodyFatPercent,
                macroDistribution = macroDistribution
            )
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesRepository.setOnboardingCompleted(completed)
        syncUserProfileInRoom { it.copy(hasCompletedOnboarding = completed) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        preferencesRepository.updateThemeMode(mode)
        syncUserProfileInRoom { it.copy(themeMode = mode) }
    }

    suspend fun updateUnitSystem(unitSystem: UnitSystem) {
        preferencesRepository.updateUnitSystem(unitSystem)
        syncUserProfileInRoom { it.copy(unitSystem = unitSystem) }
    }

    suspend fun updateTargetWeightKg(targetWeightKg: Double?) {
        preferencesRepository.updateTargetWeightKg(targetWeightKg)
        syncUserProfileInRoom { it.copy(targetWeightKg = targetWeightKg) }
    }

    suspend fun updateReminders(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        preferencesRepository.updateReminders(enabled, hour, minute)
        syncUserProfileInRoom {
            it.copy(
                remindersEnabled = enabled,
                reminderHour = hour,
                reminderMinute = minute
            )
        }
    }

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
        foodCatalogDao?.deleteCustomFoods()
        userProfileDao?.deleteAll()
        preferencesRepository.clearAll()
        onWidgetDataChanged?.invoke()
    }

    private suspend fun syncUserProfileInRoom(transform: (UserProfile) -> UserProfile) {
        val dao = userProfileDao ?: return
        profileMutex.withLock {
            val base = dao.getProfile()?.toDomain() ?: preferencesRepository.userProfile.first()
            dao.upsert(UserProfileEntity.fromDomain(transform(base)))
        }
    }
}
