package com.example.widget

import android.content.Context
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.UserProfile
import com.example.util.DateUtils
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class CalorieFitWidgetSnapshot(
    val dateIso: String,
    val consumedCalories: Int,
    val calorieTarget: Int,
    val remainingCalories: Int,
    val isOverCalorieTarget: Boolean,
    val calorieProgressFraction: Float,
    val steps: Int,
    val stepGoal: Int,
    val stepProgressFraction: Float,
    val activeBurnCalories: Int,
    val netCalories: Int
)

object CalorieFitWidgetSnapshotLoader {

    fun computeSnapshot(
        profile: UserProfile,
        consumedCalories: Int,
        steps: Int,
        dateIso: String = DateUtils.todayIso()
    ): CalorieFitWidgetSnapshot {
        val safeConsumed = consumedCalories.coerceAtLeast(0)
        val safeTarget = profile.savedCalorieTarget.coerceAtLeast(0)
        val safeSteps = steps.coerceAtLeast(0)
        val safeStepGoal = profile.dailyStepGoal.coerceAtLeast(1)

        val stepBurn = StepCalorieCalculator.calculate(
            steps = safeSteps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            sex = profile.sex,
            pace = profile.walkingPace
        )

        val remaining = if (safeTarget > 0) safeTarget - safeConsumed else 0
        val isOver = safeTarget > 0 && safeConsumed > safeTarget
        val calorieFraction = if (safeTarget > 0) {
            (safeConsumed.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val stepFraction = (safeSteps.toFloat() / safeStepGoal.toFloat()).coerceIn(0f, 1f)

        return CalorieFitWidgetSnapshot(
            dateIso = dateIso,
            consumedCalories = safeConsumed,
            calorieTarget = safeTarget,
            remainingCalories = abs(remaining),
            isOverCalorieTarget = isOver,
            calorieProgressFraction = calorieFraction,
            steps = safeSteps,
            stepGoal = safeStepGoal,
            stepProgressFraction = stepFraction,
            activeBurnCalories = stepBurn.netActiveCalories,
            netCalories = safeConsumed - stepBurn.netActiveCalories
        )
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun preferencesRepository(): UserPreferencesRepository
        fun repository(): CalorieFitRepository
    }

    suspend fun loadCurrent(context: Context): CalorieFitWidgetSnapshot = withContext(Dispatchers.IO) {
        val today = DateUtils.todayIso()
        val entryPoint = runCatching {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java
            )
        }.getOrNull()
        if (entryPoint != null) {
            val profile = entryPoint.repository().userProfile.first()
            val consumed = entryPoint.repository().getCaloriesForDate(today)
            val steps = entryPoint.repository().getStepsCountForDate(today)
            return@withContext computeSnapshot(
                profile = profile,
                consumedCalories = consumed,
                steps = steps,
                dateIso = today
            )
        }

        val db = CalorieFitDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val profile = db.userProfileDao().getProfile()?.toDomain() ?: prefs.userProfile.first()
        val consumed = db.foodEntryDao().getCaloriesForDate(today)
        val steps = db.stepsDao().getStepsForDate(today)?.steps ?: 0
        computeSnapshot(
            profile = profile,
            consumedCalories = consumed,
            steps = steps,
            dateIso = today
        )
    }
}
