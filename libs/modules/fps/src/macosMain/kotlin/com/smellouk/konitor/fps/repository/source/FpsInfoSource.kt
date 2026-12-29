package com.smellouk.konitor.fps.repository.source

import com.smellouk.konitor.fps.repository.FpsInfoDto

internal class FpsInfoSource {
    private val frameCounter = FrameCounter()

    internal val frameListener: (Long) -> Unit = frameCounter::onFrame

    init {
        MacosFpsTimer.setFrameListener(frameListener)
    }

    fun getFpsInfoDto(): FpsInfoDto {
        // The timer is shared and may have dropped this listener since: building another
        // FpsModule replaces it and clean() removes it. The polled source is the live one.
        MacosFpsTimer.setFrameListener(frameListener)
        return frameCounter.drain()
    }
}
