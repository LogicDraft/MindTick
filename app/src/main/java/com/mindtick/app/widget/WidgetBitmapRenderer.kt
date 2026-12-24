package com.mindtick.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.content.ContextCompat
import com.mindtick.app.R

/**
 * Renders crisp anti-aliased bitmaps for RemoteViews elements that Glance cannot
 * style natively with gradients (circular sweep-gradient progress ring and horizontal
 * soft green gradient progress bar). Kept compact for fast Binder IPC delivery.
 */
object WidgetBitmapRenderer {

    fun renderCircularProgressRing(
        context: Context,
        progress: Float,
        sizePx: Int = 84,
        strokePx: Float = 11f
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val trackColor = ContextCompat.getColor(context, R.color.widget_ring_track)
        val startColor = ContextCompat.getColor(context, R.color.widget_ring_start)
        val endColor = ContextCompat.getColor(context, R.color.widget_ring_end)

        val inset = strokePx / 2f + 2f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = trackColor
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawOval(rect, trackPaint)

        if (clamped > 0f) {
            val sweepAngle = clamped * 360f
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                shader = SweepGradient(
                    cx,
                    cy,
                    intArrayOf(startColor, endColor, startColor),
                    floatArrayOf(0f, 0.72f, 1f)
                ).apply {
                    val matrix = android.graphics.Matrix()
                    matrix.setRotate(-90f, cx, cy)
                    setLocalMatrix(matrix)
                }
            }
            canvas.drawArc(rect, -90f, sweepAngle, false, arcPaint)
        }

        return bitmap
    }

    fun renderGradientProgressBar(
        context: Context,
        progress: Float,
        widthPx: Int = 600,
        heightPx: Int = 16
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val trackColor = ContextCompat.getColor(context, R.color.widget_progress_track)
        val startColor = ContextCompat.getColor(context, R.color.widget_progress_start)
        val endColor = ContextCompat.getColor(context, R.color.widget_progress_end)

        val radius = heightPx / 2f
        val trackRect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            val fillRect = RectF(0f, 0f, fillWidth, heightPx.toFloat())
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f,
                    0f,
                    fillWidth,
                    0f,
                    startColor,
                    endColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        }

        return bitmap
    }
}
