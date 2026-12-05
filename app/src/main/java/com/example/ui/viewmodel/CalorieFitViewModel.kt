package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseFoodPhotoCalorieAnalyzer
import com.example.ai.FoodPhotoAnalysisResult
import com.example.ai.FoodPhotoCalorieAnalyzer
import com.example.data.local.DailyCalorieSummary
import com.example.data.local.DailyStepsEntity
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.data.local.WeightEntryEntity
import com.example.data.repository.CalorieFitRepository
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.export.CsvExportPayload
import com.example.domain.export.ProgressCsvExporter
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.CalculatorInput
import com.example.domain.model.CalorieCalculationResult
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.GoalPace
import com.example.domain.model.MacroDistribution
import com.example.domain.model.MealType
import com.example.domain.model.Sex
import com.example.domain.model.StepBurnResult
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.domain.model.WeightGoal
import com.example.sensors.StepTrackingCoordinator
import com.example.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG_PHOTO_AI = "CalorieFitPhotoVM"

sealed interface FoodPhotoAnalysisUiState {
    data object Idle : FoodPhotoAnalysisUiState
    data class Analyzing(val previewBitmap: Bitmap) : FoodPhotoAnalysisUiState
    data class Success(
        val previewBitmap: Bitmap,
        val baseResult: FoodPhotoAnalysisResult,
        val portionMultiplier: Double = 1.0
    ) : FoodPhotoAnalysisUiState {
        val scaledResult: FoodPhotoAnalysisResult
            get() = baseResult.scaledBy(portionMultiplier)
    }
    data class Error(
        val previewBitmap: Bitmap?,
        val message: String
    ) : FoodPhotoAnalysisUiState
}

data class CalculatorDraftState(
    val sex: Sex = Sex.MALE,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val ageText: String = "28",
    val heightCmText: String = "175",
    val heightFeetText: String = "5",
    val heightInchesText: String = "9",
    val weightText: String = "70",
    val targetWeightText: String = "65",
    val weightGoal: WeightGoal = WeightGoal.LOSE,
    val goalPace: GoalPace = GoalPace.MODERATE,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val formula: BmrFormula = BmrFormula.MIFFLIN_ST_JEOR,
    val bodyFatText: String = "18",
    val proteinPercent: Int = 30,
    val carbsPercent: Int = 40,
    val fatPercent: Int = 30,
    val personalDetailsError: String? = null,
    val calculationError: String? = null,
    val calculationResult: CalorieCalculationResult? = null
)

enum class SetupStep(val stepNumber: Int, val label: String) {
    WELCOME(0, "Welcome"),
    PERSONAL_DETAILS(1, "Personal Details"),
    GOAL_SELECTION(2, "Goal Selection"),
    ACTIVITY_LEVEL(3, "Activity Level"),
    RESULTS(4, "Results"),
    COMPLETED(5, "Completed")
}

data class SetupProgressState(
    val currentStep: SetupStep = SetupStep.WELCOME,
    val completedSteps: Set<SetupStep> = emptySet(),
    val isPersonalDetailsCompleted: Boolean = false,
    val isGoalSelectionCompleted: Boolean = false,
    val isActivityLevelCompleted: Boolean = false,
    val progressFraction: Float = 0f,
    val liveEstimatedCalories: Int? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalorieFitViewModel @Inject constructor(
    private val repository: CalorieFitRepository,
    private val stepTrackingCoordinator: StepTrackingCoordinator? = null,
    private val foodPhotoAnalyzer: FoodPhotoCalorieAnalyzer = FirebaseFoodPhotoCalorieAnalyzer()
) : ViewModel() {

    private val _foodPhotoState = MutableStateFlow<FoodPhotoAnalysisUiState>(FoodPhotoAnalysisUiState.Idle)
    val foodPhotoState: StateFlow<FoodPhotoAnalysisUiState> = _foodPhotoState.asStateFlow()
    private var photoAnalysisJob: Job? = null

    private val _isProfileLoaded = MutableStateFlow(false)
    val isProfileLoaded: StateFlow<Boolean> = _isProfileLoaded.asStateFlow()

    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProfile()
        )

    private val _calculatorDraft = MutableStateFlow(CalculatorDraftState())
    val calculatorDraft: StateFlow<CalculatorDraftState> = _calculatorDraft.asStateFlow()

    private val _setupStep = MutableStateFlow(SetupStep.WELCOME)
    private val _completedSetupSteps = MutableStateFlow<Set<SetupStep>>(emptySet())

    val setupProgress: StateFlow<SetupProgressState> = combine(
        _setupStep,
        _completedSetupSteps,
        _calculatorDraft
    ) { step, completed, draft ->
        val previewCalories = computeDraftCaloriePreview(draft)
        val completedWizardCount = listOf(
            SetupStep.PERSONAL_DETAILS,
            SetupStep.GOAL_SELECTION,
            SetupStep.ACTIVITY_LEVEL
        ).count { it in completed }
        SetupProgressState(
            currentStep = step,
            completedSteps = completed,
            isPersonalDetailsCompleted = SetupStep.PERSONAL_DETAILS in completed,
            isGoalSelectionCompleted = SetupStep.GOAL_SELECTION in completed,
            isActivityLevelCompleted = SetupStep.ACTIVITY_LEVEL in completed,
            progressFraction = (completedWizardCount / 3f).coerceIn(0f, 1f),
            liveEstimatedCalories = previewCalories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SetupProgressState()
    )

    private val todayIsoFlow = MutableStateFlow(DateUtils.todayIso())

    val todayFoodEntries: StateFlow<List<FoodEntryEntity>> = todayIsoFlow
        .flatMapLatest { repository.observeFoodEntriesForDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayTotals: StateFlow<DailyMacroTotals> = todayFoodEntries
        .map { entries -> summarizeEntries(entries) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyMacroTotals())

    private val _selectedDiaryDateIso = MutableStateFlow(DateUtils.todayIso())
    val selectedDiaryDateIso: StateFlow<String> = _selectedDiaryDateIso.asStateFlow()

    val diaryEntries: StateFlow<List<FoodEntryEntity>> = _selectedDiaryDateIso
        .flatMapLatest { repository.observeFoodEntriesForDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryTotals: StateFlow<DailyMacroTotals> = diaryEntries
        .map { entries -> summarizeEntries(entries) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyMacroTotals())

    val recentFoods: StateFlow<List<FoodEntryEntity>> = repository.observeRecentFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _foodSearchQuery = MutableStateFlow("")
    val foodSearchQuery: StateFlow<String> = _foodSearchQuery.asStateFlow()

    val foodCatalogResults: StateFlow<List<FoodCatalogEntity>> = _foodSearchQuery
        .flatMapLatest { query -> repository.searchFoodCatalog(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCatalogFoods: StateFlow<List<FoodCatalogEntity>> = repository.allCatalogFoods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _progressRangeDays = MutableStateFlow(90)
    val progressRangeDays: StateFlow<Int> = _progressRangeDays.asStateFlow()

    val allWeightEntries: StateFlow<List<WeightEntryEntity>> = repository.allWeightEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredWeightEntries: StateFlow<List<WeightEntryEntity>> = _progressRangeDays
        .flatMapLatest { days -> repository.observeWeightsSince(DateUtils.daysAgoIso(days)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredDailyCalories: StateFlow<List<DailyCalorieSummary>> = _progressRangeDays
        .flatMapLatest { days -> repository.observeDailyCaloriesSince(DateUtils.daysAgoIso(days)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _liveCadenceSpm = MutableStateFlow(0)
    val liveCadenceSpm: StateFlow<Int> =
        stepTrackingCoordinator?.liveCadenceSpm ?: _liveCadenceSpm.asStateFlow()

    val isBackgroundStepServiceActive: StateFlow<Boolean> =
        stepTrackingCoordinator?.isBackgroundServiceActive ?: MutableStateFlow(false).asStateFlow()

    val todaySteps: StateFlow<Int> = todayIsoFlow
        .flatMapLatest { repository.observeStepsForDate(it) }
        .map { it?.steps ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val todayStepBurn: StateFlow<StepBurnResult> = combine(
        todaySteps,
        userProfile,
        liveCadenceSpm
    ) { steps, profile, cadence ->
        val effectivePace = if (cadence >= 40) {
            StepCalorieCalculator.paceFromCadence(cadence)
        } else {
            profile.walkingPace
        }
        StepCalorieCalculator.calculate(
            steps = steps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            sex = profile.sex,
            pace = effectivePace
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StepBurnResult(0, 0.0, 0.0, 0.0, 0, 0, WalkingPace.MODERATE)
    )

    val filteredStepsHistory: StateFlow<List<DailyStepsEntity>> = _progressRangeDays
        .flatMapLatest { days -> repository.observeStepsSince(DateUtils.daysAgoIso(days)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedSummaryDateIso = MutableStateFlow(DateUtils.todayIso())
    val selectedSummaryDateIso: StateFlow<String> = _selectedSummaryDateIso.asStateFlow()

    val summaryFoodEntries: StateFlow<List<FoodEntryEntity>> = _selectedSummaryDateIso
        .flatMapLatest { repository.observeFoodEntriesForDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summaryTotals: StateFlow<DailyMacroTotals> = summaryFoodEntries
        .map { entries -> summarizeEntries(entries) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyMacroTotals())

    val summaryStepBurn: StateFlow<StepBurnResult> = combine(
        _selectedSummaryDateIso,
        _selectedSummaryDateIso.flatMapLatest { repository.observeStepsForDate(it) },
        userProfile,
        liveCadenceSpm
    ) { dateIso, stepsEntity, profile, cadence ->
        val effectivePace = if (dateIso == DateUtils.todayIso() && cadence >= 40) {
            StepCalorieCalculator.paceFromCadence(cadence)
        } else {
            profile.walkingPace
        }
        StepCalorieCalculator.calculate(
            steps = stepsEntity?.steps ?: 0,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            sex = profile.sex,
            pace = effectivePace
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StepBurnResult(0, 0.0, 0.0, 0.0, 0, 0, WalkingPace.MODERATE)
    )

    init {
        viewModelScope.launch {
            repository.ensureFoodCatalogSeeded()
            val loaded = repository.userProfile.first()
            syncDraftFromProfile(loaded)
            _isProfileLoaded.value = true
        }
    }

    fun refreshTodayDate() {
        todayIsoFlow.value = DateUtils.todayIso()
    }

    fun syncDraftFromProfile(profile: UserProfile = userProfile.value) {
        val (feet, inches) = CalorieCalculator.cmToFeetAndInches(profile.heightCm)
        val roundedInches = inches.roundToInt()
        val displayFeet = if (roundedInches == 12) feet + 1 else feet
        val displayInches = if (roundedInches == 12) 0 else roundedInches
        val weightValue = if (profile.unitSystem == UnitSystem.METRIC) {
            profile.currentWeightKg
        } else {
            CalorieCalculator.kgToLb(profile.currentWeightKg)
        }
        val targetValue = profile.targetWeightKg?.let {
            if (profile.unitSystem == UnitSystem.METRIC) it else CalorieCalculator.kgToLb(it)
        }

        _calculatorDraft.value = CalculatorDraftState(
            sex = profile.sex,
            unitSystem = profile.unitSystem,
            ageText = profile.age.toString(),
            heightCmText = formatDecimal(profile.heightCm),
            heightFeetText = displayFeet.toString(),
            heightInchesText = displayInches.toString(),
            weightText = formatDecimal(weightValue),
            targetWeightText = targetValue?.let { formatDecimal(it) } ?: "",
            weightGoal = profile.weightGoal,
            goalPace = profile.goalPace,
            activityLevel = profile.activityLevel,
            formula = profile.formula,
            bodyFatText = profile.bodyFatPercent?.let { formatDecimal(it) } ?: "18",
            proteinPercent = profile.macroDistribution.proteinPercent,
            carbsPercent = profile.macroDistribution.carbsPercent,
            fatPercent = profile.macroDistribution.fatPercent
        )
    }

    fun startSetupFlow() {
        syncDraftFromProfile()
        _completedSetupSteps.update { it + SetupStep.WELCOME }
        _setupStep.value = SetupStep.PERSONAL_DETAILS
    }

    fun onSetupStepBack(previousStep: SetupStep) {
        _setupStep.value = previousStep
    }

    fun markOnboardingCompleted() {
        _completedSetupSteps.update {
            it + SetupStep.WELCOME
        }
        _setupStep.value = SetupStep.COMPLETED
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }

    fun applyBmiInputsToDraft(
        unitSystem: UnitSystem,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        recommendedGoal: WeightGoal
    ) {
        val (feet, inches) = CalorieCalculator.cmToFeetAndInches(heightCm)
        val roundedInches = inches.roundToInt()
        val displayFeet = if (roundedInches == 12) feet + 1 else feet
        val displayInches = if (roundedInches == 12) 0 else roundedInches
        val weightVal = if (unitSystem == UnitSystem.METRIC) weightKg else CalorieCalculator.kgToLb(weightKg)

        _calculatorDraft.update { current ->
            current.copy(
                unitSystem = unitSystem,
                ageText = age.toString(),
                heightCmText = formatDecimal(heightCm),
                heightFeetText = displayFeet.toString(),
                heightInchesText = displayInches.toString(),
                weightText = formatDecimal(weightVal),
                weightGoal = recommendedGoal,
                personalDetailsError = null
            )
        }
    }

    fun updateSex(sex: Sex) {
        _calculatorDraft.update { it.copy(sex = sex, personalDetailsError = null) }
    }

    fun updateAge(ageText: String) {
        _calculatorDraft.update { it.copy(ageText = ageText.filter { ch -> ch.isDigit() }, personalDetailsError = null) }
    }

    fun updateHeightCm(text: String) {
        _calculatorDraft.update { it.copy(heightCmText = sanitizeDecimal(text), personalDetailsError = null) }
    }

    fun updateHeightFeet(text: String) {
        _calculatorDraft.update { it.copy(heightFeetText = text.filter { ch -> ch.isDigit() }, personalDetailsError = null) }
    }

    fun updateHeightInches(text: String) {
        _calculatorDraft.update { it.copy(heightInchesText = sanitizeDecimal(text), personalDetailsError = null) }
    }

    fun updateWeight(text: String) {
        _calculatorDraft.update { it.copy(weightText = sanitizeDecimal(text), personalDetailsError = null) }
    }

    fun updateTargetWeight(text: String) {
        _calculatorDraft.update { it.copy(targetWeightText = sanitizeDecimal(text)) }
    }

    fun switchCalculatorUnitSystem(newUnit: UnitSystem) {
        val current = _calculatorDraft.value
        if (current.unitSystem == newUnit) return

        val heightCm = parseDraftHeightCm(current) ?: 175.0
        val weightKg = parseDraftWeightKg(current) ?: 70.0
        val targetKg = parseDraftTargetWeightKg(current)

        val (feet, inches) = CalorieCalculator.cmToFeetAndInches(heightCm)
        val roundedInches = inches.roundToInt()
        val displayFeet = if (roundedInches == 12) feet + 1 else feet
        val displayInches = if (roundedInches == 12) 0 else roundedInches

        _calculatorDraft.update {
            it.copy(
                unitSystem = newUnit,
                heightCmText = formatDecimal(heightCm),
                heightFeetText = displayFeet.toString(),
                heightInchesText = displayInches.toString(),
                weightText = formatDecimal(
                    if (newUnit == UnitSystem.METRIC) weightKg else CalorieCalculator.kgToLb(weightKg)
                ),
                targetWeightText = targetKg?.let { tk ->
                    formatDecimal(if (newUnit == UnitSystem.METRIC) tk else CalorieCalculator.kgToLb(tk))
                } ?: "",
                personalDetailsError = null
            )
        }
    }

    fun updateWeightGoal(goal: WeightGoal) {
        _calculatorDraft.update { it.copy(weightGoal = goal) }
    }

    fun updateGoalPace(pace: GoalPace) {
        _calculatorDraft.update { it.copy(goalPace = pace) }
    }

    fun updateActivityLevel(level: ActivityLevel) {
        _calculatorDraft.update { it.copy(activityLevel = level) }
    }

    fun updateFormula(formula: BmrFormula) {
        _calculatorDraft.update { it.copy(formula = formula, personalDetailsError = null, calculationError = null) }
    }

    fun updateBodyFat(text: String) {
        _calculatorDraft.update { it.copy(bodyFatText = sanitizeDecimal(text), personalDetailsError = null, calculationError = null) }
    }

    fun updateMacroDistribution(protein: Int, carbs: Int, fat: Int) {
        _calculatorDraft.update {
            it.copy(
                proteinPercent = protein.coerceIn(0, 100),
                carbsPercent = carbs.coerceIn(0, 100),
                fatPercent = fat.coerceIn(0, 100),
                calculationError = null
            )
        }
    }

    fun validatePersonalDetails(): Boolean {
        val draft = _calculatorDraft.value
        val age = draft.ageText.toIntOrNull()
        if (age == null) {
            _calculatorDraft.update { it.copy(personalDetailsError = "Please enter your age.") }
            return false
        }
        if (age < CalorieCalculator.MIN_ADULT_AGE) {
            _calculatorDraft.update {
                it.copy(
                    personalDetailsError = "Standard CalorieFit formulas are designed for adults (18+). " +
                        "Please consult a pediatrician or healthcare professional for ages under 18."
                )
            }
            return false
        }
        if (age > CalorieCalculator.MAX_ADULT_AGE) {
            _calculatorDraft.update { it.copy(personalDetailsError = "Please enter an age between 18 and 120.") }
            return false
        }

        val heightCm = parseDraftHeightCm(draft)
        if (heightCm == null || heightCm !in CalorieCalculator.MIN_HEIGHT_CM..CalorieCalculator.MAX_HEIGHT_CM) {
            _calculatorDraft.update {
                it.copy(
                    personalDetailsError = if (draft.unitSystem == UnitSystem.METRIC) {
                        "Please enter a valid height between 90 and 250 cm."
                    } else {
                        "Please enter a valid height (between 3 ft and 8 ft 2 in)."
                    }
                )
            }
            return false
        }

        val weightKg = parseDraftWeightKg(draft)
        if (weightKg == null || weightKg !in CalorieCalculator.MIN_WEIGHT_KG..CalorieCalculator.MAX_WEIGHT_KG) {
            _calculatorDraft.update {
                it.copy(
                    personalDetailsError = if (draft.unitSystem == UnitSystem.METRIC) {
                        "Please enter a valid weight between 30 and 350 kg."
                    } else {
                        "Please enter a valid weight between 66 and 770 lb."
                    }
                )
            }
            return false
        }

        if (draft.formula == BmrFormula.KATCH_MCARDLE) {
            val bf = draft.bodyFatText.toDoubleOrNull()
            if (bf == null || bf !in CalorieCalculator.MIN_BODY_FAT..CalorieCalculator.MAX_BODY_FAT) {
                _calculatorDraft.update {
                    it.copy(personalDetailsError = "Katch-McArdle requires body fat between 3% and 70%.")
                }
                return false
            }
        }

        _calculatorDraft.update { it.copy(personalDetailsError = null) }
        return true
    }

    fun completePersonalDetailsStep(): Boolean {
        if (!validatePersonalDetails()) return false
        _completedSetupSteps.update { it + SetupStep.WELCOME + SetupStep.PERSONAL_DETAILS }
        _setupStep.value = SetupStep.GOAL_SELECTION
        persistDraftProgress()
        return true
    }

    fun completeGoalSelectionStep() {
        _completedSetupSteps.update { it + SetupStep.GOAL_SELECTION }
        _setupStep.value = SetupStep.ACTIVITY_LEVEL
        persistDraftProgress()
    }

    fun completeActivityLevelStep(): Boolean {
        if (!calculateFromDraft()) return false
        _completedSetupSteps.update { it + SetupStep.ACTIVITY_LEVEL }
        _setupStep.value = SetupStep.RESULTS
        persistDraftProgress()
        return true
    }

    private fun persistDraftProgress() {
        val draft = _calculatorDraft.value
        val age = draft.ageText.toIntOrNull() ?: return
        val heightCm = parseDraftHeightCm(draft) ?: return
        val weightKg = parseDraftWeightKg(draft) ?: return
        val targetWeightKg = parseDraftTargetWeightKg(draft)
        val bodyFat = draft.bodyFatText.toDoubleOrNull()
        viewModelScope.launch {
            repository.saveSetupDraftProgress(
                sex = draft.sex,
                unitSystem = draft.unitSystem,
                age = age,
                heightCm = heightCm,
                currentWeightKg = weightKg,
                targetWeightKg = targetWeightKg,
                weightGoal = draft.weightGoal,
                goalPace = draft.goalPace,
                activityLevel = draft.activityLevel,
                formula = draft.formula,
                bodyFatPercent = bodyFat,
                macroDistribution = MacroDistribution(
                    proteinPercent = draft.proteinPercent,
                    carbsPercent = draft.carbsPercent,
                    fatPercent = draft.fatPercent
                )
            )
        }
    }

    private fun computeDraftCaloriePreview(draft: CalculatorDraftState): Int? {
        val age = draft.ageText.toIntOrNull() ?: return null
        val heightCm = parseDraftHeightCm(draft) ?: return null
        val weightKg = parseDraftWeightKg(draft) ?: return null
        val targetWeightKg = parseDraftTargetWeightKg(draft)
        val macroSum = draft.proteinPercent + draft.carbsPercent + draft.fatPercent
        val macros = if (macroSum == 100) {
            MacroDistribution(draft.proteinPercent, draft.carbsPercent, draft.fatPercent)
        } else {
            MacroDistribution()
        }
        val input = CalculatorInput(
            sex = draft.sex,
            age = age,
            heightCm = heightCm,
            weightKg = weightKg,
            targetWeightKg = targetWeightKg,
            activityLevel = draft.activityLevel,
            weightGoal = draft.weightGoal,
            goalPace = draft.goalPace,
            formula = draft.formula,
            bodyFatPercent = draft.bodyFatText.toDoubleOrNull(),
            macroDistribution = macros
        )
        return (CalorieCalculator.calculate(input) as? CalorieCalculator.CalculationOutcome.Success)
            ?.result
            ?.dailyCalorieTarget
    }

    fun calculateFromDraft(): Boolean {
        val draft = _calculatorDraft.value
        val age = draft.ageText.toIntOrNull() ?: 0
        val heightCm = parseDraftHeightCm(draft) ?: 0.0
        val weightKg = parseDraftWeightKg(draft) ?: 0.0
        val targetWeightKg = parseDraftTargetWeightKg(draft)
        val bodyFat = if (draft.formula == BmrFormula.KATCH_MCARDLE) {
            draft.bodyFatText.toDoubleOrNull()
        } else {
            draft.bodyFatText.toDoubleOrNull()
        }

        val input = CalculatorInput(
            sex = draft.sex,
            age = age,
            heightCm = heightCm,
            weightKg = weightKg,
            targetWeightKg = targetWeightKg,
            activityLevel = draft.activityLevel,
            weightGoal = draft.weightGoal,
            goalPace = draft.goalPace,
            formula = draft.formula,
            bodyFatPercent = bodyFat,
            macroDistribution = MacroDistribution(
                proteinPercent = draft.proteinPercent,
                carbsPercent = draft.carbsPercent,
                fatPercent = draft.fatPercent
            )
        )

        return when (val outcome = CalorieCalculator.calculate(input)) {
            is CalorieCalculator.CalculationOutcome.Success -> {
                _calculatorDraft.update {
                    it.copy(
                        calculationError = null,
                        calculationResult = outcome.result
                    )
                }
                true
            }
            is CalorieCalculator.CalculationOutcome.ValidationError -> {
                _calculatorDraft.update {
                    it.copy(calculationError = outcome.message)
                }
                false
            }
        }
    }

    fun saveCalculatedGoal(onSaved: () -> Unit) {
        val draft = _calculatorDraft.value
        val result = draft.calculationResult ?: return
        val heightCm = parseDraftHeightCm(draft) ?: return
        val weightKg = parseDraftWeightKg(draft) ?: return
        val targetWeightKg = parseDraftTargetWeightKg(draft)
        val age = draft.ageText.toIntOrNull() ?: return
        val currentProfile = userProfile.value

        val updatedProfile = currentProfile.copy(
            hasCompletedOnboarding = true,
            hasConfiguredGoal = true,
            unitSystem = draft.unitSystem,
            sex = draft.sex,
            age = age,
            heightCm = heightCm,
            currentWeightKg = weightKg,
            targetWeightKg = targetWeightKg,
            bodyFatPercent = draft.bodyFatText.toDoubleOrNull(),
            activityLevel = draft.activityLevel,
            weightGoal = draft.weightGoal,
            goalPace = draft.goalPace,
            formula = draft.formula,
            macroDistribution = MacroDistribution(
                proteinPercent = draft.proteinPercent,
                carbsPercent = draft.carbsPercent,
                fatPercent = draft.fatPercent
            ),
            savedBmr = result.bmr,
            savedTdee = result.tdee,
            savedCalorieTarget = result.dailyCalorieTarget
        )

        viewModelScope.launch {
            val hasWeights = allWeightEntries.value.isNotEmpty()
            repository.saveGoalConfiguration(
                profile = updatedProfile,
                logInitialWeightIfEmpty = !hasWeights
            )
            onSaved()
        }
    }

    fun changeDiaryDate(deltaDays: Int) {
        _selectedDiaryDateIso.update { DateUtils.addDays(it, deltaDays) }
    }

    fun setDiaryDate(dateIso: String) {
        _selectedDiaryDateIso.value = dateIso
    }

    fun changeSummaryDate(deltaDays: Int) {
        _selectedSummaryDateIso.update { DateUtils.addDays(it, deltaDays) }
    }

    fun setSummaryDate(dateIso: String) {
        _selectedSummaryDateIso.value = dateIso
    }

    fun updateFoodSearchQuery(query: String) {
        _foodSearchQuery.value = query
    }

    fun saveFoodEntry(
        existingId: Long?,
        mealType: MealType,
        name: String,
        serving: String,
        calories: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double,
        dateIso: String = _selectedDiaryDateIso.value,
        saveToCatalog: Boolean = false,
        catalogServingGrams: Double = 100.0
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanServing = serving.trim().ifEmpty { "1 serving" }
            val entry = FoodEntryEntity(
                id = existingId ?: 0L,
                dateIso = dateIso,
                mealType = mealType,
                name = cleanName,
                serving = cleanServing,
                calories = calories.coerceAtLeast(0),
                proteinGrams = proteinGrams.coerceAtLeast(0.0),
                carbsGrams = carbsGrams.coerceAtLeast(0.0),
                fatGrams = fatGrams.coerceAtLeast(0.0)
            )
            if (existingId != null && existingId > 0L) {
                repository.updateFoodEntry(entry)
            } else {
                repository.addFoodEntry(entry)
            }
            if (saveToCatalog) {
                repository.saveCustomFoodToCatalog(
                    name = cleanName,
                    servingLabel = cleanServing,
                    servingGrams = catalogServingGrams,
                    calories = calories,
                    proteinGrams = proteinGrams,
                    carbsGrams = carbsGrams,
                    fatGrams = fatGrams
                )
            }
        }
    }

    fun deleteFoodEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteFoodEntry(id)
        }
    }

    fun analyzeFoodPhoto(bitmap: Bitmap) {
        photoAnalysisJob?.cancel()
        photoAnalysisJob = viewModelScope.launch {
            _foodPhotoState.value = FoodPhotoAnalysisUiState.Analyzing(bitmap)
            try {
                val result = foodPhotoAnalyzer.analyzeFoodPhoto(bitmap)
                if (!result.isFoodDetected || result.estimatedCalories <= 0) {
                    _foodPhotoState.value = FoodPhotoAnalysisUiState.Error(
                        previewBitmap = bitmap,
                        message = result.healthNote.ifBlank {
                            "No food items detected in this picture. Please retake a clearer photo of your meal."
                        }
                    )
                } else {
                    _foodPhotoState.value = FoodPhotoAnalysisUiState.Success(
                        previewBitmap = bitmap,
                        baseResult = result,
                        portionMultiplier = 1.0
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG_PHOTO_AI, "Food photo calorie analysis timed out", e)
                _foodPhotoState.value = FoodPhotoAnalysisUiState.Error(
                    previewBitmap = bitmap,
                    message = "Food calorie analysis timed out. Please try again with a clearer photo or check your connection."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG_PHOTO_AI, "Food photo calorie analysis failed", e)
                _foodPhotoState.value = FoodPhotoAnalysisUiState.Error(
                    previewBitmap = bitmap,
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not analyze food photo. Please try again."
                )
            }
        }
    }

    fun updateAnalyzedPortionMultiplier(multiplier: Double) {
        val current = _foodPhotoState.value
        if (current is FoodPhotoAnalysisUiState.Success) {
            _foodPhotoState.value = current.copy(
                portionMultiplier = multiplier.coerceIn(0.25, 4.0)
            )
        }
    }

    fun setFoodPhotoError(bitmap: Bitmap?, message: String) {
        photoAnalysisJob?.cancel()
        _foodPhotoState.value = FoodPhotoAnalysisUiState.Error(bitmap, message)
    }

    fun clearFoodPhotoAnalysis() {
        photoAnalysisJob?.cancel()
        _foodPhotoState.value = FoodPhotoAnalysisUiState.Idle
    }

    fun setProgressRangeDays(days: Int) {
        _progressRangeDays.value = days
    }

    fun addWeightEntry(dateIso: String, displayWeight: Double, note: String = "") {
        val weightKg = if (userProfile.value.unitSystem == UnitSystem.METRIC) {
            displayWeight
        } else {
            CalorieCalculator.lbToKg(displayWeight)
        }
        viewModelScope.launch {
            repository.addWeightEntry(dateIso = dateIso, weightKg = weightKg, note = note)
        }
    }

    fun deleteWeightEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteWeightEntry(id)
        }
    }

    fun updateTargetWeightDisplay(displayWeight: Double?) {
        val targetKg = displayWeight?.let {
            if (userProfile.value.unitSystem == UnitSystem.METRIC) it else CalorieCalculator.lbToKg(it)
        }
        viewModelScope.launch {
            repository.updateTargetWeightKg(targetKg)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            repository.updateUnitSystem(unitSystem)
            switchCalculatorUnitSystem(unitSystem)
        }
    }

    fun setRemindersEnabled(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        viewModelScope.launch {
            repository.updateReminders(enabled, hour, minute)
        }
    }

    fun onSensorStepsReceived(totalSinceReboot: Long) {
        val today = DateUtils.todayIso()
        if (todayIsoFlow.value != today) {
            todayIsoFlow.value = today
        }
        viewModelScope.launch {
            repository.recordSensorStepsTotal(today, totalSinceReboot)
        }
    }

    fun onLiveStepsDetected(deltaSteps: Int) {
        if (deltaSteps <= 0) return
        val today = DateUtils.todayIso()
        if (todayIsoFlow.value != today) {
            todayIsoFlow.value = today
        }
        viewModelScope.launch {
            repository.recordDetectedSteps(today, deltaSteps)
        }
    }

    fun onLiveCadenceChanged(spm: Int) {
        val clamped = spm.coerceAtLeast(0)
        _liveCadenceSpm.value = clamped
        stepTrackingCoordinator?.setLiveCadence(clamped)
    }

    fun setTodayManualSteps(steps: Int) {
        viewModelScope.launch {
            repository.setManualStepsForDate(DateUtils.todayIso(), steps)
        }
    }

    fun addTodayManualSteps(delta: Int) {
        viewModelScope.launch {
            val updated = (todaySteps.value + delta).coerceAtLeast(0)
            repository.setManualStepsForDate(DateUtils.todayIso(), updated)
        }
    }

    fun updateDailyStepGoal(goal: Int) {
        viewModelScope.launch {
            repository.updateDailyStepGoal(goal)
        }
    }

    fun updateWalkingPace(pace: WalkingPace) {
        viewModelScope.launch {
            repository.updateWalkingPace(pace)
        }
    }

    fun setBackgroundStepTracking(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateBackgroundStepTracking(enabled)
        }
    }

    fun saveDirectGoalSettings(
        weightGoal: WeightGoal,
        activityLevel: ActivityLevel,
        proteinPct: Int,
        carbsPct: Int,
        fatPct: Int
    ) {
        val profile = userProfile.value
        val input = CalculatorInput(
            sex = profile.sex,
            age = profile.age,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg,
            targetWeightKg = profile.targetWeightKg,
            activityLevel = activityLevel,
            weightGoal = weightGoal,
            goalPace = profile.goalPace,
            formula = profile.formula,
            bodyFatPercent = profile.bodyFatPercent,
            macroDistribution = MacroDistribution(proteinPct, carbsPct, fatPct)
        )
        val outcome = CalorieCalculator.calculate(input)
        if (outcome is CalorieCalculator.CalculationOutcome.Success) {
            val res = outcome.result
            viewModelScope.launch {
                val updated = profile.copy(
                    hasConfiguredGoal = true,
                    weightGoal = weightGoal,
                    activityLevel = activityLevel,
                    macroDistribution = MacroDistribution(proteinPct, carbsPct, fatPct),
                    savedBmr = res.bmr,
                    savedTdee = res.tdee,
                    savedCalorieTarget = res.dailyCalorieTarget
                )
                repository.saveGoalConfiguration(updated, logInitialWeightIfEmpty = false)
                syncDraftFromProfile(updated)
            }
        }
    }

    suspend fun buildProgressCsvPayload(): CsvExportPayload {
        val nutrition = repository.getAllDailyNutritionForExport()
        val steps = repository.getAllStepsForExport()
        val weights = repository.getAllWeightsForExport()
        return ProgressCsvExporter.buildCsv(
            profile = userProfile.value,
            nutritionRows = nutrition,
            stepRows = steps,
            weightRows = weights,
            todayIso = DateUtils.todayIso()
        )
    }

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllData()
            syncDraftFromProfile(UserProfile())
            _selectedDiaryDateIso.value = DateUtils.todayIso()
            onComplete()
        }
    }

    private fun parseDraftHeightCm(draft: CalculatorDraftState): Double? {
        return if (draft.unitSystem == UnitSystem.METRIC) {
            draft.heightCmText.toDoubleOrNull()
        } else {
            val ft = draft.heightFeetText.toIntOrNull() ?: return null
            val inch = draft.heightInchesText.toDoubleOrNull() ?: 0.0
            if (inch < 0.0 || inch >= 12.0) return null
            CalorieCalculator.feetInchesToCm(ft, inch)
        }
    }

    private fun parseDraftWeightKg(draft: CalculatorDraftState): Double? {
        val value = draft.weightText.toDoubleOrNull() ?: return null
        return if (draft.unitSystem == UnitSystem.METRIC) {
            value
        } else {
            CalorieCalculator.lbToKg(value)
        }
    }

    private fun parseDraftTargetWeightKg(draft: CalculatorDraftState): Double? {
        val value = draft.targetWeightText.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return if (draft.unitSystem == UnitSystem.METRIC) {
            value
        } else {
            CalorieCalculator.lbToKg(value)
        }
    }

    private fun summarizeEntries(entries: List<FoodEntryEntity>): DailyMacroTotals {
        var cals = 0
        var p = 0.0
        var c = 0.0
        var f = 0.0
        for (entry in entries) {
            cals += entry.calories
            p += entry.proteinGrams
            c += entry.carbsGrams
            f += entry.fatGrams
        }
        return DailyMacroTotals(
            calories = cals,
            proteinGrams = p,
            carbsGrams = c,
            fatGrams = f
        )
    }

    private fun sanitizeDecimal(input: String): String {
        var dotSeen = false
        return buildString {
            for (ch in input) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    append(ch)
                }
            }
        }
    }

    private fun formatDecimal(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    class Factory(
        private val repository: CalorieFitRepository,
        private val stepTrackingCoordinator: StepTrackingCoordinator? = null,
        private val foodPhotoAnalyzer: FoodPhotoCalorieAnalyzer = FirebaseFoodPhotoCalorieAnalyzer()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalorieFitViewModel(repository, stepTrackingCoordinator, foodPhotoAnalyzer) as T
        }
    }
}
