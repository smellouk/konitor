package com.smellouk.konitordemo.gc

import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.smellouk.konitor.gc.GcInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.LoadGenerator
import com.smellouk.konitordemo.ui.ToggleLoadScreen

class GcScreen : ToggleLoadScreen(R.layout.screen_gc, R.id.gcButton, R.string.gc_start, R.string.gc_stop) {

    private var recent: TextView? = null
    private var pauseRecent: TextView? = null
    private var total: TextView? = null
    private var pauseTotal: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recent = view.findViewById(R.id.gcRecent)
        pauseRecent = view.findViewById(R.id.gcPauseRecent)
        total = view.findViewById(R.id.gcTotal)
        pauseTotal = view.findViewById(R.id.gcPauseTotal)
    }

    override fun onDestroyView() {
        recent = null
        pauseRecent = null
        total = null
        pauseTotal = null
        super.onDestroyView()
    }

    override fun startLoad(load: LoadGenerator) = load.start { isActive ->
        while (isActive()) {
            churn(isActive)
            Thread.sleep(BURST_PAUSE_MS)
        }
    }

    fun update(info: GcInfo) {
        if (info == GcInfo.UNSUPPORTED) {
            recent?.setText(R.string.not_supported)
            return
        }
        recent?.text = getString(R.string.gc_recent, info.gcCountDelta)
        pauseRecent?.text = getString(R.string.gc_pause_recent, info.gcPauseMsDelta)
        total?.text = getString(R.string.gc_total, info.gcCount)
        pauseTotal?.text = getString(R.string.gc_pause_total, info.gcPauseMs)
    }

    private fun churn(isActive: () -> Boolean) {
        // Storing each array briefly keeps the allocation from being optimized away.
        val recentArrays = arrayOfNulls<ByteArray>(RETAINED_ARRAYS)
        var index = 0
        while (index < ARRAYS_PER_BURST && isActive()) {
            recentArrays[index % RETAINED_ARRAYS] = ByteArray(ARRAY_BYTES)
            index++
        }
    }

    private companion object {
        const val ARRAYS_PER_BURST = 200_000
        const val ARRAY_BYTES = 1024
        const val RETAINED_ARRAYS = 64
        const val BURST_PAUSE_MS = 200L
    }
}
