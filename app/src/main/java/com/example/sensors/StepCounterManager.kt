package com.example.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class StepSensorSource(val label: String) {
    HARDWARE_COUNTER("Hardware Step Counter"),
    HARDWARE_DETECTOR("Hardware Step Detector"),
    ACCELEROMETER("Accelerometer Pedometer"),
    NONE("Manual Entry")
}

/**
 * Computes real-time walking cadence (steps per minute) over a sliding 15-second window.
 */
class StepCadenceTracker(
    private val windowMs: Long = 15_000L,
    private val staleMs: Long = 5_000L
) {
    private val stepTimestamps = ArrayDeque<Long>()

    fun recordSteps(count: Int, timestampMs: Long): Int {
        if (count > 0) {
            // Spread batched counts slightly so single-batch arrivals still stay in window
            repeat(count.coerceAtMost(50)) {
                stepTimestamps.addLast(timestampMs)
            }
        }
        prune(timestampMs)
        return currentCadence(timestampMs)
    }

    fun currentCadence(nowMs: Long): Int {
        prune(nowMs)
        if (stepTimestamps.size < 2) return 0
        val last = stepTimestamps.last()
        if (nowMs - last > staleMs) return 0
        val spanMs = (last - stepTimestamps.first()).coerceAtLeast(1_000L)
        val stepsInSpan = stepTimestamps.size - 1
        return ((stepsInSpan * 60_000.0) / spanMs).roundToInt().coerceIn(20, 220)
    }

    fun reset() {
        stepTimestamps.clear()
    }

    private fun prune(nowMs: Long) {
        val cutoff = nowMs - windowMs
        while (stepTimestamps.isNotEmpty() && stepTimestamps.first() < cutoff) {
            stepTimestamps.removeFirst()
        }
    }
}

/**
 * Pure Kotlin cadence-gated accelerometer step detector used as a real-sensor fallback
 * on devices lacking dedicated hardware TYPE_STEP_COUNTER / TYPE_STEP_DETECTOR sensors.
 */
class AccelerometerStepDetector {
    private var gravityEstimate = SensorManager.GRAVITY_EARTH
    private var smoothedLinear = 0f
    private var aboveThreshold = false
    private var lastPeakTimeMs = 0L
    private var consecutivePeaks = 0

    fun processSample(x: Float, y: Float, z: Float, timestampMs: Long): Int {
        val magnitude = sqrt(x * x + y * y + z * z)
        gravityEstimate = 0.90f * gravityEstimate + 0.10f * magnitude
        val linear = magnitude - gravityEstimate
        smoothedLinear = 0.60f * smoothedLinear + 0.40f * linear

        if (!aboveThreshold && smoothedLinear >= STEP_UPPER_THRESHOLD) {
            aboveThreshold = true
            val deltaMs = if (lastPeakTimeMs == 0L) Long.MAX_VALUE else timestampMs - lastPeakTimeMs
            if (deltaMs in MIN_STEP_INTERVAL_MS..MAX_STEP_INTERVAL_MS) {
                consecutivePeaks++
                lastPeakTimeMs = timestampMs
                return when {
                    consecutivePeaks == 2 -> 2 // Emit the initial 2-step rhythmic stride
                    consecutivePeaks > 2 -> 1
                    else -> 0
                }
            } else if (lastPeakTimeMs == 0L || deltaMs > MAX_STEP_INTERVAL_MS) {
                consecutivePeaks = 1
                lastPeakTimeMs = timestampMs
            }
        } else if (aboveThreshold && smoothedLinear <= STEP_LOWER_THRESHOLD) {
            aboveThreshold = false
        }
        return 0
    }

    fun reset() {
        gravityEstimate = SensorManager.GRAVITY_EARTH
        smoothedLinear = 0f
        aboveThreshold = false
        lastPeakTimeMs = 0L
        consecutivePeaks = 0
    }

    companion object {
        private const val STEP_UPPER_THRESHOLD = 1.65f
        private const val STEP_LOWER_THRESHOLD = 0.40f
        private const val MIN_STEP_INTERVAL_MS = 260L
        private const val MAX_STEP_INTERVAL_MS = 1_800L
    }
}

class StepCounterManager(private val context: Context) {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepCounterSensor: Sensor?
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val stepDetectorSensor: Sensor?
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val accelerometerSensor: Sensor?
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val activeSource: StepSensorSource
        get() = when {
            stepCounterSensor != null -> StepSensorSource.HARDWARE_COUNTER
            stepDetectorSensor != null -> StepSensorSource.HARDWARE_DETECTOR
            accelerometerSensor != null -> StepSensorSource.ACCELEROMETER
            else -> StepSensorSource.NONE
        }

    val isSensorAvailable: Boolean
        get() = activeSource != StepSensorSource.NONE

    val requiresActivityPermission: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (activeSource == StepSensorSource.HARDWARE_COUNTER ||
                activeSource == StepSensorSource.HARDWARE_DETECTOR)

    val requiresBackgroundActivityPermission: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE || requiresActivityPermission

    fun hasActivityPermission(): Boolean {
        return if (requiresActivityPermission) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasBackgroundServicePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            hasActivityPermission()
        }
    }

    private var activeListener: SensorEventListener? = null
    val isListening: Boolean
        get() = activeListener != null
    private val cadenceTracker = StepCadenceTracker()
    private val accelDetector = AccelerometerStepDetector()
    private var previousCounterTotal: Long? = null

    fun startListening(
        onTotalStepsSinceReboot: (Long) -> Unit,
        onStepDetected: (Int) -> Unit = {},
        onCadenceChanged: (Int) -> Unit = {}
    ): Boolean {
        if (!isSensorAvailable || !hasActivityPermission()) return false
        stopListening()

        val targetSensor = when (activeSource) {
            StepSensorSource.HARDWARE_COUNTER -> stepCounterSensor
            StepSensorSource.HARDWARE_DETECTOR -> stepDetectorSensor
            StepSensorSource.ACCELEROMETER -> accelerometerSensor
            StepSensorSource.NONE -> null
        } ?: return false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val nowMs = SystemClock.elapsedRealtime()
                when (activeSource) {
                    StepSensorSource.HARDWARE_COUNTER -> {
                        val total = event.values.firstOrNull()?.roundToLong() ?: return
                        val prev = previousCounterTotal
                        previousCounterTotal = total
                        onTotalStepsSinceReboot(total)
                        if (prev != null && total > prev) {
                            val delta = (total - prev).toInt()
                            onCadenceChanged(cadenceTracker.recordSteps(delta, nowMs))
                        } else {
                            onCadenceChanged(cadenceTracker.currentCadence(nowMs))
                        }
                    }

                    StepSensorSource.HARDWARE_DETECTOR -> {
                        onStepDetected(1)
                        onCadenceChanged(cadenceTracker.recordSteps(1, nowMs))
                    }

                    StepSensorSource.ACCELEROMETER -> {
                        if (event.values.size >= 3) {
                            val steps = accelDetector.processSample(
                                x = event.values[0],
                                y = event.values[1],
                                z = event.values[2],
                                timestampMs = nowMs
                            )
                            if (steps > 0) {
                                onStepDetected(steps)
                                onCadenceChanged(cadenceTracker.recordSteps(steps, nowMs))
                            } else {
                                onCadenceChanged(cadenceTracker.currentCadence(nowMs))
                            }
                        }
                    }

                    StepSensorSource.NONE -> Unit
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val samplingDelay = if (activeSource == StepSensorSource.ACCELEROMETER) {
            SensorManager.SENSOR_DELAY_GAME
        } else {
            SensorManager.SENSOR_DELAY_FASTEST
        }

        val registered = sensorManager?.registerListener(
            listener,
            targetSensor,
            samplingDelay,
            0 // 0 maxReportLatencyUs disables hardware batching for live step delivery
        ) == true

        if (registered) {
            activeListener = listener
            sensorManager.flush(listener)
        }
        return registered
    }

    fun stopListening() {
        activeListener?.let { listener ->
            sensorManager?.unregisterListener(listener)
        }
        activeListener = null
        previousCounterTotal = null
        cadenceTracker.reset()
        accelDetector.reset()
    }
}
