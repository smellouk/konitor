package com.smellouk.konitordemo.jank

import android.os.Bundle
import android.view.Choreographer
import android.view.View
import android.widget.TextView
import com.smellouk.konitor.jank.JankInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.BottleneckScreen

class JankScreen : BottleneckScreen(R.layout.screen_jank) {

    private var dropped: TextView? = null
    private var ratio: TextView? = null
    private var worst: TextView? = null

    private var framesToBlock = 0

    // Blocking inside a frame callback makes the delay part of that frame's duration, which is what
    // FrameMetrics reports. Blocking in the click handler would run between frames instead.
    private val blockFrame = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            busyWait()
            view?.invalidate()
            framesToBlock--
            if (framesToBlock > 0) Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dropped = view.findViewById(R.id.jankDropped)
        ratio = view.findViewById(R.id.jankRatio)
        worst = view.findViewById(R.id.jankWorst)
        view.findViewById<View>(R.id.jankButton).setOnClickListener {
            stopBottleneck()
            framesToBlock = JANKY_FRAME_COUNT
            Choreographer.getInstance().postFrameCallback(blockFrame)
        }
    }

    override fun onDestroyView() {
        dropped = null
        ratio = null
        worst = null
        super.onDestroyView()
    }

    override fun stopBottleneck() {
        framesToBlock = 0
        Choreographer.getInstance().removeFrameCallback(blockFrame)
    }

    fun update(info: JankInfo) {
        if (info == JankInfo.UNSUPPORTED) {
            dropped?.setText(R.string.not_supported)
            return
        }
        dropped?.text = getString(R.string.jank_dropped, info.droppedFrames)
        ratio?.text = getString(R.string.jank_ratio, info.jankyFrameRatio * PERCENT)
        worst?.text = getString(R.string.jank_worst, info.worstFrameMs)
    }

    private fun busyWait() {
        val end = System.nanoTime() + BLOCK_NANOS
        var now = System.nanoTime()
        while (now < end) now = System.nanoTime()
    }

    private companion object {
        const val BLOCK_NANOS = 200_000_000L

        // Konitor reports a DROPPED_FRAME issue after three slow frames in a row.
        const val JANKY_FRAME_COUNT = 5
        const val PERCENT = 100
    }
}
