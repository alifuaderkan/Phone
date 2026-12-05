package org.fossify.phone.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws iOS-like plain list chrome on top of a RecyclerView without touching the adapter:
 * hairline separators inset from the start edge and (optionally sticky) section headers.
 */
class IosListDecoration(
    context: Context,
    private val separatorStartInsetPx: Int,
    private val headerStartPx: Int = separatorStartInsetPx,
    private val getSectionTitle: ((position: Int) -> String?)? = null,
    private val shouldDrawSeparator: ((position: Int) -> Boolean)? = null,
    private val stickyHeaders: Boolean = true,
) : RecyclerView.ItemDecoration() {

    private val displayMetrics = context.resources.displayMetrics
    private val hairline = max(1f, (displayMetrics.density * HAIRLINE_DP).roundToInt().toFloat())
    private val headerHeight = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        HEADER_HEIGHT_DP,
        displayMetrics
    ).roundToInt()

    private val separatorPaint = Paint().apply { style = Paint.Style.FILL }
    private val headerBackgroundPaint = Paint().apply { style = Paint.Style.FILL }
    private val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, HEADER_TEXT_SIZE_SP, displayMetrics)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    var separatorColor = Color.LTGRAY
        set(value) {
            field = value
            separatorPaint.color = value
        }

    var headerTextColor = Color.GRAY
        set(value) {
            field = value
            headerTextPaint.color = value
        }

    var headerBackgroundColor = Color.WHITE
        set(value) {
            field = value
            headerBackgroundPaint.color = value
        }

    private fun sectionTitle(position: Int): String? {
        if (position < 0) {
            return null
        }

        return getSectionTitle?.invoke(position)?.takeIf { it.isNotEmpty() }
    }

    private fun isSectionStart(position: Int): Boolean {
        val title = sectionTitle(position) ?: return false
        return position == 0 || sectionTitle(position - 1) != title
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position != RecyclerView.NO_POSITION && isSectionStart(position)) {
            outRect.top = headerHeight
        }
    }

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val itemCount = parent.adapter?.itemCount ?: return
        val isRtl = parent.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val left = parent.paddingLeft.toFloat()
        val right = (parent.width - parent.paddingRight).toFloat()

        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) {
                continue
            }

            val isLast = position >= itemCount - 1
            if (!isLast && !isSectionStart(position + 1) && shouldDrawSeparator?.invoke(position) != false) {
                val y = child.bottom + child.translationY
                val startX = if (isRtl) left else left + separatorStartInsetPx
                val endX = if (isRtl) right - separatorStartInsetPx else right
                separatorPaint.alpha = (Color.alpha(separatorColor) * child.alpha).roundToInt()
                canvas.drawRect(startX, y - hairline, endX, y, separatorPaint)
            }

            if (isSectionStart(position)) {
                val headerTop = child.top + child.translationY - headerHeight
                drawHeader(canvas, sectionTitle(position)!!, headerTop, left, right, isRtl)
            }
        }

        if (stickyHeaders && getSectionTitle != null) {
            drawStickyHeader(canvas, parent, left, right, isRtl)
        }
    }

    private fun drawStickyHeader(canvas: Canvas, parent: RecyclerView, left: Float, right: Float, isRtl: Boolean) {
        val firstChild = parent.getChildAt(0) ?: return
        val firstPosition = parent.getChildAdapterPosition(firstChild)
        if (firstPosition == RecyclerView.NO_POSITION) {
            return
        }

        val title = sectionTitle(firstPosition) ?: return
        val pinnedTop = parent.paddingTop.toFloat()
        var headerTop = pinnedTop
        for (i in 1 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position != RecyclerView.NO_POSITION && isSectionStart(position)) {
                val nextHeaderTop = child.top + child.translationY - headerHeight
                headerTop = min(pinnedTop, nextHeaderTop - headerHeight)
                break
            }
        }

        // do not pin while the first header is still fully visible in its natural place
        val firstHeaderTop = firstChild.top + firstChild.translationY - headerHeight
        if (isSectionStart(firstPosition) && firstHeaderTop >= pinnedTop) {
            return
        }

        drawHeader(canvas, title, headerTop, left, right, isRtl)
    }

    private fun drawHeader(canvas: Canvas, title: String, top: Float, left: Float, right: Float, isRtl: Boolean) {
        canvas.drawRect(left, top, right, top + headerHeight, headerBackgroundPaint)
        val baseline = top + headerHeight / 2f - (headerTextPaint.descent() + headerTextPaint.ascent()) / 2f
        val textWidth = headerTextPaint.measureText(title)
        val x = if (isRtl) right - headerStartPx - textWidth else left + headerStartPx
        canvas.drawText(title, x, baseline, headerTextPaint)
    }

    companion object {
        private const val HAIRLINE_DP = 0.5f
        private const val HEADER_HEIGHT_DP = 28f
        private const val HEADER_TEXT_SIZE_SP = 15f
    }
}
