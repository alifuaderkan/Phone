package org.fossify.phone.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import androidx.core.graphics.withClip
import kotlin.math.min

/**
 * A round avatar with a soft vertical gradient and white initials, like iOS draws contacts without a photo.
 * Without initials it shows a generic person silhouette instead.
 */
class IosMonogramDrawable(
    private val initials: String,
    private val topColor: Int,
    private val bottomColor: Int,
) : Drawable() {
    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val silhouette = Path()

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        circlePaint.shader = LinearGradient(
            0f, bounds.top.toFloat(), 0f, bounds.bottom.toFloat(),
            topColor, bottomColor, Shader.TileMode.CLAMP
        )

        val size = min(bounds.width(), bounds.height()).toFloat()
        textPaint.textSize = size * TEXT_SIZE_RATIO
        buildSilhouette(bounds.exactCenterX(), bounds.exactCenterY(), size / 2f)
    }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val radius = min(bounds.width(), bounds.height()) / 2f
        val centerX = bounds.exactCenterX()
        val centerY = bounds.exactCenterY()
        canvas.drawCircle(centerX, centerY, radius, circlePaint)

        if (initials.isEmpty()) {
            canvas.withClip(Path().apply { addCircle(centerX, centerY, radius, Path.Direction.CW) }) {
                drawPath(silhouette, glyphPaint)
            }
        } else {
            val baseline = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(initials, centerX, baseline, textPaint)
        }
    }

    private fun buildSilhouette(centerX: Float, centerY: Float, radius: Float) {
        silhouette.reset()
        val headCenterY = centerY - radius * HEAD_OFFSET_RATIO
        silhouette.addCircle(centerX, headCenterY, radius * HEAD_RADIUS_RATIO, Path.Direction.CW)
        silhouette.addOval(
            centerX - radius * BODY_HALF_WIDTH_RATIO, centerY + radius * BODY_TOP_RATIO,
            centerX + radius * BODY_HALF_WIDTH_RATIO, centerY + radius * BODY_BOTTOM_RATIO,
            Path.Direction.CW
        )
    }

    override fun setAlpha(alpha: Int) {
        circlePaint.alpha = alpha
        textPaint.alpha = alpha
        glyphPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        circlePaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        private const val TEXT_SIZE_RATIO = 0.4f
        private const val HEAD_OFFSET_RATIO = 0.22f
        private const val HEAD_RADIUS_RATIO = 0.36f
        private const val BODY_HALF_WIDTH_RATIO = 0.72f
        private const val BODY_TOP_RATIO = 0.26f
        private const val BODY_BOTTOM_RATIO = 1.5f
    }
}
