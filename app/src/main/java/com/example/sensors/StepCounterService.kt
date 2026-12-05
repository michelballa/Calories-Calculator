package com.example.sensors

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.repository.CalorieFitRepository
import com.example.domain.calculator.StepCalorieCalculator
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserProfile
import com.example.util.DateUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@AndroidEntryPoint
class StepCounterService : Service() {

    @Inject
    lateinit var repository: CalorieFitRepository

    @Inject
    lateinit var stepCounterManager: StepCounterManager

    @Inject
    lateinit var stepTrackingCoordinator: StepTrackingCoordinator

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notificationJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val coordinator = stepTrackingCoordinator

        if (intent?.action == ACTION_STOP) {
            val disablePref = intent.getBooleanExtra(EXTRA_DISABLE_PREF, false)
            if (disablePref) {
                CoroutineScope(Dispatchers.IO).launch {
                    repository.updateBackgroundStepTracking(false)
                }
            }
            coordinator.setBackgroundServiceActive(false)
            if (!coordinator.isActivityForeground) {
                coordinator.stopSensorListening()
            }
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!stepCounterManager.isSensorAvailable || !stepCounterManager.hasBackgroundServicePermission()) {
            coordinator.setBackgroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel(this)

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        } else {
            0
        }

        val startedForeground = try {
            val initialNotification = buildNotification(
                steps = 0,
                profile = UserProfile(),
                cadenceSpm = coordinator.liveCadenceSpm.value
            )
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                initialNotification,
                fgsType
            )
            true
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                false
            } else if (e is SecurityException) {
                false
            } else {
                false
            }
        }

        if (!startedForeground) {
            coordinator.setBackgroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        coordinator.setBackgroundServiceActive(true)
        coordinator.ensureSensorListening()
        startNotificationUpdates()

        return START_STICKY
    }

    private fun startNotificationUpdates() {
        notificationJob?.cancel()
        notificationJob = serviceScope.launch {
            val todayTicker = flow {
                while (true) {
                    emit(DateUtils.todayIso())
                    delay(30_000L)
                }
            }.distinctUntilChanged()

            val todayStepsFlow = todayTicker.flatMapLatest { dateIso ->
                repository.observeStepsForDate(dateIso)
            }

            combine(
                todayStepsFlow,
                repository.userProfile,
                stepTrackingCoordinator.liveCadenceSpm
            ) { stepsEntity, profile, cadence ->
                Triple(stepsEntity?.steps ?: 0, profile, cadence)
            }.collect { (steps, profile, cadence) ->
                val notification = buildNotification(
                    steps = steps,
                    profile = profile,
                    cadenceSpm = cadence
                )
                runCatching {
                    NotificationManagerCompat.from(this@StepCounterService)
                        .notify(NOTIFICATION_ID, notification)
                }
            }
        }
    }

    private fun buildNotification(
        steps: Int,
        profile: UserProfile,
        cadenceSpm: Int
    ): Notification {
        val effectivePace = if (cadenceSpm >= 40) {
            StepCalorieCalculator.paceFromCadence(cadenceSpm)
        } else {
            profile.walkingPace
        }
        val burn = StepCalorieCalculator.calculate(
            steps = steps,
            weightKg = profile.currentWeightKg,
            heightCm = profile.heightCm,
            sex = profile.sex,
            pace = effectivePace
        )
        val distanceText = if (profile.unitSystem == UnitSystem.METRIC) {
            String.format(Locale.getDefault(), "%.2f km", burn.distanceKm)
        } else {
            String.format(Locale.getDefault(), "%.2f mi", burn.distanceMiles)
        }
        val stepsFormatted = String.format(Locale.getDefault(), "%,d", steps)
        val goal = profile.dailyStepGoal.coerceAtLeast(1)
        val goalFormatted = String.format(Locale.getDefault(), "%,d", goal)
        val liveSuffix = if (cadenceSpm > 0) " · LIVE $cadenceSpm spm" else ""

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            OPEN_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, StepCounterService::class.java).apply {
            action = ACTION_STOP
            putExtra(EXTRA_DISABLE_PREF, true)
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            PAUSE_REQUEST_CODE,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_caloriefit_brand)
            .setContentTitle("$stepsFormatted / $goalFormatted steps$liveSuffix")
            .setContentText("${burn.netActiveCalories} active kcal burned · $distanceText")
            .setProgress(goal, steps.coerceIn(0, goal), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Pause", pausePendingIntent)
            .build()
    }

    override fun onDestroy() {
        notificationJob?.cancel()
        serviceScope.cancel()
        if (::stepTrackingCoordinator.isInitialized) {
            stepTrackingCoordinator.setBackgroundServiceActive(false)
            if (!stepTrackingCoordinator.isActivityForeground) {
                stepTrackingCoordinator.stopSensorListening()
            }
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "caloriefit_step_counter"
        const val NOTIFICATION_ID = 1002
        const val ACTION_START = "com.example.action.START_STEP_COUNTER"
        const val ACTION_STOP = "com.example.action.STOP_STEP_COUNTER"
        const val EXTRA_DISABLE_PREF = "extra_disable_pref"
        private const val OPEN_REQUEST_CODE = 3001
        private const val PAUSE_REQUEST_CODE = 3002

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Live Step Counter",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps your step count and active calorie burn updated while CalorieFit is minimized."
                    setShowBadge(false)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(channel)
            }
        }

        fun start(context: Context) {
            ensureChannel(context)
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_DISABLE_PREF, false)
            }
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
