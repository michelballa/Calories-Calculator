package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.FirebaseFoodPhotoCalorieAnalyzer
import com.example.ai.buildFirebaseOptionsFromResources
import com.example.ai.configureAppCheck
import com.example.ai.ensureFirebaseAppInitialized
import com.google.firebase.FirebaseApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirebaseInitializationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun restoreFirebaseApp() {
        ensureFirebaseAppInitialized(context)
    }

    @Test
    fun `buildFirebaseOptionsFromResources resolves google-services values`() {
        val options = buildFirebaseOptionsFromResources(context)
        assertNotNull(options)
        assertFalse(options!!.applicationId.isBlank())
        assertFalse(options.apiKey.isBlank())
        assertFalse(options.projectId.isNullOrBlank())
    }

    @Test
    fun `ensureFirebaseAppInitialized recovers when default FirebaseApp is missing`() {
        FirebaseApp.clearInstancesForTest()
        assertTrue(FirebaseApp.getApps(context).isEmpty())

        val app = ensureFirebaseAppInitialized(context)
        assertNotNull(app)
        assertEquals(FirebaseApp.DEFAULT_APP_NAME, app!!.name)
        assertEquals(FirebaseApp.getInstance().persistenceKey, app.persistenceKey)
    }

    @Test
    fun `configureAppCheck initializes default FirebaseApp and writes debug token synchronously`() {
        FirebaseApp.clearInstancesForTest()
        val testToken = "test-debug-token-12345"
        val launchIntent = Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", testToken)

        configureAppCheck(context, launchIntent)

        val defaultApp = FirebaseApp.getInstance()
        assertNotNull(defaultApp)
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.${defaultApp.persistenceKey}",
            Context.MODE_PRIVATE
        )
        assertEquals(
            testToken,
            prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
        )
    }

    @Test
    fun `FirebaseFoodPhotoCalorieAnalyzer ensures default FirebaseApp before AI model access`() {
        FirebaseApp.clearInstancesForTest()
        assertTrue(FirebaseApp.getApps(context).isEmpty())

        val analyzer = FirebaseFoodPhotoCalorieAnalyzer(context)
        val ensureMethod = FirebaseFoodPhotoCalorieAnalyzer::class.java
            .getDeclaredMethod("ensureFirebaseReady")
        ensureMethod.isAccessible = true
        ensureMethod.invoke(analyzer)

        assertFalse(FirebaseApp.getApps(context).isEmpty())
        assertNotNull(FirebaseApp.getInstance())
    }

    @Test
    fun `CalorieFitApplication startup ensures default FirebaseApp is initialized`() {
        val app = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        assertFalse(FirebaseApp.getApps(app).isEmpty())
        assertNotNull(FirebaseApp.getInstance())
    }
}
