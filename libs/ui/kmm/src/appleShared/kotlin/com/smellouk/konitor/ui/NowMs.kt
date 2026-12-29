package com.smellouk.konitor.ui

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.time

private const val MILLIS_PER_SECOND = 1000L

@OptIn(ExperimentalForeignApi::class)
internal actual fun nowMs(): Long = time(null) * MILLIS_PER_SECOND
