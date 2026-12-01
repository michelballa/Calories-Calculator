package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.roundToInt

/**
 * Renders lightweight circular progress rings for the home screen widget.
 *
 * Each 112x112 px ARGB_8888 bitmap uses ~50 KB, keeping total RemoteViews bitmap memory
 * far below Android launcher caps while matching CalorieFit's in-app circular rings.
 */
object WidgetRingBitmapRenderer {

    const val DEFAULT_RING_PX = 112

    fun renderRingBitmap(
        progressFraction: Float,
        centerLabel: String,
        progressColorInt: Int,
        trackColorInt: Int = Color.argb(56, 120, 130, 140),
        centerTextColorInt: Int = progressColorInt,
        sizePx: Int = DEFAULT_RING_PX
    ): Bitmap {
        val safeSize = sizePx.coerceIn(48, 256)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = safeSize * 0.125f
        val inset = strokeWidth / 2f + 2f
        val arcBounds = RectF(inset, inset, safeSize - inset, safeSize - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = trackColorInt
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint)

        val clamped = progressFraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                color = progressColorInt
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(arcBounds, -90f, clamped * 360f, false, progressPaint)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = centerTextColorInt
            textAlign = Paint.Align.CENTER
            textSize = safeSize * 0.23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineY = (safeSize / 2f) - ((fm.ascent + fm.descent) / 2f)
        canvas.drawText(centerLabel, safeSize / 2f, baselineY, textPaint)

        return bitmap
    }

    fun formatPercentLabel(fraction: Float): String =
        "${(fraction.coerceIn(0f, 9.99f) * 100f).roundToInt()}%"
}
