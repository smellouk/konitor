package com.smellouk.konitor.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("IllegalIdentifier")
class SettingsRepositoryThrowTest {
    private val testScheduler = TestCoroutineScheduler()

    private val classToTest = SettingsRepository(
        ThrowingPreferencesStore(),
        StandardTestDispatcher(testScheduler)
    )

    @Test
    fun `should fall back to defaults when PreferencesStore throws on load`() {
        assertEquals(KonitorUiSettings(), classToTest.settings.value)
    }

    @Test
    fun `should not throw when PreferencesStore throws on updateSettings`() = runTest(testScheduler) {
        classToTest.updateSettings(KonitorUiSettings(showCpu = false))
        // Runs the save; runTest fails if it leaves an uncaught exception behind.
        advanceUntilIdle()

        assertFalse(classToTest.settings.value.showCpu)
    }
}
