package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sensors.StepCounterManager
import com.example.ui.screens.ActivityLevelScreen
import com.example.ui.screens.BmiCalculatorScreen
import com.example.ui.screens.CalculationResultsScreen
import com.example.ui.screens.DailySummaryScreen
import com.example.ui.screens.FoodDiaryScreen
import com.example.ui.screens.GoalSelectionScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PersonalDetailsScreen
import com.example.ui.screens.ProgressTrackingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.viewmodel.CalorieFitViewModel
import com.example.util.DateUtils

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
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

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomNavTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(Routes.DIARY, "Meals", Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu, "nav_meals"),
    BottomNavTab(Routes.PERSONAL_DETAILS, "Calculator", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calculator"),
    BottomNavTab(Routes.PROGRESS, "Progress", Icons.AutoMirrored.Rounded.ShowChart, Icons.AutoMirrored.Outlined.ShowChart, "nav_progress")
)

@Composable
fun CalorieFitNavGraph(
    viewModel: CalorieFitViewModel,
    stepCounterManager: StepCounterManager,
    requestedRoute: String? = null,
    onConsumeRequestedRoute: () -> Unit = {}
) {
    val navController = rememberNavController()
    val isProfileLoaded by viewModel.isProfileLoaded.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val draft by viewModel.calculatorDraft.collectAsStateWithLifecycle()
    val todayTotals by viewModel.todayTotals.collectAsStateWithLifecycle()
    val todayStepBurn by viewModel.todayStepBurn.collectAsStateWithLifecycle()
    val liveCadenceSpm by viewModel.liveCadenceSpm.collectAsStateWithLifecycle()
    val isBackgroundStepServiceActive by viewModel.isBackgroundStepServiceActive.collectAsStateWithLifecycle()
    val selectedDiaryDateIso by viewModel.selectedDiaryDateIso.collectAsStateWithLifecycle()
    val diaryEntries by viewModel.diaryEntries.collectAsStateWithLifecycle()
    val diaryTotals by viewModel.diaryTotals.collectAsStateWithLifecycle()
    val recentFoods by viewModel.recentFoods.collectAsStateWithLifecycle()
    val foodSearchQuery by viewModel.foodSearchQuery.collectAsStateWithLifecycle()
    val foodCatalogResults by viewModel.foodCatalogResults.collectAsStateWithLifecycle()
    val allCatalogFoods by viewModel.allCatalogFoods.collectAsStateWithLifecycle()
    val progressRangeDays by viewModel.progressRangeDays.collectAsStateWithLifecycle()
    val allWeights by viewModel.allWeightEntries.collectAsStateWithLifecycle()
    val filteredWeights by viewModel.filteredWeightEntries.collectAsStateWithLifecycle()
    val filteredDailyCalories by viewModel.filteredDailyCalories.collectAsStateWithLifecycle()
    val filteredStepsHistory by viewModel.filteredStepsHistory.collectAsStateWithLifecycle()
    val selectedSummaryDateIso by viewModel.selectedSummaryDateIso.collectAsStateWithLifecycle()
    val summaryFoodEntries by viewModel.summaryFoodEntries.collectAsStateWithLifecycle()
    val summaryTotals by viewModel.summaryTotals.collectAsStateWithLifecycle()
    val summaryStepBurn by viewModel.summaryStepBurn.collectAsStateWithLifecycle()
    val foodPhotoState by viewModel.foodPhotoState.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showMainNavBar = currentRoute in setOf(Routes.HOME, Routes.DIARY, Routes.PROGRESS)

    LaunchedEffect(isProfileLoaded, userProfile.hasCompletedOnboarding, requestedRoute) {
        val route = requestedRoute ?: return@LaunchedEffect
        if (isProfileLoaded && userProfile.hasCompletedOnboarding) {
            if (route in setOf(Routes.HOME, Routes.DIARY, Routes.DAILY_SUMMARY, Routes.PROGRESS, Routes.SETTINGS)) {
                navController.navigate(route) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                }
            }
            onConsumeRequestedRoute()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && showMainNavBar

        val onTabClick: (BottomNavTab) -> Unit = { tab ->
            if (tab.route == Routes.PERSONAL_DETAILS) {
                viewModel.syncDraftFromProfile()
                navController.navigate(Routes.PERSONAL_DETAILS) {
                    launchSingleTop = true
                }
            } else {
                navController.navigate(tab.route) {
                    popUpTo(Routes.HOME) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        Scaffold(
            bottomBar = {
                if (showMainNavBar && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onTabClick(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onTabClick(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.SPLASH,
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(200)) },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            isProfileLoaded = isProfileLoaded,
                            hasCompletedOnboarding = userProfile.hasCompletedOnboarding,
                            onNavigateNext = { goToHome ->
                                val target = if (goToHome) Routes.HOME else Routes.ONBOARDING
                                navController.navigate(target) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(
                            onGetStarted = {
                                viewModel.syncDraftFromProfile()
                                navController.navigate(Routes.PERSONAL_DETAILS)
                            },
                            onSkip = {
                                viewModel.markOnboardingCompleted()
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.PERSONAL_DETAILS) {
                        PersonalDetailsScreen(
                            draft = draft,
                            onBack = { navController.popBackStack() },
                            onSexSelected = viewModel::updateSex,
                            onUnitSystemSelected = viewModel::switchCalculatorUnitSystem,
                            onAgeChanged = viewModel::updateAge,
                            onHeightCmChanged = viewModel::updateHeightCm,
                            onHeightFeetChanged = viewModel::updateHeightFeet,
                            onHeightInchesChanged = viewModel::updateHeightInches,
                            onWeightChanged = viewModel::updateWeight,
                            onFormulaSelected = viewModel::updateFormula,
                            onBodyFatChanged = viewModel::updateBodyFat,
                            onOpenBmiCalculator = {
                                navController.navigate(Routes.BMI_CALCULATOR) {
                                    launchSingleTop = true
                                }
                            },
                            onNext = {
                                if (viewModel.validatePersonalDetails()) {
                                    navController.navigate(Routes.GOAL_SELECTION)
                                }
                            }
                        )
                    }

                    composable(Routes.GOAL_SELECTION) {
                        GoalSelectionScreen(
                            draft = draft,
                            onBack = { navController.popBackStack() },
                            onGoalSelected = viewModel::updateWeightGoal,
                            onPaceSelected = viewModel::updateGoalPace,
                            onTargetWeightChanged = viewModel::updateTargetWeight,
                            onNext = { navController.navigate(Routes.ACTIVITY_LEVEL) }
                        )
                    }

                    composable(Routes.ACTIVITY_LEVEL) {
                        ActivityLevelScreen(
                            draft = draft,
                            onBack = { navController.popBackStack() },
                            onActivitySelected = viewModel::updateActivityLevel,
                            onMacrosUpdated = viewModel::updateMacroDistribution,
                            onCalculate = {
                                if (viewModel.calculateFromDraft()) {
                                    navController.navigate(Routes.RESULTS)
                                }
                            }
                        )
                    }

                    composable(Routes.RESULTS) {
                        CalculationResultsScreen(
                            result = draft.calculationResult,
                            unitSystem = draft.unitSystem,
                            onBack = { navController.popBackStack() },
                            onSaveGoal = {
                                viewModel.saveCalculatedGoal {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(0) {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onRecalculate = {
                                navController.popBackStack(Routes.PERSONAL_DETAILS, inclusive = false)
                            }
                        )
                    }

                    composable(Routes.BMI_CALCULATOR) {
                        BmiCalculatorScreen(
                            profile = userProfile,
                            onBack = { navController.popBackStack() },
                            onApplyToCalculator = { unitSystem, age, heightCm, weightKg, recommendedGoal ->
                                viewModel.applyBmiInputsToDraft(
                                    unitSystem = unitSystem,
                                    age = age,
                                    heightCm = heightCm,
                                    weightKg = weightKg,
                                    recommendedGoal = recommendedGoal
                                )
                                navController.navigate(Routes.PERSONAL_DETAILS) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        HomeDashboardScreen(
                            profile = userProfile,
                            todayTotals = todayTotals,
                            recentFoods = recentFoods,
                            foodSearchQuery = foodSearchQuery,
                            foodCatalogResults = foodCatalogResults,
                            onFoodSearchQueryChanged = viewModel::updateFoodSearchQuery,
                            stepBurn = todayStepBurn,
                            liveCadenceSpm = liveCadenceSpm,
                            stepCounterManager = stepCounterManager,
                            isBackgroundStepServiceActive = isBackgroundStepServiceActive,
                            onSetBackgroundStepTracking = viewModel::setBackgroundStepTracking,
                            onSensorStepsReceived = viewModel::onSensorStepsReceived,
                            onLiveStepsDetected = viewModel::onLiveStepsDetected,
                            onLiveCadenceChanged = viewModel::onLiveCadenceChanged,
                            onSetManualSteps = viewModel::setTodayManualSteps,
                            onUpdateWalkingPace = viewModel::updateWalkingPace,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenCalculator = {
                                viewModel.syncDraftFromProfile()
                                navController.navigate(Routes.PERSONAL_DETAILS)
                            },
                            onQuickSaveFood = { mealType, name, serving, calories, protein, carbs, fat, saveToCatalog, catalogServingGrams ->
                                viewModel.saveFoodEntry(
                                    existingId = null,
                                    mealType = mealType,
                                    name = name,
                                    serving = serving,
                                    calories = calories,
                                    proteinGrams = protein,
                                    carbsGrams = carbs,
                                    fatGrams = fat,
                                    dateIso = DateUtils.todayIso(),
                                    saveToCatalog = saveToCatalog,
                                    catalogServingGrams = catalogServingGrams
                                )
                            },
                            photoAnalysisState = foodPhotoState,
                            onAnalyzeFoodPhoto = viewModel::analyzeFoodPhoto,
                            onPortionMultiplierChanged = viewModel::updateAnalyzedPortionMultiplier,
                            onFoodPhotoError = viewModel::setFoodPhotoError,
                            onClearFoodPhotoAnalysis = viewModel::clearFoodPhotoAnalysis,
                            contentPadding = innerPadding
                        )
                    }

                    composable(Routes.DIARY) {
                        FoodDiaryScreen(
                            selectedDateIso = selectedDiaryDateIso,
                            entries = diaryEntries,
                            totals = diaryTotals,
                            calorieTarget = userProfile.savedCalorieTarget,
                            profile = userProfile,
                            allCatalogFoods = allCatalogFoods,
                            recentFoods = recentFoods,
                            foodSearchQuery = foodSearchQuery,
                            foodCatalogResults = foodCatalogResults,
                            onFoodSearchQueryChanged = viewModel::updateFoodSearchQuery,
                            onBack = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.HOME) { inclusive = true }
                                }
                            },
                            onPreviousDay = { viewModel.changeDiaryDate(-1) },
                            onNextDay = { viewModel.changeDiaryDate(1) },
                            onJumpToday = { viewModel.setDiaryDate(DateUtils.todayIso()) },
                            onSaveFood = { existingId, mealType, name, serving, calories, protein, carbs, fat, saveToCatalog, catalogServingGrams ->
                                viewModel.saveFoodEntry(
                                    existingId = existingId,
                                    mealType = mealType,
                                    name = name,
                                    serving = serving,
                                    calories = calories,
                                    proteinGrams = protein,
                                    carbsGrams = carbs,
                                    fatGrams = fat,
                                    saveToCatalog = saveToCatalog,
                                    catalogServingGrams = catalogServingGrams
                                )
                            },
                            onDeleteFood = viewModel::deleteFoodEntry,
                            photoAnalysisState = foodPhotoState,
                            onAnalyzeFoodPhoto = viewModel::analyzeFoodPhoto,
                            onPortionMultiplierChanged = viewModel::updateAnalyzedPortionMultiplier,
                            onFoodPhotoError = viewModel::setFoodPhotoError,
                            onClearFoodPhotoAnalysis = viewModel::clearFoodPhotoAnalysis,
                            contentPadding = innerPadding
                        )
                    }

                    composable(Routes.PROGRESS) {
                        ProgressTrackingScreen(
                            profile = userProfile,
                            allWeights = allWeights,
                            filteredWeights = filteredWeights,
                            filteredDailyCalories = filteredDailyCalories,
                            filteredStepsHistory = filteredStepsHistory,
                            todayConsumedCalories = todayTotals.calories,
                            todayBurnedCalories = todayStepBurn.netActiveCalories,
                            selectedRangeDays = progressRangeDays,
                            onBack = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.HOME) { inclusive = true }
                                }
                            },
                            onOpenDailySummary = {
                                viewModel.setSummaryDate(DateUtils.todayIso())
                                navController.navigate(Routes.DAILY_SUMMARY)
                            },
                            onOpenBmiCalculator = {
                                navController.navigate(Routes.BMI_CALCULATOR) {
                                    launchSingleTop = true
                                }
                            },
                            onBuildExportCsv = viewModel::buildProgressCsvPayload,
                            onSelectRangeDays = viewModel::setProgressRangeDays,
                            onAddWeight = viewModel::addWeightEntry,
                            onDeleteWeight = viewModel::deleteWeightEntry,
                            onUpdateTargetWeight = viewModel::updateTargetWeightDisplay,
                            contentPadding = innerPadding
                        )
                    }

                    composable(Routes.DAILY_SUMMARY) {
                        DailySummaryScreen(
                            selectedDateIso = selectedSummaryDateIso,
                            profile = userProfile,
                            totals = summaryTotals,
                            foodEntries = summaryFoodEntries,
                            stepBurn = summaryStepBurn,
                            dailyCaloriesHistory = filteredDailyCalories,
                            stepsHistory = filteredStepsHistory,
                            onBack = { navController.popBackStack() },
                            onPreviousDay = { viewModel.changeSummaryDate(-1) },
                            onNextDay = { viewModel.changeSummaryDate(1) },
                            onJumpToday = { viewModel.setSummaryDate(DateUtils.todayIso()) },
                            onSelectDate = viewModel::setSummaryDate,
                            onOpenDiaryForDate = { dateIso ->
                                viewModel.setDiaryDate(dateIso)
                                navController.navigate(Routes.DIARY) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            profile = userProfile,
                            stepCounterManager = stepCounterManager,
                            onBack = { navController.popBackStack() },
                            onEditPersonalInfo = {
                                viewModel.syncDraftFromProfile()
                                navController.navigate(Routes.PERSONAL_DETAILS)
                            },
                            onOpenBmiCalculator = {
                                navController.navigate(Routes.BMI_CALCULATOR) {
                                    launchSingleTop = true
                                }
                            },
                            onUpdateUnitSystem = viewModel::setUnitSystem,
                            onUpdateThemeMode = viewModel::setThemeMode,
                            onUpdateReminders = viewModel::setRemindersEnabled,
                            onUpdateStepGoal = viewModel::updateDailyStepGoal,
                            onUpdateWalkingPace = viewModel::updateWalkingPace,
                            onUpdateBackgroundStepTracking = viewModel::setBackgroundStepTracking,
                            onSaveGoalSettings = viewModel::saveDirectGoalSettings,
                            onBuildExportCsv = viewModel::buildProgressCsvPayload,
                            onDeleteAllData = {
                                viewModel.deleteAllData {
                                    navController.navigate(Routes.ONBOARDING) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
