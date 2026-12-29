package com.smellouk.konitor.issues.detector

/**
 * Measures how long the app takes to come to the foreground.
 *
 * - Cold start: from the moment monitoring began to the first resumed activity.
 * - Hot start: from an activity being created or started while the app has no visible
 *   activity, to an activity being resumed. Time spent in the background is never counted.
 *
 * Moving between activities of a visible app is not a start and yields no measurement.
 */
internal class StartTimer(private val monitoringStartMs: Long) {
    data class Measurement(val isCold: Boolean, val elapsedMs: Long)

    private var isColdPending = true
    private var visibleActivities = 0
    private var hotStartMs: Long? = null

    fun onCreated(nowMs: Long) = beginIfInBackground(nowMs)

    fun onStarted(nowMs: Long) {
        beginIfInBackground(nowMs)
        visibleActivities++
    }

    fun onResumed(nowMs: Long): Measurement? {
        val beganMs = hotStartMs
        hotStartMs = null
        if (isColdPending) {
            isColdPending = false
            return Measurement(isCold = true, elapsedMs = nowMs - monitoringStartMs)
        }
        return beganMs?.let { Measurement(isCold = false, elapsedMs = nowMs - it) }
    }

    fun onPaused() {
        // Paused before any resume was seen: monitoring began after the app was already up.
        isColdPending = false
    }

    fun onStopped() {
        // Activities started before monitoring began were never counted.
        visibleActivities = (visibleActivities - 1).coerceAtLeast(0)
    }

    fun onDestroyed() {
        // An activity that finished before becoming visible must not start the clock.
        if (visibleActivities == 0) hotStartMs = null
    }

    private fun beginIfInBackground(nowMs: Long) {
        if (visibleActivities == 0 && hotStartMs == null) hotStartMs = nowMs
    }
}
