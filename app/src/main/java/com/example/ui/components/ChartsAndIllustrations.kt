package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.example.R
import com.example.domain.model.MacroTargets
import com.example.ui.theme.CalorieFitTheme
import com.example.util.DateUtils
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CircularCalorieRing(
    consumed: Int,
    target: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 196.dp
) {
    val semantic = CalorieFitTheme.colors
    val rawRatio = if (target > 0) consumed.toFloat() / target.toFloat() else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = (rawRatio.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "calorie_ring_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val isOver = target > 0 && consumed > target
    val primaryColor = if (isOver) semantic.errorAccent else semantic.brandAccent
    val secondaryColor = if (isOver) semantic.carbsAccent else semantic.brandAccentBright

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (animatedSweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(primaryColor, secondaryColor, primaryColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formatCalories(consumed),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (target > 0) "of ${formatCalories(target)} kcal" else "Set a calorie goal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CircularStepsRing(
    steps: Int,
    goal: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 156.dp,
    strokeWidth: Dp = 15.dp,
    compact: Boolean = false,
    countTestTag: String? = null
) {
    val safeGoal = goal.coerceAtLeast(1)
    val rawRatio = (steps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val goalReached = steps >= safeGoal
    val animatedSweep by animateFloatAsState(
        targetValue = rawRatio * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "steps_ring_sweep"
    )
    val semantic = CalorieFitTheme.colors
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val primaryColor = if (goalReached) semantic.brandAccent else MaterialTheme.colorScheme.primary
    val secondaryColor = semantic.brandAccentBright
    val pct = (rawRatio * 100f).roundToInt()

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedSweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(primaryColor, secondaryColor, primaryColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (compact) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = primaryColor
                )
                Text(
                    text = "goal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryColor
                )
                Text(
                    text = formatCalories(steps),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = if (countTestTag != null) Modifier.testTag(countTestTag) else Modifier
                )
                Text(
                    text = "of ${formatCalories(goal)} steps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MacroDonutChart(
    macroTargets: MacroTargets,
    modifier: Modifier = Modifier,
    chartSize: Dp = 92.dp
) {
    val semantic = CalorieFitTheme.colors
    val proteinColor = semantic.proteinAccent
    val carbsColor = semantic.carbsAccent
    val fatColor = semantic.fatAccent
    val totalPct = max(
        1,
        macroTargets.proteinPercent + macroTargets.carbsPercent + macroTargets.fatPercent
    ).toFloat()
    val pSweep = (macroTargets.proteinPercent / totalPct) * 360f
    val cSweep = (macroTargets.carbsPercent / totalPct) * 360f
    val fSweep = (macroTargets.fatPercent / totalPct) * 360f

    Canvas(modifier = modifier.size(chartSize)) {
        val strokeWidth = 15.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val gap = 4f

        var currentAngle = -90f
        if (pSweep > 0f) {
            drawArc(
                color = proteinColor,
                startAngle = currentAngle,
                sweepAngle = max(0f, pSweep - gap),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            currentAngle += pSweep
        }
        if (cSweep > 0f) {
            drawArc(
                color = carbsColor,
                startAngle = currentAngle,
                sweepAngle = max(0f, cSweep - gap),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            currentAngle += cSweep
        }
        if (fSweep > 0f) {
            drawArc(
                color = fatColor,
                startAngle = currentAngle,
                sweepAngle = max(0f, fSweep - gap),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
        }
    }
}

data class ChartPoint(
    val dateIso: String,
    val value: Float
)

@Composable
fun WeightLineChart(
    points: List<ChartPoint>,
    targetValue: Float?,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    val semantic = CalorieFitTheme.colors
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val lineColor = semantic.brandAccent
    val targetLineColor = semantic.brandAccentBright
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log at least one weight entry to view your trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val allValues = buildList {
        points.forEach { add(it.value) }
        if (targetValue != null) add(targetValue)
    }
    val rawMin = allValues.minOrNull() ?: 0f
    val rawMax = allValues.maxOrNull() ?: 100f
    val paddingRange = max(2f, (rawMax - rawMin) * 0.25f)
    val minVal = (rawMin - paddingRange)
    val maxVal = (rawMax + paddingRange)
    val valueSpan = max(1f, maxVal - minVal)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val leftPad = 40.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 28.dp.toPx()

        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad

        val textPaint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.dp.toPx()
            isAntiAlias = true
        }

        // Draw 4 horizontal gridlines & Y labels
        for (i in 0..3) {
            val frac = i / 3f
            val y = topPad + plotH * (1f - frac)
            drawLine(
                color = gridColor.copy(alpha = 0.7f),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
            val tickVal = minVal + valueSpan * frac
            drawContext.canvas.nativeCanvas.drawText(
                "${tickVal.roundToInt()}",
                4.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint
            )
        }

        // Optional Target dashed line
        if (targetValue != null) {
            val targetY = topPad + plotH * (1f - ((targetValue - minVal) / valueSpan))
            drawLine(
                color = targetLineColor.copy(alpha = 0.7f),
                start = Offset(leftPad, targetY),
                end = Offset(leftPad + plotW, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        }

        val coords = points.mapIndexed { index, pt ->
            val x = if (points.size == 1) {
                leftPad + plotW / 2f
            } else {
                leftPad + (index.toFloat() / (points.size - 1).toFloat()) * plotW
            }
            val y = topPad + plotH * (1f - ((pt.value - minVal) / valueSpan))
            Offset(x, y)
        }

        if (coords.size > 1) {
            val areaPath = Path().apply {
                moveTo(coords.first().x, topPad + plotH)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, topPad + plotH)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = topPad,
                    endY = topPad + plotH
                )
            )

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    lineTo(coords[i].x, coords[i].y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        coords.forEach { pt ->
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = surfaceColor, radius = 2.dp.toPx(), center = pt)
        }

        // Draw up to 4 evenly spaced date labels along X axis
        val labelIndices = when {
            points.size <= 4 -> points.indices.toList()
            else -> listOf(0, points.size / 3, (points.size * 2) / 3, points.lastIndex).distinct()
        }
        labelIndices.forEach { idx ->
            val label = DateUtils.formatShortAxisDate(points[idx].dateIso)
            val x = coords[idx].x
            val textWidth = textPaint.measureText(label)
            val clampedX = min(
                size.width - textWidth - 4.dp.toPx(),
                max(leftPad, x - textWidth / 2f)
            )
            drawContext.canvas.nativeCanvas.drawText(
                label,
                clampedX,
                size.height - 4.dp.toPx(),
                textPaint
            )
        }
    }
}

@Composable
fun CalorieHistoryBarChart(
    points: List<ChartPoint>,
    targetCalories: Int,
    modifier: Modifier = Modifier
) {
    val semantic = CalorieFitTheme.colors
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val targetLineColor = semantic.brandAccentBright
    val normalBarColor = semantic.brandAccent
    val overBarColor = semantic.carbsAccent

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log meals in your Food Diary to view daily calorie trends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxVal = max(
        targetCalories.toFloat() * 1.15f,
        (points.maxOfOrNull { it.value } ?: 2000f) * 1.15f
    ).coerceAtLeast(1000f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val leftPad = 42.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 28.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad

        val textPaint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.dp.toPx()
            isAntiAlias = true
        }

        for (i in 0..3) {
            val frac = i / 3f
            val y = topPad + plotH * (1f - frac)
            drawLine(
                color = gridColor.copy(alpha = 0.7f),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
            val tickVal = (maxVal * frac).roundToInt()
            drawContext.canvas.nativeCanvas.drawText(
                "$tickVal",
                2.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint
            )
        }

        if (targetCalories > 0) {
            val targetY = topPad + plotH * (1f - (targetCalories.toFloat() / maxVal))
            drawLine(
                color = targetLineColor,
                start = Offset(leftPad, targetY),
                end = Offset(leftPad + plotW, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        }

        val slotW = plotW / points.size.toFloat()
        val barW = min(22.dp.toPx(), slotW * 0.6f)
        points.forEachIndexed { idx, pt ->
            val barH = (pt.value / maxVal) * plotH
            val x = leftPad + idx * slotW + (slotW - barW) / 2f
            val y = topPad + plotH - barH
            val barColor = if (targetCalories > 0 && pt.value > targetCalories) overBarColor else normalBarColor
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        val labelIndices = when {
            points.size <= 4 -> points.indices.toList()
            else -> listOf(0, points.size / 2, points.lastIndex).distinct()
        }
        labelIndices.forEach { idx ->
            val label = DateUtils.formatShortAxisDate(points[idx].dateIso)
            val centerX = leftPad + idx * slotW + slotW / 2f
            val tw = textPaint.measureText(label)
            drawContext.canvas.nativeCanvas.drawText(
                label,
                min(size.width - tw - 4.dp.toPx(), max(leftPad, centerX - tw / 2f)),
                size.height - 4.dp.toPx(),
                textPaint
            )
        }
    }
}

@Composable
fun StepsHistoryBarChart(
    points: List<ChartPoint>,
    stepGoal: Int,
    modifier: Modifier = Modifier
) {
    val semantic = CalorieFitTheme.colors
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val goalLineColor = semantic.brandAccentBright
    val goalMetBarColor = semantic.brandAccent
    val activeBarColor = semantic.brandAccentBright

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Walk or log steps on Home to view daily step trends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxVal = max(
        stepGoal.toFloat() * 1.15f,
        (points.maxOfOrNull { it.value } ?: 10000f) * 1.15f
    ).coerceAtLeast(2000f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val leftPad = 46.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 28.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad

        val textPaint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.dp.toPx()
            isAntiAlias = true
        }

        for (i in 0..3) {
            val frac = i / 3f
            val y = topPad + plotH * (1f - frac)
            drawLine(
                color = gridColor.copy(alpha = 0.7f),
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
            val tickVal = (maxVal * frac).roundToInt()
            val tickLabel = if (tickVal >= 1000) "${(tickVal / 1000f).let { String.format(java.util.Locale.US, "%.1fk", it) }}" else "$tickVal"
            drawContext.canvas.nativeCanvas.drawText(
                tickLabel,
                2.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint
            )
        }

        if (stepGoal > 0) {
            val targetY = topPad + plotH * (1f - (stepGoal.toFloat() / maxVal))
            drawLine(
                color = goalLineColor,
                start = Offset(leftPad, targetY),
                end = Offset(leftPad + plotW, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        }

        val slotW = plotW / points.size.toFloat()
        val barW = min(22.dp.toPx(), slotW * 0.6f)
        points.forEachIndexed { idx, pt ->
            val barH = (pt.value / maxVal) * plotH
            val x = leftPad + idx * slotW + (slotW - barW) / 2f
            val y = topPad + plotH - barH
            val barColor = if (stepGoal > 0 && pt.value >= stepGoal) goalMetBarColor else activeBarColor
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        val labelIndices = when {
            points.size <= 4 -> points.indices.toList()
            else -> listOf(0, points.size / 2, points.lastIndex).distinct()
        }
        labelIndices.forEach { idx ->
            val label = DateUtils.formatShortAxisDate(points[idx].dateIso)
            val centerX = leftPad + idx * slotW + slotW / 2f
            val tw = textPaint.measureText(label)
            drawContext.canvas.nativeCanvas.drawText(
                label,
                min(size.width - tw - 4.dp.toPx(), max(leftPad, centerX - tw / 2f)),
                size.height - 4.dp.toPx(),
                textPaint
            )
        }
    }
}

@Composable
fun OnboardingHeroIllustration(
    page: Int,
    modifier: Modifier = Modifier,
    heroSize: Dp = 236.dp
) {
    val (drawableRes, description) = when (page) {
        0 -> R.drawable.img_onboarding_calories to "Healthy nutrition bowl, fitness dumbbell, and calorie energy illustration"
        1 -> R.drawable.img_onboarding_diary to "Food diary plate, macro nutrition rings, and voice logging microphone illustration"
        else -> R.drawable.img_onboarding_progress to "Upward progress trend chart, step tracking sneaker, and wellness scale illustration"
    }

    Surface(
        modifier = modifier
            .size(heroSize)
            .testTag("onboarding_hero_image_$page"),
        shape = RoundedCornerShape(36.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 0.dp
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
