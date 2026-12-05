package com.example

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.ai.FirebaseFoodPhotoCalorieAnalyzer
import com.example.ai.FoodPhotoCalorieAnalyzer
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import com.example.sensors.StepCounterManager
import com.example.sensors.StepTrackingCoordinator
import com.example.ui.viewmodel.CalorieFitViewModel
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34])
class HiltDependencyInjectionTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var database1: CalorieFitDatabase

    @Inject
    lateinit var database2: CalorieFitDatabase

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var repository1: CalorieFitRepository

    @Inject
    lateinit var repository2: CalorieFitRepository

    @Inject
    lateinit var stepCounterManager: StepCounterManager

    @Inject
    lateinit var stepTrackingCoordinator: StepTrackingCoordinator

    @Inject
    lateinit var foodPhotoAnalyzer: FoodPhotoCalorieAnalyzer

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun `hilt provides singleton repositories database sensors and analyzer`() {
        assertNotNull(database1)
        assertSame("Database must be @Singleton scoped", database1, database2)
        assertNotNull(preferencesRepository)
        assertNotNull(repository1)
        assertSame("Repository must be @Singleton scoped", repository1, repository2)
        assertNotNull(stepCounterManager)
        assertNotNull(stepTrackingCoordinator)
        assertTrue(foodPhotoAnalyzer is FirebaseFoodPhotoCalorieAnalyzer)
    }

    @Test
    fun `hilt injects MainActivity and CalorieFitViewModel cleanly`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity = controller.get()
        assertNotNull(activity.stepCounterManager)
        assertNotNull(activity.stepTrackingCoordinator)

        val viewModel = ViewModelProvider(activity)[CalorieFitViewModel::class.java]
        assertNotNull(viewModel)
        assertNotNull(viewModel.userProfile.value)

        // Verify AndroidEntryPoint field injections match SingletonComponent instances
        assertSame(stepCounterManager, activity.stepCounterManager)
        assertSame(stepTrackingCoordinator, activity.stepTrackingCoordinator)
        controller.destroy()
    }
}
