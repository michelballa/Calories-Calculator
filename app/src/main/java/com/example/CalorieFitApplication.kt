package com.example

import android.app.Application
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.notifications.ReminderScheduler
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.sensors.StepTrackingCoordinator
import com.example.widget.CalorieFitWidgetUpdater

class CalorieFitApplication : Application() {

    val database: CalorieFitDatabase by lazy {
        CalorieFitDatabase.getInstance(this)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }

    val repository: CalorieFitRepository by lazy {
        CalorieFitRepository(
            foodEntryDao = database.foodEntryDao(),
            weightEntryDao = database.weightEntryDao(),
            stepsDao = database.stepsDao(),
            preferencesRepository = preferencesRepository,
            foodCatalogDao = database.foodCatalogDao(),
            onWidgetDataChanged = { CalorieFitWidgetUpdater.scheduleAsyncUpdate(this) }
        )
    }

    val stepCounterManager: StepCounterManager by lazy {
        StepCounterManager(this)
    }

    val stepTrackingCoordinator: StepTrackingCoordinator by lazy {
        StepTrackingCoordinator(repository, stepCounterManager)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        StepCounterService.ensureChannel(this)
    }
}
