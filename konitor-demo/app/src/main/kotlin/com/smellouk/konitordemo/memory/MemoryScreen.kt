package com.smellouk.konitordemo.memory

import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.smellouk.konitor.memory.MemoryInfo
import com.smellouk.konitor.memory.MemoryInfo.HeapMemoryInfo
import com.smellouk.konitor.memory.MemoryInfo.PssInfo
import com.smellouk.konitor.memory.MemoryInfo.RamInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.BottleneckScreen
import com.smellouk.konitordemo.ui.MetricRowView
import java.util.Locale

class MemoryScreen : BottleneckScreen(R.layout.screen_memory) {

    private val leaked = mutableListOf<ByteArray>()

    private var heapRow: MetricRowView? = null
    private var heapDetail: TextView? = null
    private var ramRow: MetricRowView? = null
    private var ramDetail: TextView? = null
    private var pss: TextView? = null
    private var leakedLabel: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        heapRow = view.findViewById<MetricRowView>(R.id.memoryHeapRow).apply {
            label = getString(R.string.memory_heap)
            barColor = color(R.color.konitor_green)
        }
        ramRow = view.findViewById<MetricRowView>(R.id.memoryRamRow).apply {
            label = getString(R.string.memory_ram)
            barColor = color(R.color.konitor_blue)
        }
        heapDetail = view.findViewById(R.id.memoryHeapDetail)
        ramDetail = view.findViewById(R.id.memoryRamDetail)
        pss = view.findViewById(R.id.memoryPss)
        leakedLabel = view.findViewById(R.id.memoryLeaked)
        showLeaked(limitReached = false)
        view.findViewById<View>(R.id.memoryAllocButton).setOnClickListener { leak() }
        view.findViewById<View>(R.id.memoryReleaseButton).setOnClickListener { release() }
    }

    override fun onDestroyView() {
        heapRow = null
        heapDetail = null
        ramRow = null
        ramDetail = null
        pss = null
        leakedLabel = null
        super.onDestroyView()
    }

    override fun stopBottleneck() {
        if (leaked.isNotEmpty()) release()
    }

    fun update(info: MemoryInfo) {
        if (info == MemoryInfo.UNSUPPORTED) {
            heapDetail?.setText(R.string.not_supported)
            return
        }
        showHeap(info.heapMemoryInfo)
        showRam(info.ramInfo)
        showPss(info.pssInfo)
    }

    private fun leak() {
        val runtime = Runtime.getRuntime()
        val used = runtime.totalMemory() - runtime.freeMemory()
        val fits = used + CHUNK_BYTES <= runtime.maxMemory() * MAX_HEAP_FRACTION
        if (fits) leaked.add(ByteArray(CHUNK_BYTES))
        showLeaked(limitReached = !fits)
    }

    @Suppress("ExplicitGarbageCollectionCall")
    private fun release() {
        leaked.clear()
        // Makes the drop visible in the next sample instead of at the next natural collection.
        System.gc()
        showLeaked(limitReached = false)
    }

    private fun showLeaked(limitReached: Boolean) {
        val label = leakedLabel ?: return
        val text = if (limitReached) R.string.memory_limit else R.string.memory_leaked
        label.text = getString(text, leaked.size * CHUNK_MB)
    }

    private fun showHeap(heap: HeapMemoryInfo) {
        if (heap.maxMemoryInMb <= 0f) return
        heapRow?.showFraction(heap.allocatedInMb / heap.maxMemoryInMb)
        heapDetail?.text = getString(R.string.memory_of, heap.allocatedInMb, heap.maxMemoryInMb)
    }

    private fun showRam(ram: RamInfo) {
        if (ram.totalRamInMb <= 0f) return
        val used = ram.totalRamInMb - ram.availableRamInMb
        ramRow?.showFraction(used / ram.totalRamInMb)
        val detail = getString(R.string.memory_of, used, ram.totalRamInMb)
        ramDetail?.text = if (ram.isLowMemory) "$detail\n${getString(R.string.memory_low)}" else detail
    }

    private fun showPss(info: PssInfo) {
        pss?.text = if (info.totalPssInMb < 0f) {
            getString(R.string.unavailable)
        } else {
            getString(
                R.string.memory_pss,
                info.totalPssInMb,
                info.dalvikPssInMb,
                info.nativePssInMb,
                info.otherPssInMb
            )
        }
    }

    private companion object {
        const val CHUNK_MB = 32
        const val CHUNK_BYTES = CHUNK_MB * 1024 * 1024
        const val MAX_HEAP_FRACTION = 0.75
    }
}

private const val PERCENT = 100

private fun MetricRowView.showFraction(value: Float) {
    fraction = value
    valueText = String.format(Locale.getDefault(), "%.0f%%", value * PERCENT)
}
