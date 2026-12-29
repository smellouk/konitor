package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.Severity
import com.smellouk.konitor.ui.EventEntry
import com.smellouk.konitor.ui.compose.fmtTime
import com.smellouk.konitor.ui.compose.typeDisplayName

/** Keeps the lists quick to redraw and to scroll with a remote. */
internal const val MAX_LIST_ROWS = 100

private const val SLOW_EVENT_MS = 500L
private const val VERY_SLOW_EVENT_MS = 2_000L
private const val MS_PER_SECOND = 1_000L
private const val MS_PER_MINUTE = 60_000L

/** Lines of a stack trace per row, so that a long one scrolls row by row. */
private const val STACK_LINES_PER_ROW = 8

internal fun eventRows(events: List<EventEntry>, nowMs: Long, onClear: () -> Unit): List<OverlayRow> {
    if (events.isEmpty()) return listOf(header("No events yet"))
    return buildList {
        add(header(countLabel(events.size, "event")))
        events.take(MAX_LIST_ROWS).forEach { event ->
            add(
                OverlayRow(
                    RowContent(
                        title = event.name,
                        value = event.durationMs?.let { "$it ms" } ?: "instant",
                        detail = age(nowMs - event.receivedAtMs),
                        tint = eventTint(event.durationMs)
                    )
                )
            )
        }
        add(OverlayRow(RowContent("Clear events", tint = Tint.RED), onClear))
    }
}

internal fun issueRows(issues: List<Issue>, onOpen: (Issue) -> Unit, onClear: () -> Unit): List<OverlayRow> {
    if (issues.isEmpty()) return listOf(header("No issues detected"))
    return buildList {
        add(header(countLabel(issues.size, "issue")))
        issues.take(MAX_LIST_ROWS).forEach { issue ->
            add(
                OverlayRow(
                    RowContent(
                        title = typeDisplayName(issue.type),
                        value = fmtTime(issue.timestampMs),
                        detail = issue.message,
                        tint = severityTint(issue.severity)
                    )
                ) { onOpen(issue) }
            )
        }
        add(OverlayRow(RowContent("Clear issues", tint = Tint.RED), onClear))
    }
}

internal fun issueDetailRows(issue: Issue, onBack: () -> Unit): List<OverlayRow> = buildList {
    val tint = severityTint(issue.severity)
    add(OverlayRow(RowContent("Back to issues", tint = Tint.BLUE), onBack))
    add(OverlayRow(RowContent(typeDisplayName(issue.type), issue.severity.name, issue.message, tint)))
    add(OverlayRow(RowContent("Time", fmtTime(issue.timestampMs))))
    issue.durationMs?.let { add(OverlayRow(RowContent("Duration", "$it ms"))) }
    issue.threadName?.let { add(OverlayRow(RowContent("Thread", it))) }
    issue.details.forEach { (key, value) -> add(OverlayRow(RowContent(key, detail = value))) }
    issue.stackTrace?.takeIf { it.isNotBlank() }?.let { trace ->
        add(header("Stack trace"))
        trace.trim().lines().chunked(STACK_LINES_PER_ROW).forEach { lines ->
            add(OverlayRow(RowContent(title = "", detail = lines.joinToString("\n"))))
        }
    }
}

internal fun header(title: String) = OverlayRow(RowContent(title, tint = Tint.SUBTEXT, isHeader = true))

private fun countLabel(count: Int, noun: String): String {
    val total = "$count $noun${if (count == 1) "" else "s"}"
    return if (count > MAX_LIST_ROWS) "$total, newest $MAX_LIST_ROWS shown" else total
}

private fun age(ms: Long) = when {
    ms < MS_PER_SECOND -> "just now"
    ms < MS_PER_MINUTE -> "${ms / MS_PER_SECOND}s ago"
    else -> "${ms / MS_PER_MINUTE}m ago"
}

private fun eventTint(durationMs: Long?) = when {
    durationMs == null -> Tint.BLUE
    durationMs >= VERY_SLOW_EVENT_MS -> Tint.RED
    durationMs >= SLOW_EVENT_MS -> Tint.YELLOW
    else -> Tint.TEAL
}

private fun severityTint(severity: Severity) = when (severity) {
    Severity.CRITICAL -> Tint.RED
    Severity.ERROR -> Tint.PEACH
    Severity.WARNING -> Tint.YELLOW
    Severity.INFO -> Tint.GREEN
}
