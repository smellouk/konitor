package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.thermal.ThermalState
import com.smellouk.konitor.ui.compose.formatDp

private const val KB_PER_MB = 1024f
private const val KB_DISPLAY_LIMIT_MB = 0.1f

@Suppress("MagicNumber")
internal fun thermalFraction(state: ThermalState): Float = when (state) {
    ThermalState.LIGHT -> 0.2f
    ThermalState.MODERATE -> 0.4f
    ThermalState.SEVERE -> 0.6f
    ThermalState.CRITICAL -> 0.8f
    ThermalState.EMERGENCY, ThermalState.SHUTDOWN -> 1f
    ThermalState.NONE, ThermalState.UNKNOWN, ThermalState.UNSUPPORTED -> 0f
}

internal fun ratio(value: Float, full: Float) = (value / full).coerceIn(0f, 1f)

internal fun percent(value: Float) = if (value < 0f) "—%" else "${value.formatDp(1)}%"

internal fun megabytes(value: Float) = "${value.formatDp(0)} MB"

internal fun networkRate(mbps: Float) =
    if (mbps < KB_DISPLAY_LIMIT_MB) "${(mbps * KB_PER_MB).formatDp(1)} KB/s" else "${mbps.formatDp(2)} MB/s"
