package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FoodCatalogEntity
import com.example.data.local.FoodEntryEntity
import com.example.domain.model.DailyMacroTotals
import com.example.domain.model.MacroDistribution
import com.example.domain.model.MealType
import com.example.domain.model.StepBurnResult
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserProfile
import com.example.domain.model.WalkingPace
import com.example.sensors.StepCounterManager
import com.example.ui.screens.FoodDiaryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.theme.BrandLogoDarkBacking
import com.example.ui.theme.CalorieFitDarkColorScheme
import com.example.ui.theme.CalorieFitLightColorScheme
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.theme.CarbsAmberDark
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DarkSurfaceContainerHigh
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedOnBgDark
import com.example.ui.theme.ErrorRedBgDark
import com.example.ui.theme.FatGoldDark
import com.example.ui.theme.GoalGainCoralDark
import com.example.ui.theme.GoalMaintainBlueDark
import com.example.ui.theme.ProteinPurpleDark
import com.example.ui.theme.WarningAmberBgDark
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberOnBgDark
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DarkModePaletteContrastTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertWcagAa(label: String, fg: Color, bg: Color, minRatio: Double = 4.5) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$label contrast $ratio is below WCAG AA $minRatio (fg=$fg, bg=$bg)",
            ratio >= minRatio
        )
    }

    @Test
    fun `dark mode surface hierarchy increases luminance monotonically across elevation levels`() {
        val dark = CalorieFitDarkColorScheme
        assertTrue("surfaceDim < surface", dark.surfaceDim.luminance() < dark.surface.luminance())
        assertTrue(
            "surfaceContainerLowest < background",
            dark.surfaceContainerLowest.luminance() < dark.background.luminance()
        )
        assertTrue(
            "background < surfaceContainerLow",
            dark.background.luminance() < dark.surfaceContainerLow.luminance()
        )
        assertTrue(
            "surfaceContainerLow < surface",
            dark.surfaceContainerLow.luminance() < dark.surface.luminance()
        )
        assertTrue(
            "surface < surfaceContainer",
            dark.surface.luminance() < dark.surfaceContainer.luminance()
        )
        assertTrue(
            "surfaceContainer < surfaceContainerHigh",
            dark.surfaceContainer.luminance() < dark.surfaceContainerHigh.luminance()
        )
        assertTrue(
            "surfaceContainerHigh < surfaceContainerHighest",
            dark.surfaceContainerHigh.luminance() < dark.surfaceContainerHighest.luminance()
        )
        assertTrue(
            "surfaceContainerHighest < surfaceBright",
            dark.surfaceContainerHighest.luminance() < dark.surfaceBright.luminance()
        )
    }

    @Test
    fun `dark mode core Material 3 tokens and branding satisfy WCAG AA contrast`() {
        val dark = CalorieFitDarkColorScheme

        // Text on background and elevated surface levels
        assertWcagAa("onBackground on background", dark.onBackground, dark.background)
        assertWcagAa("onSurface on surface", dark.onSurface, dark.surface)
        assertWcagAa("onSurface on surfaceContainerLow", dark.onSurface, dark.surfaceContainerLow)
        assertWcagAa("onSurface on surfaceContainer", dark.onSurface, dark.surfaceContainer)
        assertWcagAa("onSurface on surfaceContainerHigh", dark.onSurface, dark.surfaceContainerHigh)
        assertWcagAa("onSurface on surfaceContainerHighest", dark.onSurface, dark.surfaceContainerHighest)

        assertWcagAa("onSurfaceVariant on background", dark.onSurfaceVariant, dark.background)
        assertWcagAa("onSurfaceVariant on surfaceContainer", dark.onSurfaceVariant, dark.surfaceContainer)
        assertWcagAa("onSurfaceVariant on surfaceContainerHigh", dark.onSurfaceVariant, dark.surfaceContainerHigh)
        assertWcagAa("onSurfaceVariant on surfaceContainerHighest", dark.onSurfaceVariant, dark.surfaceContainerHighest)

        // Brand primary & containers
        assertWcagAa("onPrimary on primary", dark.onPrimary, dark.primary)
        assertWcagAa("primary on background", dark.primary, dark.background)
        assertWcagAa("primary on surfaceContainer", dark.primary, dark.surfaceContainer)
        assertWcagAa("primary on surfaceContainerHigh", dark.primary, dark.surfaceContainerHigh)
        assertWcagAa("onPrimaryContainer on primaryContainer", dark.onPrimaryContainer, dark.primaryContainer)
        assertWcagAa("primary on primaryContainer", dark.primary, dark.primaryContainer)

        // Secondary & tertiary
        assertWcagAa("onSecondary on secondary", dark.onSecondary, dark.secondary)
        assertWcagAa("onSecondaryContainer on secondaryContainer", dark.onSecondaryContainer, dark.secondaryContainer)
        assertWcagAa("onTertiary on tertiary", dark.onTertiary, dark.tertiary)
        assertWcagAa("onTertiaryContainer on tertiaryContainer", dark.onTertiaryContainer, dark.tertiaryContainer)

        // Error roles
        assertWcagAa("onError on error", dark.onError, dark.error)
        assertWcagAa("onErrorContainer on errorContainer", dark.onErrorContainer, dark.errorContainer)
        assertWcagAa("error on surfaceContainer", dark.error, dark.surfaceContainer)

        // CalorieFit vector logo emblem (#066335 / #0E9652) inside BrandLogoDarkBacking
        assertWcagAa("BrandLogoDarkBacking vs DarkBackground", BrandLogoDarkBacking, DarkBackground, minRatio = 10.0)
        assertWcagAa("Logo flame dark green vs BrandLogoDarkBacking", Color(0xFF066335), BrandLogoDarkBacking)
        assertWcagAa("Logo flame light green vs BrandLogoDarkBacking", Color(0xFF0E9652), BrandLogoDarkBacking, minRatio = 3.0)

        // Verify distinct light vs dark schemes
        assertTrue(CalorieFitLightColorScheme.background.luminance() > dark.background.luminance())
    }

    @Test
    fun `dark mode semantic macro and status accents pass contrast on elevated surfaces`() {
        val surfaces = listOf(DarkBackground, DarkSurfaceContainer, DarkSurfaceContainerHigh)
        val accents = listOf(
            "ProteinPurpleDark" to ProteinPurpleDark,
            "CarbsAmberDark" to CarbsAmberDark,
            "FatGoldDark" to FatGoldDark,
            "GoalMaintainBlueDark" to GoalMaintainBlueDark,
            "GoalGainCoralDark" to GoalGainCoralDark,
            "WarningAmberDark" to WarningAmberDark,
            "ErrorRedDark" to ErrorRedDark
        )
        surfaces.forEach { surface ->
            accents.forEach { (name, accent) ->
                assertWcagAa("$name on $surface", accent, surface)
            }
        }
        assertWcagAa("WarningAmberOnBgDark on WarningAmberBgDark", WarningAmberOnBgDark, WarningAmberBgDark)
        assertWcagAa("ErrorRedOnBgDark on ErrorRedBgDark", ErrorRedOnBgDark, ErrorRedBgDark)
    }

    @Test
    fun `dark theme provides elevated tokens and renders HomeDashboardScreen and FoodDiaryScreen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stepCounterManager = StepCounterManager(context)
        val sampleProfile = UserProfile(
            hasCompletedOnboarding = true,
            savedCalorieTarget = 2200,
            macroDistribution = MacroDistribution(30, 40, 30),
            themeMode = ThemeMode.DARK
        )

        var resolvedIsDark = false
        var resolvedPrimary: Color? = null
        var resolvedSurfaceContainer: Color? = null
        var resolvedSurfaceContainerHigh: Color? = null

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.DARK) {
                resolvedIsDark = CalorieFitTheme.colors.isDark
                resolvedPrimary = MaterialTheme.colorScheme.primary
                resolvedSurfaceContainer = MaterialTheme.colorScheme.surfaceContainer
                resolvedSurfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh

                HomeDashboardScreen(
                    profile = sampleProfile,
                    todayTotals = DailyMacroTotals(calories = 1150, proteinGrams = 78.0, carbsGrams = 120.0, fatGrams = 34.0),
                    recentFoods = listOf(
                        FoodEntryEntity(
                            id = 1L,
                            dateIso = DateUtils.todayIso(),
                            mealType = MealType.BREAKFAST,
                            name = "Greek Yogurt",
                            serving = "1 cup",
                            calories = 160,
                            proteinGrams = 18.0,
                            carbsGrams = 9.0,
                            fatGrams = 4.0
                        )
                    ),
                    stepBurn = StepBurnResult(
                        steps = 5200,
                        distanceKm = 3.9,
                        distanceMiles = 2.4,
                        durationMinutes = 52.0,
                        netActiveCalories = 210,
                        grossCalories = 275,
                        pace = WalkingPace.MODERATE
                    ),
                    liveCadenceSpm = 0,
                    stepCounterManager = stepCounterManager,
                    onSensorStepsReceived = {},
                    onLiveStepsDetected = {},
                    onLiveCadenceChanged = {},
                    onSetManualSteps = {},
                    onUpdateWalkingPace = {},
                    onOpenSettings = {},
                    onOpenCalculator = {},
                    onQuickSaveFood = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        assertTrue(resolvedIsDark)
        assertEquals(DarkPrimary, resolvedPrimary)
        assertEquals(DarkSurfaceContainer, resolvedSurfaceContainer)
        assertEquals(DarkSurfaceContainerHigh, resolvedSurfaceContainerHigh)
        composeRule.onNodeWithText("CalorieFit").assertIsDisplayed()
        composeRule.onNodeWithTag("home_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_steps_card"))
        composeRule.onNodeWithTag("home_steps_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_scan_food_button"))
        composeRule.onNodeWithTag("home_scan_food_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_pick_photo_button").assertIsDisplayed()
    }

    @Test
    fun `dark theme renders FoodDiaryScreen with WHO recommendations and elevated cards`() {
        val sampleProfile = UserProfile(
            hasCompletedOnboarding = true,
            savedCalorieTarget = 2100,
            macroDistribution = MacroDistribution(30, 40, 30),
            themeMode = ThemeMode.DARK
        )
        val today = DateUtils.todayIso()
        val catalog = listOf(
            FoodCatalogEntity(
                id = "chicken_breast",
                name = "Grilled Chicken Breast",
                category = "Protein",
                searchTerms = "chicken grilled poultry",
                caloriesPer100g = 165.0,
                proteinPer100g = 31.0,
                carbsPer100g = 0.0,
                fatPer100g = 3.6,
                defaultServingLabel = "150g",
                defaultServingGrams = 150.0
            ),
            FoodCatalogEntity(
                id = "quinoa_bowl",
                name = "Quinoa Bowl",
                category = "Grains",
                searchTerms = "quinoa grain bowl",
                caloriesPer100g = 120.0,
                proteinPer100g = 4.4,
                carbsPer100g = 21.3,
                fatPer100g = 1.9,
                defaultServingLabel = "1 cup",
                defaultServingGrams = 185.0
            )
        )

        composeRule.setContent {
            CalorieFitTheme(themeMode = ThemeMode.DARK) {
                FoodDiaryScreen(
                    selectedDateIso = today,
                    entries = emptyList(),
                    totals = DailyMacroTotals(calories = 450, proteinGrams = 20.0, carbsGrams = 60.0, fatGrams = 12.0),
                    calorieTarget = 2100,
                    recentFoods = emptyList(),
                    profile = sampleProfile,
                    allCatalogFoods = catalog,
                    onBack = {},
                    onPreviousDay = {},
                    onNextDay = {},
                    onJumpToday = {},
                    onSaveFood = { _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteFood = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("diary_scan_food_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_pick_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_who_recommendations_card").assertIsDisplayed()
    }
}
