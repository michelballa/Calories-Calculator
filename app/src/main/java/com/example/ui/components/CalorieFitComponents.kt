package com.example.ui.components

import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import com.example.R
import com.example.domain.calculator.CalorieCalculator
import com.example.domain.export.CsvExportPayload
import com.example.domain.model.UnitSystem
import com.example.ui.theme.BrandLogoDarkBacking
import com.example.ui.theme.CalorieFitTheme
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalorieFitLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val isDark = CalorieFitTheme.colors.isDark
    if (isDark) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(BrandLogoDarkBacking)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                .padding((size * 0.14f).coerceAtLeast(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_caloriefit_brand),
                contentDescription = "CalorieFit logo",
                modifier = Modifier.size(size * 0.72f)
            )
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_caloriefit_brand),
            contentDescription = "CalorieFit logo",
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun CalorieFitPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingIcon()
        }
    }
}

@Composable
fun CalorieFitOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CalorieFitCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val border = BorderStroke(1.dp, borderColor)
    val elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun StepProgressHeader(
    step: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = step.toFloat() / totalSteps.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "step_progress"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("setup_step_progress_header"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outline,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "$step of $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
    }
}

@Composable
fun MacroProgressBarRow(
    label: String,
    consumedGrams: Double,
    targetGrams: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progressTarget = if (targetGrams > 0) {
        (consumedGrams.toFloat() / targetGrams.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 450),
        label = "macro_bar_$label"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(64.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = "${consumedGrams.roundToInt()} / $targetGrams g",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun formatWeightDisplay(weightKg: Double, unitSystem: UnitSystem): String {
    return if (unitSystem == UnitSystem.METRIC) {
        String.format(Locale.getDefault(), "%.1f kg", weightKg)
    } else {
        String.format(Locale.getDefault(), "%.1f lb", CalorieCalculator.kgToLb(weightKg))
    }
}

fun formatWeightNumber(weightKg: Double, unitSystem: UnitSystem): Double {
    return if (unitSystem == UnitSystem.METRIC) weightKg else CalorieCalculator.kgToLb(weightKg)
}

fun formatCalories(calories: Int): String =
    String.format(Locale.getDefault(), "%,d", calories)

@Composable
fun rememberCsvExportLauncher(
    onBuildCsv: suspend () -> CsvExportPayload,
    onStatusMessage: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = onBuildCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.csvContent.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Could not open output stream.")
                    payload.rowCount
                }
            }
            result.onSuccess { rows ->
                onStatusMessage(
                    if (rows == 0) "Exported CSV header (no entries recorded yet)."
                    else "Exported $rows daily record${if (rows == 1) "" else "s"} to CSV."
                )
            }.onFailure { err ->
                onStatusMessage("CSV export failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    return {
        val suggestedName = "caloriefit_progress_${DateUtils.todayIso()}.csv"
        runCatching {
            launcher.launch(suggestedName)
        }.onFailure {
            // Fallback to app-scoped Documents folder if SAF picker is unavailable
            scope.launch {
                val fallbackResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = onBuildCsv()
                        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
                        val file = File(dir, payload.fileName)
                        file.writeText(payload.csvContent, Charsets.UTF_8)
                        file.name to payload.rowCount
                    }
                }
                fallbackResult.onSuccess { (name, rows) ->
                    onStatusMessage("Saved $name ($rows records) in app Documents.")
                }.onFailure { err ->
                    onStatusMessage("CSV export failed: ${err.message ?: "Unknown error"}")
                }
            }
        }
    }
}
