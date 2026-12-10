package org.fossify.phone.views

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import androidx.core.view.isVisible
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.phone.R
import org.fossify.phone.helpers.getIosRed
import org.fossify.phone.helpers.getIosSeparatorColor
import org.fossify.phone.helpers.iosDp
import org.fossify.phone.helpers.isIosDark

/**
 * An iOS context menu: a rounded panel with one row per action, the title at the start and the icon at the end,
 * destructive actions in red and an optional checkmark in front of the selected row.
 * Used for the "…" button of the bars and wherever Android would show a popup menu.
 */
class IosPopupMenu(private val context: Context, private val forceDark: Boolean = false) {

    class Item(
        val id: Int,
        val title: CharSequence,
        val icon: Drawable? = null,
        val checked: Boolean = false,
        val destructive: Boolean = false,
    )

    private var popup: PopupWindow? = null
    private var onItemClick: ((Item) -> Unit)? = null
    private var showsCheckmarks = false

    val isShowing: Boolean
        get() = popup?.isShowing == true

    /** Shows the menu below [anchor], or above it with [above], like the audio menu of the iOS call screen. */
    fun show(anchor: View, items: List<Item>, above: Boolean = false, onClick: (Item) -> Unit) {
        dismiss()
        onItemClick = onClick
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
            dividerDrawable = GradientDrawable().apply {
                setColor(separatorColor())
                setSize(1, context.iosDp(HAIRLINE_DP).toInt().coerceAtLeast(1))
            }
            background = GradientDrawable().apply {
                cornerRadius = context.iosDp(CORNER_RADIUS_DP)
                setColor(panelColor())
            }
            clipToOutline = true
        }

        fill(list, items)
        val width = context.iosDp(WIDTH_DP).toInt()
        val gap = context.iosDp(ANCHOR_GAP_DP).toInt()
        val yOffset = if (above) {
            val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
            list.measure(widthSpec, View.MeasureSpec.UNSPECIFIED)
            -(anchor.height + list.measuredHeight + gap)
        } else {
            gap
        }

        popup = PopupWindow(list, width, ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = context.iosDp(ELEVATION_DP)
            animationStyle = android.R.style.Animation_Dialog
            isOutsideTouchable = true
            showAsDropDown(anchor, 0, yOffset, Gravity.END)
        }
    }

    /** Replaces the rows of a shown menu, like the audio routes while a headset connects. */
    fun update(items: List<Item>) {
        val list = popup?.contentView as? LinearLayout ?: return
        fill(list, items)
    }

    fun dismiss() {
        popup?.dismiss()
        popup = null
    }

    private fun fill(list: LinearLayout, items: List<Item>) {
        list.removeAllViews()
        showsCheckmarks = items.any { it.checked }
        items.forEach { item -> list.addView(createRow(list, item)) }
    }

    private fun createRow(parent: ViewGroup, item: Item): View {
        val row = LayoutInflater.from(context).inflate(R.layout.item_ios_popup_menu, parent, false)
        val color = if (item.destructive) context.getIosRed() else textColor()
        row.findViewById<ImageView>(R.id.ios_menu_check).apply {
            visibility = if (item.checked) View.VISIBLE else if (showsCheckmarks) View.INVISIBLE else View.GONE
            setColorFilter(color)
        }

        row.findViewById<TextView>(R.id.ios_menu_title).apply {
            text = item.title
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.ios_body_text_size))
        }

        row.findViewById<ImageView>(R.id.ios_menu_icon).apply {
            isVisible = item.icon != null
            setImageDrawable(item.icon?.mutate())
            setColorFilter(color)
        }

        row.setOnClickListener {
            dismiss()
            onItemClick?.invoke(item)
        }

        return row
    }

    private fun isDark() = forceDark || context.isIosDark()

    private fun textColor() = if (forceDark) Color.WHITE else context.getProperTextColor()

    private fun separatorColor(): Int {
        return if (forceDark) Color.WHITE.withAlpha(DARK_SEPARATOR_ALPHA) else context.getIosSeparatorColor()
    }

    private fun panelColor(): Int {
        return when {
            forceDark -> DARK_PANEL
            isDark() -> ColorUtils.blendARGB(context.getProperBackgroundColor(), Color.WHITE, DARK_PANEL_TINT)
            else -> ColorUtils.blendARGB(context.getProperBackgroundColor(), Color.BLACK, LIGHT_PANEL_SHADE)
        }
    }

    private fun Int.withAlpha(alpha: Float) = ColorUtils.setAlphaComponent(this, (alpha * MAX_ALPHA).toInt())

    companion object {
        private const val WIDTH_DP = 250f
        private const val CORNER_RADIUS_DP = 13f
        private const val ELEVATION_DP = 16f
        private const val ANCHOR_GAP_DP = 4f
        private const val HAIRLINE_DP = 0.5f
        private const val DARK_PANEL = 0xF22C2C2E.toInt()
        private const val DARK_PANEL_TINT = 0.12f
        private const val LIGHT_PANEL_SHADE = 0.04f
        private const val DARK_SEPARATOR_ALPHA = 0.18f
        private const val MAX_ALPHA = 255

        /** The visible actions of a menu that are not shown as bar buttons, ready for an [IosPopupMenu]. */
        fun itemsOf(context: Context, menu: Menu, isShownInBar: (Int) -> Boolean): List<Item> {
            return menu.children
                .filter { it.isVisible && it.itemId != R.id.ios_more && !isShownInBar(it.itemId) }
                .map { menuItem ->
                    val name = runCatching {
                        context.resources.getResourceEntryName(menuItem.itemId)
                    }.getOrDefault("")
                    Item(
                        id = menuItem.itemId,
                        title = menuItem.title ?: "",
                        icon = menuItem.icon,
                        destructive = DESTRUCTIVE_WORDS.any { name.contains(it) }
                    )
                }
                .toList()
        }

        private val DESTRUCTIVE_WORDS = listOf("delete", "remove", "clear", "block")
    }
}
