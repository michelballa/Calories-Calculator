package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.test.core.app.ApplicationProvider
import com.example.sensors.StepCounterService
import com.example.sensors.StepSensorSource
import com.example.ui.viewmodel.CalorieFitViewModel
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSensor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StepBackgroundServiceTest {

    @Test
    fun `coordinator keeps sensor listening on minimize when background service is active`() {
        val app = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        shadowOf(app).grantPermissions(Manifest.permission.ACTIVITY_RECOGNITION)

        val sensorManager = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = ShadowSensor.newInstance(Sensor.TYPE_STEP_COUNTER)
        shadowOf(sensorManager).addSensor(stepSensor)

        val coordinator = app.stepTrackingCoordinator
        coordinator.isActivityForeground = true
        coordinator.setBackgroundServiceActive(true)
        assertTrue(coordinator.ensureSensorListening())
        assertEquals(StepSensorSource.HARDWARE_COUNTER, app.stepCounterManager.activeSource)
        assertTrue(app.stepCounterManager.isListening)

        // Minimizing the app (onPause) must NOT stop sensor listening while background service is active
        coordinator.onActivityPaused()
        assertFalse(coordinator.isActivityForeground)
        assertTrue(app.stepCounterManager.isListening)

        // When background service stops, pausing stops sensor listening
        coordinator.setBackgroundServiceActive(false)
        coordinator.onActivityPaused()
        assertFalse(app.stepCounterManager.isListening)
    }

    @Test
    fun `StepCounterService promotes to foreground and exposes background steps to ViewModel`() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
            shadowOf(app).grantPermissions(Manifest.permission.ACTIVITY_RECOGNITION)

            val sensorManager = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val stepSensor = ShadowSensor.newInstance(Sensor.TYPE_STEP_COUNTER)
            shadowOf(sensorManager).addSensor(stepSensor)

            val viewModel = CalorieFitViewModel(app.repository, app.stepTrackingCoordinator)
            val collectJob = launch {
                launch { viewModel.todaySteps.collect {} }
                launch { viewModel.todayStepBurn.collect {} }
                launch { viewModel.isBackgroundStepServiceActive.collect {} }
            }

            val controller = Robolectric.buildService(
                StepCounterService::class.java,
                Intent(app, StepCounterService::class.java).apply {
                    action = StepCounterService.ACTION_START
                }
            )
            val service = controller.create().startCommand(0, 0).get()

            assertTrue(viewModel.isBackgroundStepServiceActive.value)
            assertEquals(StepSensorSource.HARDWARE_COUNTER, app.stepCounterManager.activeSource)
            assertTrue(app.stepCounterManager.isListening)
            assertTrue(shadowOf(service).isForegroundStopped.not())

            // Simulate TYPE_STEP_COUNTER updates recorded in background -> reflected in ViewModel for Home Dashboard
            val today = DateUtils.todayIso()
            app.repository.recordSensorStepsTotal(today, 1_000L)
            app.repository.recordSensorStepsTotal(today, 2_250L)

            withTimeout(5_000) {
                while (viewModel.todaySteps.value != 1_250 || viewModel.todayStepBurn.value.steps != 1_250) {
                    ShadowLooper.idleMainLooper()
                    delay(25)
                }
            }
            assertEquals(1_250, viewModel.todaySteps.value)
            assertTrue(viewModel.todayStepBurn.value.netActiveCalories > 0)

            // Simulate tapping Pause action on notification
            service.onStartCommand(
                Intent(app, StepCounterService::class.java).apply {
                    action = StepCounterService.ACTION_STOP
                    putExtra(StepCounterService.EXTRA_DISABLE_PREF, true)
                },
                0,
                1
            )

            assertFalse(viewModel.isBackgroundStepServiceActive.value)
            assertFalse(app.stepCounterManager.isListening)
            collectJob.cancel()
            controller.destroy()
        }
    }
}
