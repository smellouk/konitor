package com.smellouk.konitor.ui

/**
 * Structured notification payload built by [NotificationContentBuilder].
 * Each platform renders it natively — Android via RemoteViews + DecoratedCustomViewStyle,
 * iOS via UNMutableNotificationContent title/subtitle/body.
 */
internal data class NotificationContent(
    val title: String,
    val subtitle: String,
    val lines: List<NotificationLine>
)

internal sealed class NotificationLine {

    /** A performance metric with a 5-segment color bar (Activity tab). */
    data class Metric(
        val label: String,
        val value: String,
        val filledSegs: Int,
        val colorArgb: Int
    ) : NotificationLine()

    /** Plain text line — Events, Issues, empty state. */
    data class Text(
        val text: String,
        val colorArgb: Int = COLOR_NONE
    ) : NotificationLine()

    companion object {
        const val COLOR_NONE = 0
        // Konitor dark-mode palette (ARGB) — matches KonitorTheme.kt
        val COLOR_BLUE = 0xFF89B4FA.toInt() // CPU
        val COLOR_GREEN = 0xFFA6E3A1.toInt() // FPS
        val COLOR_PEACH = 0xFFFAB387.toInt() // RAM
        val COLOR_TEAL = 0xFF94E2D5.toInt() // Net
        val COLOR_MAUVE = 0xFFCBA6F7.toInt() // GPU
        val COLOR_RED = 0xFFF38BA8.toInt() // Critical / Error issues
        val COLOR_WARN = 0xFFFFA500.toInt() // Warning issues
        val COLOR_DIM = 0xFF45475A.toInt() // Empty bar segments
        val COLOR_SUB = 0xFFA6ADC8.toInt() // Labels
        val COLOR_TEXT = 0xFFCDD6F4.toInt() // Values
    }
}

/** One line for the collapsed notification, e.g. "CPU 23% • FPS 60 • RAM 412 MB". */
internal fun NotificationContent.summary(): String = lines.joinToString(" • ") { line ->
    when (line) {
        is NotificationLine.Metric -> "${line.label} ${line.value}"
        is NotificationLine.Text -> line.text
    }
}
