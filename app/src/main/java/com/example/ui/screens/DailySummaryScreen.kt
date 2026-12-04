package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyCalorieSummary
import com.example.data.local.DailyStepsEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.calculator.WhoGuidelinesAnalyzer
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroTargets
import com.example.domain.model.MealType
import com.example.domain.model.StepBurnResult
import com.example.domain.model.UserProfile
import com.example.ui.components.CalorieFitCard
import com.example.ui.components.CircularCalorieRing
import com.example.ui.components.CircularStepsRing
import com.example.ui.components.MacroProgressBarRow
import com.example.ui.components.formatCalories
import com.example.ui.components.formatStepDistance
import com.example.ui.theme.CalorieFitTheme
import com.example.util.DateUtils
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class DailyNetHistoryRow(
    val dateIso: String,
    val consumed: Int,
    val burned: Int,
    val net: Int,
    val steps: Int
)

@Composable
fun DailySummaryScreen(
    selectedDateIso: String,
    profile: UserProfile,
    totals: DailyMacroTotals,
    foodEntries: List<FoodEntryEntity>,
    stepBurn: StepBurnResult,
    dailyCaloriesHistory: List<DailyCalorieSummary>,
    stepsHistory: List<DailyStepsEntity>,
    onBack: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenDiaryForDate: (String) -> Unit
) {
    val semantic = CalorieFitTheme.colors
    val todayIso = DateUtils.todayIso()
    val isToday = selectedDateIso == todayIso
    val targetCalories = profile.savedCalorieTarget
    val consumedCalories = totals.calories
    val burnedCalories = stepBurn.netActiveCalories
    val netCalories = consumedCalories - burnedCalories

    val macroTargets = remember(targetCalories, profile.macroDistribution) {
        if (targetCalories > 0 && profile.macroDistribution.isValid) {
            CalorieCalculator.calculateMacros(targetCalories, profile.macroDistribution)
        } else {
            MacroTargets(0, 0, 0, 30, 40, 30)
        }
    }

    val entriesByMeal = remember(foodEntries) {
        foodEntries.groupBy { it.mealType }
    }

    val recentNetHistory = remember(dailyCaloriesHistory, stepsHistory, profile) {
        val caloriesMap = dailyCaloriesHistory.associateBy { it.dateIso }
        val stepsMap = stepsHistory.associateBy { it.dateIso }
        (caloriesMap.keys + stepsMap.keys)
            .distinct()
            .sortedDescending()
            .take(7)
            .map { date ->
                val consumed = caloriesMap[date]?.totalCalories ?: 0
                val steps = stepsMap[date]?.steps ?: 0
                val burned = StepCalorieCalculator.calculate(
                    steps = steps,
                    weightKg = profile.currentWeightKg,
                    heightCm = profile.heightCm,
                    sex = profile.sex,
                    pace = profile.walkingPace
                ).netActiveCalories
                DailyNetHistoryRow(
                    dateIso = date,
                    consumed = consumed,
                    burned = burned,
                    net = consumed - burned,
                    steps = steps
                )
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("daily_summary_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Progress"
                    )
                }
                Text(
                    text = "Daily Summary",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (!isToday) {
                TextButton(
                    onClick = onJumpToday,
                    modifier = Modifier.testTag("daily_summary_today_button")
                ) {
                    Text("Today")
                }
            }
        }

        // Date Selector Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("daily_summary_prev_day")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous day"
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = DateUtils.formatDiaryHeader(selectedDateIso),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            IconButton(
                onClick = onNextDay,
                enabled = !isToday,
                modifier = Modifier.testTag("daily_summary_next_day")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next day"
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .testTag("daily_summary_lazy_column"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Net Calories vs Target Hero Card (WHO Energy Balance Guidelines)
            item {
                val energyBalance = remember(
                    consumedCalories,
                    burnedCalories,
                    targetCalories,
                    profile.savedBmr,
                    profile.sex
                ) {
                    WhoGuidelinesAnalyzer.assessEnergyBalance(
                        consumedCalories = consumedCalories,
                        activeBurnCalories = burnedCalories,
                        dailyTargetCalories = targetCalories,
                        bmrCalories = profile.savedBmr,
                        sex = profile.sex
                    )
                }
                val netRatio = if (targetCalories > 0) {
                    (netCalories.toFloat() / targetCalories.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val animatedRatio by animateFloatAsState(
                    targetValue = netRatio,
                    animationSpec = tween(durationMillis = 500),
                    label = "net_calorie_progress"
                )
                val isOverTarget = targetCalories > 0 && netCalories > targetCalories
                val isSevereDeficit = energyBalance.status == WhoGuidelinesAnalyzer.WhoEnergyBalanceStatus.SEVERE_DEFICIT
                val deltaFromTarget = targetCalories - netCalories

                CalorieFitCard(
                    modifier = Modifier.testTag("daily_summary_net_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "WHO Energy Balance: Intake − Active Burn",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        CircularCalorieRing(
                            consumed = netCalories.coerceAtLeast(0),
                            target = targetCalories,
                            ringSize = 184.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (targetCalories > 0) {
                                "Net ${formatMegajoules(energyBalance.netMegajoules)} / ${formatMegajoules(energyBalance.targetMegajoules)} WHO target"
                            } else {
                                "Net Energy: ${formatCalories(netCalories)} kcal (${formatMegajoules(energyBalance.netMegajoules)})"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("daily_summary_mj_summary")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Intake - Active Burn = Net Balance Equation Row (kcal + MJ)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SummaryEquationColumn(
                                icon = Icons.Rounded.Restaurant,
                                iconTint = semantic.brandAccent,
                                iconBg = semantic.brandSoftBg,
                                label = "Intake",
                                value = "${formatCalories(consumedCalories)} kcal",
                                subValue = formatMegajoules(energyBalance.consumedMegajoules),
                                valueColor = MaterialTheme.colorScheme.onSurface
                            )
                            VerticalDivider(
                                modifier = Modifier.height(50.dp),
                                color = MaterialTheme.colorScheme.outline
                            )
                            SummaryEquationColumn(
                                icon = Icons.Rounded.LocalFireDepartment,
                                iconTint = semantic.carbsAccent,
                                iconBg = semantic.carbsSoftBg,
                                label = "Active Burn",
                                value = "−${formatCalories(burnedCalories)} kcal",
                                subValue = "−${formatMegajoules(energyBalance.activeBurnMegajoules)}",
                                valueColor = semantic.carbsAccent
                            )
                            VerticalDivider(
                                modifier = Modifier.height(50.dp),
                                color = MaterialTheme.colorScheme.outline
                            )
                            SummaryEquationColumn(
                                icon = Icons.Rounded.Balance,
                                iconTint = when {
                                    isOverTarget -> semantic.errorAccent
                                    isSevereDeficit -> semantic.warningAccent
                                    else -> semantic.brandAccent
                                },
                                iconBg = when {
                                    isOverTarget -> semantic.errorBg
                                    isSevereDeficit -> semantic.warningBg
                                    else -> semantic.brandSoftBg
                                },
                                label = "Net Balance",
                                value = "${formatCalories(netCalories)} kcal",
                                subValue = formatMegajoules(energyBalance.netMegajoules),
                                valueColor = when {
                                    isOverTarget -> semantic.errorAccent
                                    isSevereDeficit -> semantic.warningAccent
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Target Comparison Progress Bar + WHO Energy Balance Banner
                        if (targetCalories > 0) {
                            LinearProgressIndicator(
                                progress = { animatedRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = when {
                                    isOverTarget -> semantic.errorAccent
                                    isSevereDeficit -> semantic.warningAccent
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            val bannerBg = when {
                                isOverTarget -> semantic.errorBg
                                isSevereDeficit -> semantic.warningBg
                                else -> semantic.brandSoftBg
                            }
                            val bannerFg = when {
                                isOverTarget -> semantic.onErrorBg
                                isSevereDeficit -> semantic.onWarningBg
                                else -> semantic.onBrandSoftBg
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bannerBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_summary_who_balance_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = energyBalance.status.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = bannerFg
                                        )
                                        Text(
                                            text = "${energyBalance.percentOfTarget}% of target",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = bannerFg
                                        )
                                    }
                                    Text(
                                        text = if (isOverTarget) {
                                            "${formatCalories(abs(deltaFromTarget))} kcal (+${
                                                formatMegajoules(WhoGuidelinesAnalyzer.kcalToMegajoules(abs(deltaFromTarget)))
                                            }) over daily target"
                                        } else {
                                            "${formatCalories(deltaFromTarget)} kcal (${
                                                formatMegajoules(WhoGuidelinesAnalyzer.kcalToMegajoules(deltaFromTarget))
                                            }) remaining under target"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = bannerFg
                                    )
                                    Text(
                                        text = energyBalance.guidanceText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bannerFg.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_summary_who_balance_banner")
                            ) {
                                Text(
                                    text = energyBalance.guidanceText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Activity & Step Burn Breakdown Card
            item {
                CalorieFitCard {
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
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(semantic.brandSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = semantic.brandAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Activity & Burn Breakdown",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "${stepBurn.pace.label} pace · ${stepBurn.pace.met} MET",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${formatCalories(stepBurn.steps)} steps",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "/ ${formatCalories(profile.dailyStepGoal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CircularStepsRing(
                                steps = stepBurn.steps,
                                goal = profile.dailyStepGoal,
                                ringSize = 52.dp,
                                strokeWidth = 6.dp,
                                compact = true,
                                modifier = Modifier.testTag("daily_summary_steps_circle")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Active Burn",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${formatCalories(stepBurn.netActiveCalories)} kcal",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column {
                            Text(
                                text = "Gross Burn",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${formatCalories(stepBurn.grossCalories)} kcal",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Distance",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatStepDistance(stepBurn, profile.unitSystem),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Macros & Meal Intake Breakdown Card
            item {
                CalorieFitCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nutrition Breakdown",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        TextButton(onClick = { onOpenDiaryForDate(selectedDateIso) }) {
                            Text("View Meals")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroProgressBarRow(
                            label = "Protein",
                            consumedGrams = totals.proteinGrams,
                            targetGrams = macroTargets.proteinGrams,
                            color = semantic.proteinAccent
                        )
                        MacroProgressBarRow(
                            label = "Carbs",
                            consumedGrams = totals.carbsGrams,
                            targetGrams = macroTargets.carbsGrams,
                            color = semantic.carbsAccent
                        )
                        MacroProgressBarRow(
                            label = "Fat",
                            consumedGrams = totals.fatGrams,
                            targetGrams = macroTargets.fatGrams,
                            color = semantic.fatAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MealType.entries.forEach { meal ->
                            val mealCals = entriesByMeal[meal].orEmpty().sumOf { it.calories }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = meal.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatCalories(mealCals)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // WHO Daily Guidelines Alignment Card
            item {
                val dailyWho = remember(totals, profile.currentWeightKg) {
                    WhoGuidelinesAnalyzer.assessDailyIntake(
                        totals = totals,
                        weightKg = profile.currentWeightKg
                    )
                }
                val weeklyWhoActivity = remember(
                    stepsHistory,
                    profile.currentWeightKg,
                    profile.heightCm,
                    profile.sex,
                    profile.walkingPace,
                    selectedDateIso
                ) {
                    WhoGuidelinesAnalyzer.assessWeeklyActivity(
                        stepsHistory = stepsHistory,
                        weightKg = profile.currentWeightKg,
                        heightCm = profile.heightCm,
                        sex = profile.sex,
                        pace = profile.walkingPace,
                        referenceDateIso = selectedDateIso
                    )
                }
                CalorieFitCard(
                    modifier = Modifier.testTag("daily_summary_who_card")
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
                            text = "WHO Daily Guidelines",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    WhoGuidelineStatusRow(
                        label = "Total Fat (<= 30% energy)",
                        valueText = if (dailyWho.hasLoggedMeals) {
                            "${String.format(Locale.US, "%.0f", dailyWho.fatPercentOfEnergy)}% of kcal"
                        } else {
                            "No meals logged"
                        },
                        compliant = dailyWho.meetsFatCap
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    WhoGuidelineStatusRow(
                        label = "Protein (>= 0.83 g/kg · ${dailyWho.proteinMinimumGrams} g)",
                        valueText = "${totals.proteinGrams.roundToInt()} g logged",
                        compliant = dailyWho.meetsProteinMinimum
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    WhoGuidelineStatusRow(
                        label = "7-Day Moderate Activity (>= 150 min)",
                        valueText = "${weeklyWhoActivity.moderateIntensityMinutes} / 150 min",
                        compliant = weeklyWhoActivity.status != WhoGuidelinesAnalyzer.WhoActivityStatus.BELOW_TARGET
                    )
                }
            }

            // Recent Net Balance History
            if (recentNetHistory.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Net Calorie Balance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(recentNetHistory, key = { it.dateIso }) { row ->
                    val over = targetCalories > 0 && row.net > targetCalories
                    CalorieFitCard(
                        onClick = { onSelectDate(row.dateIso) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = DateUtils.formatDiaryHeader(row.dateIso),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = "${formatCalories(row.consumed)} in − ${formatCalories(row.burned)} burn (${formatCalories(row.steps)} steps)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${formatCalories(row.net)} kcal",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (over) semantic.errorAccent else MaterialTheme.colorScheme.primary
                                )
                                if (targetCalories > 0) {
                                    Text(
                                        text = if (over) "Over target" else "On track",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (over) semantic.errorAccent else semantic.brandAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryEquationColumn(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String,
    subValue: String? = null,
    valueColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
        if (subValue != null) {
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMegajoules(mj: Double): String =
    String.format(Locale.US, "%.2f MJ", mj)

@Composable
private fun WhoGuidelineStatusRow(
    label: String,
    valueText: String,
    compliant: Boolean
) {
    val semantic = CalorieFitTheme.colors
    val statusColor = if (compliant) semantic.brandAccent else semantic.warningAccent
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (compliant) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = statusColor
        )
    }
}
