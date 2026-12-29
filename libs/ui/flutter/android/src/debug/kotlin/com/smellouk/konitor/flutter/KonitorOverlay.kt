package com.smellouk.konitor.flutter

import android.app.Activity
import com.smellouk.konitor.ui.KonitorUi

/**
 * The overlay in debug builds. The release source set has an empty version, because
 * `io.github.smellouk.konitor:ui` is a debug-only dependency.
 */
internal object KonitorOverlay {
    fun show(activity: Activity?) {
        activity?.runOnUiThread { KonitorUi.show(activity.applicationContext) }
    }

    fun hide(activity: Activity?) {
        activity?.runOnUiThread { KonitorUi.hide() }
    }

    fun reattachEventListener() = KonitorUi.reattachEventListener()
}
