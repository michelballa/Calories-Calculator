package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.FoodNutritionEstimator
import com.example.domain.model.MealType
import com.example.ui.theme.CalorieFitTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val QUICK_SIZE_UNITS = listOf(
    "serving",
    "g",
    "ml",
    "piece",
    "cup",
    "bowl",
    "slice",
    "tbsp",
    "oz",
    "small",
    "medium",
    "large"
)

private data class FoodSuggestionItem(
    val name: String,
    val defaultQuantity: String,
    val defaultUnit: String,
    val previewCalories: Int,
    val previewServing: String,
    val catalogEntity: FoodCatalogEntity? = null,
    val recentEntry: FoodEntryEntity? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualFoodEntrySheet(
    initialMealType: MealType,
    editingEntry: FoodEntryEntity?,
    initialCatalogSelection: Pair<FoodCatalogEntity, Double>? = null,
    recentFoods: List<FoodEntryEntity> = emptyList(),
    foodCatalogResults: List<FoodCatalogEntity> = emptyList(),
    allCatalogFoods: List<FoodCatalogEntity> = emptyList(),
    onFoodSearchQueryChanged: (String) -> Unit = {},
    todayConsumedCalories: Int,
    calorieTarget: Int,
    onDismiss: () -> Unit,
    onSave: (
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
    onDelete: (() -> Unit)? = null
) {
    val semantic = CalorieFitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialCatalogFood = if (editingEntry == null) initialCatalogSelection?.first else null
    val initialCatalogGrams = if (editingEntry == null) initialCatalogSelection?.second else null

    val initialParsedServing = remember(editingEntry, initialCatalogFood, initialCatalogGrams) {
        when {
            editingEntry != null -> parseServingIntoQuantityAndUnit(editingEntry.serving)
            initialCatalogFood != null && initialCatalogGrams != null -> {
                formatNumberClean(initialCatalogGrams) to "g"
            }
            else -> "1" to "serving"
        }
    }

    var mealType by remember(editingEntry, initialMealType) {
        mutableStateOf(editingEntry?.mealType ?: initialMealType)
    }
    var foodName by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(editingEntry?.name ?: initialCatalogFood?.name ?: "")
    }
    var quantityText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialParsedServing.first)
    }
    var sizeUnitText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialParsedServing.second)
    }

    val initialCalories = remember(editingEntry, initialCatalogFood, initialCatalogGrams) {
        when {
            editingEntry != null -> editingEntry.calories.toString()
            initialCatalogFood != null && initialCatalogGrams != null -> {
                initialCatalogFood.caloriesForGrams(initialCatalogGrams).toString()
            }
            else -> ""
        }
    }
    val initialProtein = remember(editingEntry, initialCatalogFood, initialCatalogGrams) {
        when {
            editingEntry != null -> formatNumberClean(editingEntry.proteinGrams)
            initialCatalogFood != null && initialCatalogGrams != null -> {
                formatNumberClean(initialCatalogFood.proteinForGrams(initialCatalogGrams))
            }
            else -> ""
        }
    }
    val initialCarbs = remember(editingEntry, initialCatalogFood, initialCatalogGrams) {
        when {
            editingEntry != null -> formatNumberClean(editingEntry.carbsGrams)
            initialCatalogFood != null && initialCatalogGrams != null -> {
                formatNumberClean(initialCatalogFood.carbsForGrams(initialCatalogGrams))
            }
            else -> ""
        }
    }
    val initialFat = remember(editingEntry, initialCatalogFood, initialCatalogGrams) {
        when {
            editingEntry != null -> formatNumberClean(editingEntry.fatGrams)
            initialCatalogFood != null && initialCatalogGrams != null -> {
                formatNumberClean(initialCatalogFood.fatForGrams(initialCatalogGrams))
            }
            else -> ""
        }
    }

    var caloriesText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialCalories)
    }
    var proteinText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialProtein)
    }
    var carbsText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialCarbs)
    }
    var fatText by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialFat)
    }

    var selectedCatalogFood by remember(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(initialCatalogFood)
    }
    var hasManualNutritionEdit by rememberSaveable(editingEntry?.id, initialCatalogFood?.id) {
        mutableStateOf(editingEntry != null)
    }
    var saveToCatalog by rememberSaveable(editingEntry?.id) {
        mutableStateOf(false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var estimateSourceHint by remember {
        mutableStateOf<String?>(
            if (initialCatalogFood != null) "Scaled from nutrition catalog" else null
        )
    }

    fun applyAutoEstimate(
        nameValue: String,
        qtyValue: String,
        unitValue: String,
        catalogOverride: FoodCatalogEntity? = selectedCatalogFood,
        force: Boolean = false
    ) {
        if (!force && hasManualNutritionEdit) return
        val trimmedName = nameValue.trim()
        if (trimmedName.isEmpty()) {
            caloriesText = ""
            proteinText = ""
            carbsText = ""
            fatText = ""
            estimateSourceHint = null
            return
        }

        if (catalogOverride != null) {
            val grams = resolveCatalogGrams(catalogOverride, qtyValue, unitValue)
            caloriesText = catalogOverride.caloriesForGrams(grams).toString()
            proteinText = formatNumberClean(catalogOverride.proteinForGrams(grams))
            carbsText = formatNumberClean(catalogOverride.carbsForGrams(grams))
            fatText = formatNumberClean(catalogOverride.fatForGrams(grams))
            estimateSourceHint = "Catalog match (${grams.roundToInt()} g)"
            return
        }

        val servingExpr = composeServingText(qtyValue, unitValue)
        val estimate = FoodNutritionEstimator.estimate(
            foodName = trimmedName,
            servingText = servingExpr,
            recentFoods = recentFoods
        )
        if (estimate != null) {
            caloriesText = estimate.calories.toString()
            proteinText = formatNumberClean(estimate.proteinGrams)
            carbsText = formatNumberClean(estimate.carbsGrams)
            fatText = formatNumberClean(estimate.fatGrams)
            estimateSourceHint = "${estimate.source.label} (~${estimate.estimatedGrams.roundToInt()} g)"
        }
    }

    val effectiveCatalog = if (allCatalogFoods.isNotEmpty()) allCatalogFoods else foodCatalogResults

    val suggestions = remember(foodName, effectiveCatalog, foodCatalogResults, recentFoods, editingEntry) {
        if (editingEntry != null) {
            emptyList()
        } else {
            buildSuggestions(
                query = foodName,
                catalog = (foodCatalogResults + effectiveCatalog).distinctBy { it.id },
                recentFoods = recentFoods
            )
        }
    }

    val previewServingText = remember(quantityText, sizeUnitText) {
        composeServingText(quantityText, sizeUnitText)
    }
    val parsedCalories = caloriesText.toIntOrNull()
        ?: computeFallbackAtwaterCalories(proteinText, carbsText, fatText)
    val parsedProtein = proteinText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedCarbs = carbsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedFat = fatText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val sheetTitle = when {
        editingEntry != null -> "Edit Food Entry"
        initialCatalogFood != null -> "Customize Portion"
        else -> "Log Food"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(semantic.brandSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = semantic.brandAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (calorieTarget > 0) {
                        val leftToday = calorieTarget - todayConsumedCalories
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (leftToday < 0) semantic.errorBg else semantic.brandSoftBg
                        ) {
                            Text(
                                text = if (leftToday >= 0) {
                                    "${formatCalories(leftToday)} kcal left"
                                } else {
                                    "${formatCalories(abs(leftToday))} kcal over"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (leftToday < 0) semantic.onErrorBg else semantic.onBrandSoftBg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("manual_entry_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close food entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Meal type selection chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealType.entries) { type ->
                    FilterChip(
                        selected = mealType == type,
                        onClick = { mealType = type },
                        label = { Text(type.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("manual_meal_chip_${type.name.lowercase(Locale.US)}")
                    )
                }
            }

            // Food Name Input
            OutlinedTextField(
                value = foodName,
                onValueChange = { updated ->
                    foodName = updated
                    validationError = null
                    selectedCatalogFood = null
                    onFoodSearchQueryChanged(updated)
                    applyAutoEstimate(
                        nameValue = updated,
                        qtyValue = quantityText,
                        unitValue = sizeUnitText,
                        catalogOverride = null
                    )
                },
                label = { Text("Food name") },
                placeholder = { Text("e.g., Chicken breast, Boiled egg, Dal & rice") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                isError = validationError != null && foodName.isBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_name_input")
            )

            // Quick food suggestions (recent / catalog / offline reference)
            if (suggestions.isNotEmpty() && selectedCatalogFood == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (foodName.isBlank()) "Quick Fill Recent & Common Foods" else "Suggestions (tap to auto-fill)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(suggestions) { index, suggestion ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        foodName = suggestion.name
                                        validationError = null
                                        if (quantityText.isBlank() || (quantityText == "1" && sizeUnitText == "serving")) {
                                            quantityText = suggestion.defaultQuantity
                                            sizeUnitText = suggestion.defaultUnit
                                        }
                                        selectedCatalogFood = suggestion.catalogEntity
                                        hasManualNutritionEdit = false
                                        onFoodSearchQueryChanged(suggestion.name)
                                        if (suggestion.catalogEntity != null) {
                                            applyAutoEstimate(
                                                nameValue = suggestion.name,
                                                qtyValue = quantityText,
                                                unitValue = sizeUnitText,
                                                catalogOverride = suggestion.catalogEntity,
                                                force = true
                                            )
                                        } else if (suggestion.recentEntry != null) {
                                            caloriesText = suggestion.recentEntry.calories.toString()
                                            proteinText = formatNumberClean(suggestion.recentEntry.proteinGrams)
                                            carbsText = formatNumberClean(suggestion.recentEntry.carbsGrams)
                                            fatText = formatNumberClean(suggestion.recentEntry.fatGrams)
                                            estimateSourceHint = "From your recent log"
                                        } else {
                                            applyAutoEstimate(
                                                nameValue = suggestion.name,
                                                qtyValue = quantityText,
                                                unitValue = sizeUnitText,
                                                catalogOverride = null,
                                                force = true
                                            )
                                        }
                                    }
                                    .testTag("food_suggestion_$index")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = suggestion.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${suggestion.previewCalories} kcal · ${suggestion.previewServing}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Size / Quantity Inputs Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quantity & Portion Size",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = previewServingText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("food_serving_preview")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { updated ->
                                val sanitized = sanitizeDecimal(updated)
                                quantityText = sanitized
                                applyAutoEstimate(
                                    nameValue = foodName,
                                    qtyValue = sanitized,
                                    unitValue = sizeUnitText
                                )
                            },
                            label = { Text("Quantity") },
                            placeholder = { Text("1, 2, 150") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("food_quantity_input")
                        )
                        OutlinedTextField(
                            value = sizeUnitText,
                            onValueChange = { updated ->
                                sizeUnitText = updated
                                applyAutoEstimate(
                                    nameValue = foodName,
                                    qtyValue = quantityText,
                                    unitValue = updated
                                )
                            },
                            label = { Text("Size / Unit") },
                            placeholder = { Text("g, cup, piece, large") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("food_unit_input")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QUICK_SIZE_UNITS.forEach { unit ->
                            val selected = sizeUnitText.trim().equals(unit, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val nextQty = if ((unit == "g" || unit == "ml") &&
                                        (quantityText.isBlank() || quantityText == "1")
                                    ) {
                                        "100"
                                    } else {
                                        quantityText.ifBlank { "1" }
                                    }
                                    quantityText = nextQty
                                    sizeUnitText = unit
                                    applyAutoEstimate(
                                        nameValue = foodName,
                                        qtyValue = nextQty,
                                        unitValue = unit
                                    )
                                },
                                label = { Text(unit) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("food_unit_chip_${unit.lowercase(Locale.US)}")
                            )
                        }
                    }
                }
            }

            // Calories & Macros Section (Auto-Estimated + Editable)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calories & Macros",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = estimateSourceHint ?: "Auto-estimated from food & size, or enter manually",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (foodName.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    hasManualNutritionEdit = false
                                    applyAutoEstimate(
                                        nameValue = foodName,
                                        qtyValue = quantityText,
                                        unitValue = sizeUnitText,
                                        force = true
                                    )
                                },
                                modifier = Modifier.testTag("food_recalculate_button")
                            ) {
                                Icon(
                                    imageVector = if (hasManualNutritionEdit) Icons.Rounded.Refresh else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Estimate")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { updated ->
                            caloriesText = updated.filter { it.isDigit() }
                            hasManualNutritionEdit = true
                            estimateSourceHint = "Manual entry"
                        },
                        label = { Text("Calories (kcal)") },
                        placeholder = { Text("e.g., 250") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_calories_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { updated ->
                                proteinText = sanitizeDecimal(updated)
                                hasManualNutritionEdit = true
                                estimateSourceHint = "Manual entry"
                            },
                            label = { Text("Protein (g)") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_protein_input")
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { updated ->
                                carbsText = sanitizeDecimal(updated)
                                hasManualNutritionEdit = true
                                estimateSourceHint = "Manual entry"
                            },
                            label = { Text("Carbs (g)") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_carbs_input")
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { updated ->
                                fatText = sanitizeDecimal(updated)
                                hasManualNutritionEdit = true
                                estimateSourceHint = "Manual entry"
                            },
                            label = { Text("Fat (g)") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_fat_input")
                        )
                    }
                }
            }

            // Daily Calorie Budget Impact Preview
            val baselineConsumed = if (editingEntry != null) {
                (todayConsumedCalories - editingEntry.calories).coerceAtLeast(0)
            } else {
                todayConsumedCalories
            }
            DailyBudgetImpactCard(
                currentConsumed = baselineConsumed,
                addedCalories = parsedCalories,
                calorieTarget = calorieTarget,
                modifier = Modifier.testTag("manual_calorie_impact_card")
            )

            // Optional Save to My Custom Foods toggle (for new entries)
            if (editingEntry == null && selectedCatalogFood == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save to Quick Foods",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Reuse this food and portion faster next time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = saveToCatalog,
                            onCheckedChange = { saveToCatalog = it },
                            modifier = Modifier.testTag("food_save_to_catalog_switch")
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("food_validation_error")
                )
            }

            CalorieFitPrimaryButton(
                text = if (editingEntry != null) {
                    "Update Meal (${formatCalories(parsedCalories)} kcal)"
                } else {
                    "Log Meal (${formatCalories(parsedCalories)} kcal)"
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
                },
                onClick = {
                    val trimmedName = foodName.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = "Please enter a food name."
                        return@CalorieFitPrimaryButton
                    }
                    val finalServing = composeServingText(quantityText, sizeUnitText)
                    val catalogGrams = resolveCatalogGrams(
                        food = selectedCatalogFood,
                        qtyValue = quantityText,
                        unitValue = sizeUnitText
                    )
                    onSave(
                        mealType,
                        trimmedName,
                        finalServing,
                        parsedCalories,
                        round1Double(parsedProtein),
                        round1Double(parsedCarbs),
                        round1Double(parsedFat),
                        saveToCatalog,
                        catalogGrams
                    )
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
                        .testTag("food_delete_button")
                ) {
                    Text("Delete Entry", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private fun buildSuggestions(
    query: String,
    catalog: List<FoodCatalogEntity>,
    recentFoods: List<FoodEntryEntity>
): List<FoodSuggestionItem> {
    val trimmed = query.trim().lowercase(Locale.US)
    val items = mutableListOf<FoodSuggestionItem>()
    val seenNames = mutableSetOf<String>()

    if (trimmed.isEmpty()) {
        recentFoods.take(4).forEach { entry ->
            val key = entry.name.trim().lowercase(Locale.US)
            if (seenNames.add(key)) {
                val (qty, unit) = parseServingIntoQuantityAndUnit(entry.serving)
                items += FoodSuggestionItem(
                    name = entry.name,
                    defaultQuantity = qty,
                    defaultUnit = unit,
                    previewCalories = entry.calories,
                    previewServing = entry.serving,
                    recentEntry = entry
                )
            }
        }
        catalog.take(6).forEach { food ->
            val key = food.name.trim().lowercase(Locale.US)
            if (items.size < 6 && seenNames.add(key)) {
                items += FoodSuggestionItem(
                    name = food.name,
                    defaultQuantity = formatNumberClean(food.defaultServingGrams),
                    defaultUnit = "g",
                    previewCalories = food.defaultServingCalories,
                    previewServing = food.defaultServingLabel,
                    catalogEntity = food
                )
            }
        }
        return items
    }

    recentFoods
        .filter { it.name.lowercase(Locale.US).contains(trimmed) }
        .take(2)
        .forEach { entry ->
            val key = entry.name.trim().lowercase(Locale.US)
            if (seenNames.add(key)) {
                val (qty, unit) = parseServingIntoQuantityAndUnit(entry.serving)
                items += FoodSuggestionItem(
                    name = entry.name,
                    defaultQuantity = qty,
                    defaultUnit = unit,
                    previewCalories = entry.calories,
                    previewServing = entry.serving,
                    recentEntry = entry
                )
            }
        }

    catalog
        .filter {
            it.name.lowercase(Locale.US).contains(trimmed) ||
                it.searchTerms.lowercase(Locale.US).contains(trimmed)
        }
        .take(4)
        .forEach { food ->
            val key = food.name.trim().lowercase(Locale.US)
            if (items.size < 6 && seenNames.add(key)) {
                items += FoodSuggestionItem(
                    name = food.name,
                    defaultQuantity = formatNumberClean(food.defaultServingGrams),
                    defaultUnit = "g",
                    previewCalories = food.defaultServingCalories,
                    previewServing = food.defaultServingLabel,
                    catalogEntity = food
                )
            }
        }

    if (items.size < 6) {
        FoodNutritionEstimator.searchSuggestions(query, limit = 4).forEach { ref ->
            val key = ref.displayName.trim().lowercase(Locale.US)
            if (items.size < 6 && seenNames.add(key)) {
                val previewCals = ((ref.caloriesPer100g * ref.defaultServingGrams) / 100.0).roundToInt()
                items += FoodSuggestionItem(
                    name = ref.displayName,
                    defaultQuantity = "1",
                    defaultUnit = if (ref.countUnitNames.isNotEmpty()) ref.countUnitNames.first() else "serving",
                    previewCalories = previewCals,
                    previewServing = ref.defaultServingLabel
                )
            }
        }
    }

    return items
}

internal fun composeServingText(quantityText: String, unitText: String): String {
    val qty = quantityText.trim()
    val unit = unitText.trim()
    return when {
        qty.isNotEmpty() && unit.isNotEmpty() -> "$qty $unit"
        qty.isNotEmpty() -> "$qty serving"
        unit.isNotEmpty() -> unit
        else -> "1 serving"
    }
}

internal fun parseServingIntoQuantityAndUnit(serving: String?): Pair<String, String> {
    val trimmed = serving?.trim().orEmpty()
    if (trimmed.isEmpty()) return "1" to "serving"
    val match = Regex("""^(\d+(?:\.\d+)?)\s*(.*)$""").find(trimmed)
    return if (match != null) {
        val qty = match.groupValues[1]
        val rest = match.groupValues[2].trim().ifEmpty { "serving" }
        qty to rest
    } else {
        "1" to trimmed
    }
}

private fun resolveCatalogGrams(
    food: FoodCatalogEntity?,
    qtyValue: String,
    unitValue: String
): Double {
    val qty = qtyValue.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val unit = unitValue.trim().lowercase(Locale.US)
    val baseServingGrams = food?.defaultServingGrams ?: 100.0
    val grams = when {
        unit == "g" || unit == "gram" || unit == "grams" || unit == "ml" -> qty
        unit == "kg" || unit == "l" || unit.startsWith("liter") -> qty * 1000.0
        unit == "oz" || unit.startsWith("ounce") -> qty * 28.3495
        unit == "lb" || unit == "lbs" -> qty * 453.592
        unit == "tbsp" || unit.startsWith("tablespoon") -> qty * 15.0
        unit == "tsp" || unit.startsWith("teaspoon") -> qty * 5.0
        unit == "cup" || unit == "cups" -> qty * 200.0
        unit == "bowl" || unit == "bowls" -> qty * 220.0
        unit == "small" -> qty * baseServingGrams * 0.75
        unit == "large" -> qty * baseServingGrams * 1.35
        else -> qty * baseServingGrams
    }
    return grams.coerceIn(1.0, 5000.0)
}

private fun computeFallbackAtwaterCalories(
    proteinText: String,
    carbsText: String,
    fatText: String
): Int {
    val p = proteinText.toDoubleOrNull() ?: 0.0
    val c = carbsText.toDoubleOrNull() ?: 0.0
    val f = fatText.toDoubleOrNull() ?: 0.0
    return if (p > 0.0 || c > 0.0 || f > 0.0) {
        FoodNutritionEstimator.calculateCaloriesFromMacros(p, c, f)
    } else {
        0
    }
}

private fun sanitizeDecimal(raw: String): String {
    val builder = StringBuilder()
    var seenDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            builder.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            builder.append(ch)
        }
    }
    return builder.toString()
}

private fun formatNumberClean(value: Double): String {
    val rounded = ((value * 10.0).roundToInt() / 10.0).coerceAtLeast(0.0)
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}

private fun round1Double(value: Double): Double =
    ((value * 10.0).roundToInt() / 10.0).coerceAtLeast(0.0)
