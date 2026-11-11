package com.example.asm_dong.presentation.progress

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.asm_dong.R
import kotlin.math.max

/**
 * Lightweight bar chart rendered with [Canvas].
 *
 * Each bar is a rounded rectangle. The tallest bar of the set is highlighted
 * with the brand primary color while the others use a softer tone, and every
 * bar shows its value on top and its label underneath.
 */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /**
     * A single column of the chart.
     *
     * @param label short caption rendered under the bar (e.g. "Mon").
     * @param value numeric magnitude used to compute the bar height.
     * @param valueLabel optional formatted value rendered above the bar.
     */
    data class BarValue(
        val label: String,
        val value: Float,
        val valueLabel: String
    )

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.primary_fixed)
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.brand_primary)
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 10f * resources.displayMetrics.scaledDensity
        isFakeBoldText = true
        color = ContextCompat.getColor(context, R.color.text_tertiary)
    }

    private val highlightValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 10f * resources.displayMetrics.scaledDensity
        isFakeBoldText = true
        color = ContextCompat.getColor(context, R.color.brand_primary)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * resources.displayMetrics.scaledDensity
        color = ContextCompat.getColor(context, R.color.text_secondary)
    }

    private val highlightLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * resources.displayMetrics.scaledDensity
        isFakeBoldText = true
        color = ContextCompat.getColor(context, R.color.brand_primary)
    }

    private val barRect = RectF()
    private val cornerRadius = 8f * resources.displayMetrics.density

    private var values: List<BarValue> = emptyList()

    /**
     * Replaces the data set and redraws the chart.
     */
    fun setValues(newValues: List<BarValue>) {
        values = newValues
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (values.isEmpty()) return

        val labelHeight = 18f * resources.displayMetrics.density
        val valueHeight = 14f * resources.displayMetrics.density
        val chartHeight = height - labelHeight - valueHeight
        val maxValue = max(values.maxOf { it.value }, 0.0001f)
        val slotWidth = width.toFloat() / values.size
        val barWidth = minOf(slotWidth * 0.46f, 28f * resources.displayMetrics.density)
        val peakIndex = values.indices.maxByOrNull { values[it].value } ?: -1

        values.forEachIndexed { index, item ->
            val centerX = slotWidth * index + slotWidth / 2f
            val barHeight = max(chartHeight * (item.value / maxValue), 4f * resources.displayMetrics.density)
            val top = valueHeight + (chartHeight - barHeight)

            barRect.set(centerX - barWidth / 2f, top, centerX + barWidth / 2f, valueHeight + chartHeight)
            val paint = if (index == peakIndex) highlightPaint else barPaint
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, paint)

            val valuePaint = if (index == peakIndex) highlightValuePaint else this.valuePaint
            canvas.drawText(item.valueLabel, centerX, top - 4f * resources.displayMetrics.density, valuePaint)

            val labelPaint = if (index == peakIndex) highlightLabelPaint else this.labelPaint
            canvas.drawText(item.label, centerX, height - 2f * resources.displayMetrics.density, labelPaint)
        }
    }
}
