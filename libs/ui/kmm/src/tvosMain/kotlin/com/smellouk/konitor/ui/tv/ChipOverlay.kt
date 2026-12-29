@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.ui.ChipPosition
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.NSTextAlignmentRight
import platform.UIKit.UIColor
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UILabel
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelNormal

private const val FONT_SIZE = 24.0
private const val LINE_HEIGHT = 34.0
private const val PADDING = 18.0
private const val LABEL_WIDTH = 100.0
private const val VALUE_WIDTH = 170.0
private const val CORNER_RADIUS = 16.0
private const val BORDER_WIDTH = 1.0
private const val CHIP_ALPHA = 0.88

/** Title-safe margins that Apple recommends for TV screens. */
private const val MARGIN_X = 80.0
private const val MARGIN_Y = 60.0

/**
 * The always-visible metrics box. Its window never becomes key and takes no focus, so the host app
 * keeps full control of the remote.
 */
internal class ChipOverlay(private val position: ChipPosition, host: UIWindow?) {
    private class Line(val label: UILabel, val value: UILabel)

    private val root = UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
    private val box = makeBox(UIColor.clearColor, CORNER_RADIUS)
    private val lines = mutableListOf<Line>()
    private var shownLines: List<ChipLine>? = null
    private var shownPalette: TvPalette? = null
    private var isPanelOpen = false

    private val window = makeOverlayWindow(UIWindowLevelNormal + 1.0, host).apply {
        userInteractionEnabled = false
        rootViewController = UIViewController(nibName = null, bundle = null).also { it.setView(root) }
    }

    init {
        box.layer.borderWidth = BORDER_WIDTH
        root.addSubview(box)
    }

    fun render(content: List<ChipLine>, palette: TvPalette) {
        if (content == shownLines && palette === shownPalette) return
        shownLines = content
        shownPalette = palette
        while (lines.size < content.size) lines += addLine()
        lines.forEachIndexed { index, line ->
            val item = content.getOrNull(index)
            line.label.setHidden(item == null)
            line.value.setHidden(item == null)
            if (item != null) {
                line.label.text = item.label
                line.label.textColor = palette.color(Tint.SUBTEXT)
                line.value.text = item.value
                line.value.textColor = palette.color(item.tint)
            }
        }
        box.backgroundColor = palette.base.colorWithAlphaComponent(CHIP_ALPHA)
        box.layer.borderColor = palette.surfaceFocused.CGColor
        placeBox(content.size)
        updateVisibility()
    }

    fun setPanelOpen(isOpen: Boolean) {
        isPanelOpen = isOpen
        updateVisibility()
    }

    fun dispose() {
        window.setHidden(true)
        window.rootViewController = null
    }

    private fun updateVisibility() = window.setHidden(isPanelOpen || shownLines.isNullOrEmpty())

    private fun addLine(): Line {
        val y = PADDING + lines.size * LINE_HEIGHT
        val label = makeLabel(FONT_SIZE)
        val value = makeLabel(FONT_SIZE, UIFontWeightSemibold)
        label.place(PADDING, y, LABEL_WIDTH, LINE_HEIGHT)
        value.place(PADDING + LABEL_WIDTH, y, VALUE_WIDTH, LINE_HEIGHT)
        value.textAlignment = NSTextAlignmentRight
        value.adjustsFontSizeToFitWidth = true
        box.addSubview(label)
        box.addSubview(value)
        return Line(label, value)
    }

    private fun placeBox(lineCount: Int) {
        val width = PADDING * 2 + LABEL_WIDTH + VALUE_WIDTH
        val height = PADDING * 2 + lineCount * LINE_HEIGHT
        val origin = chipOrigin(position, window.bounds.widthValue, window.bounds.heightValue, width, height)
        box.place(origin.first, origin.second, width, height)
    }
}

/** Top-left corner of the chip on a screen of the given size. */
internal fun chipOrigin(
    position: ChipPosition,
    screenWidth: Double,
    screenHeight: Double,
    width: Double,
    height: Double
): Pair<Double, Double> {
    val x = when (position) {
        ChipPosition.TOP_START, ChipPosition.CENTER_START, ChipPosition.BOTTOM_START -> MARGIN_X
        ChipPosition.TOP_END, ChipPosition.CENTER_END, ChipPosition.BOTTOM_END -> screenWidth - MARGIN_X - width
    }
    val y = when (position) {
        ChipPosition.TOP_START, ChipPosition.TOP_END -> MARGIN_Y
        ChipPosition.CENTER_START, ChipPosition.CENTER_END -> (screenHeight - height) / 2
        ChipPosition.BOTTOM_START, ChipPosition.BOTTOM_END -> screenHeight - MARGIN_Y - height
    }
    return x to y
}
