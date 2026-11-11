package com.example.asm_dong.presentation.progress

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.asm_dong.R
import kotlin.math.min

/**
 * Circular goal gauge drawn entirely with [Canvas].
 *
 * It renders a soft track ring plus a rounded progress arc and two centered
 * labels (a big percentage and a small caption). No third-party chart library
 * is required.
 */
class RadialGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.surface_container_high)
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.brand_primary)
    }

    private val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 22f * resources.displayMetrics.scaledDensity
        isFakeBoldText = true
        color = ContextCompat.getColor(context, R.color.text_primary)
    }

    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * resources.displayMetrics.scaledDensity
        color = ContextCompat.getColor(context, R.color.text_secondary)
    }

    private val arcBounds = RectF()

    private var percent: Int = 0
    private var caption: String = ""

    init {
        val stroke = 8f * resources.displayMetrics.density
        trackPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke
    }

    /**
     * Sets the filled percentage of the gauge (0..100).
     */
    fun setPercent(value: Int) {
        percent = value.coerceIn(0, 100)
        invalidate()
    }

    /**
     * Sets the small caption rendered under the percentage, e.g. "4 of 5".
     */
    fun setCaption(value: String) {
        caption = value
        invalidate()
    }

    /**
     * Overrides the ring colors.
     */
    fun setGaugeColors(trackColor: Int, progressColor: Int) {
        trackPaint.color = trackColor
        progressPaint.color = progressColor
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(
            MeasureSpec.getSize(widthMeasureSpec),
            MeasureSpec.getSize(heightMeasureSpec)
        ).takeIf { it > 0 } ?: (96 * resources.displayMetrics.density).toInt()
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val inset = progressPaint.strokeWidth / 2f + 2f
        val size = min(width, height).toFloat()
        val left = (width - size) / 2f + inset
        val top = (height - size) / 2f + inset
        arcBounds.set(left, top, left + size - inset * 2, top + size - inset * 2)

        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint)
        canvas.drawArc(arcBounds, -90f, 360f * percent / 100f, false, progressPaint)

        val centerX = width / 2f
        val centerY = height / 2f

        if (caption.isEmpty()) {
            canvas.drawText("$percent%", centerX, centerY + percentPaint.textSize / 3f, percentPaint)
        } else {
            canvas.drawText("$percent%", centerX, centerY, percentPaint)
            canvas.drawText(caption, centerX, centerY + percentPaint.textSize * 0.9f, captionPaint)
        }
    }
}
