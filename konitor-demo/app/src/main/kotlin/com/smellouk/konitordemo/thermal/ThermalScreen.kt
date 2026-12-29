package com.smellouk.konitordemo.thermal

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import com.smellouk.konitor.thermal.ThermalInfo
import com.smellouk.konitor.thermal.ThermalState
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.LoadGenerator
import com.smellouk.konitordemo.ui.ToggleLoadScreen
import com.smellouk.konitordemo.ui.spinCpu

class ThermalScreen : ToggleLoadScreen(
    R.layout.screen_thermal,
    R.id.thermalButton,
    R.string.thermal_start,
    R.string.thermal_stop
) {
    private var state: TextView? = null
    private var throttling: TextView? = null
    private var temperature: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        state = view.findViewById(R.id.thermalState)
        throttling = view.findViewById(R.id.thermalThrottling)
        temperature = view.findViewById(R.id.thermalTemperature)
    }

    override fun onDestroyView() {
        state = null
        throttling = null
        temperature = null
        super.onDestroyView()
    }

    override fun startLoad(load: LoadGenerator) =
        load.start(Runtime.getRuntime().availableProcessors(), ::spinCpu)

    fun update(info: ThermalInfo) {
        state?.setTextColor(color(colorOf(info.state)))
        if (info.state == ThermalState.UNSUPPORTED) {
            state?.setText(R.string.not_supported)
            return
        }
        state?.text = info.state.name
        throttling?.setText(
            if (info.isThrottling) R.string.thermal_throttling_yes else R.string.thermal_throttling_no
        )
        temperature?.text = if (info.temperatureC < 0) {
            getString(R.string.unavailable)
        } else {
            getString(R.string.thermal_temperature, info.temperatureC)
        }
    }

    @ColorRes
    private fun colorOf(state: ThermalState): Int = when (state) {
        ThermalState.NONE -> R.color.konitor_green
        ThermalState.LIGHT -> R.color.konitor_teal
        ThermalState.MODERATE -> R.color.konitor_yellow
        ThermalState.SEVERE,
        ThermalState.CRITICAL,
        ThermalState.EMERGENCY,
        ThermalState.SHUTDOWN -> R.color.konitor_peach
        ThermalState.UNKNOWN,
        ThermalState.UNSUPPORTED -> R.color.konitor_subtext
    }
}
