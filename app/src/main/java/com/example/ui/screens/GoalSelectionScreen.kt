package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.domain.model.GoalPace
import com.example.domain.model.UnitSystem
import com.example.domain.model.WeightGoal
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitPrimaryButton
import com.example.ui.components.StepProgressHeader
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalculatorDraftState

@Composable
fun GoalSelectionScreen(
    draft: CalculatorDraftState,
    onBack: () -> Unit,
    onGoalSelected: (WeightGoal) -> Unit,
    onPaceSelected: (GoalPace) -> Unit,
    onTargetWeightChanged: (String) -> Unit,
    onNext: () -> Unit
) {
    val weightUnit = if (draft.unitSystem == UnitSystem.METRIC) "kg" else "lb"
    val semantic = CalorieFitTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressHeader(
            step = 2,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Your Goal",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            val parsedAge = draft.ageText.toIntOrNull() ?: 28
            val parsedHeightCm = if (draft.unitSystem == UnitSystem.METRIC) {
                draft.heightCmText.toDoubleOrNull()
            } else {
                val ft = draft.heightFeetText.toIntOrNull()
                val inch = draft.heightInchesText.toDoubleOrNull() ?: 0.0
                if (ft != null) CalorieCalculator.feetInchesToCm(ft, inch) else null
            }
            val parsedWeightKg = draft.weightText.toDoubleOrNull()?.let { raw ->
                if (draft.unitSystem == UnitSystem.METRIC) raw else CalorieCalculator.lbToKg(raw)
            }
            val parsedTargetKg = draft.targetWeightText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { raw ->
                if (draft.unitSystem == UnitSystem.METRIC) raw else CalorieCalculator.lbToKg(raw)
            }

            if (parsedHeightCm != null && parsedHeightCm >= 90.0 && parsedWeightKg != null && parsedWeightKg >= 30.0) {
                val whoRec = remember(parsedWeightKg, parsedHeightCm, parsedAge, parsedTargetKg, draft.weightGoal, draft.unitSystem) {
                    WhoGuidelinesAnalyzer.recommendForProfile(
                        weightKg = parsedWeightKg,
                        heightCm = parsedHeightCm,
                        age = parsedAge,
                        targetWeightKg = parsedTargetKg,
                        selectedGoal = draft.weightGoal,
                        unitSystem = draft.unitSystem
                    )
                }
                val isNormal = whoRec.bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL
                CalorieFitCard(
                    onClick = { onGoalSelected(whoRec.recommendedGoal) },
                    containerColor = if (isNormal) semantic.brandSoftBg else semantic.warningBg,
                    borderColor = (if (isNormal) semantic.brandAccent else semantic.warningAccent).copy(alpha = 0.45f),
                    modifier = Modifier.testTag("goal_who_recommendation_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = if (isNormal) semantic.onBrandSoftBg else semantic.onWarningBg
                        )
                        Text(
                            text = "WHO Suggested Goal: ${whoRec.recommendedGoal.title}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isNormal) semantic.onBrandSoftBg else semantic.onWarningBg
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = whoRec.headline,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isNormal) semantic.onBrandSoftBg else semantic.onWarningBg
                    )
                    if (whoRec.goalAlignmentNote != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = whoRec.goalAlignmentNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.errorAccent
                        )
                    }
                }
            }

            WeightGoal.entries.forEach { goal ->
                val selected = draft.weightGoal == goal
                val (icon, iconTint, iconBg) = when (goal) {
                    WeightGoal.LOSE -> Triple(Icons.Rounded.ArrowDownward, semantic.brandAccent, semantic.brandSoftBg)
                    WeightGoal.MAINTAIN -> Triple(Icons.Rounded.DragHandle, semantic.maintainBlueAccent, semantic.maintainBlueBg)
                    WeightGoal.GAIN -> Triple(Icons.AutoMirrored.Rounded.TrendingUp, semantic.gainCoralAccent, semantic.gainCoralBg)
                }

                CalorieFitCard(
                    onClick = { onGoalSelected(goal) },
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.testTag("goal_card_${goal.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = goal.subtitle,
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

            AnimatedVisibility(visible = draft.weightGoal != WeightGoal.MAINTAIN) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (draft.weightGoal == WeightGoal.LOSE) "Deficit Pace" else "Surplus Pace",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoalPace.entries.forEach { pace ->
                            val selected = draft.goalPace == pace
                            val deltaLabel = if (draft.weightGoal == WeightGoal.LOSE) {
                                "-${pace.deltaKcal} kcal/day"
                            } else {
                                if (pace == GoalPace.MILD) "+250 kcal/day" else "+400 kcal/day"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onPaceSelected(pace) },
                                label = { Text("${pace.label} ($deltaLabel)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Target Weight (Optional)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            OutlinedTextField(
                value = draft.targetWeightText,
                onValueChange = onTargetWeightChanged,
                placeholder = { Text("e.g. 65") },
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
                    .testTag("input_target_weight")
            )

            if (parsedTargetKg != null && parsedHeightCm != null && parsedHeightCm >= 90.0) {
                val bmiAssessment = WhoGuidelinesAnalyzer.assessBmi(
                    weightKg = parsedTargetKg,
                    heightCm = parsedHeightCm,
                    targetWeightKg = parsedTargetKg
                )
                if (bmiAssessment.isTargetBelowHealthyFloor) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.warningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "WHO guidance: This target weight corresponds to a BMI below 18.5 (Underweight). " +
                                "Healthy adult BMI range is 18.5 – 24.9.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.onWarningBg,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            CalorieFitPrimaryButton(
                text = "Next",
                onClick = onNext,
                modifier = Modifier.testTag("goal_next_button")
            )
        }
    }
}
