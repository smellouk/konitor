package com.smellouk.konitordemo.issues

import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueSpans
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.BottleneckScreen
import com.smellouk.konitordemo.ui.LoadGenerator

class IssuesScreen : BottleneckScreen(R.layout.screen_issues) {

    private val issues = mutableListOf<Issue>()
    private val memoryPressure = LoadGenerator()

    private var list: RecyclerView? = null
    private var empty: View? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        empty = view.findViewById(R.id.issuesEmpty)
        list = view.findViewById<RecyclerView>(R.id.issuesList).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = IssueAdapter(issues)
        }
        showEmptyState()

        view.findViewById<View>(R.id.issuesAnrButton).setOnClickListener { Thread.sleep(ANR_BLOCK_MS) }
        view.findViewById<View>(R.id.issuesCrashButton).setOnClickListener { crashInBackground() }
        view.findViewById<View>(R.id.issuesMemoryButton).setOnClickListener {
            memoryPressure.start(work = ::fillHeap)
        }
        view.findViewById<View>(R.id.issuesSpanButton).setOnClickListener { runSlowSpan() }
        view.findViewById<View>(R.id.issuesClearButton).setOnClickListener { clear() }
    }

    override fun onDestroyView() {
        list?.adapter = null
        list = null
        empty = null
        super.onDestroyView()
    }

    override fun stopBottleneck() = memoryPressure.stop()

    /** Must be called on the main thread. */
    fun addIssue(issue: Issue) {
        issues.add(0, issue)
        list?.adapter?.notifyItemInserted(0)
        if (issues.size > MAX_ISSUES) {
            issues.removeAt(issues.lastIndex)
            list?.adapter?.notifyItemRemoved(issues.size)
        }
        list?.scrollToPosition(0)
        showEmptyState()
    }

    private fun clear() {
        val count = issues.size
        issues.clear()
        list?.adapter?.notifyItemRangeRemoved(0, count)
        showEmptyState()
    }

    private fun showEmptyState() {
        empty?.visibility = if (issues.isEmpty()) View.VISIBLE else View.GONE
    }

    private companion object {
        const val MAX_ISSUES = 100

        // At least twice AnrConfig.thresholdMs, see MainActivity.
        const val ANR_BLOCK_MS = 6_000L
    }
}

private const val SPAN_THRESHOLD_MS = 500L
private const val SPAN_DURATION_MS = 1_500L
private const val PRESSURE_CHUNK_BYTES = 1024 * 1024
private const val PRESSURE_HOLD_MS = 6_000L
private const val PRESSURE_REFILL_MS = 200L

// Above the 80 percent warning threshold of MemoryPressureConfig, with room left to avoid an OOM.
private const val PRESSURE_HEAP_FRACTION = 0.85

private fun crashInBackground() {
    Thread { error("Demo crash triggered from the Issues screen") }.start()
}

private fun runSlowSpan() {
    Thread {
        IssueSpans.measure("demo-background-op", thresholdMs = SPAN_THRESHOLD_MS) {
            Thread.sleep(SPAN_DURATION_MS)
        }
    }.start()
}

/** Holds the heap above the warning threshold long enough for the detector's two-second poll. */
private fun fillHeap(isActive: () -> Boolean) {
    val runtime = Runtime.getRuntime()
    val target = (runtime.maxMemory() * PRESSURE_HEAP_FRACTION).toLong()
    val chunks = mutableListOf<ByteArray>()
    val end = SystemClock.elapsedRealtime() + PRESSURE_HOLD_MS
    while (isActive() && SystemClock.elapsedRealtime() < end) {
        while (isActive() && runtime.totalMemory() - runtime.freeMemory() < target) {
            chunks.add(ByteArray(PRESSURE_CHUNK_BYTES))
        }
        Thread.sleep(PRESSURE_REFILL_MS)
    }
    chunks.clear()
}
