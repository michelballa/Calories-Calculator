package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.BmrFormula
import com.example.domain.model.Sex
import com.example.domain.model.UnitSystem
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.StepProgressHeader
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedBg
import com.example.ui.theme.SoftMint
import com.example.ui.theme.WarningAmberBg
import com.example.ui.viewmodel.CalculatorDraftState
import java.util.Locale

@Composable
fun PersonalDetailsScreen(
    draft: CalculatorDraftState,
    onBack: () -> Unit,
    onSexSelected: (Sex) -> Unit,
    onUnitSystemSelected: (UnitSystem) -> Unit,
    onAgeChanged: (String) -> Unit,
    onHeightCmChanged: (String) -> Unit,
    onHeightFeetChanged: (String) -> Unit,
    onHeightInchesChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onFormulaSelected: (BmrFormula) -> Unit,
    onBodyFatChanged: (String) -> Unit,
    onOpenBmiCalculator: () -> Unit = {},
    onNext: () -> Unit
) {
    var showAdvanced by remember { mutableStateOf(draft.formula != BmrFormula.MIFFLIN_ST_JEOR) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressHeader(
            step = 1,
            totalSteps = 3,
            onBack = onBack,
            modifier = Modifier.widthIn(max = 600.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Your Details",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Help us calculate your calorie needs",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Sex toggle pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Sex.entries.forEach { sex ->
                        val selected = draft.sex == sex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onSexSelected(sex) }
                                .testTag("sex_toggle_${sex.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sex.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Unit System Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitSystem.entries.forEach { unit ->
                    val selected = draft.unitSystem == unit
                    Surface(
                        onClick = { onUnitSystemSelected(unit) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("unit_toggle_${unit.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = unit.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Age field
            OutlinedTextField(
                value = draft.ageText,
                onValueChange = onAgeChanged,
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
                    .testTag("input_age")
            )

            // Height field(s)
            if (draft.unitSystem == UnitSystem.METRIC) {
                OutlinedTextField(
                    value = draft.heightCmText,
                    onValueChange = onHeightCmChanged,
                    label = { Text("Height (cm)") },
                    leadingIcon = { Icon(Icons.Outlined.Height, contentDescription = null) },
                    suffix = { Text("cm") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_height_cm")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = draft.heightFeetText,
                        onValueChange = onHeightFeetChanged,
                        label = { Text("Height (ft)") },
                        leadingIcon = { Icon(Icons.Outlined.Height, contentDescription = null) },
                        suffix = { Text("ft") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_height_ft")
                    )
                    OutlinedTextField(
                        value = draft.heightInchesText,
                        onValueChange = onHeightInchesChanged,
                        label = { Text("Inches (in)") },
                        suffix = { Text("in") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_height_in")
                    )
                }
            }

            // Weight field
            val weightUnit = if (draft.unitSystem == UnitSystem.METRIC) "kg" else "lb"
            OutlinedTextField(
                value = draft.weightText,
                onValueChange = onWeightChanged,
                label = { Text("Weight ($weightUnit)") },
                leadingIcon = { Icon(Icons.Outlined.MonitorWeight, contentDescription = null) },
                suffix = { Text(weightUnit) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_weight")
            )

            // Live WHO BMI & Weight Status Assessment Card (based on Age, Height, Weight)
            val parsedAge = draft.ageText.toIntOrNull()
            val parsedHeightCm = if (draft.unitSystem == UnitSystem.METRIC) {
                draft.heightCmText.toDoubleOrNull()
            } else {
                val ft = draft.heightFeetText.toIntOrNull()
                val inch = draft.heightInchesText.toDoubleOrNull() ?: 0.0
                if (ft != null && inch in 0.0..11.99) CalorieCalculator.feetInchesToCm(ft, inch) else null
            }
            val parsedWeightKg = draft.weightText.toDoubleOrNull()?.let { raw ->
                if (draft.unitSystem == UnitSystem.METRIC) raw else CalorieCalculator.lbToKg(raw)
            }
            if (
                parsedAge != null &&
                parsedAge in CalorieCalculator.MIN_ADULT_AGE..CalorieCalculator.MAX_ADULT_AGE &&
                parsedHeightCm != null &&
                parsedHeightCm in CalorieCalculator.MIN_HEIGHT_CM..CalorieCalculator.MAX_HEIGHT_CM &&
                parsedWeightKg != null &&
                parsedWeightKg in CalorieCalculator.MIN_WEIGHT_KG..CalorieCalculator.MAX_WEIGHT_KG
            ) {
                val whoPreview = remember(parsedWeightKg, parsedHeightCm, parsedAge, draft.unitSystem) {
                    WhoGuidelinesAnalyzer.recommendForProfile(
                        weightKg = parsedWeightKg,
                        heightCm = parsedHeightCm,
                        age = parsedAge,
                        unitSystem = draft.unitSystem
                    )
                }
                val category = whoPreview.bmiAssessment.category
                val (badgeBg, badgeFg) = when (category) {
                    WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL -> SoftMint to BrandGreen
                    WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT,
                    WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT -> WarningAmberBg to Color(0xFF78350F)
                    WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1,
                    WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2,
                    WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3 -> ErrorRedBg to ErrorRed
                }
                val healthyRange = "${
                    String.format(
                        Locale.US,
                        "%.1f",
                        if (draft.unitSystem == UnitSystem.METRIC) whoPreview.bmiAssessment.minHealthyWeightKg
                        else CalorieCalculator.kgToLb(whoPreview.bmiAssessment.minHealthyWeightKg)
                    )
                }–${
                    String.format(
                        Locale.US,
                        "%.1f",
                        if (draft.unitSystem == UnitSystem.METRIC) whoPreview.bmiAssessment.maxHealthyWeightKg
                        else CalorieCalculator.kgToLb(whoPreview.bmiAssessment.maxHealthyWeightKg)
                    )
                } ${if (draft.unitSystem == UnitSystem.METRIC) "kg" else "lb"}"

                CalorieFitCard(
                    onClick = onOpenBmiCalculator,
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = badgeFg.copy(alpha = 0.35f),
                    modifier = Modifier.testTag("personal_who_bmi_card")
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
                                text = "WHO Weight Status",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = "${category.label} · ${String.format(Locale.US, "%.1f", whoPreview.bmiAssessment.bmi)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Healthy: $healthyRange · Goal: ${whoPreview.recommendedGoal.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable Advanced Calculator Settings (Formulas + Body Fat)
            CalorieFitCard(
                onClick = { showAdvanced = !showAdvanced },
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Advanced Calculator Settings",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Formula: ${draft.formula.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showAdvanced) "Collapse" else "Expand"
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(
                        modifier = Modifier.padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BMR Calculation Formula",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BmrFormula.entries.forEach { formula ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onFormulaSelected(formula) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = draft.formula == formula,
                                    onClick = { onFormulaSelected(formula) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formula.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = formula.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (draft.formula == BmrFormula.KATCH_MCARDLE) {
                            OutlinedTextField(
                                value = draft.bodyFatText,
                                onValueChange = onBodyFatChanged,
                                label = { Text("Body Fat Percentage (%)") },
                                suffix = { Text("%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_body_fat")
                            )
                        }
                    }
                }
            }

            if (draft.personalDetailsError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = draft.personalDetailsError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            CalorieFitPrimaryButton(
                text = "Next",
                onClick = onNext,
                modifier = Modifier.testTag("personal_details_next_button")
            )
        }
    }
}
