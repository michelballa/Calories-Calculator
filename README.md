# CalorieFit

Offline-first Android nutrition, step tracking, and energy balance app built with Kotlin, Jetpack Compose, Material Design 3, Room, and DataStore. All data is stored locally on-device with no account required.

## Features

- **Calorie & Macro Calculator**
  - Supports **WHO / FAO / UNU (Schofield)**, **Mifflin-St Jeor**, **Revised Harris-Benedict**, and **Katch-McArdle** BMR equations.
  - Configurable activity multipliers, weight goals (Lose, Maintain, Gain), goal paces, custom macronutrient splits (with a quick **WHO 20/55/25** preset), and adult minimum calorie safeguards.
- **Meals Food Diary & Voice Logging**
  - Dedicated Meals destination organized by Breakfast, Lunch, Dinner, and Snacks with recent foods and macro progress bars.
  - Built-in on-device speech-to-text meal logging to parse spoken meal names, calories, and macros.
- **Live & Background Step Counter**
  - Uses Android `SensorManager` (`TYPE_STEP_COUNTER`, with `TYPE_STEP_DETECTOR` and accelerometer fallbacks) inside a `health` Foreground Service so steps continue counting when the app is minimized.
  - Calculates walking distance and active calorie expenditure using ACSM metabolic equations and Adult Compendium MET values across Casual, Moderate, and Brisk paces.
- **Daily Summary (WHO Energy Balance)**
  - Dedicated navigation destination comparing net calories (`Intake − Active Burn`) against your daily target in both **kilocalories (kcal)** and **megajoules (MJ)**.
  - Evaluates energy equilibrium, moderate deficit, surplus, or below-safe-floor warnings alongside daily WHO fat (`<= 30%` energy), protein (`>= 0.83 g/kg`), and 7-day moderate activity (`150+ min/week`) checks.
- **Progress Tracking & Local CSV Export**
  - Interactive charts for Weight, Calories, and Steps across 7D / 30D / 90D ranges.
  - Displays WHO adult BMI classification, healthy weight range for height, and 7-day moderate-intensity physical activity progress.
  - One-tap export of daily nutrition, step burn, net calories, and weight history to a local CSV file via Android's Storage Access Framework.
- **Settings & Customization**
  - Metric (`kg`, `cm`, `km`) and Imperial (`lb`, `ft/in`, `mi`) units, Light / Dark / System theme modes, daily step goal & walking pace preferences, background step counter toggle, and daily reminders.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (`Navigation Compose`, `Lifecycle Runtime Compose`, Material Symbols / Extended Icons)
- **Persistence:** Room (SQLite via KSP) + Jetpack Preferences DataStore
- **Concurrency:** Kotlin Coroutines & `StateFlow` / `Flow`
- **Sensors & Background Execution:** Android `SensorManager` (`TYPE_STEP_COUNTER`), `ForegroundService` (`foregroundServiceType="health"`)
- **Testing:** JUnit 4 + Robolectric + Compose UI Test
- **Target SDK:** `minSdk 24` / `compileSdk 36` / `targetSdk 36`

## Project Structure

```text
app/src/main/java/com/example/
├── CalorieFitApplication.kt        # Application class & shared StepTrackingCoordinator
├── MainActivity.kt                 # Edge-to-edge activity host & foreground service wiring
├── data/
│   ├── local/                      # Room database, DAOs, entities, DataStore preferences
│   └── repository/                 # CalorieFitRepository single source of truth
├── domain/
│   ├── calculator/                 # CalorieCalculator, StepCalorieCalculator, WhoGuidelinesAnalyzer
│   ├── export/                     # ProgressCsvExporter
│   ├── model/                      # Domain models & enums
│   └── voice/                      # VoiceMealParser
├── notifications/                  # Daily reminder scheduling & receivers
├── sensors/                        # StepCounterManager, StepTrackingCoordinator, StepCounterService
├── ui/
│   ├── components/                 # Reusable M3 cards, charts, step counter, CSV launcher, voice UI
│   ├── navigation/                 # CalorieFitNavGraph & route definitions
│   ├── screens/                    # Onboarding, Calculator, Home, Diary, Progress, Daily Summary, Settings
│   ├── theme/                      # Material 3 Color, Typography, Shapes, Theme
│   └── viewmodel/                  # CalorieFitViewModel
└── util/                           # Date utilities
```

## Building & Testing

Run a debug build or execute the local JVM / Robolectric test suite using Gradle:

```bash
gradle assembleDebug
gradle :app:testDebugUnitTest
```

> **Disclaimer:** Calorie, BMR, TDEE, BMI, step energy expenditure, and WHO guideline comparisons are estimates for informational purposes only and do not constitute medical advice.
