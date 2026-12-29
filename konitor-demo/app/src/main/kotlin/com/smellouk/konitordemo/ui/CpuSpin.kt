package com.smellouk.konitordemo.ui

import kotlin.math.sin

private const val ITERATIONS_PER_CHECK = 10_000

/** Keeps one core busy while [isActive] returns true. */
fun spinCpu(isActive: () -> Boolean) {
    var x = 1.0
    while (isActive()) {
        repeat(ITERATIONS_PER_CHECK) { x = sin(x + 1.0) }
    }
    CpuSpinSink.value = x
}

/** Publishing the result keeps the compiler from removing the loop as dead code. */
private object CpuSpinSink {
    @Volatile
    var value: Double = 0.0
}
