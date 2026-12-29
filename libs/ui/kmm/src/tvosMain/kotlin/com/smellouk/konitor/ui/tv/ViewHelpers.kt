@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIFontWeightRegular
import platform.UIKit.UILabel
import platform.UIKit.UIScreen
import platform.UIKit.UIView
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

private const val UNBOUNDED = 10_000.0

/** The overlay must never crash the host app, so a failed update is dropped. */
@Suppress("TooGenericExceptionCaught", "SwallowedException")
internal inline fun guarded(block: () -> Unit) {
    try {
        block()
    } catch (e: Exception) {
        // The next update draws the overlay again.
    }
}

internal fun makeLabel(size: Double, weight: Double = UIFontWeightRegular, lines: Long = 1): UILabel =
    UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)).apply {
        font = UIFont.monospacedDigitSystemFontOfSize(size, weight)
        numberOfLines = lines
    }

internal fun makeBox(color: UIColor, radius: Double = 0.0): UIView =
    UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)).apply {
        backgroundColor = color
        layer.cornerRadius = radius
    }

internal fun UIView.place(x: Double, y: Double, width: Double, height: Double) {
    setFrame(CGRectMake(x, y, width, height))
}

internal fun UILabel.heightFor(width: Double): Double =
    if (text.isNullOrEmpty()) 0.0 else sizeThatFits(CGSizeMake(width, UNBOUNDED)).useContents { height }

internal fun UILabel.naturalWidth(): Double =
    sizeThatFits(CGSizeMake(UNBOUNDED, UNBOUNDED)).useContents { width }

internal val CValue<CGRect>.widthValue: Double get() = useContents { size.width }
internal val CValue<CGRect>.heightValue: Double get() = useContents { size.height }

/** A full-screen window in the scene of [host], or without a scene in apps that do not use scenes. */
internal fun makeOverlayWindow(level: Double, host: UIWindow?): UIWindow {
    val scene = host?.windowScene
        ?: UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    return UIWindow(frame = UIScreen.mainScreen.bounds).apply {
        if (scene != null) windowScene = scene
        windowLevel = level
        backgroundColor = UIColor.clearColor
    }
}
