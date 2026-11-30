package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.CalorieCalculationResult
import com.example.domain.model.UnitSystem
import com.example.domain.model.WeightGoal
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitOutlinedButton
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.MacroDonutChart
import com.example.ui.components.formatCalories
import com.example.ui.components.formatWeightDisplay
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.CarbsAmber
import com.example.ui.theme.FatGold
import com.example.ui.theme.ProteinPurple
import com.example.ui.theme.SoftMint
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import java.util.Locale

@Composable
fun CalculationResultsScreen(
    result: CalorieCalculationResult?,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    onBack: () -> Unit,
    onSaveGoal: () -> Unit,
    onRecalculate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
        }

        if (result == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "No calculation ready yet.",
                        style = MaterialTheme.typography.titleMedium
                    )
                    CalorieFitPrimaryButton(text = "Go to Calculator", onClick = onRecalculate)
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Your Results",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            // Main Calorie Goal Card
            CalorieFitCard {
                Text(
                    text = "Estimated Daily Calorie Target",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatCalories(result.dailyCalorieTarget),
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("result_calorie_target")
                        )
                        Text(
                            text = " kcal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = result.weightGoal.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                val diffLabel = when (result.weightGoal) {
                    WeightGoal.LOSE -> "Deficit"
                    WeightGoal.MAINTAIN -> "Difference"
                    WeightGoal.GAIN -> "Surplus"
                }
                val diffValue = when {
                    result.calorieDifference > 0 -> "+${formatCalories(result.calorieDifference)}"
                    result.calorieDifference < 0 -> "−${formatCalories(-result.calorieDifference)}"
                    else -> "0"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResultMetricColumn(title = "BMR", value = formatCalories(result.bmr), unit = "kcal")
                    VerticalDivider(modifier = Modifier.height(42.dp), color = MaterialTheme.colorScheme.outline)
                    ResultMetricColumn(title = "TDEE", value = formatCalories(result.tdee), unit = "kcal")
                    VerticalDivider(modifier = Modifier.height(42.dp), color = MaterialTheme.colorScheme.outline)
                    ResultMetricColumn(title = diffLabel, value = diffValue, unit = "kcal/day")
                }
            }

            if (result.safeguardApplied && result.safeguardReason != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarningAmberBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = WarningAmber
                        )
                        Text(
                            text = result.safeguardReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }

            // Macronutrient Targets Card
            CalorieFitCard {
                Text(
                    text = "Macronutrient Targets",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    MacroDonutChart(macroTargets = result.macroTargets)

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MacroTargetLegendRow(
                            label = "Protein",
                            grams = result.macroTargets.proteinGrams,
                            percent = result.macroTargets.proteinPercent,
                            dotColor = ProteinPurple
                        )
                        MacroTargetLegendRow(
                            label = "Carbs",
                            grams = result.macroTargets.carbsGrams,
                            percent = result.macroTargets.carbsPercent,
                            dotColor = CarbsAmber
                        )
                        MacroTargetLegendRow(
                            label = "Fat",
                            grams = result.macroTargets.fatGrams,
                            percent = result.macroTargets.fatPercent,
                            dotColor = FatGold
                        )
                    }
                }
            }

            // WHO Nutrition & BMI Analysis Card
            val bmiAssessment = remember(result) {
                WhoGuidelinesAnalyzer.assessBmi(
                    weightKg = result.weightKg,
                    heightCm = result.heightCm,
                    targetWeightKg = result.targetWeightKg
                )
            }
            val nutritionAssessment = remember(result) {
                WhoGuidelinesAnalyzer.assessTargetNutrition(
                    macroTargets = result.macroTargets,
                    weightKg = result.weightKg
                )
            }
            CalorieFitCard(
                modifier = Modifier.testTag("results_who_analysis_card")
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
                        text = "WHO Health & Nutrition Analysis",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "WHO Adult BMI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", bmiAssessment.bmi)} kg/m² · ${bmiAssessment.category.label}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL) {
                            SoftMint
                        } else {
                            WarningAmberBg
                        }
                    ) {
                        Text(
                            text = "BMI ${bmiAssessment.category.rangeLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL) {
                                BrandGreen
                            } else {
                                Color(0xFF78350F)
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "WHO healthy weight range for height: " +
                        "${formatWeightDisplay(bmiAssessment.minHealthyWeightKg, unitSystem)} – " +
                        formatWeightDisplay(bmiAssessment.maxHealthyWeightKg, unitSystem),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (bmiAssessment.isTargetBelowHealthyFloor) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Note: Target weight is below WHO normal BMI floor (18.5).",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = WarningAmber
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    nutritionAssessment.guidanceNotes.forEachIndexed { idx, note ->
                        val ok = if (idx == 0) nutritionAssessment.meetsFatCap else nutritionAssessment.meetsProteinMinimum
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (ok) BrandGreen else WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Estimate Disclaimer
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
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
                    text = "Calculated using ${result.formulaUsed.title}. All values are physiological estimates " +
                        "for informational purposes only and do not replace medical advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalorieFitPrimaryButton(
                text = "Save as My Goal",
                onClick = onSaveGoal,
                modifier = Modifier.testTag("results_save_goal_button")
            )
            CalorieFitOutlinedButton(
                text = "Recalculate",
                onClick = onRecalculate,
                modifier = Modifier.testTag("results_recalculate_button")
            )
        }
    }
}

@Composable
private fun ResultMetricColumn(
    title: String,
    value: String,
    unit: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MacroTargetLegendRow(
    label: String,
    grams: Int,
    percent: Int,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "$grams g",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "($percent%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
