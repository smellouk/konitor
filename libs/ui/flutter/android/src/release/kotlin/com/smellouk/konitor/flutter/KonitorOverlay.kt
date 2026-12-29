package com.smellouk.konitor.flutter

import android.app.Activity

/**
 * Release builds do not contain the overlay. See the version in the debug source set.
 */
@Suppress("UNUSED_PARAMETER")
internal object KonitorOverlay {
    fun show(activity: Activity?) = Unit

    fun hide(activity: Activity?) = Unit

    fun reattachEventListener() = Unit
}
