package com.smellouk.konitor.ui

import com.smellouk.konitor.issues.Severity
import com.smellouk.konitor.ui.compose.formatDp
import kotlin.math.ceil

internal object NotificationContentBuilder {

    private const val TITLE = "Konitor"
    private const val NAME_MAX = 30
    private const val BAR_COUNT = 5
    private const val CPU_MAX = 100f
    private const val FPS_MAX = 60f
    private const val RAM_MAX_MB = 1024f
    private const val NET_MAX_MBPS = 10f
    private val EMPTY_LINE = listOf(NotificationLine.Text("No data"))

    fun build(state: KonitorUiState, settings: KonitorUiSettings): NotificationContent {
        val tabLabel = when (settings.notificationTab) {
            NotificationTab.ACTIVITY -> "Activity"
            NotificationTab.EVENTS -> "Events"
            NotificationTab.ISSUES -> "Issues"
        }
        val lines = when (settings.notificationTab) {
            NotificationTab.ACTIVITY -> buildActivityLines(state, settings)
            NotificationTab.EVENTS -> buildEventLines(state)
            NotificationTab.ISSUES -> buildIssueLines(state)
        }.ifEmpty { EMPTY_LINE }
        return NotificationContent(
            title = TITLE,
            subtitle = "● $tabLabel",
            lines = lines
        )
    }

    private fun buildActivityLines(
        s: KonitorUiState,
        cfg: KonitorUiSettings
    ): List<NotificationLine> = buildList {
        if (cfg.cpuEnabled && !s.cpuUnsupported) {
            add(NotificationLine.Metric(
                label = "CPU",
                value = "${s.cpuPercent.formatDp(0)}%",
                filledSegs = segs(s.cpuPercent, CPU_MAX),
                colorArgb = NotificationLine.COLOR_BLUE
            ))
        }
        if (cfg.fpsEnabled) {
            add(NotificationLine.Metric(
                label = "FPS",
                value = "${s.fps}",
                filledSegs = segs(s.fps.toFloat(), FPS_MAX),
                colorArgb = NotificationLine.COLOR_GREEN
            ))
        }
        if (cfg.memoryEnabled) {
            add(NotificationLine.Metric(
                label = "RAM",
                value = "${s.memoryUsedMb.formatDp(0)} MB",
                filledSegs = segs(s.memoryUsedMb, RAM_MAX_MB),
                colorArgb = NotificationLine.COLOR_PEACH
            ))
        }
        if (cfg.networkEnabled && !s.networkUnsupported) {
            add(NotificationLine.Metric(
                label = "Net",
                value = "${s.downloadMbps.formatDp(1)} MB/s",
                filledSegs = segs(s.downloadMbps, NET_MAX_MBPS),
                colorArgb = NotificationLine.COLOR_TEAL
            ))
        }
        if (cfg.gpuEnabled && !s.gpuUnsupported && s.gpuUtilization >= 0f) {
            add(NotificationLine.Metric(
                label = "GPU",
                value = "${s.gpuUtilization.formatDp(0)}%",
                filledSegs = segs(s.gpuUtilization, CPU_MAX),
                colorArgb = NotificationLine.COLOR_MAUVE
            ))
        }
    }

    private fun buildEventLines(s: KonitorUiState): List<NotificationLine> {
        val count = s.events.size
        if (count == 0) return emptyList()
        val last = s.events.first() // newest first
        val plural = if (count == 1) "" else "s"
        val dur = last.durationMs?.let { " ($it ms)" } ?: ""
        return listOf(
            NotificationLine.Text("$count event$plural"),
            NotificationLine.Text("Last: ${last.name.cap(NAME_MAX)}$dur")
        )
    }

    private fun buildIssueLines(s: KonitorUiState): List<NotificationLine> {
        val count = s.issues.size
        if (count == 0) return emptyList()
        val last = s.issues.first() // newest first
        val plural = if (count == 1) "" else "s"
        val color = when (last.severity) {
            Severity.CRITICAL, Severity.ERROR -> NotificationLine.COLOR_RED
            else -> NotificationLine.COLOR_WARN
        }
        return listOf(
            NotificationLine.Text("$count issue$plural"),
            NotificationLine.Text("Last: ${last.message.cap(NAME_MAX)}", color)
        )
    }

    /** 0–BAR_COUNT filled segments for a value relative to its max range. */
    private fun segs(value: Float, max: Float): Int =
        ceil((value / max) * BAR_COUNT.toDouble()).toInt().coerceIn(0, BAR_COUNT)

    private fun String.cap(max: Int): String =
        if (length <= max) this else take(max) + "…"
}
