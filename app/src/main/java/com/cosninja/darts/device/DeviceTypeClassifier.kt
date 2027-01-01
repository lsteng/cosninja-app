package com.cosninja.darts.device

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import com.cosninja.darts.model.AppMode

/**
 * Coarse form-factor classification used for mode defaults and Android TV host-only enforcement.
 */
enum class DeviceCategory {
    ANDROID_TV,
    PHONE,
    TABLET,
    DESKTOP_OR_OTHER
}

/**
 * Pure, unit-testable snapshot of Android system signals used by [DeviceTypeClassifier].
 */
data class DeviceSignals(
    val uiModeType: Int = Configuration.UI_MODE_TYPE_NORMAL,
    val hasLeanback: Boolean = false,
    val hasTouchscreen: Boolean = true,
    val hasPcFeature: Boolean = false,
    val hasPlayGamesPcFeature: Boolean = false,
    val smallestScreenWidthDp: Int = 360
)

/**
 * Result of validating a requested or restored [AppMode] against the device's policy.
 */
data class ModeAccessResult(
    val resolvedMode: AppMode?,
    val wasRestricted: Boolean
)

object DeviceTypeClassifier {

    const val FEATURE_PC = "android.hardware.type.pc"
    const val FEATURE_PLAY_GAMES_PC = "com.google.android.play.feature.HPE_EXPERIENCE"
    const val TABLET_MIN_SMALLEST_WIDTH_DP = 600

    /**
     * Classifies device type strictly from [DeviceSignals]:
     * - Android TV is detected ONLY via [Configuration.UI_MODE_TYPE_TELEVISION] and/or
     *   [PackageManager.FEATURE_LEANBACK].
     * - Non-touch desktops, Chromebooks, and Google Play Games on PC are classified as
     *   [DeviceCategory.DESKTOP_OR_OTHER] (never misclassified as Android TV).
     */
    fun classify(signals: DeviceSignals): DeviceCategory {
        val isTelevisionUi = signals.uiModeType == Configuration.UI_MODE_TYPE_TELEVISION
        if (isTelevisionUi || signals.hasLeanback) {
            return DeviceCategory.ANDROID_TV
        }

        val isDesktopUi = signals.uiModeType == Configuration.UI_MODE_TYPE_DESK
        val isOtherSpecialUi = signals.uiModeType != Configuration.UI_MODE_TYPE_NORMAL &&
            signals.uiModeType != Configuration.UI_MODE_TYPE_UNDEFINED

        if (signals.hasPcFeature ||
            signals.hasPlayGamesPcFeature ||
            isDesktopUi ||
            !signals.hasTouchscreen ||
            isOtherSpecialUi
        ) {
            return DeviceCategory.DESKTOP_OR_OTHER
        }

        return if (signals.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP) {
            DeviceCategory.TABLET
        } else {
            DeviceCategory.PHONE
        }
    }

    fun readSignals(context: Context): DeviceSignals {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val uiModeType = uiModeManager?.currentModeType
            ?: (context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK)
        val pm = context.packageManager
        return DeviceSignals(
            uiModeType = uiModeType,
            hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK),
            hasTouchscreen = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN),
            hasPcFeature = pm.hasSystemFeature(FEATURE_PC),
            hasPlayGamesPcFeature = pm.hasSystemFeature(FEATURE_PLAY_GAMES_PC),
            smallestScreenWidthDp = context.resources.configuration.smallestScreenWidthDp
        )
    }

    fun classify(context: Context): DeviceCategory = classify(readSignals(context))

    fun isAndroidTv(signals: DeviceSignals): Boolean = classify(signals) == DeviceCategory.ANDROID_TV

    fun isAndroidTv(context: Context): Boolean = classify(context) == DeviceCategory.ANDROID_TV

    /**
     * Hard policy: Android TV is strictly restricted to [AppMode.TV_HOST].
     * Phones, tablets, Chromebooks, desktops, and Google Play Games on PC have no mode restrictions.
     */
    fun isModeAllowed(category: DeviceCategory, mode: AppMode): Boolean = when (category) {
        DeviceCategory.ANDROID_TV -> mode == AppMode.TV_HOST
        DeviceCategory.PHONE,
        DeviceCategory.TABLET,
        DeviceCategory.DESKTOP_OR_OTHER -> true
    }

    /**
     * Validates a requested, restored, or deep-linked [AppMode].
     * On Android TV, any non-host mode is redirected to [AppMode.TV_HOST] with [ModeAccessResult.wasRestricted] = true.
     */
    fun enforceAllowedMode(category: DeviceCategory, requestedMode: AppMode?): ModeAccessResult {
        if (requestedMode == null) {
            return ModeAccessResult(resolvedMode = null, wasRestricted = false)
        }
        return if (isModeAllowed(category, requestedMode)) {
            ModeAccessResult(resolvedMode = requestedMode, wasRestricted = false)
        } else {
            ModeAccessResult(resolvedMode = AppMode.TV_HOST, wasRestricted = true)
        }
    }

    /**
     * Default recommended mode shown on the entry selector.
     */
    fun defaultRecommendedMode(category: DeviceCategory): AppMode = when (category) {
        DeviceCategory.ANDROID_TV -> AppMode.TV_HOST
        DeviceCategory.PHONE,
        DeviceCategory.TABLET -> AppMode.PHONE_CONTROLLER
        DeviceCategory.DESKTOP_OR_OTHER -> AppMode.SOLO_PRACTICE
    }

    /**
     * Parses an optional Intent extra or deep-link path segment into an [AppMode].
     */
    fun parseRequestedMode(raw: String?): AppMode? {
        val normalized = raw?.trim()?.lowercase()?.ifEmpty { return null } ?: return null
        return when (normalized) {
            "tv", "tv_host", "host" -> AppMode.TV_HOST
            "phone", "controller", "phone_controller" -> AppMode.PHONE_CONTROLLER
            "solo", "arena", "practice", "solo_practice" -> AppMode.SOLO_PRACTICE
            else -> AppMode.entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
        }
    }
}
