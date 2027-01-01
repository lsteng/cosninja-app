package com.cosninja.darts

import com.cosninja.darts.analytics.FirebaseIdentityBinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseIdentityBinderTest {

    @Test
    fun bindOnStartup_passesRawAndroidIdVerbatim_toAnalyticsAndCrashlytics() {
        val rawSsaid = "9774d56d682e549c"
        val analyticsReceived = mutableListOf<String>()
        val crashlyticsReceived = mutableListOf<String>()

        val binder = FirebaseIdentityBinder(
            androidIdProvider = { rawSsaid },
            analyticsSink = { analyticsReceived.add(it) },
            crashlyticsSink = { crashlyticsReceived.add(it) }
        )

        val result = binder.bindOnStartup()

        assertEquals(rawSsaid, result.rawAndroidId)
        assertTrue(result.appliedToAnalytics)
        assertTrue(result.appliedToCrashlytics)
        assertEquals(listOf(rawSsaid), analyticsReceived)
        assertEquals(listOf(rawSsaid), crashlyticsReceived)
    }

    @Test
    fun bindOnStartup_preservesExactRawCharactersWithoutHashingOrTrimming() {
        val rawSsaid = "AbC0123456789xYz"
        val analyticsReceived = mutableListOf<String>()
        val crashlyticsReceived = mutableListOf<String>()

        val binder = FirebaseIdentityBinder(
            androidIdProvider = { rawSsaid },
            analyticsSink = { analyticsReceived.add(it) },
            crashlyticsSink = { crashlyticsReceived.add(it) }
        )

        val result = binder.bindOnStartup()

        assertEquals(rawSsaid, result.rawAndroidId)
        assertEquals(rawSsaid, analyticsReceived.single())
        assertEquals(rawSsaid, crashlyticsReceived.single())
    }

    @Test
    fun bindOnStartup_skipsNullEmptyAndBlankIds_withoutCallingSinksOrCrashing() {
        listOf<String?>(null, "", "   ", "\t\n").forEach { missingId ->
            val analyticsReceived = mutableListOf<String>()
            val crashlyticsReceived = mutableListOf<String>()

            val binder = FirebaseIdentityBinder(
                androidIdProvider = { missingId },
                analyticsSink = { analyticsReceived.add(it) },
                crashlyticsSink = { crashlyticsReceived.add(it) }
            )

            val result = binder.bindOnStartup()

            assertNull(result.rawAndroidId)
            assertFalse(result.appliedToAnalytics)
            assertFalse(result.appliedToCrashlytics)
            assertTrue(analyticsReceived.isEmpty())
            assertTrue(crashlyticsReceived.isEmpty())
        }
    }

    @Test
    fun bindOnStartup_handlesProviderAndSinkExceptionsSafely() {
        val analyticsReceived = mutableListOf<String>()
        val crashlyticsReceived = mutableListOf<String>()

        val throwingProviderBinder = FirebaseIdentityBinder(
            androidIdProvider = { throw SecurityException("denied") },
            analyticsSink = { analyticsReceived.add(it) },
            crashlyticsSink = { crashlyticsReceived.add(it) }
        )
        val providerResult = throwingProviderBinder.bindOnStartup()
        assertNull(providerResult.rawAndroidId)
        assertFalse(providerResult.appliedToAnalytics)
        assertFalse(providerResult.appliedToCrashlytics)
        assertTrue(analyticsReceived.isEmpty())
        assertTrue(crashlyticsReceived.isEmpty())

        val partialFailureBinder = FirebaseIdentityBinder(
            androidIdProvider = { "deadbeef12345678" },
            analyticsSink = { throw IllegalStateException("analytics unavailable") },
            crashlyticsSink = { crashlyticsReceived.add(it) }
        )
        val partialResult = partialFailureBinder.bindOnStartup()
        assertEquals("deadbeef12345678", partialResult.rawAndroidId)
        assertFalse(partialResult.appliedToAnalytics)
        assertTrue(partialResult.appliedToCrashlytics)
        assertEquals(listOf("deadbeef12345678"), crashlyticsReceived)
    }
}
