package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SportsGymnastics
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityLevel
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.StepProgressHeader
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalculatorDraftState
import kotlin.math.roundToInt

@Composable
fun ActivityLevelScreen(
    draft: CalculatorDraftState,
    onBack: () -> Unit,
    onActivitySelected: (ActivityLevel) -> Unit,
    onMacrosUpdated: (protein: Int, carbs: Int, fat: Int) -> Unit,
    onCalculate: () -> Unit,
    liveEstimatedCalories: Int? = null
) {
    var showMacroCustomization by remember { mutableStateOf(false) }
    val macroSum = draft.proteinPercent + draft.carbsPercent + draft.fatPercent
    val semantic = CalorieFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressHeader(
            step = 3,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Activity Level",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            if (liveEstimatedCalories != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.brandSoftBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_live_calorie_preview")
                ) {
                    Text(
                        text = "Estimated daily target from your details: $liveEstimatedCalories kcal",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = semantic.onBrandSoftBg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            ActivityLevel.entries.forEach { level ->
                val selected = draft.activityLevel == level
                val icon = when (level) {
                    ActivityLevel.SEDENTARY -> Icons.Rounded.AirlineSeatReclineNormal
                    ActivityLevel.LIGHTLY_ACTIVE -> Icons.AutoMirrored.Rounded.DirectionsWalk
                    ActivityLevel.MODERATELY_ACTIVE -> Icons.AutoMirrored.Rounded.DirectionsRun
                    ActivityLevel.VERY_ACTIVE -> Icons.Rounded.FitnessCenter
                    ActivityLevel.EXTRA_ACTIVE -> Icons.Rounded.SportsGymnastics
                }

                CalorieFitCard(
                    onClick = { onActivitySelected(level) },
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.testTag("activity_card_${level.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = level.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${level.subtitle} · ${level.multiplier}x",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (selected) "Selected" else "Not selected",
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // Optional Macronutrient Split Customization
            CalorieFitCard(
                onClick = { showMacroCustomization = !showMacroCustomization },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
                            imageVector = Icons.Rounded.PieChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Macro Split Customization",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "P ${draft.proteinPercent}% · C ${draft.carbsPercent}% · F ${draft.fatPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showMacroCustomization) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }

                AnimatedVisibility(visible = showMacroCustomization) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total: $macroSum% (must equal 100%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (macroSum == 100) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onMacrosUpdated(20, 55, 25) }) {
                                    Text("WHO 20/55/25")
                                }
                                TextButton(onClick = { onMacrosUpdated(30, 40, 30) }) {
                                    Text("30/40/30")
                                }
                            }
                        }

                        val whoFatCompliant = draft.fatPercent <= 30
                        Text(
                            text = if (whoFatCompliant) {
                                "WHO Healthy Diet: Fat (${draft.fatPercent}%) is within <= 30% limit."
                            } else {
                                "WHO Healthy Diet advises total fat <= 30% of energy (currently ${draft.fatPercent}%)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (whoFatCompliant) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )

                        MacroPercentSlider(
                            label = "Protein (${draft.proteinPercent}%)",
                            value = draft.proteinPercent,
                            color = semantic.proteinAccent,
                            onValueChange = { p ->
                                onMacrosUpdated(p, draft.carbsPercent, draft.fatPercent)
                            }
                        )
                        MacroPercentSlider(
                            label = "Carbohydrates (${draft.carbsPercent}%)",
                            value = draft.carbsPercent,
                            color = semantic.carbsAccent,
                            onValueChange = { c ->
                                onMacrosUpdated(draft.proteinPercent, c, draft.fatPercent)
                            }
                        )
                        MacroPercentSlider(
                            label = "Fat (${draft.fatPercent}%)",
                            value = draft.fatPercent,
                            color = semantic.fatAccent,
                            onValueChange = { f ->
                                onMacrosUpdated(draft.proteinPercent, draft.carbsPercent, f)
                            }
                        )
                    }
                }
            }

            if (draft.calculationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = draft.calculationError,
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
                text = "Calculate",
                onClick = onCalculate,
                enabled = macroSum == 100,
                modifier = Modifier.testTag("activity_calculate_button")
            )
        }
    }
}

@Composable
private fun MacroPercentSlider(
    label: String,
    value: Int,
    color: androidx.compose.ui.graphics.Color,
    onValueChange: (Int) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange((it / 5f).roundToInt() * 5) },
            valueRange = 5f..70f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color
            )
        )
    }
}
