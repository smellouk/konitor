package com.smellouk.konitor.issues.detector

import com.smellouk.konitor.issues.CrashConfig
import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import platform.Foundation.NSException
import platform.Foundation.NSGetUncaughtExceptionHandler
import platform.Foundation.NSSetUncaughtExceptionHandler
import kotlin.concurrent.Volatile
import kotlin.random.Random

/**
 * The system keeps one uncaught exception handler per process, so all running detectors share it:
 * the first one installs it and the last one restores the previous handler.
 */
@OptIn(ExperimentalForeignApi::class)
internal class CrashDetector(private val config: CrashConfig) : IssueDetector {
    private var onIssue: ((Issue) -> Unit)? = null

    override fun start(pingIntervalMs: Long, onIssue: (Issue) -> Unit) {
        if (this in active) return
        this.onIssue = onIssue
        if (active.isEmpty()) {
            previousHandler = NSGetUncaughtExceptionHandler()
            NSSetUncaughtExceptionHandler(
                staticCFunction { exception: NSException? ->
                    if (exception != null) active.forEach { it.report(exception) }
                }
            )
        }
        active += this
    }

    override fun stop() {
        if (this !in active) return
        active -= this
        onIssue = null
        if (active.isEmpty()) {
            NSSetUncaughtExceptionHandler(previousHandler)
            previousHandler = null
        }
    }

    private fun report(ex: NSException) {
        onIssue?.invoke(
            Issue(
                id = "${IssueType.CRASH}_${Random.nextLong().toString(16)}",
                type = IssueType.CRASH,
                severity = config.severity,
                message = "${ex.name}: ${ex.reason.orEmpty()}",
                timestampMs = currentPlatformTimeMs(),
                stackTrace = ex.callStackSymbols.joinToString("\n"),
                details = mapOf("exceptionName" to (ex.name ?: ""))
            )
        )
    }

    private companion object {
        @Volatile
        private var active: List<CrashDetector> = emptyList()
        private var previousHandler: CPointer<CFunction<(NSException?) -> Unit>>? = null
    }
}
