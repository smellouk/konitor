package com.smellouk.konitor.rn

import android.content.Context
import com.facebook.react.bridge.UiThreadUtil
import com.smellouk.konitor.ui.KonitorUi

/**
 * The overlay in debug builds. The release source set has an empty version, because
 * `io.github.smellouk.konitor:ui` is a debug-only dependency.
 */
internal object KonitorOverlay {
    // The overlay requires the main thread.
    fun show(context: Context) = UiThreadUtil.runOnUiThread { KonitorUi.show(context) }

    fun hide() = UiThreadUtil.runOnUiThread { KonitorUi.hide() }
}
