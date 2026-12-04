package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyCalorieSummary
import com.example.data.local.DailyStepsEntity
import com.example.data.local.WeightEntryEntity
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.export.CsvExportPayload
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.CalorieHistoryBarChart
import com.example.ui.components.ChartPoint
import com.example.ui.components.CircularStepsRing
import com.example.ui.components.StepsHistoryBarChart
import com.example.ui.components.WeightLineChart
import com.example.ui.components.formatCalories
import com.example.ui.components.formatStepDistance
import com.example.ui.components.formatWeightDisplay
import com.example.ui.components.formatWeightNumber
import com.example.ui.components.rememberCsvExportLauncher
import com.example.ui.theme.CalorieFitTheme
import com.example.util.DateUtils
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressTrackingScreen(
    profile: UserProfile,
    allWeights: List<WeightEntryEntity>,
    filteredWeights: List<WeightEntryEntity>,
    filteredDailyCalories: List<DailyCalorieSummary>,
    filteredStepsHistory: List<DailyStepsEntity>,
    todayConsumedCalories: Int,
    todayBurnedCalories: Int,
    selectedRangeDays: Int,
    onBack: () -> Unit,
    onOpenDailySummary: () -> Unit,
    onOpenBmiCalculator: () -> Unit = {},
    onBuildExportCsv: suspend () -> CsvExportPayload,
    onSelectRangeDays: (Int) -> Unit,
    onAddWeight: (dateIso: String, displayWeight: Double, note: String) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onUpdateTargetWeight: (Double?) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Weight, 1 = Calories, 2 = Steps
    var showAddWeightSheet by remember { mutableStateOf(false) }
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    val triggerCsvExport = rememberCsvExportLauncher(
        onBuildCsv = onBuildExportCsv,
        onStatusMessage = { exportStatusMessage = it }
    )

    val semantic = CalorieFitTheme.colors
    val unitSystem = profile.unitSystem
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lb"

    val currentWeightKg = allWeights.lastOrNull()?.weightKg ?: profile.currentWeightKg
    val firstWeightKg = filteredWeights.firstOrNull()?.weightKg ?: allWeights.firstOrNull()?.weightKg
    val weightChangeKg = if (firstWeightKg != null && allWeights.isNotEmpty()) {
        currentWeightKg - firstWeightKg
    } else {
        0.0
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
                        text = "Progress",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Surface(
                    onClick = triggerCsvExport,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .testTag("progress_export_csv_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Export progress and weight history to CSV",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Export CSV",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (exportStatusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = exportStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { exportStatusMessage = null }) {
                            Text("OK", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Dedicated Daily Summary Page Entry Card
            val todayEnergyBalance = remember(
                todayConsumedCalories,
                todayBurnedCalories,
                profile.savedCalorieTarget,
                profile.savedBmr,
                profile.sex
            ) {
                WhoGuidelinesAnalyzer.assessEnergyBalance(
                    consumedCalories = todayConsumedCalories,
                    activeBurnCalories = todayBurnedCalories,
                    dailyTargetCalories = profile.savedCalorieTarget,
                    bmrCalories = profile.savedBmr,
                    sex = profile.sex
                )
            }
            val netSummaryText = if (profile.savedCalorieTarget > 0) {
                "Net ${formatCalories(todayEnergyBalance.netCalories)} / ${formatCalories(profile.savedCalorieTarget)} kcal " +
                    "(${String.format(Locale.US, "%.2f", todayEnergyBalance.netMegajoules)} MJ) · ${todayEnergyBalance.status.label}"
            } else {
                "Net ${formatCalories(todayEnergyBalance.netCalories)} kcal (${String.format(Locale.US, "%.2f", todayEnergyBalance.netMegajoules)} MJ)"
            }
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                CalorieFitCard(
                    onClick = onOpenDailySummary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("progress_daily_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assessment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Summary",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = netSummaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Daily Summary",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Segmented Toggle: Weight | Calories | Steps
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Weight", "Calories", "Steps").forEachIndexed { index, title ->
                        val active = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { selectedTab = index }
                                .testTag("progress_tab_${title.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Current | Goal | Change Card
                    item {
                        CalorieFitCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProgressStatCol(
                                    label = "Current",
                                    value = formatWeightDisplay(currentWeightKg, unitSystem),
                                    valueColor = MaterialTheme.colorScheme.onBackground
                                )
                                VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showEditGoalDialog = true }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Goal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit target weight",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.height(14.dp)
                                        )
                                    }
                                    Text(
                                        text = profile.targetWeightKg?.let {
                                            formatWeightDisplay(it, unitSystem)
                                        } ?: "Set Goal",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                val deltaDisplay = formatWeightNumber(weightChangeKg, unitSystem)
                                val deltaStr = when {
                                    deltaDisplay > 0.05 -> String.format(Locale.getDefault(), "+%.1f %s", deltaDisplay, unitLabel)
                                    deltaDisplay < -0.05 -> String.format(Locale.getDefault(), "%.1f %s", deltaDisplay, unitLabel)
                                    else -> "0.0 $unitLabel"
                                }
                                ProgressStatCol(
                                    label = "Change",
                                    value = deltaStr,
                                    valueColor = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    // WHO BMI & Healthy Weight Range Card
                    item {
                        val bmiInfo = remember(currentWeightKg, profile.heightCm, profile.targetWeightKg) {
                            WhoGuidelinesAnalyzer.assessBmi(
                                weightKg = currentWeightKg,
                                heightCm = profile.heightCm,
                                targetWeightKg = profile.targetWeightKg
                            )
                        }
                        val isNormalBmi = bmiInfo.category == WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL
                        CalorieFitCard(
                            onClick = onOpenBmiCalculator,
                            modifier = Modifier.testTag("progress_who_bmi_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HealthAndSafety,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "WHO BMI: ${String.format(Locale.US, "%.1f", bmiInfo.bmi)} kg/m²",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Healthy range: ${formatWeightDisplay(bmiInfo.minHealthyWeightKg, unitSystem)} – " +
                                                formatWeightDisplay(bmiInfo.maxHealthyWeightKg, unitSystem),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isNormalBmi) semantic.brandSoftBg else semantic.warningBg
                                    ) {
                                        Text(
                                            text = bmiInfo.category.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isNormalBmi) semantic.onBrandSoftBg else semantic.onWarningBg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open WHO BMI Calculator",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Line Chart + Range Pills
                    item {
                        CalorieFitCard {
                            val points = remember(filteredWeights, unitSystem) {
                                filteredWeights.map {
                                    ChartPoint(
                                        dateIso = it.dateIso,
                                        value = formatWeightNumber(it.weightKg, unitSystem).toFloat()
                                    )
                                }
                            }
                            val targetPlotVal = profile.targetWeightKg?.let {
                                formatWeightNumber(it, unitSystem).toFloat()
                            }
                            WeightLineChart(
                                points = points,
                                targetValue = targetPlotVal,
                                unitLabel = unitLabel
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            RangeSelectorRow(
                                selectedDays = selectedRangeDays,
                                onSelectDays = onSelectRangeDays
                            )
                        }
                    }

                    // Add Weight Primary CTA
                    item {
                        CalorieFitPrimaryButton(
                            text = "Add Weight",
                            onClick = { showAddWeightSheet = true },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                            },
                            modifier = Modifier.testTag("progress_add_weight_button")
                        )
                    }

                    // History Section
                    item {
                        Text(
                            text = "Weight History",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (allWeights.isEmpty()) {
                        item {
                            CalorieFitCard {
                                Text(
                                    text = "No weight entries recorded yet. Tap \"Add Weight\" to log your first entry.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(allWeights.reversed(), key = { it.id }) { entry ->
                            CalorieFitCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = formatWeightDisplay(entry.weightKg, unitSystem),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val noteSuffix = if (entry.note.isNotBlank()) " · ${entry.note}" else ""
                                        Text(
                                            text = "${DateUtils.formatDiaryHeader(entry.dateIso)}$noteSuffix",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteWeight(entry.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete weight entry",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // Calories Progress Tab
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val avgCalories = if (filteredDailyCalories.isNotEmpty()) {
                        (filteredDailyCalories.sumOf { it.totalCalories }.toDouble() / filteredDailyCalories.size).roundToInt()
                    } else {
                        0
                    }

                    item {
                        CalorieFitCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProgressStatCol(
                                    label = "Daily Avg",
                                    value = "${formatCalories(avgCalories)} kcal",
                                    valueColor = MaterialTheme.colorScheme.onBackground
                                )
                                VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                ProgressStatCol(
                                    label = "Goal",
                                    value = if (profile.savedCalorieTarget > 0) {
                                        "${formatCalories(profile.savedCalorieTarget)} kcal"
                                    } else {
                                        "Not set"
                                    },
                                    valueColor = MaterialTheme.colorScheme.primary
                                )
                                VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                ProgressStatCol(
                                    label = "Days Logged",
                                    value = filteredDailyCalories.size.toString(),
                                    valueColor = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    item {
                        CalorieFitCard {
                            val points = remember(filteredDailyCalories) {
                                filteredDailyCalories.map {
                                    ChartPoint(dateIso = it.dateIso, value = it.totalCalories.toFloat())
                                }
                            }
                            CalorieHistoryBarChart(
                                points = points,
                                targetCalories = profile.savedCalorieTarget
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            RangeSelectorRow(
                                selectedDays = selectedRangeDays,
                                onSelectDays = onSelectRangeDays
                            )
                        }
                    }

                    if (filteredDailyCalories.isNotEmpty()) {
                        item {
                            Text(
                                text = "Daily Totals",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(filteredDailyCalories.reversed()) { day ->
                            CalorieFitCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateUtils.formatDiaryHeader(day.dateIso),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${formatCalories(day.totalCalories)} kcal",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Steps Progress Tab
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val activeDays = filteredStepsHistory.filter { it.steps > 0 }
                    val avgSteps = if (activeDays.isNotEmpty()) {
                        (activeDays.sumOf { it.steps }.toDouble() / activeDays.size).roundToInt()
                    } else {
                        0
                    }
                    val totalActiveBurn = activeDays.sumOf { day ->
                        StepCalorieCalculator.calculate(
                            steps = day.steps,
                            weightKg = profile.currentWeightKg,
                            heightCm = profile.heightCm,
                            sex = profile.sex,
                            pace = profile.walkingPace
                        ).netActiveCalories
                    }

                    item {
                        CalorieFitCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularStepsRing(
                                    steps = avgSteps,
                                    goal = profile.dailyStepGoal,
                                    ringSize = 68.dp,
                                    strokeWidth = 7.dp,
                                    compact = true,
                                    modifier = Modifier.testTag("progress_steps_circular_progress")
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ProgressStatCol(
                                        label = "Daily Avg",
                                        value = formatCalories(avgSteps),
                                        valueColor = MaterialTheme.colorScheme.onBackground
                                    )
                                    VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                    ProgressStatCol(
                                        label = "Step Goal",
                                        value = formatCalories(profile.dailyStepGoal),
                                        valueColor = MaterialTheme.colorScheme.primary
                                    )
                                    VerticalDivider(modifier = Modifier.height(40.dp), color = MaterialTheme.colorScheme.outline)
                                    ProgressStatCol(
                                        label = "Active Burn",
                                        value = "${formatCalories(totalActiveBurn)} kcal",
                                        valueColor = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }

                    // WHO 2020 Physical Activity 150-300 min/week Target Card
                    item {
                        val weeklyWhoActivity = remember(
                            filteredStepsHistory,
                            profile.currentWeightKg,
                            profile.heightCm,
                            profile.sex,
                            profile.walkingPace
                        ) {
                            WhoGuidelinesAnalyzer.assessWeeklyActivity(
                                stepsHistory = filteredStepsHistory,
                                weightKg = profile.currentWeightKg,
                                heightCm = profile.heightCm,
                                sex = profile.sex,
                                pace = profile.walkingPace
                            )
                        }
                        val meetsWho = weeklyWhoActivity.status != WhoGuidelinesAnalyzer.WhoActivityStatus.BELOW_TARGET
                        CalorieFitCard(
                            modifier = Modifier.testTag("progress_who_activity_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HealthAndSafety,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "WHO Weekly Activity (7 Days)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${weeklyWhoActivity.moderateIntensityMinutes} / ${weeklyWhoActivity.minimumGoalMinutes} min",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (meetsWho) semantic.brandAccent else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { weeklyWhoActivity.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (meetsWho) semantic.brandAccent else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (weeklyWhoActivity.countsTowardModerateTarget) {
                                    "${weeklyWhoActivity.status.label} · WHO recommends 150–300 min/week moderate activity (>= 3.0 MET)."
                                } else {
                                    "Logged ${weeklyWhoActivity.totalWalkingMinutes} light-intensity min (${weeklyWhoActivity.walkingPaceUsed.met} MET). " +
                                        "WHO counts >= 3.0 MET (Moderate/Brisk) toward the 150 min/week goal."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        CalorieFitCard {
                            val points = remember(filteredStepsHistory) {
                                filteredStepsHistory.map {
                                    ChartPoint(dateIso = it.dateIso, value = it.steps.toFloat())
                                }
                            }
                            StepsHistoryBarChart(
                                points = points,
                                stepGoal = profile.dailyStepGoal
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            RangeSelectorRow(
                                selectedDays = selectedRangeDays,
                                onSelectDays = onSelectRangeDays
                            )
                        }
                    }

                    if (filteredStepsHistory.isNotEmpty()) {
                        item {
                            Text(
                                text = "Daily Step History",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(filteredStepsHistory.reversed(), key = { it.dateIso }) { day ->
                            val burn = StepCalorieCalculator.calculate(
                                steps = day.steps,
                                weightKg = profile.currentWeightKg,
                                heightCm = profile.heightCm,
                                sex = profile.sex,
                                pace = profile.walkingPace
                            )
                            CalorieFitCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = DateUtils.formatDiaryHeader(day.dateIso),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${formatStepDistance(burn, unitSystem)} · ${burn.netActiveCalories} active kcal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${formatCalories(day.steps)} steps",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWeightSheet) {
        AddWeightBottomSheet(
            unitSystem = unitSystem,
            suggestedWeight = formatWeightNumber(currentWeightKg, unitSystem),
            onDismiss = { showAddWeightSheet = false },
            onSave = { dateIso, weight, note ->
                onAddWeight(dateIso, weight, note)
                showAddWeightSheet = false
            }
        )
    }

    if (showEditGoalDialog) {
        var goalText by remember {
            mutableStateOf(
                profile.targetWeightKg?.let {
                    String.format(Locale.US, "%.1f", formatWeightNumber(it, unitSystem))
                } ?: ""
            )
        }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            title = { Text("Target Weight ($unitLabel)") },
            text = {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text("Goal Weight ($unitLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = goalText.toDoubleOrNull()
                    onUpdateTargetWeight(parsed)
                    showEditGoalDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProgressStatCol(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
private fun RangeSelectorRow(
    selectedDays: Int,
    onSelectDays: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(7, 30, 90).forEach { days ->
            val selected = selectedDays == days
            Surface(
                onClick = { onSelectDays(days) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .height(36.dp)
                    .testTag("range_chip_${days}d")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${days}D",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWeightBottomSheet(
    unitSystem: UnitSystem,
    suggestedWeight: Double,
    onDismiss: () -> Unit,
    onSave: (dateIso: String, weight: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lb"
    var weightText by remember {
        mutableStateOf(String.format(Locale.US, "%.1f", suggestedWeight))
    }
    var dateIso by remember { mutableStateOf(DateUtils.todayIso()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Log Weight",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = {
                    weightText = it
                    error = null
                },
                label = { Text("Weight ($unitLabel)") },
                suffix = { Text(unitLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_entry_input")
            )

            Text(
                text = "Date",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val today = DateUtils.todayIso()
            val yesterday = DateUtils.addDays(today, -1)
            val twoDaysAgo = DateUtils.addDays(today, -2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(today to "Today", yesterday to "Yesterday", twoDaysAgo to DateUtils.formatShortAxisDate(twoDaysAgo)).forEach { (iso, label) ->
                    FilterChip(
                        selected = dateIso == iso,
                        onClick = { dateIso = iso },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g. Morning weigh-in") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            CalorieFitPrimaryButton(
                text = "Save Weight",
                onClick = {
                    val value = weightText.toDoubleOrNull()
                    if (value == null || value <= 0.0) {
                        error = "Please enter a valid positive weight."
                        return@CalorieFitPrimaryButton
                    }
                    onSave(dateIso, value, note.trim())
                },
                modifier = Modifier.testTag("weight_save_button")
            )
        }
    }
}
