package com.example.domain.model

enum class Sex(val label: String) {
    MALE("Male"),
    FEMALE("Female")
}

enum class ActivityLevel(
    val title: String,
    val subtitle: String,
    val multiplier: Double
) {
    SEDENTARY("Sedentary", "Little or no exercise", 1.2),
    LIGHTLY_ACTIVE("Lightly Active", "1–3 days per week", 1.375),
    MODERATELY_ACTIVE("Moderately Active", "3–5 days per week", 1.55),
    VERY_ACTIVE("Very Active", "6–7 days per week", 1.725),
    EXTRA_ACTIVE("Extra Active", "Physical job or twice daily training", 1.9)
}

enum class WeightGoal(
    val title: String,
    val subtitle: String
) {
    LOSE("Lose Weight", "Burn fat with a calorie deficit"),
    MAINTAIN("Maintain Weight", "Keep your current weight"),
    GAIN("Gain Weight", "Build muscle with a calorie surplus")
}

enum class GoalPace(
    val label: String,
    val deltaKcal: Int
) {
    MILD("Mild", 250),
    MODERATE("Moderate", 500)
}

enum class BmrFormula(
    val title: String,
    val description: String
) {
    MIFFLIN_ST_JEOR("Mifflin-St Jeor", "Recommended standard equation for most adults"),
    WHO_FAO_UNU("WHO / FAO / UNU", "Schofield adult metabolic equation by age & sex"),
    REVISED_HARRIS_BENEDICT("Revised Harris-Benedict", "Roza & Shizgal (1984) metabolic equation"),
    KATCH_MCARDLE("Katch-McArdle", "Lean body mass formula (requires body fat %)")
}

enum class UnitSystem(val label: String) {
    METRIC("Metric (kg, cm)"),
    IMPERIAL("Imperial (lb, ft/in)")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class MealType(val title: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks")
}

enum class WalkingPace(
    val label: String,
    val subtitle: String,
    val met: Double,
    val stepsPerMinute: Double
) {
    CASUAL("Casual", "~3.2 km/h · 2.8 MET", 2.8, 80.0),
    MODERATE("Moderate", "~4.8 km/h · 3.5 MET", 3.5, 100.0),
    BRISK("Brisk", "~5.6 km/h · 4.3 MET", 4.3, 118.0)
}

data class StepBurnResult(
    val steps: Int,
    val distanceKm: Double,
    val distanceMiles: Double,
    val durationMinutes: Double,
    val netActiveCalories: Int,
    val grossCalories: Int,
    val pace: WalkingPace
)

data class MacroDistribution(
    val proteinPercent: Int = 30,
    val carbsPercent: Int = 40,
    val fatPercent: Int = 30
) {
    val isValid: Boolean
        get() = proteinPercent >= 0 && carbsPercent >= 0 && fatPercent >= 0 &&
            (proteinPercent + carbsPercent + fatPercent == 100)
}

data class MacroTargets(
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val proteinPercent: Int,
    val carbsPercent: Int,
    val fatPercent: Int
)

data class CalculatorInput(
    val sex: Sex = Sex.MALE,
    val age: Int = 28,
    val heightCm: Double = 175.0,
    val weightKg: Double = 70.0,
    val targetWeightKg: Double? = 65.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val weightGoal: WeightGoal = WeightGoal.LOSE,
    val goalPace: GoalPace = GoalPace.MODERATE,
    val formula: BmrFormula = BmrFormula.MIFFLIN_ST_JEOR,
    val bodyFatPercent: Double? = null,
    val macroDistribution: MacroDistribution = MacroDistribution()
)

data class CalorieCalculationResult(
    val bmr: Int,
    val tdee: Int,
    val dailyCalorieTarget: Int,
    val calorieDifference: Int,
    val weightGoal: WeightGoal,
    val formulaUsed: BmrFormula,
    val macroTargets: MacroTargets,
    val safeguardApplied: Boolean,
    val safeguardReason: String? = null,
    val age: Int = 28,
    val weightKg: Double = 70.0,
    val heightCm: Double = 175.0,
    val targetWeightKg: Double? = null
)

data class UserProfile(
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
    val macroDistribution: MacroDistribution = MacroDistribution(),
    val savedBmr: Int = 0,
    val savedTdee: Int = 0,
    val savedCalorieTarget: Int = 0,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val dailyStepGoal: Int = 10_000,
    val walkingPace: WalkingPace = WalkingPace.MODERATE,
    val backgroundStepTrackingEnabled: Boolean = true
)

data class DailyMacroTotals(
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0
)
