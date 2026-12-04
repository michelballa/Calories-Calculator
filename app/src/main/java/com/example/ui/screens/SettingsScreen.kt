package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.export.CsvExportPayload
import com.example.domain.model.ActivityLevel
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.domain.model.WeightGoal
import com.example.notifications.ReminderScheduler
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CalorieFitLogo
import com.example.ui.components.formatCalories
import com.example.ui.components.rememberCsvExportLauncher
import com.example.widget.CalorieFitWidgetReceiver
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    profile: UserProfile,
    stepCounterManager: StepCounterManager,
    onBack: () -> Unit,
    onEditPersonalInfo: () -> Unit,
    onOpenBmiCalculator: () -> Unit = {},
    onUpdateUnitSystem: (UnitSystem) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateReminders: (Boolean) -> Unit,
    onUpdateStepGoal: (Int) -> Unit,
    onUpdateWalkingPace: (WalkingPace) -> Unit,
    onUpdateBackgroundStepTracking: (Boolean) -> Unit,
    onSaveGoalSettings: (WeightGoal, ActivityLevel, Int, Int, Int) -> Unit,
    onBuildExportCsv: suspend () -> CsvExportPayload,
    onDeleteAllData: () -> Unit
) {
    val context = LocalContext.current

    var showGoalsDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var showStepsDialog by remember { mutableStateOf(false) }
    var showUnitsDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var notificationStatusNote by remember { mutableStateOf<String?>(null) }
    var exportStatusNote by remember { mutableStateOf<String?>(null) }
    var widgetStatusNote by remember { mutableStateOf<String?>(null) }

    val triggerCsvExport = rememberCsvExportLauncher(
        onBuildCsv = onBuildExportCsv,
        onStatusMessage = { exportStatusNote = it }
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
            onUpdateReminders(true)
            notificationStatusNote = "Daily reminders enabled (9:00 AM)."
        } else {
            onUpdateReminders(false)
            notificationStatusNote = "Notification permission denied. Reminders remain off."
        }
    }

    val backgroundStepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val activityGranted = results[Manifest.permission.ACTIVITY_RECOGNITION]
            ?: stepCounterManager.hasBackgroundServicePermission()
        if (activityGranted) {
            onUpdateBackgroundStepTracking(true)
            StepCounterService.start(context)
        } else {
            onUpdateBackgroundStepTracking(false)
        }
    }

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
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalorieFitCard {
                SettingsRow(
                    icon = Icons.Outlined.Person,
                    title = "Personal Information",
                    subtitle = "${profile.sex.label}, ${profile.age} yrs",
                    onClick = onEditPersonalInfo,
                    modifier = Modifier.testTag("settings_personal_info")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "WHO BMI Calculator",
                    subtitle = "Weight status & personalized WHO recommendations",
                    onClick = onOpenBmiCalculator,
                    modifier = Modifier.testTag("settings_bmi_calculator")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.TrackChanges,
                    title = "Calorie & Macro Goals",
                    subtitle = if (profile.savedCalorieTarget > 0) {
                        "${formatCalories(profile.savedCalorieTarget)} kcal · ${profile.weightGoal.title}"
                    } else {
                        "Set your daily goal"
                    },
                    onClick = { showGoalsDialog = true },
                    modifier = Modifier.testTag("settings_goals")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    title = "Activity Level",
                    subtitle = "${profile.activityLevel.title} (${profile.activityLevel.multiplier}x)",
                    onClick = { showActivityDialog = true },
                    modifier = Modifier.testTag("settings_activity")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    title = "Step Goal & Walking Pace",
                    subtitle = "${formatCalories(profile.dailyStepGoal)} steps · ${profile.walkingPace.label} (${profile.walkingPace.met} MET)",
                    onClick = { showStepsDialog = true },
                    modifier = Modifier.testTag("settings_step_goal")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Step Counter",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = when {
                                !stepCounterManager.isSensorAvailable -> "Step sensor unavailable on device"
                                profile.backgroundStepTrackingEnabled -> "Counts steps even when minimized"
                                else -> "Counts only while app is open"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.backgroundStepTrackingEnabled,
                        enabled = stepCounterManager.isSensorAvailable,
                        onCheckedChange = { wantEnabled ->
                            if (!wantEnabled) {
                                onUpdateBackgroundStepTracking(false)
                                StepCounterService.stop(context)
                            } else if (stepCounterManager.hasBackgroundServicePermission()) {
                                onUpdateBackgroundStepTracking(true)
                                StepCounterService.start(context)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val perms = buildList {
                                    add(Manifest.permission.ACTIVITY_RECOGNITION)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }.toTypedArray()
                                backgroundStepPermissionLauncher.launch(perms)
                            } else {
                                onUpdateBackgroundStepTracking(true)
                                StepCounterService.start(context)
                            }
                        },
                        modifier = Modifier.testTag("settings_background_steps_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.Straighten,
                    title = "Units",
                    subtitle = profile.unitSystem.label,
                    onClick = { showUnitsDialog = true },
                    modifier = Modifier.testTag("settings_units")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "Appearance",
                    subtitle = profile.themeMode.label,
                    onClick = { showThemeDialog = true },
                    modifier = Modifier.testTag("settings_appearance")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Reminders",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = notificationStatusNote ?: if (profile.remindersEnabled) "Active at 9:00 AM" else "Off",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.remindersEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (!wantEnabled) {
                                ReminderScheduler.cancelReminders(context)
                                onUpdateReminders(false)
                                notificationStatusNote = "Reminders turned off."
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        ReminderScheduler.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
                                        onUpdateReminders(true)
                                        notificationStatusNote = "Daily reminders enabled (9:00 AM)."
                                    } else {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    ReminderScheduler.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
                                    onUpdateReminders(true)
                                    notificationStatusNote = "Daily reminders enabled (9:00 AM)."
                                }
                            }
                        },
                        modifier = Modifier.testTag("settings_reminders_switch")
                    )
                }
            }

            CalorieFitCard {
                SettingsRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Home Screen Widget",
                    subtitle = widgetStatusNote ?: "Pin daily calories & steps widget to your home screen",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val manager = AppWidgetManager.getInstance(context)
                            if (manager.isRequestPinAppWidgetSupported) {
                                val provider = ComponentName(context, CalorieFitWidgetReceiver::class.java)
                                val requested = manager.requestPinAppWidget(provider, null, null)
                                widgetStatusNote = if (requested) {
                                    "Confirm on your launcher to place the CalorieFit widget."
                                } else {
                                    "Long-press your home screen and choose Widgets → CalorieFit."
                                }
                            } else {
                                widgetStatusNote = "Long-press your home screen and choose Widgets → CalorieFit."
                            }
                        } else {
                            widgetStatusNote = "Long-press your home screen and choose Widgets → CalorieFit."
                        }
                    },
                    modifier = Modifier.testTag("settings_pin_widget")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.FileDownload,
                    title = "Export Progress & Weight (CSV)",
                    subtitle = exportStatusNote ?: "Save daily calories, steps, and weight locally",
                    onClick = triggerCsvExport,
                    modifier = Modifier.testTag("settings_export_csv")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Privacy & Data",
                    subtitle = "100% offline local storage",
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("settings_privacy")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = "Delete All Data",
                    subtitle = "Erase profile, diary, and weight logs",
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteConfirmDialog = true },
                    modifier = Modifier.testTag("settings_delete_all")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    title = "About CalorieFit",
                    subtitle = "Version 1.0 · Formulas & credits",
                    onClick = { showAboutDialog = true },
                    modifier = Modifier.testTag("settings_about")
                )
            }
        }
    }

    if (showGoalsDialog) {
        var chosenGoal by remember { mutableStateOf(profile.weightGoal) }
        var pPct by remember { mutableIntStateOf(profile.macroDistribution.proteinPercent) }
        var cPct by remember { mutableIntStateOf(profile.macroDistribution.carbsPercent) }
        var fPct by remember { mutableIntStateOf(profile.macroDistribution.fatPercent) }
        val sum = pPct + cPct + fPct

        AlertDialog(
            onDismissRequest = { showGoalsDialog = false },
            title = { Text("Calorie & Macro Goals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeightGoal.entries.forEach { g ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosenGoal = g },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = chosenGoal == g, onClick = { chosenGoal = g })
                            Text(g.title)
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = "Macro Split: $sum% (must equal 100%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sum == 100) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text("Protein: $pPct%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = pPct.toFloat(),
                        onValueChange = { pPct = (it / 5f).roundToInt() * 5 },
                        valueRange = 5f..70f
                    )
                    Text("Carbs: $cPct%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = cPct.toFloat(),
                        onValueChange = { cPct = (it / 5f).roundToInt() * 5 },
                        valueRange = 5f..70f
                    )
                    Text("Fat: $fPct%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = fPct.toFloat(),
                        onValueChange = { fPct = (it / 5f).roundToInt() * 5 },
                        valueRange = 5f..70f
                    )
                    Text(
                        text = if (fPct <= 30) {
                            "WHO Healthy Diet: Fat <= 30% of energy."
                        } else {
                            "WHO advises keeping total fat <= 30% of energy."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (fPct <= 30) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = sum == 100,
                    onClick = {
                        onSaveGoalSettings(chosenGoal, profile.activityLevel, pPct, cPct, fPct)
                        showGoalsDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showActivityDialog) {
        AlertDialog(
            onDismissRequest = { showActivityDialog = false },
            title = { Text("Activity Level") },
            text = {
                Column {
                    ActivityLevel.entries.forEach { level ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveGoalSettings(
                                        profile.weightGoal,
                                        level,
                                        profile.macroDistribution.proteinPercent,
                                        profile.macroDistribution.carbsPercent,
                                        profile.macroDistribution.fatPercent
                                    )
                                    showActivityDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = profile.activityLevel == level,
                                onClick = {
                                    onSaveGoalSettings(
                                        profile.weightGoal,
                                        level,
                                        profile.macroDistribution.proteinPercent,
                                        profile.macroDistribution.carbsPercent,
                                        profile.macroDistribution.fatPercent
                                    )
                                    showActivityDialog = false
                                }
                            )
                            Column {
                                Text(level.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${level.subtitle} (${level.multiplier}x)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActivityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showUnitsDialog) {
        AlertDialog(
            onDismissRequest = { showUnitsDialog = false },
            title = { Text("Measurement Units") },
            text = {
                Column {
                    UnitSystem.entries.forEach { unit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateUnitSystem(unit)
                                    showUnitsDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = profile.unitSystem == unit,
                                onClick = {
                                    onUpdateUnitSystem(unit)
                                    showUnitsDialog = false
                                }
                            )
                            Text(unit.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showUnitsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Appearance") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateThemeMode(mode)
                                    showThemeDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = profile.themeMode == mode,
                                onClick = {
                                    onUpdateThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )
                            Text(mode.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Offline Storage") },
            text = {
                Text(
                    "CalorieFit stores your profile, food diary, and weight logs strictly on your device " +
                        "using local encrypted Android app storage (Room & DataStore). No account is required, " +
                        "and no personal nutrition data leaves your device."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete All Data?") },
            text = {
                Text(
                    "This permanently removes all logged meals, weight history, and your saved calorie goals " +
                        "from this device. This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    ReminderScheduler.cancelReminders(context)
                    showDeleteConfirmDialog = false
                    onDeleteAllData()
                }) {
                    Text("Delete Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showStepsDialog) {
        var stepGoalText by remember { mutableStateOf(profile.dailyStepGoal.toString()) }
        var chosenPace by remember { mutableStateOf(profile.walkingPace) }
        var stepError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showStepsDialog = false },
            title = { Text("Step Goal & Walking Pace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { input ->
                            stepGoalText = input.filter { it.isDigit() }
                            stepError = null
                        },
                        label = { Text("Daily Step Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_step_goal_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5000, 8000, 10000, 12000).forEach { preset ->
                            FilterChip(
                                selected = stepGoalText == preset.toString(),
                                onClick = {
                                    stepGoalText = preset.toString()
                                    stepError = null
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                label = { Text("${preset / 1000}k") }
                            )
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = "Default Walking Pace",
                        style = MaterialTheme.typography.labelLarge
                    )
                    WalkingPace.entries.forEach { pace ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosenPace = pace }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = chosenPace == pace,
                                onClick = { chosenPace = pace }
                            )
                            Column {
                                Text(pace.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    pace.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (stepError != null) {
                        Text(
                            text = stepError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val goalVal = stepGoalText.toIntOrNull()
                        if (goalVal == null || goalVal < 1000 || goalVal > 100_000) {
                            stepError = "Enter a goal between 1,000 and 100,000 steps."
                            return@TextButton
                        }
                        onUpdateStepGoal(goalVal)
                        onUpdateWalkingPace(chosenPace)
                        showStepsDialog = false
                    },
                    modifier = Modifier.testTag("settings_step_goal_save")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStepsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalorieFitLogo(size = 28.dp)
                    Text("About CalorieFit")
                }
            },
            text = {
                Text(
                    "CalorieFit v1.0\nTrack Calories. Reach Your Goals.\n\n" +
                        "Supports WHO/FAO/UNU (Schofield), Mifflin-St Jeor, Revised Harris-Benedict, and Katch-McArdle " +
                        "metabolic equations, ACSM & Adult Compendium MET step energy expenditure, and World Health " +
                        "Organization (WHO) guidelines for adult BMI, fat intake (<= 30% energy), protein adequacy " +
                        "(>= 0.83 g/kg), and physical activity (150–300 min/week).\n\n" +
                        "All calculations are estimates for informational use only and do not constitute medical advice."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (titleColor == MaterialTheme.colorScheme.error) titleColor
            else MaterialTheme.colorScheme.onSurface
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
