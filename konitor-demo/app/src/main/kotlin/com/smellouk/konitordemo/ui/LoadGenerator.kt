package com.smellouk.konitordemo.ui

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs work on background threads until stopped. Every run has its own flag, so a quick stop and
 * start cannot revive the threads of the previous run.
 */
class LoadGenerator {
    private var active: AtomicBoolean? = null

    val isRunning: Boolean
        get() = active?.get() == true

    /** [work] must return soon after the function it receives starts returning false. */
    fun start(threadCount: Int = 1, work: (isActive: () -> Boolean) -> Unit) {
        stop()
        val flag = AtomicBoolean(true)
        active = flag
        repeat(threadCount) { index ->
            val thread = Thread({ work(flag::get) }, "demo-load-$index")
            thread.isDaemon = true
            thread.start()
        }
    }

    fun stop() {
        active?.set(false)
        active = null
    }
}
