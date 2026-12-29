package com.smellouk.konitor.fps.repository.source

import com.smellouk.konitor.fps.repository.FpsInfoDto
import kotlin.test.Test
import kotlin.test.assertEquals

@Suppress("IllegalIdentifier")
class FrameCounterTest {
    private val classToTest = FrameCounter()

    @Test
    fun `drain should return INVALID when no frame was seen`() {
        assertEquals(FpsInfoDto.INVALID, classToTest.drain())
    }

    @Test
    fun `drain should return the frame count and the first and last timestamps`() {
        listOf(1L, 2L, 3L).forEach { classToTest.onFrame(it * NANOS_PER_SECOND) }

        val result = classToTest.drain()

        assertEquals(3, result.currentFrameCount)
        assertEquals(1.0, result.startFrameTimeInSeconds)
        assertEquals(3.0, result.currentFrameTimeInSeconds)
    }

    @Test
    fun `drain should start a new window`() {
        classToTest.onFrame(NANOS_PER_SECOND)
        classToTest.drain()

        assertEquals(FpsInfoDto.INVALID, classToTest.drain())
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
