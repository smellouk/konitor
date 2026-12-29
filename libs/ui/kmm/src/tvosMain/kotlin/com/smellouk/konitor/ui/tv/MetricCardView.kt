@file:OptIn(ExperimentalForeignApi::class)

package com.smellouk.konitor.ui.tv

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.UIKit.NSTextAlignmentRight
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIFontWeightBold
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UIView

private const val PADDING = 24.0
private const val TITLE_SIZE = 26.0
private const val VALUE_SIZE = 40.0
private const val EXTRA_SIZE = 22.0
private const val TITLE_HEIGHT = 34.0
private const val VALUE_HEIGHT = 50.0
private const val BAR_HEIGHT = 8.0
private const val GAP = 12.0
private const val CORNER_RADIUS = 18.0
private const val LINE_WIDTH = 3.0

/** One metric: name, value, level bar and recent history. */
internal class MetricCardView {
    val view = makeBox(UIColor.clearColor, CORNER_RADIUS)
    private val title = makeLabel(TITLE_SIZE, UIFontWeightSemibold)
    private val extra = makeLabel(EXTRA_SIZE).apply { textAlignment = NSTextAlignmentRight }
    private val value = makeLabel(VALUE_SIZE, UIFontWeightBold)
    private val track = makeBox(UIColor.clearColor, BAR_HEIGHT / 2)
    private val bar = makeBox(UIColor.clearColor, BAR_HEIGHT / 2)
    private val history = HistoryView()
    private var shownCard: MetricCard? = null
    private var shownPalette: TvPalette? = null
    private var barWidth = 0.0

    init {
        extra.adjustsFontSizeToFitWidth = true
        value.adjustsFontSizeToFitWidth = true
        listOf(title, extra, value, track, history).forEach { view.addSubview(it) }
        track.addSubview(bar)
    }

    fun place(x: Double, y: Double, width: Double, height: Double) {
        val inner = width - PADDING * 2
        view.place(x, y, width, height)
        title.place(PADDING, PADDING, inner / 2, TITLE_HEIGHT)
        extra.place(PADDING + inner / 2, PADDING, inner / 2, TITLE_HEIGHT)
        value.place(PADDING, PADDING + TITLE_HEIGHT, inner, VALUE_HEIGHT)
        val barY = PADDING + TITLE_HEIGHT + VALUE_HEIGHT + GAP
        track.place(PADDING, barY, inner, BAR_HEIGHT)
        val historyY = barY + BAR_HEIGHT + GAP
        history.place(PADDING, historyY, inner, height - historyY - PADDING)
        barWidth = inner
    }

    fun render(card: MetricCard, palette: TvPalette) {
        if (card == shownCard && palette === shownPalette) return
        shownCard = card
        shownPalette = palette
        val tint = palette.color(card.tint)
        view.backgroundColor = palette.surface
        title.text = card.title
        title.textColor = palette.color(Tint.SUBTEXT)
        extra.text = card.extra
        extra.textColor = palette.color(Tint.SUBTEXT)
        value.text = card.value
        value.textColor = tint
        track.backgroundColor = palette.base
        bar.backgroundColor = tint
        bar.place(0.0, 0.0, barWidth * card.fraction, BAR_HEIGHT)
        history.show(card.history, tint)
    }
}

/** Line of recent values, scaled between their minimum and maximum. */
internal class HistoryView : UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    private var values: List<Float> = emptyList()
    private var color: UIColor = UIColor.clearColor

    init {
        setOpaque(false)
        backgroundColor = UIColor.clearColor
    }

    fun show(values: List<Float>, color: UIColor) {
        this.values = values
        this.color = color
        setNeedsDisplay()
    }

    override fun drawRect(rect: CValue<CGRect>) {
        guarded {
            val points = historyPoints(values, bounds.widthValue, bounds.heightValue, LINE_WIDTH)
            if (points.isNotEmpty()) {
                val path = UIBezierPath()
                path.lineWidth = LINE_WIDTH
                path.moveToPoint(CGPointMake(points.first().first, points.first().second))
                points.drop(1).forEach { (x, y) -> path.addLineToPoint(CGPointMake(x, y)) }
                color.setStroke()
                path.stroke()
            }
        }
    }
}

/** Spreads [values] over the width, highest value on top. Fewer than two values make no line. */
internal fun historyPoints(
    values: List<Float>,
    width: Double,
    height: Double,
    inset: Double
): List<Pair<Double, Double>> {
    val known = values.filter { it >= 0f && it.isFinite() }
    if (known.size < 2 || height <= inset * 2) return emptyList()
    val low = known.min()
    val range = (known.max() - low).takeIf { it > 0f } ?: 1f
    val step = width / (known.size - 1)
    return known.mapIndexed { index, value ->
        index * step to height - inset - (value - low) / range * (height - inset * 2)
    }
}
