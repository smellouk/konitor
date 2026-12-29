package com.smellouk.konitor.fps.repository.source

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime
import platform.posix.timespec
import kotlin.concurrent.Volatile

/** One timer for all FPS modules of the process: it runs as long as at least one of them listens. */
@OptIn(ExperimentalForeignApi::class)
internal object IosFpsTimer {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var job: Job? = null

    // Replaced, never mutated: the timer iterates it on a background thread.
    @Volatile
    private var frameListeners: List<(Long) -> Unit> = emptyList()

    fun start(listener: (Long) -> Unit) {
        if (listener !in frameListeners) frameListeners += listener
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive) {
                val now = currentTimeNanos()
                frameListeners.forEach { it(now) }
                delay(FRAME_INTERVAL_MS)
            }
        }
    }

    fun stop(listener: (Long) -> Unit) {
        frameListeners -= listener
        if (frameListeners.isNotEmpty()) return
        job?.cancel()
        job = null
    }

    private fun currentTimeNanos(): Long = memScoped {
        val ts = alloc<timespec>()
        clock_gettime(CLOCK_MONOTONIC.toUInt(), ts.ptr)
        ts.tv_sec * 1_000_000_000L + ts.tv_nsec
    }

    private const val FRAME_INTERVAL_MS = 1000L / 60L
}
