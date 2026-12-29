package com.smellouk.konitor.issues.detector

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import com.smellouk.konitor.issues.SlowStartConfig
import kotlin.random.Random

internal class SlowStartDetector(
    private val config: SlowStartConfig,
    private val application: Application
) : IssueDetector {
    private var callbacks: Application.ActivityLifecycleCallbacks? = null

    override fun start(pingIntervalMs: Long, onIssue: (Issue) -> Unit) {
        val timer = StartTimer(currentPlatformTimeMs())

        callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                val measured = timer.onResumed(currentPlatformTimeMs()) ?: return
                val type = if (measured.isCold) IssueType.SLOW_COLD_START else IssueType.SLOW_HOT_START
                val threshold = if (measured.isCold) config.coldStartThresholdMs else config.hotStartThresholdMs
                if (measured.elapsedMs > threshold) {
                    onIssue(buildIssue(type, measured.elapsedMs, threshold, config))
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) =
                timer.onCreated(currentPlatformTimeMs())

            override fun onActivityStarted(activity: Activity) = timer.onStarted(currentPlatformTimeMs())
            override fun onActivityPaused(activity: Activity) = timer.onPaused()
            override fun onActivityStopped(activity: Activity) = timer.onStopped()
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) = timer.onDestroyed()
        }.also { application.registerActivityLifecycleCallbacks(it) }
    }

    override fun stop() {
        callbacks?.let { application.unregisterActivityLifecycleCallbacks(it) }
        callbacks = null
    }

    private fun buildIssue(type: IssueType, elapsed: Long, threshold: Long, config: SlowStartConfig) = Issue(
        id = "${type}_${Random.nextLong().toString(16)}",
        type = type,
        severity = config.severity,
        message = "${type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }} took ${elapsed}ms (threshold: ${threshold}ms)",
        timestampMs = currentPlatformTimeMs(),
        durationMs = elapsed,
        details = mapOf("threshold" to "${threshold}ms")
    )
}
