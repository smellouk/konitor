package com.smellouk.konitor.ui

import com.smellouk.konitor.Konitor
import com.smellouk.konitor.fps.FpsInfo
import com.smellouk.konitor.fps.FpsModule
import kotlinx.coroutines.flow.MutableStateFlow
import platform.Foundation.NSDate
import platform.Foundation.NSRunLoop
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate
import kotlin.concurrent.Volatile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

// tvOS only: iOS counts screen refreshes, and a bare test process has no screen.
class HostFpsTest {
    @Volatile
    private var samples = 0

    @AfterTest
    fun tearDown() = Konitor.clear()

    @Test
    fun `clearing the overlay should not stop the FPS module of the app`() {
        Konitor.install(FpsModule)
        Konitor.addInfoListener<FpsInfo> { if (it.fps > 0) samples++ }
        Konitor.start()
        val overlay = ModuleLifecycleManager(MutableStateFlow(KonitorUiState.EMPTY), FakePreferencesStore())
        overlay.initialise(KonitorUiSettings())
        waitForSamples()

        overlay.clear()
        waitForSamples()
        samples = 0
        waitForSamples()

        assertTrue(samples > 0)
    }

    private fun waitForSamples() {
        NSRunLoop.currentRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(WAIT_SECONDS))
    }

    private companion object {
        const val WAIT_SECONDS = 2.2
    }
}
