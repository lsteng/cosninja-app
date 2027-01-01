package com.cosninja.darts.analytics

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Abstraction for setting a user ID on a Firebase telemetry SDK so startup binding can be unit tested.
 */
fun interface UserIdSink {
    fun setUserId(userId: String)
}

/**
 * Result of binding the device's raw Android ID (SSAID) to Firebase Analytics and Crashlytics.
 */
data class IdentityBindResult(
    val rawAndroidId: String?,
    val appliedToAnalytics: Boolean,
    val appliedToCrashlytics: Boolean
)

/**
 * Binds the raw Android ID ([Settings.Secure.ANDROID_ID], SSAID) verbatim — without hashing or
 * transformation — to both Firebase Analytics and Firebase Crashlytics on app startup.
 *
 * No custom analytics events, user properties, custom Crashlytics logs/keys, or other identifiers
 * are collected.
 */
class FirebaseIdentityBinder(
    private val androidIdProvider: () -> String?,
    private val analyticsSink: UserIdSink,
    private val crashlyticsSink: UserIdSink
) {

    fun bindOnStartup(): IdentityBindResult {
        val rawId = runCatching { androidIdProvider() }.getOrNull()
        if (rawId.isNullOrBlank()) {
            return IdentityBindResult(
                rawAndroidId = null,
                appliedToAnalytics = false,
                appliedToCrashlytics = false
            )
        }

        val analyticsApplied = runCatching {
            analyticsSink.setUserId(rawId)
            true
        }.getOrDefault(false)

        val crashlyticsApplied = runCatching {
            crashlyticsSink.setUserId(rawId)
            true
        }.getOrDefault(false)

        return IdentityBindResult(
            rawAndroidId = rawId,
            appliedToAnalytics = analyticsApplied,
            appliedToCrashlytics = crashlyticsApplied
        )
    }

    companion object {

        @SuppressLint("HardwareIds")
        fun readRawAndroidId(context: Context): String? {
            return runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull()
        }

        fun bindFromContext(context: Context): IdentityBindResult {
            val appContext = context.applicationContext ?: context
            val firebaseReady = runCatching {
                FirebaseApp.getApps(appContext).isNotEmpty() ||
                    FirebaseApp.initializeApp(appContext) != null
            }.getOrDefault(false)

            if (!firebaseReady) {
                return IdentityBindResult(
                    rawAndroidId = null,
                    appliedToAnalytics = false,
                    appliedToCrashlytics = false
                )
            }

            val binder = FirebaseIdentityBinder(
                androidIdProvider = { readRawAndroidId(appContext) },
                analyticsSink = UserIdSink { id ->
                    FirebaseAnalytics.getInstance(appContext).setUserId(id)
                },
                crashlyticsSink = UserIdSink { id ->
                    FirebaseCrashlytics.getInstance().setUserId(id)
                }
            )
            return binder.bindOnStartup()
        }
    }
}
