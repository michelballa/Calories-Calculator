package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.WhoMacroFoodRecommender
import com.example.domain.calculator.WhoMacroFoodRecommender.RecommendationFocus
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MealType
import com.example.domain.model.UserProfile
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.FoodPhotoScannerSheet
import com.example.ui.components.ScannerAutoTrigger
import com.example.ui.components.WhoMacroRecommendationsCard
import com.example.ui.components.formatCalories
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.FoodPhotoAnalysisUiState
import com.example.util.DateUtils
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun FoodDiaryScreen(
    selectedDateIso: String,
    entries: List<FoodEntryEntity>,
    totals: DailyMacroTotals,
    calorieTarget: Int,
    recentFoods: List<FoodEntryEntity>,
    profile: UserProfile = UserProfile(),
    allCatalogFoods: List<FoodCatalogEntity> = emptyList(),
    foodSearchQuery: String = "",
    foodCatalogResults: List<FoodCatalogEntity> = emptyList(),
    onFoodSearchQueryChanged: (String) -> Unit = {},
    onBack: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onSaveFood: (
        existingId: Long?,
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
    onDeleteFood: (Long) -> Unit,
    photoAnalysisState: FoodPhotoAnalysisUiState = FoodPhotoAnalysisUiState.Idle,
    onAnalyzeFoodPhoto: (Bitmap) -> Unit = {},
    onPortionMultiplierChanged: (Double) -> Unit = {},
    onFoodPhotoError: (Bitmap?, String) -> Unit = { _, _ -> },
    onClearFoodPhotoAnalysis: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var sheetVisible by rememberSaveable { mutableStateOf(false) }
    var scannerAutoTrigger by rememberSaveable { mutableStateOf(ScannerAutoTrigger.NONE) }
    var sheetMealType by rememberSaveable { mutableStateOf(MealType.BREAKFAST) }
    var editingEntry by remember { mutableStateOf<FoodEntryEntity?>(null) }
    var sheetInitialCatalogSelection by remember { mutableStateOf<Pair<FoodCatalogEntity, Double>?>(null) }
    var recommendationFocus by remember { mutableStateOf(RecommendationFocus.BEST_MATCH) }

    val entriesByMeal = remember(entries) { entries.groupBy { it.mealType } }
    val isToday = selectedDateIso == DateUtils.todayIso()
    val effectiveCatalog = if (allCatalogFoods.isNotEmpty()) allCatalogFoods else foodCatalogResults
    val currentHour = remember(selectedDateIso) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val recommendationSummary = remember(
        profile,
        totals,
        effectiveCatalog,
        entries,
        recommendationFocus,
        currentHour
    ) {
        WhoMacroFoodRecommender.recommend(
            profile = profile,
            totals = totals,
            catalog = effectiveCatalog,
            focus = recommendationFocus,
            alreadyLoggedNames = entries.map { it.name }.toSet(),
            currentHour = currentHour
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top App Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Text(
                        text = "Meals",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (!isToday) {
                    TextButton(onClick = onJumpToday) {
                        Text("Today")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("diary_lazy_column"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date switcher card
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onPreviousDay,
                                modifier = Modifier.testTag("diary_prev_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous day"
                                )
                            }
                            Text(
                                text = DateUtils.formatDiaryHeader(selectedDateIso),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = onNextDay,
                                modifier = Modifier.testTag("diary_next_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next day"
                                )
                            }
                        }
                    }
                }

                // Daily Totals Summary Strip + Prominent Voice Quick Action
                item {
                    CalorieFitCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Daily Total",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = if (calorieTarget > 0) {
                                        "${formatCalories(totals.calories)} / ${formatCalories(calorieTarget)} kcal"
                                    } else {
                                        "${formatCalories(totals.calories)} kcal"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "P ${totals.proteinGrams.roundToInt()}g · C ${totals.carbsGrams.roundToInt()}g · F ${totals.fatGrams.roundToInt()}g",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // WHO Macronutrient Gap Food Recommendations
                item {
                    WhoMacroRecommendationsCard(
                        summary = recommendationSummary,
                        selectedFocus = recommendationFocus,
                        onSelectFocus = { recommendationFocus = it },
                        onQuickLogRecommendation = { rec ->
                            onSaveFood(
                                null,
                                rec.suggestedMealType,
                                rec.food.name,
                                rec.servingLabel,
                                rec.calories,
                                rec.proteinGrams,
                                rec.carbsGrams,
                                rec.fatGrams,
                                false,
                                rec.servingGrams
                            )
                        },
                        onCustomizeRecommendation = { rec ->
                            editingEntry = null
                            scannerAutoTrigger = ScannerAutoTrigger.NONE
                            sheetMealType = rec.suggestedMealType
                            sheetInitialCatalogSelection = rec.food to rec.servingGrams
                            sheetVisible = true
                        }
                    )
                }

                // Prominent Food Photo Calorie Scanner Banner inside Meals page
                item {
                    CalorieFitCard(
                        onClick = {
                            editingEntry = null
                            sheetInitialCatalogSelection = null
                            scannerAutoTrigger = ScannerAutoTrigger.NONE
                            sheetMealType = MealType.BREAKFAST
                            sheetVisible = true
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.testTag("meals_scan_hero_card")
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
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Snap Food to Count Calories",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Snap Food to Count Calories",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Take a meal photo instead of manual entry — see daily budget impact",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Scan",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Meal Cards
                items(MealType.entries) { meal ->
                    val mealEntries = entriesByMeal[meal].orEmpty()
                    val mealCalories = mealEntries.sumOf { it.calories }
                    val (icon, iconTint, iconBg) = mealVisuals(meal)

                    CalorieFitCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(iconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = meal.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatCalories(mealCalories)} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingEntry = null
                                    sheetInitialCatalogSelection = null
                                    scannerAutoTrigger = ScannerAutoTrigger.NONE
                                    sheetMealType = meal
                                    sheetVisible = true
                                },
                                modifier = Modifier.testTag("diary_add_${meal.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Scan food photo for ${meal.title}",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (mealEntries.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                mealEntries.forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                editingEntry = entry
                                                sheetMealType = entry.mealType
                                                sheetVisible = true
                                            }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${entry.serving} · P ${entry.proteinGrams.roundToInt()}g · C ${entry.carbsGrams.roundToInt()}g · F ${entry.fatGrams.roundToInt()}g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${formatCalories(entry.calories)} kcal",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { onDeleteFood(entry.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete ${entry.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalorieFitPrimaryButton(
                    text = "Scan Food",
                    onClick = {
                        editingEntry = null
                        sheetInitialCatalogSelection = null
                        scannerAutoTrigger = ScannerAutoTrigger.NONE
                        sheetMealType = MealType.BREAKFAST
                        sheetVisible = true
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.CameraAlt, contentDescription = null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diary_scan_food_button")
                )
                OutlinedButton(
                    onClick = {
                        editingEntry = null
                        sheetInitialCatalogSelection = null
                        scannerAutoTrigger = ScannerAutoTrigger.PICK_PHOTO
                        sheetMealType = MealType.BREAKFAST
                        sheetVisible = true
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
                        .testTag("diary_pick_photo_button")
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

    if (sheetVisible) {
        FoodPhotoScannerSheet(
            initialMealType = sheetMealType,
            editingEntry = editingEntry,
            initialCatalogSelection = sheetInitialCatalogSelection,
            todayConsumedCalories = totals.calories,
            calorieTarget = calorieTarget,
            photoAnalysisState = photoAnalysisState,
            autoTrigger = scannerAutoTrigger,
            onAnalyzePhoto = onAnalyzeFoodPhoto,
            onPortionMultiplierChanged = onPortionMultiplierChanged,
            onPhotoError = onFoodPhotoError,
            onClearAnalysis = onClearFoodPhotoAnalysis,
            onDismiss = {
                sheetVisible = false
                scannerAutoTrigger = ScannerAutoTrigger.NONE
                sheetInitialCatalogSelection = null
                onClearFoodPhotoAnalysis()
            },
            onSave = { mealType, name, serving, calories, protein, carbs, fat ->
                onSaveFood(
                    editingEntry?.id,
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
                sheetVisible = false
                scannerAutoTrigger = ScannerAutoTrigger.NONE
                sheetInitialCatalogSelection = null
                onClearFoodPhotoAnalysis()
            },
            onDelete = editingEntry?.let { entry ->
                {
                    onDeleteFood(entry.id)
                    sheetVisible = false
                    scannerAutoTrigger = ScannerAutoTrigger.NONE
                    sheetInitialCatalogSelection = null
                    onClearFoodPhotoAnalysis()
                }
            }
        )
    }
}

@Composable
fun mealVisuals(meal: MealType): Triple<ImageVector, Color, Color> {
    val semantic = CalorieFitTheme.colors
    return when (meal) {
        MealType.BREAKFAST -> Triple(Icons.Rounded.WbTwilight, semantic.breakfastTint, semantic.breakfastBg)
        MealType.LUNCH -> Triple(Icons.Rounded.WbSunny, semantic.lunchTint, semantic.lunchBg)
        MealType.DINNER -> Triple(Icons.Rounded.NightsStay, semantic.dinnerTint, semantic.dinnerBg)
        MealType.SNACKS -> Triple(Icons.Rounded.LocalCafe, semantic.snacksTint, semantic.snacksBg)
    }
}
