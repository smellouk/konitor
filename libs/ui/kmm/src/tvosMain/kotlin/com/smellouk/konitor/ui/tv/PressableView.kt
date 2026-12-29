@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIFocusAnimationCoordinator
import platform.UIKit.UIFocusUpdateContext
import platform.UIKit.UIPress
import platform.UIKit.UIPressTypeSelect
import platform.UIKit.UIPressesEvent
import platform.UIKit.UIView

/** A view that the remote can focus and click. Owners must call [release] to break reference cycles. */
internal class PressableView : UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    var onPress: (() -> Unit)? = null
    var onFocusChange: ((Boolean) -> Unit)? = null
    var focusAllowed: () -> Boolean = { true }

    fun release() {
        onPress = null
        onFocusChange = null
        focusAllowed = { false }
    }

    override fun canBecomeFocused(): Boolean = focusAllowed()

    override fun didUpdateFocusInContext(
        context: UIFocusUpdateContext,
        withAnimationCoordinator: UIFocusAnimationCoordinator
    ) {
        super.didUpdateFocusInContext(context, withAnimationCoordinator)
        guarded { onFocusChange?.invoke(isFocused()) }
    }

    override fun pressesBegan(presses: Set<*>, withEvent: UIPressesEvent?) {
        if (!isClick(presses)) super.pressesBegan(presses, withEvent)
    }

    override fun pressesEnded(presses: Set<*>, withEvent: UIPressesEvent?) {
        if (isClick(presses)) guarded { onPress?.invoke() } else super.pressesEnded(presses, withEvent)
    }

    private fun isClick(presses: Set<*>) =
        onPress != null && presses.any { (it as? UIPress)?.type == UIPressTypeSelect }
}
