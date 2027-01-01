package com.cosninja.darts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.cosninja.darts.device.DeviceCategory
import com.cosninja.darts.device.DeviceTypeClassifier
import com.cosninja.darts.i18n.AppLanguage
import com.cosninja.darts.i18n.AppLanguageManager
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.AppMode
import com.cosninja.darts.ui.mode.ModeSelectorScreen
import com.cosninja.darts.ui.phone.PhoneControllerScreen
import com.cosninja.darts.ui.solo.SoloPracticeScreen
import com.cosninja.darts.ui.theme.CosNinjaTheme
import com.cosninja.darts.ui.tv.TvHostScreen

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val detectedCategory = DeviceTypeClassifier.classify(this)
        val detectedDefaultMode = DeviceTypeClassifier.defaultRecommendedMode(detectedCategory)
        val persistedLanguage = AppLanguageManager.loadLanguage(this)
        val deepLinkRequestedMode = extractRequestedModeFromIntent(intent)
        val initialAccess = DeviceTypeClassifier.enforceAllowedMode(
            category = detectedCategory,
            requestedMode = deepLinkRequestedMode
        )

        setContent {
            CosNinjaTheme {
                var activeMode by rememberSaveable { mutableStateOf(initialAccess.resolvedMode) }
                var tvRestrictionNoticeVisible by rememberSaveable {
                    mutableStateOf(initialAccess.wasRestricted)
                }
                val deviceCategory = remember { detectedCategory }
                val defaultMode = remember { detectedDefaultMode }

                // Hard guard: even if saved instance state or a deep link restores a disallowed
                // mode on Android TV (Phone Controller / Local Solo), redirect back to TV Host.
                val accessCheck = DeviceTypeClassifier.enforceAllowedMode(deviceCategory, activeMode)
                LaunchedEffect(activeMode, deviceCategory) {
                    if (accessCheck.wasRestricted) {
                        activeMode = accessCheck.resolvedMode
                        tvRestrictionNoticeVisible = true
                    }
                }

                val onChangeLanguage: (AppLanguage) -> Unit = { chosen ->
                    if (chosen != persistedLanguage) {
                        AppLanguageManager.saveLanguage(this, chosen)
                        recreate()
                    }
                }

                when (accessCheck.resolvedMode) {
                    null -> ModeSelectorScreen(
                        deviceCategory = deviceCategory,
                        detectedDefaultMode = defaultMode,
                        selectedLanguage = persistedLanguage,
                        onSelectLanguage = onChangeLanguage,
                        onSelectMode = { chosen ->
                            val validated = DeviceTypeClassifier.enforceAllowedMode(deviceCategory, chosen)
                            activeMode = validated.resolvedMode
                            if (validated.wasRestricted) {
                                tvRestrictionNoticeVisible = true
                            }
                        }
                    )

                    AppMode.TV_HOST -> TvHostScreen(
                        isAndroidTvHost = deviceCategory == DeviceCategory.ANDROID_TV,
                        restrictionNotice = if (tvRestrictionNoticeVisible) {
                            UiText.Resource(R.string.tv_restricted_redirect_notice)
                        } else {
                            null
                        },
                        onDismissRestrictionNotice = { tvRestrictionNoticeVisible = false },
                        onSwitchMode = {
                            tvRestrictionNoticeVisible = false
                            activeMode = null
                        }
                    )

                    AppMode.PHONE_CONTROLLER -> PhoneControllerScreen(
                        onSwitchMode = { activeMode = null }
                    )

                    AppMode.SOLO_PRACTICE -> SoloPracticeScreen(
                        isDesktopDevice = deviceCategory == DeviceCategory.DESKTOP_OR_OTHER,
                        onSwitchMode = { activeMode = null }
                    )
                }
            }
        }
    }

    private fun extractRequestedModeFromIntent(intent: Intent?): AppMode? {
        if (intent == null) return null
        val extraMode = intent.getStringExtra(EXTRA_INITIAL_MODE)
        DeviceTypeClassifier.parseRequestedMode(extraMode)?.let { return it }
        val uriMode = intent.data?.getQueryParameter("mode") ?: intent.data?.lastPathSegment
        return DeviceTypeClassifier.parseRequestedMode(uriMode)
    }

    companion object {
        const val EXTRA_INITIAL_MODE = "com.cosninja.darts.extra.INITIAL_MODE"
    }
}
