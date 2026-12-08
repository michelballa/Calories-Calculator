package com.example

import android.app.Application
import com.example.ai.ensureFirebaseAppInitialized
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.notifications.ReminderScheduler
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.sensors.StepTrackingCoordinator
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CalorieFitApplication : Application() {

    @Inject
    lateinit var database: CalorieFitDatabase

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var repository: CalorieFitRepository

    @Inject
    lateinit var stepCounterManager: StepCounterManager

    @Inject
    lateinit var stepTrackingCoordinator: StepTrackingCoordinator

    override fun onCreate() {
        super.onCreate()
        ensureFirebaseAppInitialized(this)
        ReminderScheduler.ensureChannel(this)
        StepCounterService.ensureChannel(this)
    }
}
