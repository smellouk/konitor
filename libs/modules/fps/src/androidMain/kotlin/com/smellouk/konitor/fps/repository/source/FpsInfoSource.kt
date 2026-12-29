package com.smellouk.konitor.fps.repository.source

import com.smellouk.konitor.fps.repository.FpsInfoDto

internal class FpsInfoSource(private val choreographer: FpsChoreographer) {
    private val frameCounter = FrameCounter()

    // Visible only for testing
    internal val frameListener: FpsChoreographerFrameListener = frameCounter::onFrame

    init {
        choreographer.setFrameListener(frameListener)
    }

    fun getFpsInfoDto(): FpsInfoDto {
        // The timer is shared and may have dropped this listener since: building another
        // FpsModule replaces it and clean() removes it. The polled source is the live one.
        choreographer.setFrameListener(frameListener)
        return frameCounter.drain()
    }
}
