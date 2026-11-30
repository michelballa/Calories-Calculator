package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.FoodNutritionEstimator
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MealType
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.VoiceMealInputCard
import com.example.ui.components.formatCalories
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Composable
fun FoodDiaryScreen(
    selectedDateIso: String,
    entries: List<FoodEntryEntity>,
    totals: DailyMacroTotals,
    calorieTarget: Int,
    recentFoods: List<FoodEntryEntity>,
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
        fat: Double
    ) -> Unit,
    onDeleteFood: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var sheetVisible by remember { mutableStateOf(false) }
    var sheetStartInVoice by remember { mutableStateOf(false) }
    var sheetMealType by remember { mutableStateOf(MealType.BREAKFAST) }
    var editingEntry by remember { mutableStateOf<FoodEntryEntity?>(null) }

    val entriesByMeal = remember(entries) { entries.groupBy { it.mealType } }
    val isToday = selectedDateIso == DateUtils.todayIso()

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
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.outlineVariant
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (calorieTarget > 0) {
                                        "${formatCalories(totals.calories)} / ${formatCalories(calorieTarget)} kcal"
                                    } else {
                                        "${formatCalories(totals.calories)} kcal"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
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

                // Prominent Voice Entry Banner inside Meals page
                item {
                    CalorieFitCard(
                        onClick = {
                            editingEntry = null
                            sheetStartInVoice = true
                            sheetMealType = MealType.BREAKFAST
                            sheetVisible = true
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.testTag("meals_voice_hero_card")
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
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Log Meal by Voice",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Log Meal by Voice",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Speak your meal, calories, and macros",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Speak",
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
                                    sheetMealType = meal
                                    sheetVisible = true
                                },
                                modifier = Modifier.testTag("diary_add_${meal.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add food to ${meal.title}",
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
                    text = "Add Food",
                    onClick = {
                        editingEntry = null
                        sheetStartInVoice = false
                        sheetMealType = MealType.BREAKFAST
                        sheetVisible = true
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diary_add_food_button")
                )
                OutlinedButton(
                    onClick = {
                        editingEntry = null
                        sheetStartInVoice = true
                        sheetMealType = MealType.BREAKFAST
                        sheetVisible = true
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
                        .testTag("diary_voice_add_button")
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

    if (sheetVisible) {
        AddEditFoodBottomSheet(
            initialMealType = sheetMealType,
            editingEntry = editingEntry,
            recentFoods = recentFoods,
            startInVoiceMode = sheetStartInVoice,
            onDismiss = {
                sheetVisible = false
                sheetStartInVoice = false
            },
            onSave = { mealType, name, serving, calories, protein, carbs, fat ->
                onSaveFood(editingEntry?.id, mealType, name, serving, calories, protein, carbs, fat)
                sheetVisible = false
                sheetStartInVoice = false
            },
            onDelete = editingEntry?.let { entry ->
                {
                    onDeleteFood(entry.id)
                    sheetVisible = false
                    sheetStartInVoice = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditFoodBottomSheet(
    initialMealType: MealType,
    editingEntry: FoodEntryEntity?,
    recentFoods: List<FoodEntryEntity>,
    startInVoiceMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        mealType: MealType,
        name: String,
        serving: String,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mealType by remember(editingEntry, initialMealType) {
        mutableStateOf(editingEntry?.mealType ?: initialMealType)
    }
    var name by remember(editingEntry) { mutableStateOf(editingEntry?.name ?: "") }
    var serving by remember(editingEntry) { mutableStateOf(editingEntry?.serving ?: "") }
    var caloriesText by remember(editingEntry) {
        mutableStateOf(editingEntry?.calories?.toString() ?: "")
    }
    var proteinText by remember(editingEntry) {
        mutableStateOf(editingEntry?.proteinGrams?.let { formatMacroInput(it) } ?: "")
    }
    var carbsText by remember(editingEntry) {
        mutableStateOf(editingEntry?.carbsGrams?.let { formatMacroInput(it) } ?: "")
    }
    var fatText by remember(editingEntry) {
        mutableStateOf(editingEntry?.fatGrams?.let { formatMacroInput(it) } ?: "")
    }
    var caloriesManuallyEdited by remember(editingEntry) { mutableStateOf(editingEntry != null) }
    var macrosManuallyEdited by remember(editingEntry) { mutableStateOf(editingEntry != null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val liveEstimate = remember(name, serving, recentFoods) {
        FoodNutritionEstimator.estimate(
            foodName = name,
            servingText = serving,
            recentFoods = recentFoods
        )
    }
    val foodSuggestions = remember(name) {
        FoodNutritionEstimator.searchSuggestions(name, limit = 5)
    }

    fun applyEstimate(
        estimate: FoodNutritionEstimator.FoodNutritionEstimate,
        forceOverride: Boolean = false
    ) {
        if (forceOverride || !caloriesManuallyEdited) {
            caloriesText = estimate.calories.toString()
        }
        if (forceOverride || !macrosManuallyEdited) {
            proteinText = formatMacroInput(estimate.proteinGrams)
            carbsText = formatMacroInput(estimate.carbsGrams)
            fatText = formatMacroInput(estimate.fatGrams)
        }
    }

    fun recalcCaloriesFromManualMacros() {
        if (caloriesManuallyEdited) return
        val p = proteinText.toDoubleOrNull() ?: 0.0
        val c = carbsText.toDoubleOrNull() ?: 0.0
        val f = fatText.toDoubleOrNull() ?: 0.0
        if (p > 0.0 || c > 0.0 || f > 0.0) {
            caloriesText = FoodNutritionEstimator.calculateCaloriesFromMacros(p, c, f).toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingEntry != null) "Edit Food Entry" else "Add Food Entry",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Meal selection chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealType.entries) { type ->
                    FilterChip(
                        selected = mealType == type,
                        onClick = { mealType = type },
                        label = { Text(type.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Voice Meal Input
            VoiceMealInputCard(
                autoStart = startInVoiceMode && editingEntry == null,
                onTranscriptParsed = { parsed, _ ->
                    if (parsed.mealType != null) mealType = parsed.mealType
                    if (parsed.foodName.isNotBlank()) name = parsed.foodName
                    if (!parsed.serving.isNullOrBlank()) serving = parsed.serving
                    val est = FoodNutritionEstimator.estimate(
                        foodName = parsed.foodName,
                        servingText = parsed.serving.orEmpty(),
                        recentFoods = recentFoods
                    )
                    if (parsed.calories != null) {
                        caloriesManuallyEdited = true
                        caloriesText = parsed.calories.toString()
                    } else if (est != null) {
                        caloriesManuallyEdited = false
                        caloriesText = est.calories.toString()
                        if (parsed.serving.isNullOrBlank()) {
                            serving = est.suggestedServing
                        }
                    }
                    if (parsed.proteinGrams != null || parsed.carbsGrams != null || parsed.fatGrams != null) {
                        macrosManuallyEdited = true
                        if (parsed.proteinGrams != null) proteinText = formatMacroInput(parsed.proteinGrams)
                        if (parsed.carbsGrams != null) carbsText = formatMacroInput(parsed.carbsGrams)
                        if (parsed.fatGrams != null) fatText = formatMacroInput(parsed.fatGrams)
                    } else if (est != null) {
                        macrosManuallyEdited = false
                        proteinText = formatMacroInput(est.proteinGrams)
                        carbsText = formatMacroInput(est.carbsGrams)
                        fatText = formatMacroInput(est.fatGrams)
                    }
                    errorMessage = null
                }
            )

            // Recent Foods reuse chips
            if (editingEntry == null && recentFoods.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Recent Foods (tap to autofill)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentFoods) { recent ->
                            AssistChip(
                                onClick = {
                                    name = recent.name
                                    serving = recent.serving
                                    caloriesText = recent.calories.toString()
                                    proteinText = formatMacroInput(recent.proteinGrams)
                                    carbsText = formatMacroInput(recent.carbsGrams)
                                    fatText = formatMacroInput(recent.fatGrams)
                                    caloriesManuallyEdited = true
                                    macrosManuallyEdited = true
                                    errorMessage = null
                                },
                                label = { Text("${recent.name} (${recent.calories} kcal)") }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { updatedName ->
                    name = updatedName
                    errorMessage = null
                    if (updatedName.isBlank()) {
                        if (!caloriesManuallyEdited) caloriesText = ""
                        if (!macrosManuallyEdited) {
                            proteinText = ""
                            carbsText = ""
                            fatText = ""
                        }
                    } else {
                        FoodNutritionEstimator.estimate(
                            foodName = updatedName,
                            servingText = serving,
                            recentFoods = recentFoods
                        )?.let { est ->
                            applyEstimate(est)
                        }
                    }
                },
                label = { Text("Food Name *") },
                placeholder = { Text("e.g. 2 boiled eggs, 150g chicken breast") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_name_input")
            )

            // Quick food database suggestion chips when typing
            if (foodSuggestions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("food_suggestions_row")
                ) {
                    items(foodSuggestions, key = { it.id }) { suggestion ->
                        val previewKcal = ((suggestion.caloriesPer100g * suggestion.defaultServingGrams) / 100.0).roundToInt()
                        AssistChip(
                            onClick = {
                                name = suggestion.displayName
                                serving = suggestion.defaultServingLabel
                                caloriesManuallyEdited = false
                                macrosManuallyEdited = false
                                FoodNutritionEstimator.estimate(
                                    foodName = suggestion.displayName,
                                    servingText = suggestion.defaultServingLabel,
                                    recentFoods = recentFoods
                                )?.let { est ->
                                    applyEstimate(est, forceOverride = true)
                                }
                                errorMessage = null
                            },
                            label = { Text("${suggestion.displayName} ($previewKcal kcal)") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = serving,
                    onValueChange = { updatedServing ->
                        serving = updatedServing
                        if (name.isNotBlank()) {
                            FoodNutritionEstimator.estimate(
                                foodName = name,
                                servingText = updatedServing,
                                recentFoods = recentFoods
                            )?.let { est ->
                                applyEstimate(est)
                            }
                        }
                    },
                    label = { Text("Serving / Amount") },
                    placeholder = { Text("e.g. 1 bowl, 150g") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("food_serving_input")
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { input ->
                        val filtered = input.filter { ch -> ch.isDigit() }
                        caloriesText = filtered
                        caloriesManuallyEdited = filtered.isNotEmpty()
                        if (filtered.isEmpty() && liveEstimate != null) {
                            // User cleared calories — allow auto-calc button or Save to estimate
                        }
                        errorMessage = null
                    },
                    label = { Text(if (caloriesManuallyEdited) "Calories *" else "Calories (auto)") },
                    suffix = { Text("kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_calories_input")
                )
            }

            if (liveEstimate != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("food_auto_estimate_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "${liveEstimate.source.label}: ${liveEstimate.calories} kcal",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${liveEstimate.matchedLabel} · ${liveEstimate.suggestedServing} " +
                                        "(${formatMacroInput(liveEstimate.proteinGrams)}g P · " +
                                        "${formatMacroInput(liveEstimate.carbsGrams)}g C · " +
                                        "${formatMacroInput(liveEstimate.fatGrams)}g F)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                caloriesManuallyEdited = false
                                macrosManuallyEdited = false
                                applyEstimate(liveEstimate, forceOverride = true)
                                if (serving.isBlank()) {
                                    serving = liveEstimate.suggestedServing
                                }
                                errorMessage = null
                            },
                            modifier = Modifier.testTag("food_auto_calculate_button")
                        ) {
                            Text("Auto-Fill")
                        }
                    }
                }
            }

            Text(
                text = "Macronutrients (auto-estimated in grams)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = {
                        proteinText = filterDecimal(it)
                        macrosManuallyEdited = true
                        recalcCaloriesFromManualMacros()
                    },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_protein_input")
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = {
                        carbsText = filterDecimal(it)
                        macrosManuallyEdited = true
                        recalcCaloriesFromManualMacros()
                    },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_carbs_input")
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = {
                        fatText = filterDecimal(it)
                        macrosManuallyEdited = true
                        recalcCaloriesFromManualMacros()
                    },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_fat_input")
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            CalorieFitPrimaryButton(
                text = if (editingEntry != null) "Update Food" else "Save Food",
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMessage = "Please enter a food name."
                        return@CalorieFitPrimaryButton
                    }
                    val pManual = proteinText.toDoubleOrNull()
                    val cManual = carbsText.toDoubleOrNull()
                    val fManual = fatText.toDoubleOrNull()
                    val manualCals = caloriesText.toIntOrNull()

                    val resolvedCals: Int
                    val resolvedP: Double
                    val resolvedC: Double
                    val resolvedF: Double
                    val resolvedServing: String

                    if (manualCals != null && manualCals >= 0) {
                        resolvedCals = manualCals
                        resolvedP = pManual ?: liveEstimate?.proteinGrams ?: 0.0
                        resolvedC = cManual ?: liveEstimate?.carbsGrams ?: 0.0
                        resolvedF = fManual ?: liveEstimate?.fatGrams ?: 0.0
                        resolvedServing = serving.ifBlank { liveEstimate?.suggestedServing ?: "1 serving" }
                    } else if ((pManual ?: 0.0) > 0.0 || (cManual ?: 0.0) > 0.0 || (fManual ?: 0.0) > 0.0) {
                        resolvedP = pManual ?: 0.0
                        resolvedC = cManual ?: 0.0
                        resolvedF = fManual ?: 0.0
                        resolvedCals = FoodNutritionEstimator.calculateCaloriesFromMacros(resolvedP, resolvedC, resolvedF)
                        resolvedServing = serving.ifBlank { "1 serving" }
                    } else if (liveEstimate != null) {
                        resolvedCals = liveEstimate.calories
                        resolvedP = liveEstimate.proteinGrams
                        resolvedC = liveEstimate.carbsGrams
                        resolvedF = liveEstimate.fatGrams
                        resolvedServing = serving.ifBlank { liveEstimate.suggestedServing }
                    } else {
                        errorMessage = "Please enter valid calories or food details."
                        return@CalorieFitPrimaryButton
                    }

                    onSave(mealType, trimmedName, resolvedServing, resolvedCals, resolvedP, resolvedC, resolvedF)
                },
                modifier = Modifier.testTag("food_save_button")
            )

            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Delete Entry", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private fun filterDecimal(input: String): String {
    var dot = false
    return buildString {
        for (ch in input) {
            if (ch.isDigit()) append(ch)
            else if (ch == '.' && !dot) {
                dot = true
                append(ch)
            }
        }
    }
}

private fun formatMacroInput(value: Double): String {
    return if (value == 0.0) "0"
    else if (value % 1.0 == 0.0) value.roundToInt().toString()
    else value.toString()
}

fun mealVisuals(meal: MealType): Triple<ImageVector, Color, Color> {
    return when (meal) {
        MealType.BREAKFAST -> Triple(Icons.Rounded.WbTwilight, Color(0xFFEA580C), Color(0xFFFFEDD5))
        MealType.LUNCH -> Triple(Icons.Rounded.WbSunny, Color(0xFFD97706), Color(0xFFFEF3C7))
        MealType.DINNER -> Triple(Icons.Rounded.NightsStay, Color(0xFF6366F1), Color(0xFFE0E7FF))
        MealType.SNACKS -> Triple(Icons.Rounded.LocalCafe, Color(0xFFDC2626), Color(0xFFFEE2E2))
    }
}
