package com.cosninja.darts

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.cosninja.darts.i18n.AppLanguage
import com.cosninja.darts.i18n.AppLanguageManager
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.ui.tv.TvHostViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CosNinjaRobolectricTest {

    @Test
    fun appNameResourcesMatchEnglishAndTraditionalChinese() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val enContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ENGLISH)
        assertEquals("CosNinja Darts Master", enContext.getString(R.string.app_name))
        assertEquals("Solo 301", enContext.getString(R.string.game_mode_solo_301))

        val zhContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ZH_TW)
        assertEquals("CosNinja 飛鏢達人", zhContext.getString(R.string.app_name))
        assertEquals("單人 301", zhContext.getString(R.string.game_mode_solo_301))
    }

    @Test
    fun languagePreferencePersistsAndResolvesUiText() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(AppLanguage.SYSTEM, AppLanguageManager.loadLanguage(context))

        AppLanguageManager.saveLanguage(context, AppLanguage.ZH_TW)
        assertEquals(AppLanguage.ZH_TW, AppLanguageManager.loadLanguage(context))
        val zhWrapped = AppLanguageManager.wrapContext(context)
        val bustText = UiText.Resource(R.string.solo_banner_bust_fmt, 10, 18)
        assertEquals("爆鏢 BUST（-10）！回復 18 分", bustText.asString(zhWrapped))

        AppLanguageManager.saveLanguage(context, AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, AppLanguageManager.loadLanguage(context))
        val enWrapped = AppLanguageManager.wrapContext(context)
        assertEquals("BUST (-10)! Reverted to 18 pts", bustText.asString(enWrapped))
    }

    @Test
    fun countdownAiStringsAndNestedUiText_localizeInBothLanguages() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val enContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ENGLISH)
        assertEquals("Computer's Turn", enContext.getString(R.string.turn_ai_turn))
        assertEquals("1P vs AI", enContext.getString(R.string.countdown_match_vs_ai))
        val nestedBust = UiText.Resource(
            R.string.countdown_banner_bust_fmt,
            UiText.Resource(R.string.player_ai_label),
            10,
            8
        )
        assertEquals("P2 Computer AI BUST (-10)! Reverted to 8", nestedBust.asString(enContext))

        val zhContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ZH_TW)
        assertEquals("電腦回合", zhContext.getString(R.string.turn_ai_turn))
        assertEquals("單人 vs 電腦", zhContext.getString(R.string.countdown_match_vs_ai))
        assertEquals("P2 電腦 AI 爆鏢 BUST（-10）！回復 8 分", nestedBust.asString(zhContext))
    }

    @Test
    fun tvRestrictionAndDesktopStrings_localizeInEnglishAndTraditionalChinese() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val enContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ENGLISH)
        assertTrue(enContext.getString(R.string.mode_auto_hint_tv).contains("Android TV"))
        assertTrue(enContext.getString(R.string.tv_restricted_redirect_notice).contains("TV Host"))
        assertTrue(enContext.getString(R.string.mode_auto_hint_desktop).contains("Desktop"))
        assertTrue(enContext.getString(R.string.solo_desktop_controls_hint).contains("Space"))

        val zhContext = AppLanguageManager.applyLanguage(baseContext, AppLanguage.ZH_TW)
        assertTrue(zhContext.getString(R.string.mode_auto_hint_tv).contains("Android TV"))
        assertTrue(zhContext.getString(R.string.tv_restricted_redirect_notice).contains("電視主機"))
        assertTrue(zhContext.getString(R.string.mode_auto_hint_desktop).contains("電腦"))
        assertTrue(zhContext.getString(R.string.solo_desktop_controls_hint).contains("Enter"))
    }

    @Test
    fun tvHostViewModel_blocksLocalStandaloneThrowOnAndroidTv_andAllowsOnNonTv() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = TvHostViewModel(app)
        vm.selectGameMode(GameMode.SOLO_301)

        // On Android TV host, local standalone throwing must be strictly blocked.
        vm.setAndroidTvHost(true)
        vm.startSoloStandalone()
        assertEquals(MatchPhase.LOBBY, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.isLocalSoloActive)
        assertFalse(vm.uiState.value.canFireLocalTvDart)

        // On Phone / Tablet / Desktop acting as a host, local standalone throwing remains allowed.
        vm.setAndroidTvHost(false)
        vm.startSoloStandalone()
        assertEquals(MatchPhase.PLAYING, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.isLocalSoloActive)
        assertTrue(vm.uiState.value.canFireLocalTvDart)
    }

    @Test
    fun firebaseIdentityBinder_readsRawSettingsSecureAndroidId_andHandlesEmptySafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedRawId = "1122334455667788"
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
            expectedRawId
        )
        assertEquals(
            expectedRawId,
            com.cosninja.darts.analytics.FirebaseIdentityBinder.readRawAndroidId(context)
        )

        android.provider.Settings.Secure.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
            ""
        )
        val emptyResult = com.cosninja.darts.analytics.FirebaseIdentityBinder.bindFromContext(context)
        assertFalse(emptyResult.appliedToAnalytics)
        assertFalse(emptyResult.appliedToCrashlytics)
    }
}
