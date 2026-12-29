package com.smellouk.konitor.ui

import com.smellouk.konitor.Konitor
import com.smellouk.konitor.cpu.CpuInfo
import com.smellouk.konitor.cpu.CpuModule
import kotlinx.coroutines.flow.MutableStateFlow
import platform.Foundation.NSDate
import platform.Foundation.NSRunLoop
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate
import kotlin.concurrent.Volatile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

class HostMonitoringTest {
    @Volatile
    private var samples = 0

    @AfterTest
    fun tearDown() = Konitor.clear()

    @Test
    fun `clearing the overlay should not stop the CPU module of the app`() {
        Konitor.install(CpuModule { intervalInMs = INTERVAL_MS })
        Konitor.addInfoListener<CpuInfo> { samples++ }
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
        const val INTERVAL_MS = 100L
        const val WAIT_SECONDS = 0.5
    }
}
