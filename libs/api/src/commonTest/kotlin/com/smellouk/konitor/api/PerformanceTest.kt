package com.smellouk.konitor.api

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verifyNoMoreCalls
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Suppress("IllegalIdentifier")
class PerformanceTest {
    private val watcher = mock<IWatcher<Info>>(MockMode.autofill)
    private val logger = mock<Logger>(MockMode.autofill)

    private lateinit var classToTest: Performance<Config, IWatcher<Info>, Info>

    @BeforeTest
    fun setup() {
        classToTest = Performance(watcher, logger)
    }

    @Test
    fun `initialize should return false when config_intervalInMs is bellow or equals to 0`() {
        val config = mockConfig(INVALID_INTERVAL_IN_MS)

        val result = classToTest.initialize(config, emptyList())

        assertFalse(result)
    }

    @Test
    fun `initialize should return true when finish initializing`() {
        val config = mockConfig()

        val result = classToTest.initialize(config, emptyList())

        assertTrue(result)
    }

    @Test
    fun `initialize should return true when its already initialized`() {
        val config = mockConfig()

        classToTest.initialize(config, LISTENERS_LIST)
        val result = classToTest.initialize(config, LISTENERS_LIST)

        assertTrue(result)
    }

    @Test
    fun `start should not start watcher when performance is not initialized`() {
        classToTest.start()

        verify(exactly(0)) { watcher.startWatching(any(), any(), any()) }
        verify { logger.log(any()) }
        verifyNoMoreCalls(watcher, logger)
    }

    @Test
    fun `start should start watcher when performance is initialized`() {
        classToTest.initialize(mockConfig(), LISTENERS_LIST)

        classToTest.start()

        verify(exactly(1)) { watcher.startWatching(INTERVAL_IN_MS, any(), any()) }
        verify(exactly(0)) { logger.log(any()) }
        verifyNoMoreCalls(watcher, logger)
    }

    @Test
    fun `stop should stop watcher`() {
        classToTest.stop()

        verify(exactly(1)) { watcher.stopWatching() }
        verify(exactly(0)) { watcher.startWatching(any(), any(), any()) }
        verify(exactly(0)) { logger.log(any()) }
        verifyNoMoreCalls(watcher, logger)
    }

    @Test
    fun `initialize again should use the latest config and listeners`() {
        val newListeners = listOf<InfoListener<Info>>({ })
        classToTest.initialize(mockConfig(), LISTENERS_LIST)
        classToTest.lastValidSampleAt = 1L
        classToTest.installedAt = 1L

        classToTest.initialize(mockConfig(NEW_INTERVAL_IN_MS), newListeners)

        assertEquals(0L, classToTest.lastValidSampleAt)
        assertEquals(0L, classToTest.installedAt)
        classToTest.start()
        verify(exactly(1)) { watcher.startWatching(NEW_INTERVAL_IN_MS, newListeners, any()) }
    }

    private fun mockConfig(interval: Long = INTERVAL_IN_MS): Config = mock<Config>().also {
        every { it.intervalInMs } returns interval
    }
}

private const val INTERVAL_IN_MS = 10L
private const val INVALID_INTERVAL_IN_MS = -1L
private val LISTENERS_LIST = emptyList<InfoListener<Info>>()
private const val NEW_INTERVAL_IN_MS = 20L
