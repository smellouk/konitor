package com.smellouk.konitor.issues.detector

import com.smellouk.konitor.issues.detector.StartTimer.Measurement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@Suppress("IllegalIdentifier", "MagicNumber")
class StartTimerTest {
    private val timer = StartTimer(monitoringStartMs = 1_000L)

    private fun coldStart() {
        timer.onCreated(1_100L)
        timer.onStarted(1_200L)
        timer.onResumed(1_300L)
    }

    @Test
    fun `cold start is measured from the start of monitoring`() {
        timer.onCreated(1_100L)
        timer.onStarted(1_200L)

        assertEquals(Measurement(isCold = true, elapsedMs = 300L), timer.onResumed(1_300L))
    }

    @Test
    fun `time in the background is not part of a hot start`() {
        coldStart()
        timer.onPaused()
        timer.onStopped()

        timer.onStarted(600_000L)

        assertEquals(Measurement(isCold = false, elapsedMs = 50L), timer.onResumed(600_050L))
    }

    @Test
    fun `resuming after a dialog or permission prompt is not a start`() {
        coldStart()
        timer.onPaused()

        assertNull(timer.onResumed(60_000L))
    }

    @Test
    fun `moving to another activity is not a start`() {
        coldStart()
        timer.onPaused()
        timer.onCreated(2_000L)
        timer.onStarted(2_100L)

        assertNull(timer.onResumed(9_000L))
    }

    @Test
    fun `no cold start is reported when monitoring began after the app was up`() {
        timer.onPaused()
        timer.onStopped()
        timer.onStarted(17_000L)

        assertEquals(Measurement(isCold = false, elapsedMs = 20L), timer.onResumed(17_020L))
    }

    @Test
    fun `an activity that never became visible does not start the clock`() {
        coldStart()
        timer.onPaused()
        timer.onStopped()
        timer.onCreated(5_000L)
        timer.onDestroyed()

        timer.onStarted(90_000L)

        assertEquals(Measurement(isCold = false, elapsedMs = 10L), timer.onResumed(90_010L))
    }
}
