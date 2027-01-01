package com.monobhai.monocamera.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

object WatermarkRenderer {

    /**
     * Draws a crisp dark frosted-glass signature watermark pill onto a mutable copy
     * of [source] with proportional typography scaled to the photo resolution.
     */
    fun applyWatermark(
        source: Bitmap,
        signatureText: String,
        includeTimestamp: Boolean,
        position: WatermarkPosition
    ): Bitmap {
        val cleanText = signatureText.trim().ifEmpty { "Mono Camera • 2027" }
        val output = if (source.isMutable) source else source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)

        val shortSide = min(output.width, output.height).toFloat()
        val scale = (shortSide / 1080f).coerceIn(0.6f, 4.5f)

        val titleSize = 28f * scale
        val subSize = 18f * scale
        val dotRadius = 6.5f * scale
        val padH = 26f * scale
        val padV = 16f * scale
        val dotGap = 14f * scale
        val lineGap = 6f * scale
        val margin = shortSide * 0.038f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(245, 246, 248, 252)
            textSize = titleSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, 198, 210, 224)
            textSize = subSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            letterSpacing = 0.04f
        }

        val timestamp = if (includeTimestamp) {
            SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date())
        } else null

        val titleWidth = titlePaint.measureText(cleanText)
        val subWidth = timestamp?.let { subPaint.measureText(it) } ?: 0f
        val textBlockWidth = maxOf(titleWidth, subWidth)

        val pillWidth = (padH * 2f) + (dotRadius * 2f) + dotGap + textBlockWidth
        val titleMetrics = titlePaint.fontMetrics
        val titleHeight = titleMetrics.descent - titleMetrics.ascent
        val subMetrics = subPaint.fontMetrics
        val subHeight = if (timestamp != null) subMetrics.descent - subMetrics.ascent else 0f
        val pillHeight = (padV * 2f) + titleHeight + if (timestamp != null) lineGap + subHeight else 0f

        val left = when (position) {
            WatermarkPosition.BOTTOM_LEFT -> margin
            WatermarkPosition.BOTTOM_CENTER -> (output.width - pillWidth) / 2f
            WatermarkPosition.BOTTOM_RIGHT -> output.width - pillWidth - margin
        }.coerceIn(margin * 0.4f, (output.width - pillWidth - margin * 0.4f).coerceAtLeast(0f))
        val bottom = output.height - margin
        val top = (bottom - pillHeight).coerceAtLeast(0f)
        val rect = RectF(left, top, left + pillWidth, top + pillHeight)
        val radius = pillHeight * 0.48f

        // Frosted dark translucent glass fill
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                Color.argb(158, 16, 24, 36),
                Color.argb(182, 8, 12, 18),
                Shader.TileMode.CLAMP
            )
            setShadowLayer(14f * scale, 0f, 4f * scale, Color.argb(115, 0, 0, 0))
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle luminous silver rim border
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            color = Color.argb(128, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, radius, radius, rimPaint)

        // Pure luminous silver-white signature dot
        val dotCenterX = rect.left + padH + dotRadius
        val dotCenterY = rect.centerY()
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 240, 244, 250)
        }
        canvas.drawCircle(dotCenterX, dotCenterY, dotRadius, dotPaint)

        val textX = dotCenterX + dotRadius + dotGap
        val titleBaseline = rect.top + padV - titleMetrics.ascent
        canvas.drawText(cleanText, textX, titleBaseline, titlePaint)

        if (timestamp != null) {
            val subBaseline = titleBaseline + titleMetrics.descent + lineGap - subMetrics.ascent
            canvas.drawText(timestamp, textX, subBaseline, subPaint)
        }

        return output
    }
}
