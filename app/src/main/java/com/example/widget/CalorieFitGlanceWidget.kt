package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.material3.ColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.ui.components.formatCalories
import com.example.ui.navigation.Routes
import com.example.ui.theme.CalorieFitDarkColorScheme
import com.example.ui.theme.CalorieFitLightColorScheme

class CalorieFitGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = CalorieFitWidgetSnapshotLoader.loadCurrent(context)
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val calorieRingColor = when {
            snapshot.isOverCalorieTarget && isNight -> android.graphics.Color.parseColor("#F87171")
            snapshot.isOverCalorieTarget -> android.graphics.Color.parseColor("#DC2626")
            isNight -> android.graphics.Color.parseColor("#34D387")
            else -> android.graphics.Color.parseColor("#087D43")
        }
        val calorieCenterLabel = if (snapshot.calorieTarget > 0) {
            WidgetRingBitmapRenderer.formatPercentLabel(snapshot.calorieProgressFraction)
        } else {
            "--"
        }
        val ringTrackColor = if (isNight) {
            android.graphics.Color.argb(95, 169, 192, 179)
        } else {
            android.graphics.Color.argb(56, 120, 130, 140)
        }
        val calorieRingBitmap = WidgetRingBitmapRenderer.renderRingBitmap(
            progressFraction = snapshot.calorieProgressFraction,
            centerLabel = calorieCenterLabel,
            progressColorInt = calorieRingColor,
            trackColorInt = ringTrackColor
        )

        val stepRingColor = if (isNight) {
            android.graphics.Color.parseColor("#6EE7B7")
        } else {
            android.graphics.Color.parseColor("#16A35B")
        }
        val stepCenterLabel = WidgetRingBitmapRenderer.formatPercentLabel(snapshot.stepProgressFraction)
        val stepsRingBitmap = WidgetRingBitmapRenderer.renderRingBitmap(
            progressFraction = snapshot.stepProgressFraction,
            centerLabel = stepCenterLabel,
            progressColorInt = stepRingColor,
            trackColorInt = ringTrackColor
        )

        provideContent {
            // Observe revision so push updates always recompose cleanly
            @Suppress("UNUSED_VARIABLE")
            val revision = currentState<Preferences>()[KEY_REVISION] ?: 0
            val size = LocalSize.current

            GlanceTheme(
                colors = ColorProviders(
                    light = CalorieFitLightColorScheme,
                    dark = CalorieFitDarkColorScheme
                )
            ) {
                CalorieFitWidgetContent(
                    context = context,
                    snapshot = snapshot,
                    calorieRingBitmap = calorieRingBitmap,
                    stepsRingBitmap = stepsRingBitmap,
                    widgetSize = size
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "CalorieFit: Tap to open daily summary")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_REVISION = intPreferencesKey("widget_revision")

        private val COMPACT_SIZE = DpSize(130.dp, 110.dp)
        private val MEDIUM_SIZE = DpSize(240.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(240.dp, 190.dp)

        private val RESPONSIVE_BUCKETS = setOf(
            COMPACT_SIZE,
            MEDIUM_SIZE,
            EXPANDED_SIZE
        )
    }
}

@Composable
private fun CalorieFitWidgetContent(
    context: Context,
    snapshot: CalorieFitWidgetSnapshot,
    calorieRingBitmap: Bitmap,
    stepsRingBitmap: Bitmap,
    widgetSize: DpSize
) {
    val isCompact = widgetSize.width < 200.dp
    val isExpanded = widgetSize.height >= 175.dp

    val openHomeIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(CalorieFitWidgetConstants.EXTRA_INITIAL_ROUTE, Routes.HOME)
    }
    val openDiaryIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(CalorieFitWidgetConstants.EXTRA_INITIAL_ROUTE, Routes.DIARY)
    }
    val openSummaryIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(CalorieFitWidgetConstants.EXTRA_INITIAL_ROUTE, Routes.DAILY_SUMMARY)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(actionStartActivity(openHomeIntent))
            .padding(if (isCompact) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCompact) {
            CompactWidgetBody(
                snapshot = snapshot,
                calorieRingBitmap = calorieRingBitmap,
                stepsRingBitmap = stepsRingBitmap,
                openDiaryIntent = openDiaryIntent,
                openHomeIntent = openHomeIntent
            )
        } else {
            // Header row
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CalorieFit",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(12.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .clickable(actionStartActivity(openSummaryIntent))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Net ${formatCalories(snapshot.netCalories)} kcal",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(12.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .clickable(actionRunCallback<RefreshCalorieFitWidgetAction>())
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Sync",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Side-by-side Calories + Steps cards
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetMetricCard(
                    title = "Calories",
                    primaryValue = formatCalories(snapshot.consumedCalories),
                    targetText = if (snapshot.calorieTarget > 0) {
                        "/ ${formatCalories(snapshot.calorieTarget)} kcal"
                    } else {
                        "kcal logged"
                    },
                    subtitle = when {
                        snapshot.calorieTarget <= 0 -> "Tap to set goal"
                        snapshot.isOverCalorieTarget -> "${formatCalories(snapshot.remainingCalories)} over"
                        else -> "${formatCalories(snapshot.remainingCalories)} left"
                    },
                    ringBitmap = calorieRingBitmap,
                    ringDescription = "Calorie progress ring",
                    isAlert = snapshot.isOverCalorieTarget,
                    onClickIntent = openDiaryIntent,
                    modifier = GlanceModifier.defaultWeight().fillMaxSize()
                )

                Spacer(modifier = GlanceModifier.width(8.dp))

                WidgetMetricCard(
                    title = "Steps",
                    primaryValue = formatCalories(snapshot.steps),
                    targetText = "/ ${formatCalories(snapshot.stepGoal)}",
                    subtitle = "${formatCalories(snapshot.activeBurnCalories)} kcal burn",
                    ringBitmap = stepsRingBitmap,
                    ringDescription = "Daily step progress ring",
                    isAlert = false,
                    onClickIntent = openHomeIntent,
                    modifier = GlanceModifier.defaultWeight().fillMaxSize()
                )
            }

            if (isExpanded) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(14.dp)
                            .background(GlanceTheme.colors.primary)
                            .clickable(actionStartActivity(openDiaryIntent))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ Log Meal",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(14.dp)
                            .background(GlanceTheme.colors.surfaceVariant)
                            .clickable(actionStartActivity(openSummaryIntent))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "WHO Summary",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWidgetBody(
    snapshot: CalorieFitWidgetSnapshot,
    calorieRingBitmap: Bitmap,
    stepsRingBitmap: Bitmap,
    openDiaryIntent: Intent,
    openHomeIntent: Intent
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(14.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(actionStartActivity(openDiaryIntent))
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    provider = ImageProvider(calorieRingBitmap),
                    contentDescription = "Calorie progress",
                    modifier = GlanceModifier.size(42.dp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = formatCalories(snapshot.consumedCalories),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "kcal",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(6.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(14.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(actionStartActivity(openHomeIntent))
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    provider = ImageProvider(stepsRingBitmap),
                    contentDescription = "Steps progress",
                    modifier = GlanceModifier.size(42.dp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = formatCalories(snapshot.steps),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "steps",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun WidgetMetricCard(
    title: String,
    primaryValue: String,
    targetText: String,
    subtitle: String,
    ringBitmap: Bitmap,
    ringDescription: String,
    isAlert: Boolean,
    onClickIntent: Intent,
    modifier: ModifierPlaceholder = GlanceModifier
) {
    Row(
        modifier = modifier
            .cornerRadius(16.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .clickable(actionStartActivity(onClickIntent))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(ringBitmap),
            contentDescription = ringDescription,
            modifier = GlanceModifier.size(52.dp)
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = primaryValue,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = targetText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    color = if (isAlert) GlanceTheme.colors.error else GlanceTheme.colors.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

private typealias ModifierPlaceholder = GlanceModifier
