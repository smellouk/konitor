package com.smellouk.konitor.fps.repository.source

import com.smellouk.konitor.api.nanosToSeconds
import com.smellouk.konitor.fps.repository.FpsInfoDto
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Counts the frames seen since the last [drain].
 *
 * Frames arrive on the frame-timer thread while the watcher drains from another one, so count
 * and timestamps are swapped as a single immutable value: a frame is never lost or half-reset.
 */
@OptIn(ExperimentalAtomicApi::class)
internal class FrameCounter {
    private val window = AtomicReference<FrameWindow?>(null)

    fun onFrame(frameTimeNanos: Long) {
        do {
            val current = window.load()
            val next = FrameWindow(
                count = (current?.count ?: 0) + 1,
                startNanos = current?.startNanos ?: frameTimeNanos,
                currentNanos = frameTimeNanos
            )
        } while (!window.compareAndSet(current, next))
    }

    fun drain(): FpsInfoDto = window.exchange(null)?.let { frames ->
        FpsInfoDto(
            currentFrameCount = frames.count,
            startFrameTimeInSeconds = frames.startNanos.nanosToSeconds(),
            currentFrameTimeInSeconds = frames.currentNanos.nanosToSeconds()
        )
    } ?: FpsInfoDto.INVALID

    private class FrameWindow(val count: Int, val startNanos: Long, val currentNanos: Long)
}
