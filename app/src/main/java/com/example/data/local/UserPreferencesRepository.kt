package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.Sex
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.domain.model.WeightGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "caloriefit_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_CONFIGURED_GOAL = booleanPreferencesKey("has_configured_goal")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val SEX = stringPreferencesKey("sex")
        val AGE = intPreferencesKey("age")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val CURRENT_WEIGHT_KG = doublePreferencesKey("current_weight_kg")
        val TARGET_WEIGHT_KG = doublePreferencesKey("target_weight_kg")
        val BODY_FAT_PERCENT = doublePreferencesKey("body_fat_percent")
        val ACTIVITY_LEVEL = stringPreferencesKey("activity_level")
        val WEIGHT_GOAL = stringPreferencesKey("weight_goal")
        val GOAL_PACE = stringPreferencesKey("goal_pace")
        val FORMULA = stringPreferencesKey("formula")
        val PROTEIN_PCT = intPreferencesKey("protein_pct")
        val CARBS_PCT = intPreferencesKey("carbs_pct")
        val FAT_PCT = intPreferencesKey("fat_pct")
        val SAVED_BMR = intPreferencesKey("saved_bmr")
        val SAVED_TDEE = intPreferencesKey("saved_tdee")
        val SAVED_CALORIE_TARGET = intPreferencesKey("saved_calorie_target")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DAILY_STEP_GOAL = intPreferencesKey("daily_step_goal")
        val WALKING_PACE = stringPreferencesKey("walking_pace")
        val BACKGROUND_STEP_TRACKING_ENABLED = booleanPreferencesKey("background_step_tracking_enabled")
    }

    val userProfile: Flow<UserProfile> = context.userPreferencesDataStore.data.map { prefs ->
        UserProfile(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            hasConfiguredGoal = prefs[Keys.HAS_CONFIGURED_GOAL] ?: false,
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            unitSystem = enumOrDefault(prefs[Keys.UNIT_SYSTEM], UnitSystem.METRIC),
            sex = enumOrDefault(prefs[Keys.SEX], Sex.MALE),
            age = prefs[Keys.AGE] ?: 28,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 175.0,
            currentWeightKg = prefs[Keys.CURRENT_WEIGHT_KG] ?: 70.0,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT_KG],
            bodyFatPercent = prefs[Keys.BODY_FAT_PERCENT],
            activityLevel = enumOrDefault(prefs[Keys.ACTIVITY_LEVEL], ActivityLevel.MODERATELY_ACTIVE),
            weightGoal = enumOrDefault(prefs[Keys.WEIGHT_GOAL], WeightGoal.MAINTAIN),
            goalPace = enumOrDefault(prefs[Keys.GOAL_PACE], GoalPace.MODERATE),
            formula = enumOrDefault(prefs[Keys.FORMULA], BmrFormula.MIFFLIN_ST_JEOR),
            macroDistribution = MacroDistribution(
                proteinPercent = prefs[Keys.PROTEIN_PCT] ?: 30,
                carbsPercent = prefs[Keys.CARBS_PCT] ?: 40,
                fatPercent = prefs[Keys.FAT_PCT] ?: 30
            ),
            savedBmr = prefs[Keys.SAVED_BMR] ?: 0,
            savedTdee = prefs[Keys.SAVED_TDEE] ?: 0,
            savedCalorieTarget = prefs[Keys.SAVED_CALORIE_TARGET] ?: 0,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            dailyStepGoal = prefs[Keys.DAILY_STEP_GOAL] ?: 10_000,
            walkingPace = enumOrDefault(prefs[Keys.WALKING_PACE], WalkingPace.MODERATE),
            backgroundStepTrackingEnabled = prefs[Keys.BACKGROUND_STEP_TRACKING_ENABLED] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun saveGoalConfiguration(profile: UserProfile) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.HAS_CONFIGURED_GOAL] = true
            prefs[Keys.SEX] = profile.sex.name
            prefs[Keys.AGE] = profile.age
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.CURRENT_WEIGHT_KG] = profile.currentWeightKg
            if (profile.targetWeightKg != null) {
                prefs[Keys.TARGET_WEIGHT_KG] = profile.targetWeightKg
            } else {
                prefs.remove(Keys.TARGET_WEIGHT_KG)
            }
            if (profile.bodyFatPercent != null) {
                prefs[Keys.BODY_FAT_PERCENT] = profile.bodyFatPercent
            } else {
                prefs.remove(Keys.BODY_FAT_PERCENT)
            }
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.WEIGHT_GOAL] = profile.weightGoal.name
            prefs[Keys.GOAL_PACE] = profile.goalPace.name
            prefs[Keys.FORMULA] = profile.formula.name
            prefs[Keys.PROTEIN_PCT] = profile.macroDistribution.proteinPercent
            prefs[Keys.CARBS_PCT] = profile.macroDistribution.carbsPercent
            prefs[Keys.FAT_PCT] = profile.macroDistribution.fatPercent
            prefs[Keys.SAVED_BMR] = profile.savedBmr
            prefs[Keys.SAVED_TDEE] = profile.savedTdee
            prefs[Keys.SAVED_CALORIE_TARGET] = profile.savedCalorieTarget
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateUnitSystem(unitSystem: UnitSystem) {
        context.userPreferencesDataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun updateCurrentWeightKg(weightKg: Double) {
        context.userPreferencesDataStore.edit { it[Keys.CURRENT_WEIGHT_KG] = weightKg }
    }

    suspend fun updateTargetWeightKg(targetWeightKg: Double?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (targetWeightKg != null) {
                prefs[Keys.TARGET_WEIGHT_KG] = targetWeightKg
            } else {
                prefs.remove(Keys.TARGET_WEIGHT_KG)
            }
        }
    }

    suspend fun updateReminders(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour
            prefs[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun updateDailyStepGoal(goal: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DAILY_STEP_GOAL] = goal.coerceIn(1000, 100_000) }
    }

    suspend fun updateWalkingPace(pace: WalkingPace) {
        context.userPreferencesDataStore.edit { it[Keys.WALKING_PACE] = pace.name }
    }

    suspend fun updateBackgroundStepTracking(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.BACKGROUND_STEP_TRACKING_ENABLED] = enabled }
    }

    suspend fun clearAll() {
        context.userPreferencesDataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value == null) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }
}
