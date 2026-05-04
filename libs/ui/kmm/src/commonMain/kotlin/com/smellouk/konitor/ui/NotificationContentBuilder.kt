package com.smellouk.konitor.ui

import com.smellouk.konitor.ui.compose.formatDp

/**
 * Builds the single-line notification body string surfaced by Phase 27 KonitorNotificationManager.
 *
 * The returned String is platform-agnostic — it is passed verbatim to
 * NotificationCompat.Builder.setContentText (Android) and UNMutableNotificationContent.body (iOS).
 *
 * Per UI-SPEC, output is hard-capped at 100 characters with a trailing `…` ellipsis if longer.
 */
internal object NotificationContentBuilder {

    private const val MAX_LEN = 100
    private const val SEP = " • "

    fun buildText(state: KonitorUiState, settings: KonitorUiSettings): String {
        val raw = when (settings.notificationTab) {
            NotificationTab.ACTIVITY -> buildActivity(state, settings)
            NotificationTab.EVENTS -> buildEvents(state)
            NotificationTab.ISSUES -> buildIssues(state)
        }
        return if (raw.length <= MAX_LEN) raw else raw.take(MAX_LEN - 1) + "…"
    }

    // D-05: CPU → FPS → Memory → Network → GPU; skip disabled or UNSUPPORTED modules.
    private fun buildActivity(s: KonitorUiState, cfg: KonitorUiSettings): String {
        val parts = buildList {
            if (cfg.cpuEnabled && !s.cpuUnsupported) {
                add("${s.cpuPercent.formatDp(0)}% CPU")
            }
            if (cfg.fpsEnabled) {
                add("${s.fps} FPS")
            }
            if (cfg.memoryEnabled) {
                add("${s.memoryUsedMb.formatDp(0)} MB")
            }
            if (cfg.networkEnabled && !s.networkUnsupported) {
                add("${s.downloadMbps.formatDp(1)} MB/s")
            }
            if (cfg.gpuEnabled && !s.gpuUnsupported && s.gpuUtilization >= 0f) {
                add("${s.gpuUtilization.formatDp(0)}% GPU")
            }
        }
        return if (parts.isEmpty()) "No metrics enabled" else parts.joinToString(SEP)
    }

    // D-06
    private fun buildEvents(s: KonitorUiState): String {
        val count = s.events.size
        if (count == 0) return "No events logged"
        val last = s.events.last()
        val dur = last.durationMs?.let { " ($it ms)" } ?: ""
        val plural = if (count == 1) "" else "s"
        return "$count event$plural • Last: ${last.name}$dur"
    }

    // D-07
    private fun buildIssues(s: KonitorUiState): String {
        val count = s.issues.size
        if (count == 0) return "No issues detected"
        val last = s.issues.last()
        val plural = if (count == 1) "" else "s"
        return "$count issue$plural • Last: ${last.message}"
    }
}
