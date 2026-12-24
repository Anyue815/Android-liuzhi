package com.liuzhi.android.ui.market

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * 行情折线：与小程序 canvas 口径一致，缺失年份断开并标“缺”，不下趋势结论由文案区给。
 */
class MarketChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var years: List<Int> = emptyList()
    private var values: Map<Int, Double?> = emptyMap()
    private var unit: String = ""

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density

    fun submit(years: List<Int>, values: Map<Int, Double?>, unit: String, lineColor: String) {
        this.years = years
        this.values = values
        this.unit = unit
        paint.color = runCatching { Color.parseColor(lineColor) }.getOrDefault(Color.parseColor("#6B8E4E"))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (years.isEmpty()) return

        val left = 42f * density
        val right = width - 12f * density
        val top = 14f * density
        val bottom = height - 26f * density
        val chartWidth = right - left
        val chartHeight = bottom - top
        if (chartWidth <= 0 || chartHeight <= 0) return

        val valid = years.mapNotNull { values[it] }.filter { it > 0 }
        if (valid.isEmpty()) return

        var minValue = valid.min()
        var maxValue = valid.max()
        val span = (maxValue - minValue).takeIf { it > 0 } ?: max(abs(maxValue) * 0.2, 1.0)
        minValue = max(0.0, minValue - span * 0.15)
        maxValue += span * 0.15
        val range = (maxValue - minValue).takeIf { it > 0 } ?: 1.0

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8E0")
            strokeWidth = 1f * density
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#718096")
            textSize = 10f * density
            textAlign = Paint.Align.RIGHT
        }
        for (index in 0..4) {
            val y = top + chartHeight * index / 4f
            canvas.drawLine(left, y, right, y, gridPaint)
            val value = maxValue - (maxValue - minValue) * index / 4f
            canvas.drawText(formatValue(value), left - 6f * density, y + 3f * density, labelPaint)
        }

        val count = years.size
        val points = years.mapIndexed { index, year ->
            val value = values[year]
            val x = if (count == 1) left + chartWidth / 2 else left + chartWidth * index / (count - 1)
            val y = if (value == null || value <= 0) null else top + ((maxValue - value) / range * chartHeight).toFloat()
            Point(x, y, year, value)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paint.color
            strokeWidth = 2.5f * density
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        var penDown = false
        points.forEach { point ->
            val y = point.y
            if (y == null) {
                penDown = false
                return@forEach
            }
            if (!penDown) {
                path.moveTo(point.x, y)
                penDown = true
            } else {
                path.lineTo(point.x, y)
            }
        }
        canvas.drawPath(path, linePaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paint.color
            strokeWidth = 1.8f * density
            style = Paint.Style.STROKE
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5568")
            textSize = 10f * density
            textAlign = Paint.Align.CENTER
        }
        val missingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0AEC0")
            textSize = 10f * density
            textAlign = Paint.Align.CENTER
        }
        val labelStep = max(1, ceil((count - 1) / 4.0).toInt())
        val labelIndices = mutableSetOf<Int>()
        var cursor = count - 1
        while (cursor >= 0) {
            labelIndices.add(cursor)
            cursor -= labelStep
        }
        points.forEachIndexed { index, point ->
            val showLabel = labelIndices.contains(index)
            val y = point.y
            if (y == null) {
                if (showLabel) {
                    canvas.drawText("${point.year}·缺", point.x, bottom + 14f * density, missingPaint)
                }
                return@forEachIndexed
            }
            canvas.drawCircle(point.x, y, 3.5f * density, dotPaint)
            canvas.drawCircle(point.x, y, 3.5f * density, dotStroke)
            if (showLabel) {
                val edge = when (index) {
                    0 -> Paint.Align.LEFT
                    count - 1 -> Paint.Align.RIGHT
                    else -> Paint.Align.CENTER
                }
                axisPaint.textAlign = edge
                canvas.drawText(point.year.toString(), point.x, bottom + 14f * density, axisPaint)
            }
        }
    }

    private fun formatValue(value: Double): String = when {
        value >= 10000 -> String.format("%.0f万", value / 10000)
        value >= 100 -> String.format("%.0f", value)
        else -> String.format("%.1f", value)
    }

    private data class Point(val x: Float, val y: Float?, val year: Int, val value: Double?)
}
