@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.UIAccessibilityTraitButton
import platform.UIKit.UIAccessibilityTraitNone
import platform.UIKit.UIAccessibilityTraitSelected
import platform.UIKit.UIColor
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UIView
import platform.UIKit.accessibilityLabel
import platform.UIKit.accessibilityTraits
import platform.UIKit.isAccessibilityElement

private const val FONT_SIZE = 29.0
private const val CORNER_RADIUS = 14.0
private const val TAB_GAP = 16.0

/** The panel's tabs. Moving onto a tab opens it, as in the standard tvOS tab bar. */
internal class TabBarView(private val onSelect: (PanelTab) -> Unit) {
    val view = makeBox(UIColor.clearColor)
    private val tabs = PanelTab.entries.map { it to PressableView() }
    private val labels = tabs.map { (tab, _) ->
        makeLabel(FONT_SIZE, UIFontWeightSemibold).apply {
            text = tab.title
            textAlignment = NSTextAlignmentCenter
        }
    }
    private var selected = PanelTab.ACTIVITY
    private var palette: TvPalette? = null

    init {
        tabs.forEachIndexed { index, (tab, button) ->
            button.layer.cornerRadius = CORNER_RADIUS
            button.isAccessibilityElement = true
            button.accessibilityLabel = tab.title
            button.addSubview(labels[index])
            // Coming back up from a list lands on the open tab, whichever tab is nearest.
            button.focusAllowed = { tab == selected || containsFocus() }
            button.onPress = { onSelect(tab) }
            button.onFocusChange = { isFocused ->
                if (isFocused && tab != selected) onSelect(tab)
                paint()
            }
            view.addSubview(button)
        }
    }

    fun place(x: Double, y: Double, width: Double, height: Double) {
        view.place(x, y, width, height)
        val tabWidth = (width - TAB_GAP * (tabs.size - 1)) / tabs.size
        tabs.forEachIndexed { index, (_, button) ->
            button.place(index * (tabWidth + TAB_GAP), 0.0, tabWidth, height)
            labels[index].place(0.0, 0.0, tabWidth, height)
        }
    }

    fun render(selected: PanelTab, palette: TvPalette) {
        if (selected == this.selected && palette === this.palette) return
        this.selected = selected
        this.palette = palette
        paint()
    }

    fun selectedView(): UIView = tabs.first { it.first == selected }.second

    fun containsFocus() = tabs.any { it.second.isFocused() }

    fun dispose() = tabs.forEach { it.second.release() }

    private fun paint() {
        val palette = palette ?: return
        tabs.forEachIndexed { index, (tab, button) ->
            val isSelected = tab == selected
            button.backgroundColor = when {
                button.isFocused() -> palette.surfaceFocused
                isSelected -> palette.surface
                else -> UIColor.clearColor
            }
            labels[index].textColor = palette.color(if (isSelected) Tint.BLUE else Tint.SUBTEXT)
            val selectedTrait = if (isSelected) UIAccessibilityTraitSelected else UIAccessibilityTraitNone
            button.accessibilityTraits = UIAccessibilityTraitButton or selectedTrait
        }
    }
}
