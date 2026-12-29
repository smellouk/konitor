package com.smellouk.konitor.firebase

import cocoapods.FirebaseCrashlytics.FIRCrashlytics
import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
internal actual fun recordLog(message: String) {
    try {
        FIRCrashlytics.crashlytics().log(message)
    } catch (_: Throwable) {
        // Crashlytics not initialized or unavailable; swallow per integration contract.
    }
}
