package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.Sex
import com.example.domain.model.StepBurnResult
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.CarbsAmber
import com.example.ui.theme.CarbsAmberSoft
import com.example.ui.theme.SoftMint
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StepsCounterCard(
    profile: UserProfile,
    stepBurn: StepBurnResult,
    liveCadenceSpm: Int,
    stepCounterManager: StepCounterManager,
    isBackgroundServiceActive: Boolean = false,
    onSetBackgroundTracking: (Boolean) -> Unit = {},
    onSensorStepsReceived: (Long) -> Unit,
    onLiveStepsDetected: (Int) -> Unit,
    onLiveCadenceChanged: (Int) -> Unit,
    onSetManualSteps: (Int) -> Unit,
    onUpdateWalkingPace: (WalkingPace) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasBgPermission by remember { mutableStateOf(stepCounterManager.hasBackgroundServicePermission()) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    var showLogStepsDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasBgPermission = stepCounterManager.hasBackgroundServicePermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val activityGranted = results[Manifest.permission.ACTIVITY_RECOGNITION]
            ?: stepCounterManager.hasBackgroundServicePermission()
        hasBgPermission = activityGranted
        if (activityGranted) {
            permissionMessage = null
            onSetBackgroundTracking(true)
            StepCounterService.start(context)
        } else {
            permissionMessage = "Activity permission denied. You can still log steps manually."
        }
    }

    val goal = profile.dailyStepGoal.coerceAtLeast(1)
    val rawProgress = (stepBurn.steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 500),
        label = "step_goal_progress"
    )
    val distanceText = formatStepDistance(stepBurn, profile.unitSystem)

    CalorieFitCard(modifier = modifier.testTag("home_steps_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SoftMint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = BrandGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Steps & Active Burn",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (liveCadenceSpm > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BrandGreen
                            ) {
                                Text(
                                    text = "LIVE · $liveCadenceSpm spm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${stepBurn.pace.label} pace (${stepBurn.pace.met} MET)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = { showLogStepsDialog = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("home_log_steps_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Log or edit steps",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Log Steps",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatCalories(stepBurn.steps),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("home_steps_count")
                )
                Text(
                    text = "/ ${formatCalories(profile.dailyStepGoal)} steps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Text(
                text = "${(rawProgress * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StepMetricTile(
                icon = Icons.Rounded.LocalFireDepartment,
                iconTint = CarbsAmber,
                iconBg = CarbsAmberSoft,
                label = "Active Burn",
                value = "${formatCalories(stepBurn.netActiveCalories)} kcal",
                modifier = Modifier.weight(1f)
            )
            StepMetricTile(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                iconTint = BrandGreen,
                iconBg = SoftMint,
                label = "Gross Burn",
                value = "${formatCalories(stepBurn.grossCalories)} kcal",
                modifier = Modifier.weight(1f)
            )
            StepMetricTile(
                icon = Icons.Rounded.Sensors,
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                label = "Distance",
                value = "$distanceText · ${stepBurn.durationMinutes.roundToInt()}m",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (stepCounterManager.isSensorAvailable && !hasBgPermission && stepCounterManager.requiresBackgroundActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = permissionMessage ?: "Allow physical activity to auto-count steps even when minimized.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val perms = buildList {
                                add(Manifest.permission.ACTIVITY_RECOGNITION)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }.toTypedArray()
                            permissionLauncher.launch(perms)
                        },
                        modifier = Modifier.testTag("home_enable_step_sensor_button")
                    ) {
                        Text("Enable")
                    }
                }
            }
        } else if (stepCounterManager.isSensorAvailable && !profile.backgroundStepTrackingEnabled) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Background step counter paused. Counts only while open.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            onSetBackgroundTracking(true)
                            StepCounterService.start(context)
                        },
                        modifier = Modifier.testTag("home_resume_background_steps_button")
                    ) {
                        Text("Resume")
                    }
                }
            }
        } else {
            val bgSuffix = if (isBackgroundServiceActive || (profile.backgroundStepTrackingEnabled && hasBgPermission)) {
                "Active in background"
            } else {
                "ACSM & Compendium MET"
            }
            val statusLine = when {
                !stepCounterManager.isSensorAvailable ->
                    "Step sensor unavailable on device — tap Log Steps to enter manually"
                liveCadenceSpm > 0 ->
                    "${stepCounterManager.activeSource.label} · Walking live ($liveCadenceSpm spm)"
                else ->
                    "${stepCounterManager.activeSource.label} · $bgSuffix"
            }
            Text(
                text = statusLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showLogStepsDialog) {
        LogStepsDialog(
            profile = profile,
            currentSteps = stepBurn.steps,
            onDismiss = { showLogStepsDialog = false },
            onSave = { newSteps, newPace ->
                if (newPace != profile.walkingPace) {
                    onUpdateWalkingPace(newPace)
                }
                onSetManualSteps(newSteps)
                showLogStepsDialog = false
            }
        )
    }
}

@Composable
private fun StepMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    iconBg: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LogStepsDialog(
    profile: UserProfile,
    currentSteps: Int,
    onDismiss: () -> Unit,
    onSave: (steps: Int, pace: WalkingPace) -> Unit
) {
    var stepsText by remember { mutableStateOf(currentSteps.toString()) }
    var selectedPace by remember { mutableStateOf(profile.walkingPace) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedSteps = (stepsText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val preview = remember(parsedSteps, selectedPace, profile) {
        StepCalorieCalculator.calculate(
            steps = parsedSteps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            sex = profile.sex,
            pace = selectedPace
        )
    }
    val strideRatio = if (profile.sex == Sex.MALE) "0.415" else "0.413"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Steps & Walking Pace") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { input ->
                        stepsText = input.filter { it.isDigit() }
                        errorText = null
                    },
                    label = { Text("Today's Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("steps_manual_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(500, 1000, 2500).forEach { delta ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val next = (stepsText.toIntOrNull() ?: 0) + delta
                                stepsText = next.toString()
                                errorText = null
                            },
                            label = { Text("+${formatCalories(delta)}") },
                            colors = FilterChipDefaults.filterChipColors()
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Walking Pace (Compendium MET)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                WalkingPace.entries.forEach { pace ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedPace = pace }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPace == pace,
                            onClick = { selectedPace = pace }
                        )
                        Column {
                            Text(
                                text = pace.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "${pace.subtitle} · ${pace.stepsPerMinute.roundToInt()} steps/min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Active Burn: ${formatCalories(preview.netActiveCalories)} kcal · Gross: ${formatCalories(preview.grossCalories)} kcal",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Distance: ${formatStepDistance(preview, profile.unitSystem)} (~${preview.durationMinutes.roundToInt()} min)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ACSM formula: ((MET − 1) × 3.5 × kg / 200) × min · Stride = $strideRatio × height",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = stepsText.toIntOrNull()
                    if (value == null || value < 0 || value > 250_000) {
                        errorText = "Enter a valid step count (0–250,000)."
                        return@TextButton
                    }
                    onSave(value, selectedPace)
                },
                modifier = Modifier.testTag("steps_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatStepDistance(stepBurn: StepBurnResult, unitSystem: UnitSystem): String {
    return if (unitSystem == UnitSystem.METRIC) {
        String.format(Locale.getDefault(), "%.2f km", stepBurn.distanceKm)
    } else {
        String.format(Locale.getDefault(), "%.2f mi", stepBurn.distanceMiles)
    }
}
