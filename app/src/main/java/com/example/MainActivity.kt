package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.ai.configureAppCheck
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserProfile
import com.example.sensors.StepCounterManager
import com.example.sensors.StepCounterService
import com.example.sensors.StepTrackingCoordinator
import com.example.ui.navigation.CalorieFitNavGraph
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.CalorieFitViewModel
import com.example.widget.CalorieFitWidgetConstants
import com.example.widget.CalorieFitWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: CalorieFitViewModel by viewModels()

    @Inject
    lateinit var stepCounterManager: StepCounterManager

    @Inject
    lateinit var stepTrackingCoordinator: StepTrackingCoordinator

    private var requestedRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        requestedRoute = intent?.getStringExtra(CalorieFitWidgetConstants.EXTRA_INITIAL_ROUTE)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.userProfile.collect { profile ->
                    syncStepTrackingState(profile)
                }
            }
        }

        setContent {
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
            val useDark = when (userProfile.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            DisposableEffect(useDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }
            CalorieFitTheme(themeMode = userProfile.themeMode) {
                CalorieFitNavGraph(
                    viewModel = viewModel,
                    stepCounterManager = stepCounterManager,
                    requestedRoute = requestedRoute,
                    onConsumeRequestedRoute = { requestedRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(CalorieFitWidgetConstants.EXTRA_INITIAL_ROUTE)
        if (!route.isNullOrBlank()) {
            requestedRoute = route
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTodayDate()
        CalorieFitWidgetUpdater.scheduleAsyncUpdate(this)
        stepTrackingCoordinator.isActivityForeground = true
        syncStepTrackingState(viewModel.userProfile.value)
    }

    override fun onPause() {
        super.onPause()
        stepTrackingCoordinator.onActivityPaused()
    }

    private fun syncStepTrackingState(profile: UserProfile) {
        if (!stepCounterManager.isSensorAvailable) return
        if (profile.backgroundStepTrackingEnabled && stepCounterManager.hasBackgroundServicePermission()) {
            StepCounterService.start(this)
        } else {
            if (stepTrackingCoordinator.isBackgroundServiceActive.value) {
                StepCounterService.stop(this)
            }
            if (stepCounterManager.hasActivityPermission()) {
                stepTrackingCoordinator.ensureSensorListening()
            }
        }
    }
}
