package com.smellouk.konitor.issues.detector

import com.smellouk.konitor.issues.CrashConfig
import com.smellouk.konitor.issues.Issue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import platform.Foundation.NSException
import platform.Foundation.NSGetUncaughtExceptionHandler
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalForeignApi::class)
class CrashDetectorTest {
    private val original = NSGetUncaughtExceptionHandler()
    private val first = CrashDetector(CrashConfig())
    private val second = CrashDetector(CrashConfig())
    private val firstIssues = mutableListOf<Issue>()
    private val secondIssues = mutableListOf<Issue>()

    @AfterTest
    fun tearDown() {
        first.stop()
        second.stop()
    }

    @Test
    fun `every running detector should report a crash`() {
        first.start(0L) { firstIssues += it }
        second.start(0L) { secondIssues += it }

        crash()

        assertEquals(1, firstIssues.size)
        assertEquals(1, secondIssues.size)
    }

    @Test
    fun `stopping one detector should keep the other one running`() {
        first.start(0L) { firstIssues += it }
        second.start(0L) { secondIssues += it }

        second.stop()
        crash()

        assertEquals(1, firstIssues.size)
        assertEquals(0, secondIssues.size)
    }

    @Test
    fun `stopping the last detector should restore the previous handler`() {
        first.start(0L) { firstIssues += it }
        second.start(0L) { secondIssues += it }

        first.stop()
        second.stop()

        assertEquals(original, NSGetUncaughtExceptionHandler())
    }

    private fun crash() {
        NSGetUncaughtExceptionHandler()?.invoke(RaisedException())
    }

    // An exception that was never raised has no call stack.
    private class RaisedException : NSException("Test", "simulated crash", null) {
        override fun callStackSymbols(): List<*> = listOf("frame")
    }
}
