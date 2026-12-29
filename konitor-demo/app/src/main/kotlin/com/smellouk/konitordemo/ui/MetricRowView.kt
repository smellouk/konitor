package com.smellouk.konitordemo.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.smellouk.konitordemo.R

/** A label, a horizontal bar filled to [fraction], and a value. */
class MetricRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var label: String = ""
        set(value) {
            field = value
            refresh()
        }

    var valueText: String = ""
        set(value) {
            field = value
            refresh()
        }

    var fraction: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            refresh()
        }

    var barColor: Int
        get() = barPaint.color
        set(value) {
            barPaint.color = value
            refresh()
        }

    private val labelWidth = dimension(TypedValue.COMPLEX_UNIT_SP, LABEL_WIDTH_SP)
    private val valueWidth = dimension(TypedValue.COMPLEX_UNIT_SP, VALUE_WIDTH_SP)
    private val barHeight = dimension(TypedValue.COMPLEX_UNIT_DIP, BAR_HEIGHT_DP)

    private val labelPaint = newTextPaint(R.color.konitor_subtext, Paint.Align.LEFT)
    private val valuePaint = newTextPaint(R.color.konitor_text, Paint.Align.RIGHT)
    private val trackPaint = newPaint(R.color.konitor_surface)
    private val barPaint = newPaint(R.color.konitor_blue)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerY = height / 2f
        val baseline = centerY - (labelPaint.descent() + labelPaint.ascent()) / 2f
        canvas.drawText(label, 0f, baseline, labelPaint)
        canvas.drawText(valueText, width.toFloat(), baseline, valuePaint)

        val end = width - valueWidth
        drawBar(canvas, end, centerY, trackPaint)
        if (fraction > 0f) drawBar(canvas, labelWidth + (end - labelWidth) * fraction, centerY, barPaint)
    }

    private fun drawBar(canvas: Canvas, end: Float, centerY: Float, paint: Paint) {
        val radius = barHeight / 2f
        canvas.drawRoundRect(labelWidth, centerY - radius, end, centerY + radius, radius, radius, paint)
    }

    private fun refresh() {
        contentDescription = "$label $valueText"
        invalidate()
    }

    private fun dimension(unit: Int, value: Float): Float =
        TypedValue.applyDimension(unit, value, resources.displayMetrics)

    private fun newPaint(colorRes: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, colorRes)
    }

    private fun newTextPaint(colorRes: Int, align: Paint.Align) = newPaint(colorRes).apply {
        textSize = dimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP)
        textAlign = align
    }

    private companion object {
        const val LABEL_WIDTH_SP = 72f
        const val VALUE_WIDTH_SP = 64f
        const val TEXT_SIZE_SP = 13f
        const val BAR_HEIGHT_DP = 12f
    }
}
