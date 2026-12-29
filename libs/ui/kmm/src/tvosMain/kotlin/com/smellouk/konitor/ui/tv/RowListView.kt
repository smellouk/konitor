@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.NSTextAlignmentRight
import platform.UIKit.UIAccessibilityTraitButton
import platform.UIKit.UIAccessibilityTraitStaticText
import platform.UIKit.UIColor
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UIScrollView
import platform.UIKit.UIView
import platform.UIKit.accessibilityLabel
import platform.UIKit.accessibilityTraits
import platform.UIKit.isAccessibilityElement
import kotlin.math.max

private const val TITLE_SIZE = 29.0
private const val DETAIL_SIZE = 23.0
private const val PADDING_X = 28.0
private const val PADDING_Y = 16.0
private const val INDENT = 40.0
private const val ROW_GAP = 8.0
private const val DETAIL_GAP = 4.0
private const val TITLE_GAP = 24.0
private const val CORNER_RADIUS = 14.0
private const val MIN_TITLE_SHARE = 0.4

/**
 * A scrolling list whose rows are reused by position. Live updates only change the text of a row, so
 * the focused row stays focused while new events and issues arrive.
 */
internal class RowListView {
    val view = UIScrollView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
    private val rows = mutableListOf<RowView>()
    private var visibleRows = 0

    fun render(content: List<OverlayRow>, palette: TvPalette, width: Double) {
        while (rows.size < content.size) {
            rows += RowView().also { view.addSubview(it.view) }
        }
        var y = 0.0
        rows.forEachIndexed { index, row ->
            val item = content.getOrNull(index)
            if (row.view.isHidden() != (item == null)) row.view.setHidden(item == null)
            if (item != null) {
                row.bind(item, palette, width)
                row.moveTo(y, width)
                y += row.height + ROW_GAP
            }
        }
        visibleRows = content.size
        view.setContentSize(CGSizeMake(width, y))
    }

    fun scrollToTop() = view.setContentOffset(CGPointMake(0.0, 0.0), animated = false)

    fun firstFocusable(): UIView? = rows.take(visibleRows).firstOrNull { it.isSelectable }?.view

    fun containsFocus() = rows.any { it.view.isFocused() }

    fun dispose() = rows.forEach { it.view.release() }
}

private class RowView {
    val view = PressableView()
    var height = 0.0
        private set
    var isSelectable = false
        private set
    private val title = makeLabel(TITLE_SIZE)
    private val value = makeLabel(TITLE_SIZE, UIFontWeightSemibold).apply { textAlignment = NSTextAlignmentRight }
    private val detail = makeLabel(DETAIL_SIZE, lines = 0)
    private var shown: RowContent? = null
    private var shownPalette: TvPalette? = null
    private var shownWidth = 0.0
    private var top = -1.0

    init {
        view.layer.cornerRadius = CORNER_RADIUS
        view.isAccessibilityElement = true
        view.addSubview(title)
        view.addSubview(value)
        view.addSubview(detail)
        view.focusAllowed = { isSelectable }
        view.onFocusChange = { paint() }
    }

    fun bind(row: OverlayRow, palette: TvPalette, width: Double) {
        view.onPress = row.onSelect
        val content = row.content
        if (content == shown && palette === shownPalette && width == shownWidth) return
        shown = content
        shownPalette = palette
        shownWidth = width
        isSelectable = !content.isHeader
        title.text = content.title
        value.text = content.value
        detail.text = content.detail
        view.accessibilityLabel =
            listOf(content.title, content.value, content.detail).filter { it.isNotBlank() }.joinToString(", ")
        view.accessibilityTraits =
            if (row.onSelect != null) UIAccessibilityTraitButton else UIAccessibilityTraitStaticText
        layout(content, width)
        paint()
    }

    fun moveTo(y: Double, width: Double) {
        top = y
        view.place(0.0, top, width, height)
    }

    private fun layout(content: RowContent, width: Double) {
        val left = PADDING_X + if (content.indented) INDENT else 0.0
        val inner = width - left - PADDING_X
        val valueWidth =
            if (content.value.isEmpty()) 0.0 else value.naturalWidth().coerceAtMost(inner * (1 - MIN_TITLE_SHARE))
        val lineHeight = max(title.heightFor(inner), value.heightFor(inner))
        title.place(left, PADDING_Y, (inner - valueWidth - TITLE_GAP).coerceAtLeast(0.0), lineHeight)
        value.place(width - PADDING_X - valueWidth, PADDING_Y, valueWidth, lineHeight)
        val detailHeight = detail.heightFor(inner)
        val gap = if (lineHeight > 0.0 && detailHeight > 0.0) DETAIL_GAP else 0.0
        detail.place(left, PADDING_Y + lineHeight + gap, inner, detailHeight)
        height = PADDING_Y * 2 + lineHeight + gap + detailHeight
    }

    private fun paint() {
        val content = shown ?: return
        val palette = shownPalette ?: return
        val focused = view.isFocused()
        view.backgroundColor = when {
            content.isHeader -> UIColor.clearColor
            focused -> palette.surfaceFocused
            else -> palette.surface
        }
        // Rows with a value colour the value; the others colour the title.
        val colourTitle = content.value.isEmpty() || content.isHeader
        title.textColor = palette.color(if (colourTitle) content.tint else Tint.TEXT)
        value.textColor = palette.color(content.tint)
        detail.textColor = palette.color(if (focused) Tint.TEXT else Tint.SUBTEXT)
    }
}
