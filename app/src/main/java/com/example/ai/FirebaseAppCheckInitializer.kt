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

@SuppressLint("DiscouragedApi")
fun ensureFirebaseAppInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    return try {
        val existing = FirebaseApp.getApps(appContext).firstOrNull {
            it.name == FirebaseApp.DEFAULT_APP_NAME
        }
        if (existing != null) {
            return existing
        }

        FirebaseApp.initializeApp(appContext)?.let { return it }

        val fallbackOptions = buildFirebaseOptionsFromResources(appContext)
        if (fallbackOptions != null) {
            FirebaseApp.initializeApp(appContext, fallbackOptions)
        } else {
            Log.e(
                TAG,
                "Default FirebaseApp failed to initialize: missing google_app_id or google_api_key resources."
            )
            null
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize default FirebaseApp", e)
        null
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
