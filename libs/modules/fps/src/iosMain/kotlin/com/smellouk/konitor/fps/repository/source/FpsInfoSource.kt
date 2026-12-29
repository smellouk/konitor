package com.smellouk.konitor.fps.repository.source

import com.smellouk.konitor.fps.repository.FpsInfoDto

internal class FpsInfoSource {
    private val frameCounter = FrameCounter()
    private val frameListener: (Long) -> Unit = frameCounter::onFrame

    fun start() = IosFpsTimer.start(frameListener)

    fun stop() = IosFpsTimer.stop(frameListener)

    fun getFpsInfoDto(): FpsInfoDto = frameCounter.drain()
}
