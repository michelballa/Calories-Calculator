package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.components.FloatingEnergyOrbsCanvas
import com.example.ui.components.MacroProgressBarRow
import com.example.ui.components.StepsCounterCard
import com.example.ui.components.formatCalories
import kotlinx.coroutines.launch
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.CarbsAmber
import com.example.ui.theme.CarbsAmberSoft
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FatGold
import com.example.ui.theme.ProteinPurple
import com.example.ui.theme.SoftMint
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
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var quickAddInVoiceMode by remember { mutableStateOf(false) }
    var quickAddMealType by remember { mutableStateOf(MealType.BREAKFAST) }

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
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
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
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Calculate personalized daily calorie and macro targets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                val isOver = targetCalories > 0 && remaining < 0
                val orbBurstAnim = remember { Animatable(0f) }
                val orbScope = rememberCoroutineScope()
                CalorieFitCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .testTag("home_moving_orbs_canvas")
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    orbScope.launch {
                                        orbBurstAnim.snapTo(0f)
                                        orbBurstAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 680, easing = LinearEasing)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            FloatingEnergyOrbsCanvas(
                                isOverTarget = isOver,
                                burstTriggerFraction = orbBurstAnim.value
                            )
                            CircularCalorieRing(
                                consumed = todayTotals.calories,
                                target = targetCalories
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CalorieStatBadge(
                                icon = Icons.Rounded.Restaurant,
                                iconTint = BrandGreen,
                                iconBg = SoftMint,
                                label = "Consumed",
                                value = "${formatCalories(todayTotals.calories)} kcal"
                            )
                            val isOver = targetCalories > 0 && remaining < 0
                            CalorieStatBadge(
                                icon = Icons.Rounded.WbSunny,
                                iconTint = if (isOver) ErrorRed else CarbsAmber,
                                iconBg = CarbsAmberSoft,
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
                            color = ProteinPurple
                        )
                        MacroProgressBarRow(
                            label = "Carbs",
                            consumedGrams = todayTotals.carbsGrams,
                            targetGrams = macroTargets.carbsGrams,
                            color = CarbsAmber
                        )
                        MacroProgressBarRow(
                            label = "Fat",
                            consumedGrams = todayTotals.fatGrams,
                            targetGrams = macroTargets.fatGrams,
                            color = FatGold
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

            // Prominent Voice Meal Entry Hero Card
            item {
                CalorieFitCard(
                    onClick = {
                        quickAddMealType = MealType.BREAKFAST
                        quickAddInVoiceMode = true
                        showQuickAddSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("home_voice_hero_card")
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
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice Meal Log",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Log Meal by Voice",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Say \"Breakfast 2 boiled eggs\" — calories auto-calculate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Speak",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Primary Add Food + Prominent Voice Log CTA Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalorieFitPrimaryButton(
                        text = "Add Food",
                        onClick = {
                            quickAddMealType = MealType.BREAKFAST
                            quickAddInVoiceMode = false
                            showQuickAddSheet = true
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_add_food_button")
                    )
                    OutlinedButton(
                        onClick = {
                            quickAddMealType = MealType.BREAKFAST
                            quickAddInVoiceMode = true
                            showQuickAddSheet = true
                        },
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("home_voice_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Voice Log",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showQuickAddSheet) {
        AddEditFoodBottomSheet(
            initialMealType = quickAddMealType,
            editingEntry = null,
            recentFoods = recentFoods,
            foodSearchQuery = foodSearchQuery,
            foodCatalogResults = foodCatalogResults,
            onFoodSearchQueryChanged = onFoodSearchQueryChanged,
            startInVoiceMode = quickAddInVoiceMode,
            onDismiss = {
                showQuickAddSheet = false
                quickAddInVoiceMode = false
            },
            onSave = { mealType, name, serving, calories, protein, carbs, fat, saveToCatalog, catalogServingGrams ->
                onQuickSaveFood(
                    mealType,
                    name,
                    serving,
                    calories,
                    protein,
                    carbs,
                    fat,
                    saveToCatalog,
                    catalogServingGrams
                )
                showQuickAddSheet = false
                quickAddInVoiceMode = false
            },
            onDelete = null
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
