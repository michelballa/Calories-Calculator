package com.example.sensors

import com.example.data.repository.CalorieFitRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Application-scoped coordinator that binds [StepCounterManager] events to [CalorieFitRepository]
 * so step counting persists continuously across Activity pause/minimize transitions and
 * [StepCounterService] execution without double-counting or resetting baselines.
 */
class StepTrackingCoordinator(
    private val repository: CalorieFitRepository,
    private val stepCounterManager: StepCounterManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _liveCadenceSpm = MutableStateFlow(0)
    val liveCadenceSpm: StateFlow<Int> = _liveCadenceSpm.asStateFlow()

    private val _isBackgroundServiceActive = MutableStateFlow(false)
    val isBackgroundServiceActive: StateFlow<Boolean> = _isBackgroundServiceActive.asStateFlow()

    @Volatile
    var isActivityForeground: Boolean = false

    @Synchronized
    fun ensureSensorListening(): Boolean {
        if (stepCounterManager.isListening) return true
        return stepCounterManager.startListening(
            onTotalStepsSinceReboot = { total ->
                val today = DateUtils.todayIso()
                scope.launch {
                    repository.recordSensorStepsTotal(today, total)
                }
            },
            onStepDetected = { delta ->
                if (delta > 0) {
                    val today = DateUtils.todayIso()
                    scope.launch {
                        repository.recordDetectedSteps(today, delta)
                    }
                }
            },
            onCadenceChanged = { spm ->
                _liveCadenceSpm.value = spm.coerceAtLeast(0)
            }
        )
    }

    @Synchronized
    fun stopSensorListening() {
        stepCounterManager.stopListening()
        _liveCadenceSpm.value = 0
    }

    fun setLiveCadence(spm: Int) {
        _liveCadenceSpm.value = spm.coerceAtLeast(0)
    }

    fun setBackgroundServiceActive(active: Boolean) {
        _isBackgroundServiceActive.value = active
    }

    fun onActivityPaused() {
        isActivityForeground = false
        if (!_isBackgroundServiceActive.value) {
            stopSensorListening()
        }
    }
}
