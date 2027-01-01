package com.cosninja.darts

import android.content.res.Configuration
import com.cosninja.darts.device.DeviceCategory
import com.cosninja.darts.device.DeviceSignals
import com.cosninja.darts.device.DeviceTypeClassifier
import com.cosninja.darts.model.AppMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTypeClassifierTest {

    @Test
    fun classify_detectsAndroidTv_viaUiModeTelevisionOrLeanback() {
        val tvByUiMode = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_TELEVISION,
            hasLeanback = false,
            hasTouchscreen = false,
            smallestScreenWidthDp = 540
        )
        assertEquals(DeviceCategory.ANDROID_TV, DeviceTypeClassifier.classify(tvByUiMode))
        assertTrue(DeviceTypeClassifier.isAndroidTv(tvByUiMode))

        val tvByLeanback = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = true,
            hasTouchscreen = false,
            smallestScreenWidthDp = 540
        )
        assertEquals(DeviceCategory.ANDROID_TV, DeviceTypeClassifier.classify(tvByLeanback))
        assertTrue(DeviceTypeClassifier.isAndroidTv(tvByLeanback))

        val tvBothEvenWithTouch = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_TELEVISION,
            hasLeanback = true,
            hasTouchscreen = true,
            smallestScreenWidthDp = 720
        )
        assertEquals(DeviceCategory.ANDROID_TV, DeviceTypeClassifier.classify(tvBothEvenWithTouch))
        assertTrue(DeviceTypeClassifier.isAndroidTv(tvBothEvenWithTouch))
    }

    @Test
    fun classify_detectsPhoneAndTabletCorrectly() {
        val phone = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = true,
            smallestScreenWidthDp = 411
        )
        assertEquals(DeviceCategory.PHONE, DeviceTypeClassifier.classify(phone))
        assertFalse(DeviceTypeClassifier.isAndroidTv(phone))

        val tabletAtBoundary = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = true,
            smallestScreenWidthDp = 600
        )
        assertEquals(DeviceCategory.TABLET, DeviceTypeClassifier.classify(tabletAtBoundary))
        assertFalse(DeviceTypeClassifier.isAndroidTv(tabletAtBoundary))

        val largeTablet = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = true,
            smallestScreenWidthDp = 800
        )
        assertEquals(DeviceCategory.TABLET, DeviceTypeClassifier.classify(largeTablet))
    }

    @Test
    fun classify_treatsChromebookDesktopAndPlayGamesOnPc_asNonTvDesktopOrOther() {
        val chromebookWithTouch = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = true,
            hasPcFeature = true,
            smallestScreenWidthDp = 768
        )
        assertEquals(DeviceCategory.DESKTOP_OR_OTHER, DeviceTypeClassifier.classify(chromebookWithTouch))
        assertFalse(DeviceTypeClassifier.isAndroidTv(chromebookWithTouch))

        val chromebookNoTouch = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = false,
            hasPcFeature = true,
            smallestScreenWidthDp = 900
        )
        assertEquals(DeviceCategory.DESKTOP_OR_OTHER, DeviceTypeClassifier.classify(chromebookNoTouch))
        assertFalse(DeviceTypeClassifier.isAndroidTv(chromebookNoTouch))

        val playGamesOnPc = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = false,
            hasPlayGamesPcFeature = true,
            smallestScreenWidthDp = 1080
        )
        assertEquals(DeviceCategory.DESKTOP_OR_OTHER, DeviceTypeClassifier.classify(playGamesOnPc))
        assertFalse(DeviceTypeClassifier.isAndroidTv(playGamesOnPc))

        val deskUiNoTouch = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_DESK,
            hasLeanback = false,
            hasTouchscreen = false,
            smallestScreenWidthDp = 1080
        )
        assertEquals(DeviceCategory.DESKTOP_OR_OTHER, DeviceTypeClassifier.classify(deskUiNoTouch))
        assertFalse(DeviceTypeClassifier.isAndroidTv(deskUiNoTouch))

        val genericNoTouchBox = DeviceSignals(
            uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
            hasLeanback = false,
            hasTouchscreen = false,
            smallestScreenWidthDp = 720
        )
        assertEquals(DeviceCategory.DESKTOP_OR_OTHER, DeviceTypeClassifier.classify(genericNoTouchBox))
        assertFalse(DeviceTypeClassifier.isAndroidTv(genericNoTouchBox))
    }

    @Test
    fun modeAccessPolicy_restrictsAndroidTvToHostOnly_andAllowsAllOnNonTv() {
        assertTrue(DeviceTypeClassifier.isModeAllowed(DeviceCategory.ANDROID_TV, AppMode.TV_HOST))
        assertFalse(DeviceTypeClassifier.isModeAllowed(DeviceCategory.ANDROID_TV, AppMode.PHONE_CONTROLLER))
        assertFalse(DeviceTypeClassifier.isModeAllowed(DeviceCategory.ANDROID_TV, AppMode.SOLO_PRACTICE))

        val tvHostResult = DeviceTypeClassifier.enforceAllowedMode(DeviceCategory.ANDROID_TV, AppMode.TV_HOST)
        assertEquals(AppMode.TV_HOST, tvHostResult.resolvedMode)
        assertFalse(tvHostResult.wasRestricted)

        val tvControllerRedirect = DeviceTypeClassifier.enforceAllowedMode(
            DeviceCategory.ANDROID_TV,
            AppMode.PHONE_CONTROLLER
        )
        assertEquals(AppMode.TV_HOST, tvControllerRedirect.resolvedMode)
        assertTrue(tvControllerRedirect.wasRestricted)

        val tvSoloRedirect = DeviceTypeClassifier.enforceAllowedMode(
            DeviceCategory.ANDROID_TV,
            AppMode.SOLO_PRACTICE
        )
        assertEquals(AppMode.TV_HOST, tvSoloRedirect.resolvedMode)
        assertTrue(tvSoloRedirect.wasRestricted)

        val tvNullResult = DeviceTypeClassifier.enforceAllowedMode(DeviceCategory.ANDROID_TV, null)
        assertNull(tvNullResult.resolvedMode)
        assertFalse(tvNullResult.wasRestricted)

        listOf(DeviceCategory.PHONE, DeviceCategory.TABLET, DeviceCategory.DESKTOP_OR_OTHER).forEach { category ->
            AppMode.entries.forEach { mode ->
                assertTrue("$category should allow $mode", DeviceTypeClassifier.isModeAllowed(category, mode))
                val access = DeviceTypeClassifier.enforceAllowedMode(category, mode)
                assertEquals(mode, access.resolvedMode)
                assertFalse(access.wasRestricted)
            }
        }
    }

    @Test
    fun defaultRecommendedModeAndRequestedModeParsing_workCorrectly() {
        assertEquals(AppMode.TV_HOST, DeviceTypeClassifier.defaultRecommendedMode(DeviceCategory.ANDROID_TV))
        assertEquals(AppMode.PHONE_CONTROLLER, DeviceTypeClassifier.defaultRecommendedMode(DeviceCategory.PHONE))
        assertEquals(AppMode.PHONE_CONTROLLER, DeviceTypeClassifier.defaultRecommendedMode(DeviceCategory.TABLET))
        assertEquals(AppMode.SOLO_PRACTICE, DeviceTypeClassifier.defaultRecommendedMode(DeviceCategory.DESKTOP_OR_OTHER))

        assertEquals(AppMode.TV_HOST, DeviceTypeClassifier.parseRequestedMode("tv"))
        assertEquals(AppMode.TV_HOST, DeviceTypeClassifier.parseRequestedMode("TV_HOST"))
        assertEquals(AppMode.TV_HOST, DeviceTypeClassifier.parseRequestedMode(" host "))
        assertEquals(AppMode.PHONE_CONTROLLER, DeviceTypeClassifier.parseRequestedMode("phone"))
        assertEquals(AppMode.PHONE_CONTROLLER, DeviceTypeClassifier.parseRequestedMode("controller"))
        assertEquals(AppMode.PHONE_CONTROLLER, DeviceTypeClassifier.parseRequestedMode("phone_controller"))
        assertEquals(AppMode.SOLO_PRACTICE, DeviceTypeClassifier.parseRequestedMode("solo"))
        assertEquals(AppMode.SOLO_PRACTICE, DeviceTypeClassifier.parseRequestedMode("arena"))
        assertEquals(AppMode.SOLO_PRACTICE, DeviceTypeClassifier.parseRequestedMode("solo_practice"))
        assertNull(DeviceTypeClassifier.parseRequestedMode(null))
        assertNull(DeviceTypeClassifier.parseRequestedMode("   "))
        assertNull(DeviceTypeClassifier.parseRequestedMode("unknown_mode"))
    }
}
