package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.FoodPhotoAnalysisResult
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.model.MealType
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.FoodPhotoAnalysisUiState
import com.example.util.FoodPhotoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ScannerAutoTrigger {
    NONE,
    CAMERA,
    PICK_PHOTO
}

private val PORTION_MULTIPLIERS = listOf(0.5, 0.75, 1.0, 1.25, 1.5, 2.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodPhotoScannerSheet(
    initialMealType: MealType,
    editingEntry: FoodEntryEntity?,
    initialCatalogSelection: Pair<FoodCatalogEntity, Double>? = null,
    todayConsumedCalories: Int,
    calorieTarget: Int,
    photoAnalysisState: FoodPhotoAnalysisUiState,
    autoTrigger: ScannerAutoTrigger = ScannerAutoTrigger.NONE,
    onAnalyzePhoto: (Bitmap) -> Unit,
    onPortionMultiplierChanged: (Double) -> Unit,
    onPhotoError: (Bitmap?, String) -> Unit,
    onClearAnalysis: () -> Unit,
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
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val semantic = CalorieFitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mealType by remember(editingEntry, initialMealType) {
        mutableStateOf(editingEntry?.mealType ?: initialMealType)
    }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }
    var didAutoTrigger by rememberSaveable(autoTrigger) { mutableStateOf(false) }

    // Portion multiplier when reviewing an existing entry or adjusting a WHO catalog recommendation
    val baseCatalogItem = if (editingEntry == null) initialCatalogSelection?.first else null
    val initialCatalogMultiplier = remember(initialCatalogSelection) {
        val pair = initialCatalogSelection
        if (pair != null && pair.first.defaultServingGrams > 0.0) {
            (pair.second / pair.first.defaultServingGrams).coerceIn(0.25, 4.0)
        } else {
            1.0
        }
    }
    var staticPortionMultiplier by remember(editingEntry, initialCatalogSelection) {
        mutableDoubleStateOf(if (baseCatalogItem != null) initialCatalogMultiplier else 1.0)
    }

    fun decodeAndAnalyze(uri: Uri) {
        coroutineScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                FoodPhotoUtils.decodeScaledBitmap(context, uri, maxDimensionPx = 1024)
                    ?: run {
                        delay(150)
                        FoodPhotoUtils.decodeScaledBitmap(context, uri, maxDimensionPx = 1024)
                    }
            }
            if (bitmap != null) {
                onAnalyzePhoto(bitmap)
            } else {
                onPhotoError(null, "Could not read that food image. Please take a new photo.")
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured) {
            if (uri != null) {
                decodeAndAnalyze(uri)
            } else {
                onPhotoError(null, "Could not read that food image. Please take a new photo.")
            }
        }
    }

    val rationaleText = stringResource(R.string.camera_permission_rationale)

    fun startCameraIntentSafely() {
        try {
            val uri = FoodPhotoUtils.createTempPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUri = null
            cameraPermissionMessage =
                "No camera app was found on this device. Please choose a food photo from your gallery instead."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            startCameraIntentSafely()
        } else {
            cameraPermissionMessage =
                "$rationaleText You can grant access in Settings or pick an existing photo below."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionMessage = null
            decodeAndAnalyze(uri)
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPermissionMessage = null
            startCameraIntentSafely()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            onPhotoError(null, "No photo picker is available on this device.")
        }
    }

    fun openAppSettings() {
        val settingsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(settingsIntent)
        } catch (_: ActivityNotFoundException) {
            // No-op if settings activity is unavailable
        }
    }

    LaunchedEffect(autoTrigger) {
        if (!didAutoTrigger && photoAnalysisState is FoodPhotoAnalysisUiState.Idle &&
            editingEntry == null && baseCatalogItem == null
        ) {
            didAutoTrigger = true
            when (autoTrigger) {
                ScannerAutoTrigger.CAMERA -> launchCameraCapture()
                ScannerAutoTrigger.PICK_PHOTO -> launchPhotoPicker()
                ScannerAutoTrigger.NONE -> Unit
            }
        }
    }

    val sheetTitle = when {
        photoAnalysisState is FoodPhotoAnalysisUiState.Success -> "Calorie Photo Analysis"
        photoAnalysisState is FoodPhotoAnalysisUiState.Analyzing -> "Calculating Calories..."
        editingEntry != null -> "Review Logged Meal"
        baseCatalogItem != null -> "Adjust WHO Pick Portion"
        else -> "Scan Food Photo"
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearAnalysis()
            onDismiss()
        },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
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
                        onClick = {
                            onClearAnalysis()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close scanner",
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
                        modifier = Modifier.testTag("scanner_meal_chip_${type.name.lowercase(Locale.US)}")
                    )
                }
            }

            when (photoAnalysisState) {
                is FoodPhotoAnalysisUiState.Idle -> {
                    if (editingEntry != null) {
                        val scaledCals = (editingEntry.calories * staticPortionMultiplier).roundToInt()
                        val scaledP = round1Double(editingEntry.proteinGrams * staticPortionMultiplier)
                        val scaledC = round1Double(editingEntry.carbsGrams * staticPortionMultiplier)
                        val scaledF = round1Double(editingEntry.fatGrams * staticPortionMultiplier)
                        val scaledServing = if (abs(staticPortionMultiplier - 1.0) < 0.01) {
                            editingEntry.serving
                        } else {
                            "${FoodPhotoAnalysisResult.formatMultiplierLabel(staticPortionMultiplier)} × ${editingEntry.serving}"
                        }

                        StaticFoodSummaryCard(
                            title = editingEntry.name,
                            serving = scaledServing,
                            calories = scaledCals,
                            protein = scaledP,
                            carbs = scaledC,
                            fat = scaledF,
                            portionMultiplier = staticPortionMultiplier,
                            onPortionSelected = { staticPortionMultiplier = it }
                        )

                        DailyBudgetImpactCard(
                            currentConsumed = (todayConsumedCalories - editingEntry.calories).coerceAtLeast(0),
                            addedCalories = scaledCals,
                            calorieTarget = calorieTarget
                        )

                        if (cameraPermissionMessage != null) {
                            CameraPermissionNoticeCard(
                                message = cameraPermissionMessage!!,
                                onOpenSettings = ::openAppSettings
                            )
                        }

                        OutlinedButton(
                            onClick = { launchCameraCapture() },
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scanner_take_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Rescan Meal with Camera")
                        }

                        CalorieFitPrimaryButton(
                            text = "Update Meal ($scaledCals kcal)",
                            onClick = {
                                onSave(
                                    mealType,
                                    editingEntry.name,
                                    scaledServing,
                                    scaledCals,
                                    scaledP,
                                    scaledC,
                                    scaledF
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
                    } else if (baseCatalogItem != null) {
                        val grams = (baseCatalogItem.defaultServingGrams * staticPortionMultiplier).coerceAtLeast(1.0)
                        val scaledCals = baseCatalogItem.caloriesForGrams(grams)
                        val scaledP = round1Double(baseCatalogItem.proteinForGrams(grams))
                        val scaledC = round1Double(baseCatalogItem.carbsForGrams(grams))
                        val scaledF = round1Double(baseCatalogItem.fatForGrams(grams))
                        val scaledServing = if (abs(staticPortionMultiplier - 1.0) < 0.01) {
                            baseCatalogItem.defaultServingLabel
                        } else {
                            "${FoodPhotoAnalysisResult.formatMultiplierLabel(staticPortionMultiplier)} × ${baseCatalogItem.defaultServingLabel}"
                        }

                        StaticFoodSummaryCard(
                            title = baseCatalogItem.name,
                            serving = scaledServing,
                            calories = scaledCals,
                            protein = scaledP,
                            carbs = scaledC,
                            fat = scaledF,
                            portionMultiplier = staticPortionMultiplier,
                            onPortionSelected = { staticPortionMultiplier = it }
                        )

                        DailyBudgetImpactCard(
                            currentConsumed = todayConsumedCalories,
                            addedCalories = scaledCals,
                            calorieTarget = calorieTarget
                        )

                        CalorieFitPrimaryButton(
                            text = "Log Meal ($scaledCals kcal)",
                            onClick = {
                                onSave(
                                    mealType,
                                    baseCatalogItem.name,
                                    scaledServing,
                                    scaledCals,
                                    scaledP,
                                    scaledC,
                                    scaledF
                                )
                            },
                            modifier = Modifier.testTag("food_save_button")
                        )

                        if (cameraPermissionMessage != null) {
                            CameraPermissionNoticeCard(
                                message = cameraPermissionMessage!!,
                                onOpenSettings = ::openAppSettings
                            )
                        }

                        OutlinedButton(
                            onClick = { launchCameraCapture() },
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scanner_take_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Or Snap a Food Photo Instead")
                        }
                    } else {
                        PhotoScannerLaunchCard(
                            cameraPermissionMessage = cameraPermissionMessage,
                            onTakePhoto = ::launchCameraCapture,
                            onPickPhoto = ::launchPhotoPicker,
                            onOpenSettings = ::openAppSettings
                        )
                    }
                }

                is FoodPhotoAnalysisUiState.Analyzing -> {
                    FoodPhotoPreviewCard(bitmap = photoAnalysisState.previewBitmap)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_analyzing_indicator")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Identifying food & calculating calories",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Estimating portions, calories, protein, carbs, and fat from your photo...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is FoodPhotoAnalysisUiState.Success -> {
                    val scaled = photoAnalysisState.scaledResult
                    FoodPhotoPreviewCard(
                        bitmap = photoAnalysisState.previewBitmap,
                        confidenceBadge = "${scaled.confidence} CONFIDENCE"
                    )

                    // Dish Summary & Macros Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_result_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = scaled.dishName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("scanner_result_dish_name")
                                    )
                                    Text(
                                        text = scaled.portionDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${formatCalories(scaled.estimatedCalories)} kcal",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("scanner_result_calories")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MacroSummaryBadge(
                                    label = "Protein",
                                    grams = scaled.proteinGrams,
                                    accent = semantic.proteinAccent,
                                    bg = semantic.proteinSoftBg,
                                    modifier = Modifier.weight(1f)
                                )
                                MacroSummaryBadge(
                                    label = "Carbs",
                                    grams = scaled.carbsGrams,
                                    accent = semantic.carbsAccent,
                                    bg = semantic.carbsSoftBg,
                                    modifier = Modifier.weight(1f)
                                )
                                MacroSummaryBadge(
                                    label = "Fat",
                                    grams = scaled.fatGrams,
                                    accent = semantic.fatAccent,
                                    bg = semantic.fatSoftBg,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Portion eaten multiplier chips
                            Text(
                                text = "Adjust portion you ate",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            PortionMultiplierRow(
                                selectedMultiplier = photoAnalysisState.portionMultiplier,
                                onSelectMultiplier = onPortionMultiplierChanged
                            )
                        }
                    }

                    // Daily Calorie Budget Impact Card
                    val baselineConsumed = if (editingEntry != null) {
                        (todayConsumedCalories - editingEntry.calories).coerceAtLeast(0)
                    } else {
                        todayConsumedCalories
                    }
                    DailyBudgetImpactCard(
                        currentConsumed = baselineConsumed,
                        addedCalories = scaled.estimatedCalories,
                        calorieTarget = calorieTarget
                    )

                    // WHO-aligned Health & Calorie Care Note
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Calorie & Nutrition Insight",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = scaled.healthNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Itemized Plate Breakdown
                    if (scaled.detectedItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Detected Items Breakdown",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                scaled.detectedItems.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.portion} · P ${round1(item.proteinGrams)}g · C ${round1(item.carbsGrams)}g · F ${round1(item.fatGrams)}g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${item.calories} kcal",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CalorieFitPrimaryButton(
                        text = if (editingEntry != null) {
                            "Update Meal (${scaled.estimatedCalories} kcal)"
                        } else {
                            "Log Meal (${scaled.estimatedCalories} kcal)"
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
                        },
                        onClick = {
                            onSave(
                                mealType,
                                scaled.dishName,
                                scaled.portionDescription,
                                scaled.estimatedCalories,
                                scaled.proteinGrams,
                                scaled.carbsGrams,
                                scaled.fatGrams
                            )
                        },
                        modifier = Modifier.testTag("food_save_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onClearAnalysis()
                                launchCameraCapture()
                            },
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_retake_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Retake")
                        }
                        OutlinedButton(
                            onClick = {
                                onClearAnalysis()
                                launchPhotoPicker()
                            },
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_pick_another_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Gallery")
                        }
                    }
                }

                is FoodPhotoAnalysisUiState.Error -> {
                    photoAnalysisState.previewBitmap?.let { bmp ->
                        FoodPhotoPreviewCard(bitmap = bmp)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.errorBg,
                        border = BorderStroke(1.dp, semantic.errorAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Analysis error",
                                tint = semantic.errorAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Couldn't Calculate Calories",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = semantic.onErrorBg
                                )
                                Text(
                                    text = photoAnalysisState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.onErrorBg
                                )
                            }
                        }
                    }

                    if (photoAnalysisState.previewBitmap != null) {
                        CalorieFitPrimaryButton(
                            text = "Retry Photo Analysis",
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                            },
                            onClick = { onAnalyzePhoto(photoAnalysisState.previewBitmap) },
                            modifier = Modifier.testTag("scanner_retry_button")
                        )
                    }

                    if (cameraPermissionMessage != null) {
                        CameraPermissionNoticeCard(
                            message = cameraPermissionMessage!!,
                            onOpenSettings = ::openAppSettings
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = ::launchCameraCapture,
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_take_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Take Photo")
                        }
                        OutlinedButton(
                            onClick = ::launchPhotoPicker,
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Pick Photo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionNoticeCard(
    message: String,
    onOpenSettings: () -> Unit
) {
    val semantic = CalorieFitTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = semantic.warningBg,
        border = BorderStroke(1.dp, semantic.warningAccent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_camera_permission_notice")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.onWarningBg
            )
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("scanner_open_settings_button")
            ) {
                Text(
                    text = "Open App Settings",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PhotoScannerLaunchCard(
    cameraPermissionMessage: String?,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_launch_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Camera calorie scanner",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "Snap Your Meal to Calculate Calories",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "No manual calorie entry needed. Take a picture of your plate, snack, or drink — CalorieFit identifies items, estimates portions, and tracks your daily calorie budget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (cameraPermissionMessage != null) {
                CameraPermissionNoticeCard(
                    message = cameraPermissionMessage,
                    onOpenSettings = onOpenSettings
                )
            }

            CalorieFitPrimaryButton(
                text = "Take Food Picture",
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.CameraAlt, contentDescription = null)
                },
                onClick = onTakePhoto,
                modifier = Modifier.testTag("scanner_take_photo_button")
            )

            OutlinedButton(
                onClick = onPickPhoto,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("scanner_pick_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Choose from Photos",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun FoodPhotoPreviewCard(
    bitmap: Bitmap,
    confidenceBadge: String? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .testTag("scanner_photo_preview")
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Captured food photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (!confidenceBadge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = confidenceBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun StaticFoodSummaryCard(
    title: String,
    serving: String,
    calories: Int,
    protein: Double,
    carbs: Double,
    fat: Double,
    portionMultiplier: Double,
    onPortionSelected: (Double) -> Unit
) {
    val semantic = CalorieFitTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_static_food_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = serving,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${formatCalories(calories)} kcal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroSummaryBadge(
                    label = "Protein",
                    grams = protein,
                    accent = semantic.proteinAccent,
                    bg = semantic.proteinSoftBg,
                    modifier = Modifier.weight(1f)
                )
                MacroSummaryBadge(
                    label = "Carbs",
                    grams = carbs,
                    accent = semantic.carbsAccent,
                    bg = semantic.carbsSoftBg,
                    modifier = Modifier.weight(1f)
                )
                MacroSummaryBadge(
                    label = "Fat",
                    grams = fat,
                    accent = semantic.fatAccent,
                    bg = semantic.fatSoftBg,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Scale portion size",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PortionMultiplierRow(
                selectedMultiplier = portionMultiplier,
                onSelectMultiplier = onPortionSelected
            )
        }
    }
}

@Composable
private fun PortionMultiplierRow(
    selectedMultiplier: Double,
    onSelectMultiplier: (Double) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(PORTION_MULTIPLIERS) { mult ->
            val label = FoodPhotoAnalysisResult.formatMultiplierLabel(mult)
            val tag = "scanner_portion_${label.replace(".", "_")}"
            FilterChip(
                selected = abs(selectedMultiplier - mult) < 0.01,
                onClick = { onSelectMultiplier(mult) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun MacroSummaryBadge(
    label: String,
    grams: Double,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${round1(grams)}g",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun DailyBudgetImpactCard(
    currentConsumed: Int,
    addedCalories: Int,
    calorieTarget: Int,
    modifier: Modifier = Modifier.testTag("scanner_calorie_impact_card")
) {
    if (calorieTarget <= 0) return
    val semantic = CalorieFitTheme.colors
    val projectedTotal = currentConsumed + addedCalories
    val remainingAfter = calorieTarget - projectedTotal
    val isOver = remainingAfter < 0
    val isCloseToLimit = !isOver && remainingAfter <= (calorieTarget * 0.12).roundToInt()

    val containerBg = when {
        isOver -> semantic.errorBg
        isCloseToLimit -> semantic.warningBg
        else -> semantic.brandSoftBg
    }
    val textColor = when {
        isOver -> semantic.onErrorBg
        isCloseToLimit -> semantic.onWarningBg
        else -> semantic.onBrandSoftBg
    }
    val statusLine = when {
        isOver -> "Over daily goal by ${formatCalories(abs(remainingAfter))} kcal — consider a smaller portion."
        isCloseToLimit -> "Right near your goal with ${formatCalories(remainingAfter)} kcal left today."
        else -> "Fits cleanly in your plan — ${formatCalories(remainingAfter)} kcal remaining today."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Calorie Care Check",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
                Text(
                    text = "${formatCalories(projectedTotal)} / ${formatCalories(calorieTarget)} kcal",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
            }
            Text(
                text = statusLine,
                style = MaterialTheme.typography.bodySmall,
                color = textColor
            )
        }
    }
}

private fun round1Double(value: Double): Double =
    ((value * 10.0).roundToInt() / 10.0).coerceAtLeast(0.0)

private fun round1(value: Double): String {
    val rounded = round1Double(value)
    return if (rounded % 1.0 == 0.0) rounded.roundToInt().toString() else rounded.toString()
}
