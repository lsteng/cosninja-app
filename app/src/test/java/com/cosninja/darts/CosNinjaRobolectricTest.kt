package com.cosninja.darts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.cosninja.darts.i18n.AppLanguage
import com.cosninja.darts.i18n.AppLanguageManager
import com.cosninja.darts.i18n.UiText
import org.junit.Assert.assertEquals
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
}
