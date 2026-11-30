package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.domain.model.UserProfile
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.ui.navigation.CalorieFitNavGraph
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalorieFitViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val app by lazy { application as CalorieFitApplication }

    private val viewModel: CalorieFitViewModel by viewModels {
        CalorieFitViewModel.Factory(app.repository, app.stepTrackingCoordinator)
    }

    private val stepCounterManager: StepCounterManager by lazy { app.stepCounterManager }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.userProfile.collect { profile ->
                    syncStepTrackingState(profile)
                }
            }
        }

        setContent {
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
            CalorieFitTheme(themeMode = userProfile.themeMode) {
                CalorieFitNavGraph(
                    viewModel = viewModel,
                    stepCounterManager = stepCounterManager
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTodayDate()
        app.stepTrackingCoordinator.isActivityForeground = true
        syncStepTrackingState(viewModel.userProfile.value)
    }

    override fun onPause() {
        super.onPause()
        app.stepTrackingCoordinator.onActivityPaused()
    }

    private fun syncStepTrackingState(profile: UserProfile) {
        if (!stepCounterManager.isSensorAvailable) return
        if (profile.backgroundStepTrackingEnabled && stepCounterManager.hasBackgroundServicePermission()) {
            StepCounterService.start(this)
        } else {
            if (app.stepTrackingCoordinator.isBackgroundServiceActive.value) {
                StepCounterService.stop(this)
            }
            if (stepCounterManager.hasActivityPermission()) {
                app.stepTrackingCoordinator.ensureSensorListening()
            }
        }
    }
}
