package com.example

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.MealType
import com.example.domain.model.ThemeMode
import com.example.ui.components.FoodPhotoScannerSheet
import com.example.ui.theme.CalorieFitTheme
import com.example.ui.viewmodel.FoodPhotoAnalysisUiState
import com.example.util.FoodPhotoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Modifier

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CameraPermissionAndCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun resetFileProviderCache() {
        FileProvider::class.java.declaredFields
            .filter { Modifier.isStatic(it.modifiers) && MutableMap::class.java.isAssignableFrom(it.type) }
            .forEach { field ->
                field.isAccessible = true
                (field.get(null) as? MutableMap<*, *>)?.clear()
            }
    }

    @Test
    fun `manifest declares CAMERA permission optional camera feature and FileProvider`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val packageInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS
        )

        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertTrue("Expected CAMERA permission in manifest", Manifest.permission.CAMERA in permissions)
        assertTrue("Expected INTERNET permission in manifest", Manifest.permission.INTERNET in permissions)
        assertFalse(
            "Should NOT request broad storage permissions when using Photo Picker",
            Manifest.permission.READ_MEDIA_IMAGES in permissions
        )

        val cameraFeature = packageInfo.reqFeatures?.firstOrNull {
            it.name == PackageManager.FEATURE_CAMERA_ANY || it.name == PackageManager.FEATURE_CAMERA
        }
        assertNotNull("Expected camera feature declaration", cameraFeature)

        val fileProvider = packageInfo.providers?.firstOrNull {
            it.authority == "${context.packageName}.fileprovider"
        }
        assertNotNull("Expected FileProvider authority ${context.packageName}.fileprovider", fileProvider)
        assertFalse("FileProvider must not be exported", fileProvider?.exported ?: true)

        val tempUri = FoodPhotoUtils.createTempPhotoUri(context)
        assertEquals("content", tempUri.scheme)
        assertEquals("${context.packageName}.fileprovider", tempUri.authority)
    }

    @Test
    fun `clicking Take Food Picture requests CAMERA permission when not granted and shows notice on denial`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(Manifest.permission.CAMERA)
        assertEquals(
            PackageManager.PERMISSION_DENIED,
            ContextCompat.checkSelfPermission(app, Manifest.permission.CAMERA)
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent {
                CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                    FoodPhotoScannerSheet(
                        initialMealType = MealType.LUNCH,
                        editingEntry = null,
                        todayConsumedCalories = 400,
                        calorieTarget = 2000,
                        photoAnalysisState = FoodPhotoAnalysisUiState.Idle,
                        onAnalyzePhoto = {},
                        onPortionMultiplierChanged = {},
                        onPhotoError = { _, _ -> },
                        onClearAnalysis = {},
                        onDismiss = {},
                        onSave = { _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scanner_take_photo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val startedForResult = shadowOf(composeRule.activity).nextStartedActivityForResult
        assertNotNull("Expected runtime permission request activity launch", startedForResult)
        assertEquals(
            "android.content.pm.action.REQUEST_PERMISSIONS",
            startedForResult.intent.action
        )

        // Simulate user denying CAMERA in OS dialog
        composeRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            composeRule.activity.onRequestPermissionsResult(
                startedForResult.requestCode,
                arrayOf(Manifest.permission.CAMERA),
                intArrayOf(PackageManager.PERMISSION_DENIED)
            )
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("scanner_camera_permission_notice")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("scanner_camera_permission_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("scanner_open_settings_button").assertIsDisplayed()
    }

    @Test
    fun `clicking Take Food Picture launches IMAGE_CAPTURE with FileProvider URI when CAMERA is granted`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        assertEquals(
            PackageManager.PERMISSION_GRANTED,
            ContextCompat.checkSelfPermission(app, Manifest.permission.CAMERA)
        )

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent {
                CalorieFitTheme(themeMode = ThemeMode.DARK) {
                    FoodPhotoScannerSheet(
                        initialMealType = MealType.DINNER,
                        editingEntry = null,
                        todayConsumedCalories = 900,
                        calorieTarget = 2100,
                        photoAnalysisState = FoodPhotoAnalysisUiState.Idle,
                        onAnalyzePhoto = {},
                        onPortionMultiplierChanged = {},
                        onPhotoError = { _, _ -> },
                        onClearAnalysis = {},
                        onDismiss = {},
                        onSave = { _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scanner_take_photo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val captureIntent = shadowOf(composeRule.activity).nextStartedActivity
        assertNotNull("Expected camera capture Intent to be launched", captureIntent)
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, captureIntent.action)
        @Suppress("DEPRECATION")
        val outputUri = captureIntent.getParcelableExtra<android.net.Uri>(MediaStore.EXTRA_OUTPUT)
        assertNotNull("Expected FileProvider output URI on IMAGE_CAPTURE intent", outputUri)
        assertEquals("${app.packageName}.fileprovider", outputUri?.authority)
        assertTrue(
            "Expected temporary grant read/write URI permission flags",
            (captureIntent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0 ||
                (captureIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        )
    }

    @Test
    fun `decodeScaledBitmap reads JPEG from FileProvider URI applies EXIF rotation and scales down`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val uri = FoodPhotoUtils.createTempPhotoUri(context)

        // Create a large 2400x1200 image and save it as JPEG to the FileProvider URI
        val source = Bitmap.createBitmap(2400, 1200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(220, 120, 60))
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            assertTrue(source.compress(Bitmap.CompressFormat.JPEG, 92, out))
        } ?: error("Failed to open output stream for temp photo URI")
        source.recycle()

        // Tag EXIF orientation 90 degrees clockwise so rotated output becomes portrait (width < height)
        val photoFile = java.io.File(context.cacheDir, "food_photos/${uri.lastPathSegment}")
        assertTrue("Expected temp photo file to exist at ${photoFile.absolutePath}", photoFile.exists())
        ExifInterface(photoFile.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val decoded = FoodPhotoUtils.decodeScaledBitmap(context, uri, maxDimensionPx = 1024)
        assertNotNull("Expected decodeScaledBitmap to read JPEG photo from FileProvider URI", decoded)
        val bmp = decoded!!
        assertEquals(Bitmap.Config.ARGB_8888, bmp.config)
        assertTrue("Expected scaled max dimension <= 1024, was ${bmp.width}x${bmp.height}", maxOf(bmp.width, bmp.height) <= 1024)
        assertTrue("Expected EXIF 90deg rotation to swap landscape 2:1 into portrait", bmp.height > bmp.width)
        bmp.recycle()
    }

    @Test
    fun `TakePicture completion decodes real JPEG camera output and invokes onAnalyzePhoto`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)

        var analyzedBitmap: Bitmap? = null
        var errorMessage: String? = null

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent {
                CalorieFitTheme(themeMode = ThemeMode.LIGHT) {
                    FoodPhotoScannerSheet(
                        initialMealType = MealType.BREAKFAST,
                        editingEntry = null,
                        todayConsumedCalories = 0,
                        calorieTarget = 2000,
                        photoAnalysisState = FoodPhotoAnalysisUiState.Idle,
                        onAnalyzePhoto = { bmp -> analyzedBitmap = bmp },
                        onPortionMultiplierChanged = {},
                        onPhotoError = { _, msg -> errorMessage = msg },
                        onClearAnalysis = {},
                        onDismiss = {},
                        onSave = { _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scanner_take_photo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val started = shadowOf(composeRule.activity).nextStartedActivityForResult
        assertNotNull("Expected IMAGE_CAPTURE activity for result", started)
        @Suppress("DEPRECATION")
        val outputUri = started.intent.getParcelableExtra<android.net.Uri>(MediaStore.EXTRA_OUTPUT)
        assertNotNull("Expected MediaStore.EXTRA_OUTPUT URI", outputUri)

        // Simulate camera app writing a captured meal photo to the FileProvider URI
        val capturedBmp = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.GREEN)
        }
        app.contentResolver.openOutputStream(outputUri!!)?.use { out ->
            assertTrue(capturedBmp.compress(Bitmap.CompressFormat.JPEG, 90, out))
        }
        capturedBmp.recycle()

        // Deliver RESULT_OK back to the ActivityResultRegistry
        shadowOf(composeRule.activity).receiveResult(
            started.intent,
            Activity.RESULT_OK,
            Intent()
        )

        composeRule.waitUntil(timeoutMillis = 5_000) {
            analyzedBitmap != null || errorMessage != null
        }
        assertEquals(null, errorMessage)
        assertNotNull("Expected captured camera image to decode and reach onAnalyzePhoto", analyzedBitmap)
        analyzedBitmap?.recycle()
    }
}
