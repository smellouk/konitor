package com.smellouk.konitor.issues.detector

import com.smellouk.konitor.issues.CrashConfig
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@Suppress("IllegalIdentifier")
class CrashDetectorTest {
    private var originalHandler: Thread.UncaughtExceptionHandler? = null
    private var hostCrashes = 0
    private val hostHandler = Thread.UncaughtExceptionHandler { _, _ -> hostCrashes++ }

    private val classToTest = CrashDetector(CrashConfig())

    @BeforeTest
    fun setUp() {
        originalHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(hostHandler)
    }

    @AfterTest
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(originalHandler)
    }

    @Test
    fun `stop twice should keep the host handler`() {
        classToTest.start(INTERVAL_IN_MS) { }

        repeat(2) { classToTest.stop() }

        assertSame(hostHandler, Thread.getDefaultUncaughtExceptionHandler())
    }

    @Test
    fun `start twice should report a crash once`() {
        var issues = 0
        repeat(2) { classToTest.start(INTERVAL_IN_MS) { issues++ } }

        crash()

        assertEquals(1, issues)
        assertEquals(1, hostCrashes)
    }

    @Test
    fun `stop should not remove a handler installed after ours`() {
        classToTest.start(INTERVAL_IN_MS) { }
        val otherSdk = Thread.UncaughtExceptionHandler { _, _ -> }
        Thread.setDefaultUncaughtExceptionHandler(otherSdk)

        classToTest.stop()

        assertSame(otherSdk, Thread.getDefaultUncaughtExceptionHandler())
    }

    private fun crash() {
        Thread.getDefaultUncaughtExceptionHandler()
            ?.uncaughtException(Thread.currentThread(), IllegalStateException("boom"))
    }

    private companion object {
        const val INTERVAL_IN_MS = 1_000L
    }
}
