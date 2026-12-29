package com.smellouk.konitordemo.fps

import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.smellouk.konitor.fps.FpsInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.BottleneckScreen

/**
 * Passive screen: the Jank screen is what makes the frame rate drop. The drop is over before the
 * tab can be switched, so this screen also keeps the lowest value, including while it is hidden.
 */
class FpsScreen : BottleneckScreen(R.layout.screen_fps) {

    private var value: TextView? = null
    private var status: TextView? = null
    private var lowest: Int? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        value = view.findViewById(R.id.fpsValue)
        status = view.findViewById(R.id.fpsStatus)
        view.findViewById<View>(R.id.fpsResetButton).setOnClickListener {
            lowest = null
            status?.setText(R.string.waiting)
        }
    }

    override fun onDestroyView() {
        value = null
        status = null
        super.onDestroyView()
    }

    fun update(info: FpsInfo) {
        if (info == FpsInfo.UNSUPPORTED) {
            status?.setText(R.string.not_supported)
            return
        }
        val newLowest = minOf(lowest ?: info.fps, info.fps)
        lowest = newLowest
        status?.text = getString(R.string.fps_lowest, newLowest)
        value?.text = info.fps.toString()
        value?.setTextColor(
            color(
                when {
                    info.fps >= SMOOTH_FPS -> R.color.konitor_green
                    info.fps >= ACCEPTABLE_FPS -> R.color.konitor_yellow
                    else -> R.color.konitor_red
                }
            )
        )
    }

    private companion object {
        const val SMOOTH_FPS = 55
        const val ACCEPTABLE_FPS = 30
    }
}
