package com.smellouk.konitor.rn

internal actual fun generateId(): String = randomId()

internal actual fun currentTimeMs(): Long = dateNow().toLong()

// Kotlin/Wasm accepts js(...) only as the whole body of a top-level function.
private fun randomId(): String = js("Math.random().toString(36).slice(2, 11)")

private fun dateNow(): Double = js("Date.now()")
