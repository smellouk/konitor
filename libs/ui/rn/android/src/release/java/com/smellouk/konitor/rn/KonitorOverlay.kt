package com.smellouk.konitor.rn

import android.content.Context

/**
 * Release builds do not contain the overlay. See the version in the debug source set.
 */
internal object KonitorOverlay {
    @Suppress("UNUSED_PARAMETER")
    fun show(context: Context) = Unit

    fun hide() = Unit
}
