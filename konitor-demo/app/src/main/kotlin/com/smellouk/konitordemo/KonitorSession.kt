package com.smellouk.konitordemo

import com.smellouk.konitor.Konitor

/**
 * Ties the process-wide [Konitor] engine to one activity instance at a time.
 *
 * Android may deliver onStop and onDestroy of a finished activity after a new instance has already
 * been created. Calls made with an outdated token are ignored, so the old instance cannot stop or
 * clear what the new one installed.
 *
 * Main thread only.
 */
internal object KonitorSession {
    private var currentToken = 0
    private var isOpen = false
    private var isStarted = false

    /** Clears what a previous activity instance left behind. Install modules after this call. */
    fun open(): Int {
        close(currentToken)
        isOpen = true
        return ++currentToken
    }

    fun start(token: Int) {
        if (token != currentToken || isStarted) return
        isStarted = true
        Konitor.start()
    }

    fun stop(token: Int) {
        if (token != currentToken || !isStarted) return
        isStarted = false
        Konitor.stop()
    }

    fun close(token: Int) {
        if (token != currentToken || !isOpen) return
        stop(token)
        isOpen = false
        Konitor.clear()
    }
}
