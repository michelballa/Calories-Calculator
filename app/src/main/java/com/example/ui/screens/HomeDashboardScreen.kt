package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroTargets
import com.example.domain.model.MealType
import com.example.domain.model.StepBurnResult
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.sensors.StepCounterManager
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitLogo
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.CircularCalorieRing
import com.example.ui.components.FoodPhotoScannerSheet
import com.example.ui.components.MacroProgressBarRow
import com.example.ui.components.ScannerAutoTrigger
import com.example.ui.components.StepsCounterCard
import com.example.ui.components.formatCalories
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.FoodPhotoAnalysisUiState
import com.example.util.DateUtils
import kotlin.math.abs

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    todayTotals: DailyMacroTotals,
    recentFoods: List<FoodEntryEntity>,
    foodSearchQuery: String = "",
    foodCatalogResults: List<FoodCatalogEntity> = emptyList(),
    onFoodSearchQueryChanged: (String) -> Unit = {},
    stepBurn: StepBurnResult,
    liveCadenceSpm: Int,
    stepCounterManager: StepCounterManager,
    isBackgroundStepServiceActive: Boolean = false,
    onSetBackgroundStepTracking: (Boolean) -> Unit = {},
    onSensorStepsReceived: (Long) -> Unit,
    onLiveStepsDetected: (Int) -> Unit,
    onLiveCadenceChanged: (Int) -> Unit,
    onSetManualSteps: (Int) -> Unit,
    onUpdateWalkingPace: (WalkingPace) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalculator: () -> Unit,
    onQuickSaveFood: (
        mealType: MealType,
        name: String,
        serving: String,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double,
        saveToCatalog: Boolean,
        catalogServingGrams: Double
    ) -> Unit,
    photoAnalysisState: FoodPhotoAnalysisUiState = FoodPhotoAnalysisUiState.Idle,
    onAnalyzeFoodPhoto: (Bitmap) -> Unit = {},
    onPortionMultiplierChanged: (Double) -> Unit = {},
    onFoodPhotoError: (Bitmap?, String) -> Unit = { _, _ -> },
    onClearFoodPhotoAnalysis: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var showScannerSheet by rememberSaveable { mutableStateOf(false) }
    var scannerAutoTrigger by rememberSaveable { mutableStateOf(ScannerAutoTrigger.NONE) }
    var quickAddMealType by rememberSaveable { mutableStateOf(MealType.BREAKFAST) }
    val semantic = CalorieFitTheme.colors

    val targetCalories = profile.savedCalorieTarget
    val macroTargets = remember(targetCalories, profile.macroDistribution) {
        if (targetCalories > 0 && profile.macroDistribution.isValid) {
            CalorieCalculator.calculateMacros(targetCalories, profile.macroDistribution)
        } else {
            MacroTargets(0, 0, 0, 30, 40, 30)
        }
    }

    val remaining = targetCalories - todayTotals.calories

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CalorieFitLogo(size = 30.dp)
                        Text(
                            text = "CalorieFit",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Greeting
            item {
                Text(
                    text = DateUtils.greetingForCurrentHour(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Prompt card if user skipped onboarding without calculating a goal
            if (!profile.hasConfiguredGoal || targetCalories <= 0) {
                item {
                    CalorieFitCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        onClick = onOpenCalculator
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Set Your Calorie Goal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Calculate personalized daily calorie and macro targets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Calculator",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Calorie Ring Card
            item {
                CalorieFitCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularCalorieRing(
                            consumed = todayTotals.calories,
                            target = targetCalories,
                            modifier = Modifier.testTag("home_calorie_ring")
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CalorieStatBadge(
                                icon = Icons.Rounded.Restaurant,
                                iconTint = semantic.brandAccent,
                                iconBg = semantic.brandSoftBg,
                                label = "Consumed",
                                value = "${formatCalories(todayTotals.calories)} kcal"
                            )
                            val isOver = targetCalories > 0 && remaining < 0
                            CalorieStatBadge(
                                icon = Icons.Rounded.WbSunny,
                                iconTint = if (isOver) semantic.errorAccent else semantic.carbsAccent,
                                iconBg = if (isOver) semantic.errorBg else semantic.carbsSoftBg,
                                label = if (isOver) "Over Target" else "Remaining",
                                value = if (targetCalories > 0) {
                                    "${formatCalories(abs(remaining))} kcal"
                                } else {
                                    "—"
                                }
                            )
                        }
                    }
                }
            }

            // Macros Progress Card
            item {
                CalorieFitCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MacroProgressBarRow(
                            label = "Protein",
                            consumedGrams = todayTotals.proteinGrams,
                            targetGrams = macroTargets.proteinGrams,
                            color = semantic.proteinAccent
                        )
                        MacroProgressBarRow(
                            label = "Carbs",
                            consumedGrams = todayTotals.carbsGrams,
                            targetGrams = macroTargets.carbsGrams,
                            color = semantic.carbsAccent
                        )
                        MacroProgressBarRow(
                            label = "Fat",
                            consumedGrams = todayTotals.fatGrams,
                            targetGrams = macroTargets.fatGrams,
                            color = semantic.fatAccent
                        )
                    }
                }
            }

            // Steps & Active Calorie Burn Card
            item {
                StepsCounterCard(
                    profile = profile,
                    stepBurn = stepBurn,
                    liveCadenceSpm = liveCadenceSpm,
                    stepCounterManager = stepCounterManager,
                    isBackgroundServiceActive = isBackgroundStepServiceActive,
                    onSetBackgroundTracking = onSetBackgroundStepTracking,
                    onSensorStepsReceived = onSensorStepsReceived,
                    onLiveStepsDetected = onLiveStepsDetected,
                    onLiveCadenceChanged = onLiveCadenceChanged,
                    onSetManualSteps = onSetManualSteps,
                    onUpdateWalkingPace = onUpdateWalkingPace
                )
            }

            // Prominent Food Photo Calorie Scanner Hero Card
            item {
                CalorieFitCard(
                    onClick = {
                        quickAddMealType = MealType.BREAKFAST
                        scannerAutoTrigger = ScannerAutoTrigger.NONE
                        showScannerSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("home_scan_hero_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Scan Food Photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Scan Food Photo",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Take a picture of your food — calories & macros auto-calculate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Snap",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Primary Scan Food + Pick Photo CTA Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalorieFitPrimaryButton(
                        text = "Scan Food",
                        onClick = {
                            quickAddMealType = MealType.BREAKFAST
                            scannerAutoTrigger = ScannerAutoTrigger.NONE
                            showScannerSheet = true
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.CameraAlt, contentDescription = null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_scan_food_button")
                    )
                    OutlinedButton(
                        onClick = {
                            quickAddMealType = MealType.BREAKFAST
                            scannerAutoTrigger = ScannerAutoTrigger.PICK_PHOTO
                            showScannerSheet = true
                        },
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("home_pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Pick Photo",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showScannerSheet) {
        FoodPhotoScannerSheet(
            initialMealType = quickAddMealType,
            editingEntry = null,
            todayConsumedCalories = todayTotals.calories,
            calorieTarget = targetCalories,
            photoAnalysisState = photoAnalysisState,
            autoTrigger = scannerAutoTrigger,
            onAnalyzePhoto = onAnalyzeFoodPhoto,
            onPortionMultiplierChanged = onPortionMultiplierChanged,
            onPhotoError = onFoodPhotoError,
            onClearAnalysis = onClearFoodPhotoAnalysis,
            onDismiss = {
                showScannerSheet = false
                scannerAutoTrigger = ScannerAutoTrigger.NONE
                onClearFoodPhotoAnalysis()
            },
            onSave = { mealType, name, serving, calories, protein, carbs, fat ->
                onQuickSaveFood(
                    mealType,
                    name,
                    serving,
                    calories,
                    protein,
                    carbs,
                    fat,
                    false,
                    100.0
                )
                showScannerSheet = false
                scannerAutoTrigger = ScannerAutoTrigger.NONE
                onClearFoodPhotoAnalysis()
            }
        )
    }
}

@Composable
private fun CalorieStatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
