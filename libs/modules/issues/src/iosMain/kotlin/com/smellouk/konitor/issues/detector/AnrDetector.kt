package com.smellouk.konitor.issues.detector

import com.smellouk.konitor.issues.AnrConfig
import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

internal class AnrDetector(private val config: AnrConfig) : IssueDetector {
    private var job: Job? = null

    override fun start(pingIntervalMs: Long, onIssue: (Issue) -> Unit) {
        if (job?.isActive == true) return
        val handler = CoroutineExceptionHandler { _, _ -> }
        job = CoroutineScope(Dispatchers.Default + SupervisorJob() + handler).launch {
            while (isActive) {
                val ping = launch(Dispatchers.Main) { }
                val responded = withTimeoutOrNull(config.thresholdMs) { ping.join() }
                if (responded == null) ping.cancel()
                if (responded == null && isActive) {
                    onIssue(
                        Issue(
                            id = "${IssueType.ANR}_${Random.nextLong().toString(HEX_RADIX)}",
                            type = IssueType.ANR,
                            severity = config.severity,
                            message = "Main run loop blocked for ≥${config.thresholdMs}ms",
                            timestampMs = currentPlatformTimeMs(),
                            durationMs = config.thresholdMs,
                            threadName = "main"
                        )
                    )
                }
                // Always pause, or a healthy main thread would be pinged in a busy loop.
                delay(pingIntervalMs)
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
    }

    private companion object {
        const val HEX_RADIX = 16
    }
}
