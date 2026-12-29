package com.smellouk.konitordemo.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes

/** A screen whose single button starts and stops a background load. */
abstract class ToggleLoadScreen(
    @LayoutRes layout: Int,
    @IdRes private val buttonId: Int,
    @StringRes private val startText: Int,
    @StringRes private val stopText: Int
) : BottleneckScreen(layout) {

    private val load = LoadGenerator()
    private var button: Button? = null

    protected abstract fun startLoad(load: LoadGenerator)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        button = view.findViewById<Button>(buttonId).apply {
            setOnClickListener {
                if (load.isRunning) {
                    stopBottleneck()
                } else {
                    startLoad(load)
                    setText(stopText)
                }
            }
        }
    }

    override fun stopBottleneck() {
        load.stop()
        button?.setText(startText)
    }

    override fun onDestroyView() {
        button = null
        super.onDestroyView()
    }
}
