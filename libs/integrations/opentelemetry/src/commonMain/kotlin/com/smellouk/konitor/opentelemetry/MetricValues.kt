package com.smellouk.konitor.opentelemetry

import com.smellouk.konitor.api.Info

// Values are read from toString() so that this artifact does not depend on the metric modules.
// Each function returns null for a reading that must not be forwarded: the INVALID (-1) and
// UNSUPPORTED (-2) sentinels are negative, and no real reading is.

private const val PERCENT = 100f

// The exponent matters: a nearly idle CPU prints as 1.2E-4.
private const val NUMBER = "-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?"

private val firstNumber = Regex(NUMBER)
private val allocatedField = Regex("allocatedInMb=($NUMBER)")
private val maxField = Regex("maxMemoryInMb=($NUMBER)")

/** Total CPU usage in percent. `CpuInfo.totalUseRatio` is a ratio from 0 to 1. */
internal fun cpuPercent(info: Info): Float? = firstReading(info)?.let { it * PERCENT }

/** Frames per second. */
internal fun fpsValue(info: Info): Float? = firstReading(info)

/** Allocated heap as a percentage of the maximum heap. */
internal fun memoryPercent(info: Info): Float? {
    val text = info.toString()
    val allocated = allocatedField.find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: return null
    val max = maxField.find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: return null
    return if (allocated < 0f || max <= 0f) null else allocated / max * PERCENT
}

private fun firstReading(info: Info): Float? =
    firstNumber.find(info.toString())?.value?.toFloatOrNull()?.takeIf { it >= 0f }
