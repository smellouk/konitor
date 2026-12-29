package com.smellouk.konitordemo.cpu

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import com.smellouk.konitor.cpu.CpuInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.LoadGenerator
import com.smellouk.konitordemo.ui.MetricRowView
import com.smellouk.konitordemo.ui.ToggleLoadScreen
import com.smellouk.konitordemo.ui.spinCpu
import java.util.Locale

class CpuScreen : ToggleLoadScreen(R.layout.screen_cpu, R.id.cpuButton, R.string.cpu_start, R.string.cpu_stop) {

    private var rows: List<Pair<MetricRowView, (CpuInfo) -> Double>> = emptyList()
    private var status: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rows = listOf(
            view.row(R.id.cpuTotalRow, R.string.cpu_total, R.color.konitor_blue) to CpuInfo::totalUseRatio,
            view.row(R.id.cpuAppRow, R.string.cpu_app, R.color.konitor_green) to CpuInfo::appRatio,
            view.row(R.id.cpuUserRow, R.string.cpu_user, R.color.konitor_yellow) to CpuInfo::userRatio,
            view.row(R.id.cpuSystemRow, R.string.cpu_system, R.color.konitor_peach) to CpuInfo::systemRatio,
            view.row(R.id.cpuIoWaitRow, R.string.cpu_iowait, R.color.konitor_purple) to CpuInfo::ioWaitRatio
        )
        status = view.findViewById(R.id.cpuStatus)
    }

    override fun onDestroyView() {
        rows = emptyList()
        status = null
        super.onDestroyView()
    }

    override fun startLoad(load: LoadGenerator) = load.start(THREAD_COUNT, ::spinCpu)

    fun update(info: CpuInfo) {
        if (info == CpuInfo.UNSUPPORTED) {
            status?.setText(R.string.not_supported)
            return
        }
        status?.text = ""
        rows.forEach { (row, ratioOf) ->
            val ratio = ratioOf(info)
            row.fraction = ratio.toFloat()
            row.valueText = String.format(Locale.getDefault(), "%.1f%%", ratio * PERCENT)
        }
    }

    private fun View.row(@IdRes id: Int, @StringRes label: Int, @ColorRes barColor: Int): MetricRowView =
        findViewById<MetricRowView>(id).also {
            it.label = getString(label)
            it.barColor = color(barColor)
        }

    private companion object {
        const val THREAD_COUNT = 4
        const val PERCENT = 100
    }
}
