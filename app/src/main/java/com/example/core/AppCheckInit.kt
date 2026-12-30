package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

import java.util.UUID

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val META_PREFS_NAME = "jarvis_appcheck_meta"
private const val META_HARNESS_TOKEN_KEY = "has_harness_debug_token"
private const val META_DEVICE_DEBUG_MODE_KEY = "use_device_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_SITE_KEY_PLACEHOLDER = "recaptcha-site-key-pending-publish"

object AppCheckStatus {
    @Volatile
    var activeProviderLabel: String = "Uninitialized"
        internal set

    fun isDeviceDebugModeEnabled(context: Context): Boolean =
        context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(META_DEVICE_DEBUG_MODE_KEY, false)

    fun readOrCreateDeviceDebugToken(context: Context): String {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val existing = prefs.getString(DEBUG_SECRET_KEY, null)?.trim()
        if (!existing.isNullOrEmpty()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(DEBUG_SECRET_KEY, generated).commit()
        return generated
    }

    fun setDeviceDebugMode(context: Context, enabled: Boolean): String? {
        context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(META_DEVICE_DEBUG_MODE_KEY, enabled)
            .commit()
        return if (enabled) {
            runCatching { readOrCreateDeviceDebugToken(context) }.getOrNull()
        } else {
            null
        }
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            val initialized = FirebaseApp.initializeApp(context)
            if (initialized == null) {
                AppCheckStatus.activeProviderLabel = "Missing google-services.json"
                Log.e(TAG, "FirebaseApp could not initialize: app/google-services.json was missing from this APK build.")
                return
            }
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val metaPrefs = context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory initializes.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(META_HARNESS_TOKEN_KEY, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckStatus.activeProviderLabel = "Debug token (AI Studio)"
                Log.d(TAG, "App Check debug secret configured; DebugAppCheckProviderFactory installed.")
            } else if (metaPrefs.getBoolean(META_DEVICE_DEBUG_MODE_KEY, false)) {
                AppCheckStatus.readOrCreateDeviceDebugToken(context)
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckStatus.activeProviderLabel = "Debug token (device)"
                Log.d(TAG, "Device DebugAppCheckProviderFactory installed.")
            } else if (metaPrefs.getBoolean(META_HARNESS_TOKEN_KEY, false)) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckStatus.activeProviderLabel = "Debug token (AI Studio)"
                Log.d(TAG, "Reusing previously configured harness debug token.")
            } else if (!installRecaptchaIfAvailable(context)) {
                AppCheckStatus.readOrCreateDeviceDebugToken(context)
                AppCheckStatus.activeProviderLabel = "Debug token (no reCAPTCHA key in APK)"
                Log.w(TAG, "No debug token or reCAPTCHA key found; falling back to DebugAppCheckProviderFactory.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
            }
        } else {
            installRecaptchaIfAvailable(context)
        }
    } catch (e: Exception) {
        AppCheckStatus.activeProviderLabel = "Init error: ${e.localizedMessage ?: "unknown"}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaIfAvailable(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId).trim()
    if (siteKey.isBlank() || siteKey == PENDING_SITE_KEY_PLACEHOLDER) {
        Log.e(TAG, "recaptcha_site_key resource is blank or pending publish.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    AppCheckStatus.activeProviderLabel = "reCAPTCHA Enterprise"
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
