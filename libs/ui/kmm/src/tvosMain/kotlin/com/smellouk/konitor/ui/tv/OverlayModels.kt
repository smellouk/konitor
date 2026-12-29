package com.smellouk.konitor.ui.tv

/** Colour roles, resolved to real colours by [TvPalette]. */
internal enum class Tint { TEXT, SUBTEXT, BLUE, GREEN, PEACH, TEAL, RED, YELLOW, MAUVE }

/** One line of the chip, for example "CPU 12.0%". */
internal data class ChipLine(val label: String, val value: String, val tint: Tint)

/** One card of the Activity tab. */
internal data class MetricCard(
    val title: String,
    val value: String,
    val fraction: Float,
    val tint: Tint,
    val history: List<Float> = emptyList(),
    val extra: String = ""
)

/** What a list row shows. Rows are redrawn only when this changes. */
internal data class RowContent(
    val title: String,
    val value: String = "",
    val detail: String = "",
    val tint: Tint = Tint.TEXT,
    val indented: Boolean = false,
    val isHeader: Boolean = false
)

/** A list row and what happens when it is clicked. */
internal class OverlayRow(val content: RowContent, val onSelect: (() -> Unit)? = null)

internal enum class PanelTab(val title: String) {
    ACTIVITY("Activity"),
    EVENTS("Events"),
    ISSUES("Issues"),
    SETTINGS("Settings")
}
