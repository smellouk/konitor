package com.smellouk.konitor.ui.compose

import com.smellouk.konitor.issues.IssueType

private const val MS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_DAY = 86_400L

internal fun typeShortName(t: IssueType): String = when (t) {
    IssueType.ANR -> "ANR"
    IssueType.SLOW_COLD_START -> "COLD"
    IssueType.SLOW_WARM_START -> "WARM"
    IssueType.SLOW_HOT_START -> "HOT"
    IssueType.DROPPED_FRAME -> "JANK"
    IssueType.SLOW_SPAN -> "SPAN"
    IssueType.MEMORY_PRESSURE -> "MEM"
    IssueType.NEAR_OOM -> "OOM"
    IssueType.CRASH -> "CRASH"
    IssueType.STRICT_VIOLATION -> "STRICT"
}

internal fun typeDisplayName(t: IssueType): String = when (t) {
    IssueType.ANR -> "ANR — Application Not Responding"
    IssueType.SLOW_COLD_START -> "Slow Cold Start"
    IssueType.SLOW_WARM_START -> "Slow Warm Start"
    IssueType.SLOW_HOT_START -> "Slow Hot Start"
    IssueType.DROPPED_FRAME -> "Dropped Frames (Jank)"
    IssueType.SLOW_SPAN -> "Slow Spans"
    IssueType.MEMORY_PRESSURE -> "Memory Pressure"
    IssueType.NEAR_OOM -> "Near Out of Memory"
    IssueType.CRASH -> "Crashes"
    IssueType.STRICT_VIOLATION -> "Strict Mode Violations"
}

/** Time of day in UTC, as HH:MM:SS. */
internal fun fmtTime(ms: Long): String {
    val seconds = (ms / MS_PER_SECOND) % SECONDS_PER_DAY
    val hour = seconds / SECONDS_PER_HOUR
    val minute = seconds / SECONDS_PER_MINUTE % MINUTES_PER_HOUR
    return listOf(hour, minute, seconds % SECONDS_PER_MINUTE).joinToString(":") { it.toString().padStart(2, '0') }
}
