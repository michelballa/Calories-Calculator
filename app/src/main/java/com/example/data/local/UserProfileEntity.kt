package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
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

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val hasCompletedOnboarding: Boolean = false,
    val hasConfiguredGoal: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val sex: Sex = Sex.MALE,
    val age: Int = 28,
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 70.0,
    val targetWeightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val weightGoal: WeightGoal = WeightGoal.MAINTAIN,
    val goalPace: GoalPace = GoalPace.MODERATE,
    val formula: BmrFormula = BmrFormula.MIFFLIN_ST_JEOR,
    val proteinPercent: Int = 30,
    val carbsPercent: Int = 40,
    val fatPercent: Int = 30,
    val savedBmr: Int = 0,
    val savedTdee: Int = 0,
    val savedCalorieTarget: Int = 0,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val dailyStepGoal: Int = 10_000,
    val walkingPace: WalkingPace = WalkingPace.MODERATE,
    val backgroundStepTrackingEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): UserProfile = UserProfile(
        hasCompletedOnboarding = hasCompletedOnboarding,
        hasConfiguredGoal = hasConfiguredGoal,
        themeMode = themeMode,
        unitSystem = unitSystem,
        sex = sex,
        age = age,
        heightCm = heightCm,
        currentWeightKg = currentWeightKg,
        targetWeightKg = targetWeightKg,
        bodyFatPercent = bodyFatPercent,
        activityLevel = activityLevel,
        weightGoal = weightGoal,
        goalPace = goalPace,
        formula = formula,
        macroDistribution = MacroDistribution(
            proteinPercent = proteinPercent,
            carbsPercent = carbsPercent,
            fatPercent = fatPercent
        ),
        savedBmr = savedBmr,
        savedTdee = savedTdee,
        savedCalorieTarget = savedCalorieTarget,
        remindersEnabled = remindersEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        dailyStepGoal = dailyStepGoal,
        walkingPace = walkingPace,
        backgroundStepTrackingEnabled = backgroundStepTrackingEnabled
    )

    companion object {
        const val SINGLETON_ID = 1

        fun fromDomain(
            profile: UserProfile,
            updatedAt: Long = System.currentTimeMillis()
        ): UserProfileEntity = UserProfileEntity(
            id = SINGLETON_ID,
            hasCompletedOnboarding = profile.hasCompletedOnboarding,
            hasConfiguredGoal = profile.hasConfiguredGoal,
            themeMode = profile.themeMode,
            unitSystem = profile.unitSystem,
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
            proteinPercent = profile.macroDistribution.proteinPercent,
            carbsPercent = profile.macroDistribution.carbsPercent,
            fatPercent = profile.macroDistribution.fatPercent,
            savedBmr = profile.savedBmr,
            savedTdee = profile.savedTdee,
            savedCalorieTarget = profile.savedCalorieTarget,
            remindersEnabled = profile.remindersEnabled,
            reminderHour = profile.reminderHour,
            reminderMinute = profile.reminderMinute,
            dailyStepGoal = profile.dailyStepGoal,
            walkingPace = profile.walkingPace,
            backgroundStepTrackingEnabled = profile.backgroundStepTrackingEnabled,
            updatedAt = updatedAt
        )
    }
}
