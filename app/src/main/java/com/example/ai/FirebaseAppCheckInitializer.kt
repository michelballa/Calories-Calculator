package com.example.ai

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

sealed interface FirebaseInitStatus {
    data class Ready(val app: FirebaseApp) : FirebaseInitStatus
    data class Failed(val reason: String, val cause: Throwable? = null) : FirebaseInitStatus
}

@SuppressLint("DiscouragedApi")
fun ensureFirebaseAppInitialized(context: Context): FirebaseApp? {
    return (ensureFirebaseAppInitializedWithStatus(context) as? FirebaseInitStatus.Ready)?.app
}

@SuppressLint("DiscouragedApi")
fun ensureFirebaseAppInitializedWithStatus(context: Context): FirebaseInitStatus {
    val appContext = context.applicationContext ?: context
    return try {
        val existing = FirebaseApp.getApps(appContext).firstOrNull {
            it.name == FirebaseApp.DEFAULT_APP_NAME
        }
        if (existing != null) {
            return FirebaseInitStatus.Ready(existing)
        }

        val defaultInitError: Throwable? = try {
            FirebaseApp.initializeApp(appContext)?.let { return FirebaseInitStatus.Ready(it) }
            null
        } catch (t: Throwable) {
            t
        }

        val applicationId = resolveGoogleServiceString(appContext, "google_app_id")
        val apiKey = resolveGoogleServiceString(appContext, "google_api_key")
        if (applicationId == null || apiKey == null) {
            val missingKeys = buildList {
                if (applicationId == null) add("google_app_id")
                if (apiKey == null) add("google_api_key")
            }.joinToString(", ")
            val detail = buildString {
                append("Firebase config missing from APK resources ($missingKeys) ")
                append("for package '${appContext.packageName}'. ")
                append("Ensure app/google-services.json is included when building or exporting the APK.")
                if (defaultInitError != null) {
                    append(" (${defaultInitError::class.java.simpleName}: ${defaultInitError.message})")
                }
            }
            Log.e(TAG, detail, defaultInitError)
            return FirebaseInitStatus.Failed(detail, defaultInitError)
        }

        val fallbackOptions = buildFirebaseOptionsFromResources(appContext)
        if (fallbackOptions != null) {
            val app = FirebaseApp.initializeApp(appContext, fallbackOptions)
            FirebaseInitStatus.Ready(app)
        } else {
            val detail = "Could not build FirebaseOptions from package resources for '${appContext.packageName}'."
            Log.e(TAG, detail, defaultInitError)
            FirebaseInitStatus.Failed(detail, defaultInitError)
        }
    } catch (e: Exception) {
        val detail = "Firebase initialization failed (${e::class.java.simpleName}: ${e.message ?: "unknown error"})."
        Log.e(TAG, detail, e)
        FirebaseInitStatus.Failed(detail, e)
    }
}

@SuppressLint("DiscouragedApi")
internal fun buildFirebaseOptionsFromResources(context: Context): FirebaseOptions? {
    val applicationId = resolveGoogleServiceString(context, "google_app_id") ?: return null
    val apiKey = resolveGoogleServiceString(context, "google_api_key") ?: return null
    val builder = FirebaseOptions.Builder()
        .setApplicationId(applicationId)
        .setApiKey(apiKey)

    resolveGoogleServiceString(context, "project_id")?.let(builder::setProjectId)
    resolveGoogleServiceString(context, "gcm_defaultSenderId")?.let(builder::setGcmSenderId)
    resolveGoogleServiceString(context, "google_storage_bucket")?.let(builder::setStorageBucket)
    resolveGoogleServiceString(context, "firebase_database_url")?.let(builder::setDatabaseUrl)
    resolveGoogleServiceString(context, "ga_trackingId")?.let(builder::setGaTrackingId)
    resolveGoogleServiceString(context, RECAPTCHA_SITE_KEY_RES)?.let(builder::setRecaptchaSiteKey)
    return builder.build()
}

@SuppressLint("DiscouragedApi")
private fun resolveGoogleServiceString(context: Context, key: String): String? {
    val packagesToCheck = linkedSetOf(
        context.packageName,
        context.applicationInfo?.packageName.orEmpty(),
        BuildConfig.APPLICATION_ID,
        "com.example"
    )
    for (pkg in packagesToCheck) {
        if (pkg.isBlank()) continue
        val resId = context.resources.getIdentifier(key, "string", pkg)
        if (resId != 0) {
            val value = runCatching { context.getString(resId) }.getOrNull()
            if (!value.isNullOrBlank()) {
                return value
            }
        }
    }
    return null
}

@SuppressLint("DiscouragedApi", "ApplySharedPref")
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val firebaseApp = ensureFirebaseAppInitialized(context)
        if (firebaseApp == null) {
            Log.e(TAG, "Skipping App Check setup because default FirebaseApp could not be initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the debug token is written before
                // DebugAppCheckProviderFactory initializes.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = resolveGoogleServiceString(context, RECAPTCHA_SITE_KEY_RES)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
