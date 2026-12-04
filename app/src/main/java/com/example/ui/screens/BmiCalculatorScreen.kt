package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.BmiCalculatorModule
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WeightGoal
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.formatWeightDisplay
import com.example.ui.theme.CalorieFitSemanticColors
import com.example.ui.theme.CalorieFitTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BmiCalculatorScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onApplyToCalculator: (
        unitSystem: UnitSystem,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        recommendedGoal: WeightGoal
    ) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val semantic = CalorieFitTheme.colors

    var unitSystem by remember(profile.unitSystem) { mutableStateOf(profile.unitSystem) }
    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var heightCmText by remember(profile.heightCm) { mutableStateOf(formatInputDecimal(profile.heightCm)) }
    val initialFtIn = remember(profile.heightCm) {
        val (ft, inch) = CalorieCalculator.cmToFeetAndInches(profile.heightCm)
        val rounded = inch.roundToInt()
        if (rounded == 12) (ft + 1) to 0 else ft to rounded
    }
    var heightFtText by remember(initialFtIn) { mutableStateOf(initialFtIn.first.toString()) }
    var heightInText by remember(initialFtIn) { mutableStateOf(initialFtIn.second.toString()) }
    var weightText by remember(profile.currentWeightKg, profile.unitSystem) {
        val v = if (profile.unitSystem == UnitSystem.METRIC) {
            profile.currentWeightKg
        } else {
            CalorieCalculator.kgToLb(profile.currentWeightKg)
        }
        mutableStateOf(formatInputDecimal(v))
    }

    fun syncFromProfile() {
        unitSystem = profile.unitSystem
        ageText = profile.age.toString()
        heightCmText = formatInputDecimal(profile.heightCm)
        val (ft, inch) = CalorieCalculator.cmToFeetAndInches(profile.heightCm)
        val rounded = inch.roundToInt()
        heightFtText = (if (rounded == 12) ft + 1 else ft).toString()
        heightInText = (if (rounded == 12) 0 else rounded).toString()
        val wVal = if (profile.unitSystem == UnitSystem.METRIC) {
            profile.currentWeightKg
        } else {
            CalorieCalculator.kgToLb(profile.currentWeightKg)
        }
        weightText = formatInputDecimal(wVal)
    }

    fun switchUnits(targetUnit: UnitSystem) {
        if (unitSystem == targetUnit) return
        val currentHeightCm = if (unitSystem == UnitSystem.METRIC) {
            heightCmText.toDoubleOrNull() ?: profile.heightCm
        } else {
            val ft = heightFtText.toIntOrNull() ?: 5
            val inch = heightInText.toDoubleOrNull() ?: 9.0
            CalorieCalculator.feetInchesToCm(ft, inch.coerceIn(0.0, 11.9))
        }
        val currentWeightKg = weightText.toDoubleOrNull()?.let { raw ->
            if (unitSystem == UnitSystem.METRIC) raw else CalorieCalculator.lbToKg(raw)
        } ?: profile.currentWeightKg

        val (ft, inch) = CalorieCalculator.cmToFeetAndInches(currentHeightCm)
        val rounded = inch.roundToInt()
        heightCmText = formatInputDecimal(currentHeightCm)
        heightFtText = (if (rounded == 12) ft + 1 else ft).toString()
        heightInText = (if (rounded == 12) 0 else rounded).toString()
        weightText = formatInputDecimal(
            if (targetUnit == UnitSystem.METRIC) currentWeightKg else CalorieCalculator.kgToLb(currentWeightKg)
        )
        unitSystem = targetUnit
    }

    val bmiOutcome = remember(unitSystem, ageText, heightCmText, heightFtText, heightInText, weightText) {
        val age = ageText.toIntOrNull()
        if (age == null) {
            BmiCalculatorModule.BmiOutcome.ValidationError("Please enter your age in years.")
        } else if (unitSystem == UnitSystem.METRIC) {
            val h = heightCmText.toDoubleOrNull()
            val w = weightText.toDoubleOrNull()
            if (h == null || w == null) {
                BmiCalculatorModule.BmiOutcome.ValidationError("Please enter valid height (cm) and weight (kg).")
            } else {
                BmiCalculatorModule.analyzeMetric(age = age, heightCm = h, weightKg = w)
            }
        } else {
            val ft = heightFtText.toIntOrNull()
            val inch = heightInText.toDoubleOrNull() ?: 0.0
            val w = weightText.toDoubleOrNull()
            if (ft == null || w == null) {
                BmiCalculatorModule.BmiOutcome.ValidationError("Please enter valid height (ft/in) and weight (lb).")
            } else {
                BmiCalculatorModule.analyzeImperial(age = age, heightFeet = ft, heightInches = inch, weightLb = w)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bmi_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Text(
                        text = "WHO BMI Calculator",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(
                    onClick = { syncFromProfile() },
                    modifier = Modifier.testTag("bmi_sync_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Sync Profile")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("bmi_lazy_column"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Input Card
                item {
                    CalorieFitCard(
                        modifier = Modifier.testTag("bmi_input_card")
                    ) {
                        Text(
                            text = "Analyze Age, Height & Weight",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Evaluates adult BMI and tailored guidance using World Health Organization standards.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Unit Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UnitSystem.entries.forEach { unit ->
                                val selected = unitSystem == unit
                                Surface(
                                    onClick = { switchUnits(unit) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bmi_unit_${unit.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unit.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Age (years, 18+)") },
                            leadingIcon = { Icon(Icons.Outlined.Cake, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bmi_input_age")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (unitSystem == UnitSystem.METRIC) {
                            OutlinedTextField(
                                value = heightCmText,
                                onValueChange = { heightCmText = sanitizeBmiDecimal(it) },
                                label = { Text("Height (cm)") },
                                leadingIcon = { Icon(Icons.Outlined.Height, contentDescription = null) },
                                suffix = { Text("cm") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_input_height_cm")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = heightFtText,
                                    onValueChange = { heightFtText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Height (ft)") },
                                    leadingIcon = { Icon(Icons.Outlined.Height, contentDescription = null) },
                                    suffix = { Text("ft") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bmi_input_height_ft")
                                )
                                OutlinedTextField(
                                    value = heightInText,
                                    onValueChange = { heightInText = sanitizeBmiDecimal(it) },
                                    label = { Text("Inches (in)") },
                                    suffix = { Text("in") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bmi_input_height_in")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val weightUnit = if (unitSystem == UnitSystem.METRIC) "kg" else "lb"
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = sanitizeBmiDecimal(it) },
                            label = { Text("Weight ($weightUnit)") },
                            leadingIcon = { Icon(Icons.Outlined.MonitorWeight, contentDescription = null) },
                            suffix = { Text(weightUnit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bmi_input_weight")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        CalorieFitPrimaryButton(
                            text = "Analyze BMI",
                            onClick = { focusManager.clearFocus() },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Calculate, contentDescription = null)
                            },
                            modifier = Modifier.testTag("bmi_calculate_button")
                        )
                    }
                }

                when (bmiOutcome) {
                    is BmiCalculatorModule.BmiOutcome.ValidationError -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = bmiOutcome.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    is BmiCalculatorModule.BmiOutcome.Success -> {
                        val result = bmiOutcome.result
                        val (badgeBg, badgeFg) = bmiColorsForStatus(result.statusGroup, semantic)

                        // Hero Result & WHO Spectrum Gauge Card
                        item {
                            CalorieFitCard(
                                borderColor = badgeFg.copy(alpha = 0.35f),
                                modifier = Modifier.testTag("bmi_result_card")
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
                                            tint = badgeFg
                                        )
                                        Text(
                                            text = "Your WHO BMI Result",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = result.ageGroup.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f", result.bmi),
                                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.testTag("bmi_value_text")
                                        )
                                        Text(
                                            text = " kg/m²",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = badgeBg,
                                        modifier = Modifier.testTag("bmi_status_badge")
                                    ) {
                                        val badgeText = if (result.statusGroup == BmiCalculatorModule.BmiStatusGroup.OBESE) {
                                            "${result.whoCategory.label} · Obese"
                                        } else {
                                            result.whoCategory.label
                                        }
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                WhoBmiSpectrumGauge(
                                    fraction = result.gaugePositionFraction,
                                    markerColor = badgeFg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bmi_spectrum_gauge")
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )

                                val healthyMinStr = formatWeightDisplay(result.minHealthyWeightKg, result.unitSystem)
                                val healthyMaxStr = formatWeightDisplay(result.maxHealthyWeightKg, result.unitSystem)
                                val deltaText = when {
                                    result.weightDeltaToHealthyKg > 0.05 ->
                                        "+${formatWeightDisplay(result.weightDeltaToHealthyKg, result.unitSystem)}"
                                    result.weightDeltaToHealthyKg < -0.05 ->
                                        "−${formatWeightDisplay(abs(result.weightDeltaToHealthyKg), result.unitSystem)}"
                                    else -> "In Range"
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BmiMetricCol(
                                        label = "Healthy Weight",
                                        value = "$healthyMinStr–$healthyMaxStr"
                                    )
                                    VerticalDivider(modifier = Modifier.height(36.dp), color = MaterialTheme.colorScheme.outline)
                                    BmiMetricCol(
                                        label = "To Healthy BMI",
                                        value = deltaText
                                    )
                                    VerticalDivider(modifier = Modifier.height(36.dp), color = MaterialTheme.colorScheme.outline)
                                    BmiMetricCol(
                                        label = "BMI Prime",
                                        value = String.format(Locale.US, "%.2f", result.bmiPrime)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Personalized Health Recommendations Card
                        item {
                            CalorieFitCard(
                                modifier = Modifier.testTag("bmi_recommendations_card")
                            ) {
                                Text(
                                    text = "Personalized WHO Recommendations",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = result.headline,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    result.personalizedRecommendations.forEach { rec ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = rec.categoryTag,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = rec.title,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Text(
                                                    text = rec.detail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                CalorieFitPrimaryButton(
                                    text = "Apply to Calorie Calculator",
                                    onClick = {
                                        onApplyToCalculator(
                                            result.unitSystem,
                                            result.age,
                                            result.heightCm,
                                            result.weightKg,
                                            result.recommendedGoal
                                        )
                                    },
                                    modifier = Modifier.testTag("bmi_apply_to_calculator_button")
                                )
                            }
                        }

                        // WHO Adult BMI Classification Reference Card
                        item {
                            CalorieFitCard(
                                modifier = Modifier.testTag("bmi_reference_card")
                            ) {
                                Text(
                                    text = "WHO Adult BMI Standards",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                result.whoReferenceBands.forEachIndexed { idx, band ->
                                    val (rowBg, rowFg) = if (band.isCurrent) {
                                        bmiColorsForStatus(band.statusGroup, semantic)
                                    } else {
                                        Color.Transparent to MaterialTheme.colorScheme.onSurface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = rowBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (band.isCurrent) "${band.category.label} (You)" else band.category.label,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (band.isCurrent) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = rowFg
                                            )
                                            Text(
                                                text = band.rangeLabel,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (band.isCurrent) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (band.isCurrent) rowFg else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (idx < result.whoReferenceBands.lastIndex && !band.isCurrent) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    }
                                }
                            }
                        }

                        // Disclaimer
                        item {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "WHO BMI is a screening metric for adults (18+) and does not replace clinical assessment by a healthcare professional.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhoBmiSpectrumGauge(
    fraction: Float,
    markerColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(),
        label = "bmi_gauge_fraction"
    )
    val semantic = CalorieFitTheme.colors
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val underColor = semantic.maintainBlueAccent
    val normalColor = semantic.brandAccent
    val overColor = semantic.carbsAccent
    val obeseColor = semantic.errorAccent

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val minBmi = BmiCalculatorModule.GAUGE_MIN_BMI
            val maxBmi = BmiCalculatorModule.GAUGE_MAX_BMI
            val span = (maxBmi - minBmi).toFloat()

            fun xForBmi(bmi: Double): Float {
                return (((bmi - minBmi).toFloat() / span).coerceIn(0f, 1f)) * size.width
            }

            val barTop = size.height * 0.35f
            val barHeight = size.height * 0.42f
            val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

            val x185 = xForBmi(18.5)
            val x250 = xForBmi(25.0)
            val x300 = xForBmi(30.0)

            // Underweight band
            drawRoundRect(
                color = underColor,
                topLeft = Offset(0f, barTop),
                size = Size(x185, barHeight),
                cornerRadius = radius
            )
            // Normal band
            drawRect(
                color = normalColor,
                topLeft = Offset(x185, barTop),
                size = Size(x250 - x185, barHeight)
            )
            // Overweight band
            drawRect(
                color = overColor,
                topLeft = Offset(x250, barTop),
                size = Size(x300 - x250, barHeight)
            )
            // Obese band
            drawRoundRect(
                color = obeseColor,
                topLeft = Offset(x300, barTop),
                size = Size(size.width - x300, barHeight),
                cornerRadius = radius
            )

            // Active marker
            val markerX = (animatedFraction * size.width).coerceIn(10f, size.width - 10f)
            val centerY = barTop + barHeight / 2f
            drawCircle(
                color = surfaceColor,
                radius = 10.dp.toPx(),
                center = Offset(markerX, centerY)
            )
            drawCircle(
                color = markerColor,
                radius = 7.dp.toPx(),
                center = Offset(markerX, centerY)
            )
            drawCircle(
                color = markerColor,
                radius = 10.dp.toPx(),
                center = Offset(markerX, centerY),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "< 18.5 Under",
                style = MaterialTheme.typography.labelSmall,
                color = underColor
            )
            Text(
                text = "18.5–24.9 Normal",
                style = MaterialTheme.typography.labelSmall,
                color = normalColor
            )
            Text(
                text = "25–29.9 Over",
                style = MaterialTheme.typography.labelSmall,
                color = overColor
            )
            Text(
                text = "30+ Obese",
                style = MaterialTheme.typography.labelSmall,
                color = obeseColor
            )
        }
    }
}

@Composable
private fun BmiMetricCol(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun bmiColorsForStatus(
    status: BmiCalculatorModule.BmiStatusGroup,
    semantic: CalorieFitSemanticColors
): Pair<Color, Color> = when (status) {
    BmiCalculatorModule.BmiStatusGroup.UNDERWEIGHT -> semantic.maintainBlueBg to semantic.maintainBlueAccent
    BmiCalculatorModule.BmiStatusGroup.NORMAL -> semantic.brandSoftBg to semantic.onBrandSoftBg
    BmiCalculatorModule.BmiStatusGroup.OVERWEIGHT -> semantic.warningBg to semantic.onWarningBg
    BmiCalculatorModule.BmiStatusGroup.OBESE -> semantic.errorBg to semantic.onErrorBg
}

private fun sanitizeBmiDecimal(input: String): String {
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

private fun formatInputDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
