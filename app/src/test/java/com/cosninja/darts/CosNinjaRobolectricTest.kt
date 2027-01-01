package com.cosninja.darts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CosNinjaRobolectricTest {

    @Test
    fun appNameResourceMatchesSpec() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("CosNinja 飛鏢達人", context.getString(R.string.app_name))
    }
}
