package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.model.DayComplianceSnapshot

/**
 * Renders crisp, density-aware, Day/Night adaptive Canvas bitmaps for Android RemoteViews:
 * - Precision flat-capped radial progress arc gauges (matte, zero halo/gradient)
 * - 7-Day 4-pillar Compliance Matrix with crisp rectangular architectural blocks
 * - 7-Day Daily Goal Consistency bar chart with flat matte bars
 */
object WidgetChartRenderer {

    fun renderProgressArcRing(
        context: Context,
        progress: Float,
        centerValue: String,
        centerSubtitle: String,
        ringColorRes: Int,
        sizeDp: Int = 92,
        strokeDp: Float = 6.5f
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(2f)
        val px = (sizeDp * density).toInt().coerceAtLeast(120)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokePx = strokeDp * density
        val pad = strokePx * 0.72f + 2f * density
        val oval = RectF(pad, pad, px - pad, px - pad)

        val ringColor = ContextCompat.getColor(context, ringColorRes)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(context, R.color.widget_track)
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.BUTT
        }
        canvas.drawArc(oval, 135f, 270f, false, trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        val sweep = 270f * clamped
        if (sweep > 0.5f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColor
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.BUTT
            }
            canvas.drawArc(oval, 135f, sweep, false, arcPaint)
        }

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(context, R.color.widget_text_primary)
            textAlign = Paint.Align.CENTER
            textSize = (sizeDp * 0.22f) * density
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(context, R.color.widget_text_secondary)
            textAlign = Paint.Align.CENTER
            textSize = (sizeDp * 0.105f) * density
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }

        val cx = px / 2f
        val cy = px / 2f
        canvas.drawText(centerValue, cx, cy + (valuePaint.textSize * 0.20f), valuePaint)
        canvas.drawText(centerSubtitle, cx, cy + (valuePaint.textSize * 0.86f), subPaint)

        return bitmap
    }

    /**
     * Renders the 7-day × 4-pillar (Weight, Diet, Steps, Gym) compliance matrix with sharp blocks.
     */
    fun renderComplianceMatrix(
        context: Context,
        days: List<DayComplianceSnapshot>,
        widthDp: Int = 300,
        heightDp: Int = 78
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(2f)
        val w = (widthDp * density).toInt()
        val h = (heightDp * density).toInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeDays = days.takeLast(7)
        if (safeDays.isEmpty()) return bitmap

        val labelColWidth = 42f * density
        val headerHeight = 16f * density
        val gridWidth = w - labelColWidth
        val colWidth = gridWidth / safeDays.size
        val rowCount = 4
        val rowHeight = (h - headerHeight) / rowCount

        val textSecondary = ContextCompat.getColor(context, R.color.widget_text_secondary)
        val outlineColor = ContextCompat.getColor(context, R.color.widget_outline_bright)
        val primaryColor = ContextCompat.getColor(context, R.color.widget_primary)
        val goodColor = ContextCompat.getColor(context, R.color.widget_compliance_good)
        val proteinColor = ContextCompat.getColor(context, R.color.widget_protein)
        val carbsColor = ContextCompat.getColor(context, R.color.widget_carbs)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textAlign = Paint.Align.CENTER
            textSize = 9.0f * density
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textAlign = Paint.Align.LEFT
            textSize = 9.0f * density
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val cellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f * density
        }

        // Day headers (highlight latest day with primary accent)
        safeDays.forEachIndexed { idx, day ->
            val cx = labelColWidth + colWidth * idx + colWidth / 2f
            headerPaint.color = if (idx == safeDays.lastIndex) primaryColor else textSecondary
            canvas.drawText(day.dayShort.take(2).uppercase(), cx, headerHeight - 3f * density, headerPaint)
        }

        val rows = listOf(
            Triple("Wt", primaryColor) { d: DayComplianceSnapshot -> d.weightLogged },
            Triple("Diet", goodColor) { d: DayComplianceSnapshot -> d.caloriesOnTarget },
            Triple("Step", carbsColor) { d: DayComplianceSnapshot -> d.stepsHit },
            Triple("Gym", proteinColor) { d: DayComplianceSnapshot -> d.workoutCompleted }
        )

        val cellRadius = 2f * density
        val blockW = (colWidth * 0.54f).coerceAtMost(19f * density)
        val blockH = (rowHeight * 0.56f).coerceAtMost(10f * density)

        rows.forEachIndexed { rIdx, (label, activeColor, predicate) ->
            val rowCenterY = headerHeight + rowHeight * rIdx + rowHeight / 2f
            canvas.drawText(label, 2f * density, rowCenterY + 3.2f * density, rowLabelPaint)

            safeDays.forEachIndexed { cIdx, day ->
                val cx = labelColWidth + colWidth * cIdx + colWidth / 2f
                val hit = predicate(day)
                val rect = RectF(
                    cx - blockW / 2f,
                    rowCenterY - blockH / 2f,
                    cx + blockW / 2f,
                    rowCenterY + blockH / 2f
                )
                if (hit) {
                    cellPaint.color = activeColor
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, cellPaint)
                } else {
                    cellPaint.color = Color.TRANSPARENT
                    cellBorderPaint.color = outlineColor
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, cellBorderPaint)
                }
            }
        }

        return bitmap
    }

    /**
     * Renders the 7-day Daily Goal Consistency vertical bar graph
     * for the large Dashboard Overview home screen widget.
     */
    fun renderConsistencyBarGraph(
        context: Context,
        days: List<DayComplianceSnapshot>,
        widthDp: Int = 300,
        heightDp: Int = 112
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(2f)
        val w = (widthDp * density).toInt()
        val h = (heightDp * density).toInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeDays = days.takeLast(7)
        if (safeDays.isEmpty()) return bitmap

        val padLeft = 26f * density
        val padRight = 8f * density
        val padTop = 12f * density
        val padBottom = 22f * density
        val chartW = (w - padLeft - padRight).coerceAtLeast(10f)
        val chartH = (h - padTop - padBottom).coerceAtLeast(10f)

        val secondaryColor = ContextCompat.getColor(context, R.color.widget_text_secondary)
        val outlineColor = ContextCompat.getColor(context, R.color.widget_outline)
        val trackColor = ContextCompat.getColor(context, R.color.widget_track)
        val goodColor = ContextCompat.getColor(context, R.color.widget_compliance_good)
        val primaryColor = ContextCompat.getColor(context, R.color.widget_primary)
        val carbsColor = ContextCompat.getColor(context, R.color.widget_carbs)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(outlineColor, 200)
            strokeWidth = 0.8f * density
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(3.5f * density, 4f * density), 0f)
        }
        val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textAlign = Paint.Align.RIGHT
            textSize = 8.2f * density
        }
        val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textAlign = Paint.Align.CENTER
            textSize = 9.0f * density
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val pctLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            textAlign = Paint.Align.CENTER
            textSize = 8.2f * density
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        // Horizontal reference lines (100%, 50%, 0%)
        listOf(1f to "100", 0.5f to "50", 0f to "0").forEach { (frac, label) ->
            val y = padTop + chartH * (1f - frac)
            canvas.drawLine(padLeft, y, w - padRight, y, gridPaint)
            canvas.drawText(label, padLeft - 4f * density, y + 3f * density, axisLabelPaint)
        }

        val colW = chartW / safeDays.size
        val barW = (colW * 0.44f).coerceAtMost(20f * density)
        val cornerR = 2f * density

        val trackBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.FILL
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        safeDays.forEachIndexed { idx, day ->
            val cx = padLeft + colW * idx + colW / 2f
            val baseBottom = padTop + chartH

            // Background full-height bar track
            val trackRect = RectF(cx - barW / 2f, padTop, cx + barW / 2f, baseBottom)
            canvas.drawRoundRect(trackRect, cornerR, cornerR, trackBarPaint)

            // Flat matte score bar (0..100%)
            val frac = (day.scorePct / 100f).coerceIn(0f, 1f)
            if (frac > 0f) {
                val barColor = when {
                    day.scorePct >= 75 -> goodColor
                    day.scorePct >= 50 -> primaryColor
                    else -> carbsColor
                }
                val barTop = baseBottom - (chartH * frac).coerceAtLeast(5f * density)
                val fillRect = RectF(cx - barW / 2f, barTop, cx + barW / 2f, baseBottom)
                barPaint.color = barColor
                canvas.drawRoundRect(fillRect, cornerR, cornerR, barPaint)
            }

            // Score text above top of track if > 0
            if (day.scorePct > 0) {
                pctLabelPaint.color = if (idx == safeDays.lastIndex) primaryColor else secondaryColor
                canvas.drawText(
                    "${day.scorePct}%",
                    cx,
                    (padTop - 2.5f * density).coerceAtLeast(8f * density),
                    pctLabelPaint
                )
            }

            // Day label below chart
            dayLabelPaint.color = if (idx == safeDays.lastIndex) primaryColor else secondaryColor
            canvas.drawText(day.dayShort.take(3).uppercase(), cx, h - 6f * density, dayLabelPaint)
        }

        return bitmap
    }
}
