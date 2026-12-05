package org.fossify.phone.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.phone.R
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * iOS-like bottom tab bar: equally wide items with a filled glyph above a small label, the selected
 * one tinted with the accent color, and a hairline on top. Action items (like Keypad) behave like
 * tabs visually but only report clicks.
 */
class IosTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    class Item(@DrawableRes val icon: Int, val label: String, val isAction: Boolean = false)

    private var items = listOf<Item>()
    private val hairlinePaint = Paint().apply { style = Paint.Style.FILL }
    private val hairline = max(1f, (resources.displayMetrics.density * HAIRLINE_DP).roundToInt().toFloat())
    private var activeColor = 0
    private var inactiveColor = 0

    var selectedPosition = -1
        private set

    var onTabSelected: ((position: Int) -> Unit)? = null
    var onTabReselected: ((position: Int) -> Unit)? = null
    var onActionClicked: ((item: Item) -> Unit)? = null

    val tabCount: Int
        get() = items.count { !it.isAction }

    init {
        orientation = HORIZONTAL
        setWillNotDraw(false)
    }

    fun setItems(newItems: List<Item>) {
        removeAllViews()
        items = newItems
        selectedPosition = -1

        val inflater = LayoutInflater.from(context)
        var tabPosition = 0
        newItems.forEach { item ->
            val view = inflater.inflate(R.layout.ios_tab_item, this, false)
            view.layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            view.findViewById<ImageView>(R.id.tab_item_icon).setImageResource(item.icon)
            view.findViewById<TextView>(R.id.tab_item_label).text = item.label
            view.contentDescription = item.label

            if (item.isAction) {
                view.setOnClickListener { onActionClicked?.invoke(item) }
            } else {
                val position = tabPosition++
                view.setOnClickListener {
                    if (position == selectedPosition) {
                        onTabReselected?.invoke(position)
                    } else {
                        select(position)
                    }
                }
            }

            addView(view)
        }

        updateItemColors()
    }

    fun select(position: Int, notify: Boolean = true) {
        if (position < 0 || position >= tabCount) {
            return
        }

        val changed = position != selectedPosition
        selectedPosition = position
        updateItemColors()
        if (changed && notify) {
            onTabSelected?.invoke(position)
        }
    }

    fun setColors(active: Int, inactive: Int, background: Int, separator: Int) {
        activeColor = active
        inactiveColor = inactive
        hairlinePaint.color = separator
        setBackgroundColor(background)
        updateItemColors()
        invalidate()
    }

    private fun updateItemColors() {
        var tabPosition = 0
        items.forEachIndexed { index, item ->
            val view = getChildAt(index) ?: return@forEachIndexed
            val isSelected = !item.isAction && tabPosition == selectedPosition
            if (!item.isAction) {
                tabPosition++
            }

            val color = if (isSelected) activeColor else inactiveColor
            view.isSelected = isSelected
            view.findViewById<ImageView>(R.id.tab_item_icon).applyColorFilter(color)
            view.findViewById<TextView>(R.id.tab_item_label).setTextColor(color)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), hairline, hairlinePaint)
    }

    companion object {
        private const val HAIRLINE_DP = 0.5f
    }
}
