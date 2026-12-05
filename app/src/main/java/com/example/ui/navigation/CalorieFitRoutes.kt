package com.example.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Legacy string route keys preserved for AppWidget launch intent extras and deep links.
 */
object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val WELCOME = "welcome"
    const val PERSONAL_DETAILS = "personal_details"
    const val GOAL_SELECTION = "goal_selection"
    const val ACTIVITY_LEVEL = "activity_level"
    const val RESULTS = "results"
    const val BMI_CALCULATOR = "bmi_calculator"
    const val HOME = "home"
    const val DIARY = "diary"
    const val PROGRESS = "progress"
    const val DAILY_SUMMARY = "daily_summary"
    const val SETTINGS = "settings"
}

/**
 * Type-safe Navigation Compose destinations for CalorieFit.
 */
@Serializable
sealed interface CalorieFitRoute {
    @Serializable
    data object Splash : CalorieFitRoute

    @Serializable
    data object Welcome : CalorieFitRoute

    @Serializable
    data object PersonalDetails : CalorieFitRoute

    @Serializable
    data object GoalSelection : CalorieFitRoute

    @Serializable
    data object ActivityLevel : CalorieFitRoute

    @Serializable
    data object Results : CalorieFitRoute

    @Serializable
    data object BmiCalculator : CalorieFitRoute

    @Serializable
    data object Home : CalorieFitRoute

    @Serializable
    data object Diary : CalorieFitRoute

    @Serializable
    data object Progress : CalorieFitRoute

    @Serializable
    data object DailySummary : CalorieFitRoute

    @Serializable
    data object Settings : CalorieFitRoute

    companion object {
        fun fromDeepLinkString(route: String?): CalorieFitRoute? = when (route) {
            Routes.SPLASH -> Splash
            Routes.ONBOARDING, Routes.WELCOME -> Welcome
            Routes.PERSONAL_DETAILS -> PersonalDetails
            Routes.GOAL_SELECTION -> GoalSelection
            Routes.ACTIVITY_LEVEL -> ActivityLevel
            Routes.RESULTS -> Results
            Routes.BMI_CALCULATOR -> BmiCalculator
            Routes.HOME -> Home
            Routes.DIARY -> Diary
            Routes.PROGRESS -> Progress
            Routes.DAILY_SUMMARY -> DailySummary
            Routes.SETTINGS -> Settings
            else -> null
        }
    }
}
