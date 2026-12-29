@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIGestureRecognizer
import platform.UIKit.UIGestureRecognizerDelegateProtocol
import platform.darwin.NSObject

/** Target of a gesture recognizer. UIKit does not keep targets alive, so the owner has to. */
internal class ActionTarget(var onAction: (() -> Unit)?) : NSObject(), UIGestureRecognizerDelegateProtocol {
    val selector = NSSelectorFromString("performAction")

    @ObjCAction
    fun performAction() = guarded { onAction?.invoke() }

    /** Lets the host app's own recognizers keep working next to ours. */
    override fun gestureRecognizer(
        gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWithGestureRecognizer: UIGestureRecognizer
    ): Boolean = true
}
