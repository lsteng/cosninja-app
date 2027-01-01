package com.cosninja.darts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.cosninja.darts.model.AppMode
import com.cosninja.darts.network.NetworkUtils
import com.cosninja.darts.ui.mode.ModeSelectorScreen
import com.cosninja.darts.ui.phone.PhoneControllerScreen
import com.cosninja.darts.ui.theme.CosNinjaTheme
import com.cosninja.darts.ui.tv.TvHostScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val detectedDefaultMode = if (NetworkUtils.isAndroidTv(this)) {
            AppMode.TV_HOST
        } else {
            AppMode.PHONE_CONTROLLER
        }

        setContent {
            CosNinjaTheme {
                var activeMode by rememberSaveable { mutableStateOf<AppMode?>(null) }
                val defaultMode = remember { detectedDefaultMode }

                when (activeMode) {
                    null -> ModeSelectorScreen(
                        detectedDefaultMode = defaultMode,
                        onSelectMode = { chosen -> activeMode = chosen }
                    )

                    AppMode.TV_HOST -> TvHostScreen(
                        onSwitchMode = { activeMode = null }
                    )

                    AppMode.PHONE_CONTROLLER -> PhoneControllerScreen(
                        onSwitchMode = { activeMode = null }
                    )
                }
            }
        }
    }
}
