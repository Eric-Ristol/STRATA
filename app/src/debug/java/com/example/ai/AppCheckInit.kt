package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Returns true if [intent] carries a Firebase App Check debug token extra (debug builds only).
 */
fun hasAppCheckDebugTokenExtra(intent: Intent?): Boolean {
    return !intent?.getStringExtra(DEBUG_TOKEN_EXTRA).isNullOrBlank()
}

/**
 * Configures Firebase App Check for debug builds before any Compose UI, ViewModels, or Firebase
 * operations run. Must be called from MainActivity.onCreate(savedInstanceState).
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )

        if (!debugToken.isNullOrEmpty()) {
            // Synchronous commit() ensures the secret is written before DebugAppCheckProviderFactory reads it.
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, debugToken)
                .commit()
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "App Check debug secret configured and DebugAppCheckProviderFactory installed.")
        } else {
            val existingSecret = prefs.getString(DEBUG_SECRET_KEY, null)
            if (!existingSecret.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "Reusing persisted App Check debug secret with DebugAppCheckProviderFactory.")
            } else {
                // On physical devices running a sideloaded debug APK without a harness debug token,
                // an unregistered random debug UUID is rejected with HTTP 403. Prefer the provisioned
                // Android reCAPTCHA Enterprise site key when available, falling back to Debug provider.
                val siteKey = resolveRecaptchaSiteKey(context)
                if (!siteKey.isNullOrBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "No debug token present; installed RecaptchaAppCheckProviderFactory.")
                } else {
                    Log.w(TAG, "No debug token or recaptcha_site_key found; installing DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val dynamicResId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (dynamicResId != 0) {
        val value = runCatching { context.getString(dynamicResId).trim() }.getOrNull()
        if (!value.isNullOrBlank()) return value
    }
    return null
}
