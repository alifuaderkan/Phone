package org.fossify.phone.helpers

import android.app.Activity
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.ActionMode
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.phone.R
import org.fossify.phone.views.IosPopupMenu

private const val IOS_DONE_ORDER = 2000
private const val IOS_MORE_ORDER = 1000

/**
 * Turns the Material selection bar into the iOS one: the bar keeps the color of the navigation bar,
 * the title says how many items are selected (tap it to select all), the actions are accent glyphs,
 * the rest is in the "…" menu and "Done" ends the selection.
 * Call it from onActionModeCreated of the adapters.
 */
fun Activity.applyIosActionMode(mode: ActionMode?) {
    mode ?: return
    val accentColor = getProperPrimaryColor()
    val bar = window.decorView.findViewById<ViewGroup>(androidx.appcompat.R.id.action_mode_bar)
    bar?.setBackgroundColor(getIosBarColor())
    bar?.viewTreeObserver?.addOnGlobalLayoutListener {
        bar.findViewById<View>(androidx.appcompat.R.id.action_mode_close_button)?.let { close ->
            if (close.visibility != View.GONE) {
                close.visibility = View.GONE
            }
        }
        bar.hideMaterialOverflowButton()
    }

    (mode.customView as? TextView)?.apply {
        setTextColor(getProperTextColor())
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.ios_body_text_size))
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 1
        setSingleLine()
        setPaddingRelative(resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding), 0, paddingEnd, 0)
        showIosSelectionCount()
    }

    val menu = mode.menu
    // like the Delete button of iOS, destructive actions are red
    menu.children.forEach { item ->
        val name = runCatching { resources.getResourceEntryName(item.itemId) }.getOrDefault("")
        val isDestructive = name.contains("delete") || name.contains("remove")
        item.icon?.mutate()?.setTint(if (isDestructive) getIosRed() else accentColor)
        // the bar keeps room for the title: only Delete stays there, the rest goes to the "…" menu
        if (!isDestructive) {
            item.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
        }
    }
    addIosMoreItem(menu, bar)
    menu.add(Menu.NONE, R.id.ios_done, IOS_DONE_ORDER, R.string.ios_done).apply {
        setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        actionView = TextView(this@applyIosActionMode).apply {
            text = getString(R.string.ios_done)
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.ios_body_text_size))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            val padding = resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding)
            setPadding(padding, 0, padding, 0)
            setOnClickListener { mode.finish() }
        }
    }
}

private fun Activity.addIosMoreItem(menu: Menu, bar: ViewGroup?) {
    val icon = resources.getColoredDrawableWithColor(R.drawable.ic_ios_ellipsis_circle, getProperPrimaryColor())
    val popup = IosPopupMenu(this)
    menu.add(Menu.NONE, R.id.ios_more, IOS_MORE_ORDER, R.string.ios_more).apply {
        setIcon(icon)
        setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        setOnMenuItemClickListener {
            val anchor = bar?.findViewById<View>(R.id.ios_more) ?: window.decorView
            val items = IosPopupMenu.itemsOf(this@addIosMoreItem, menu) { id ->
                id == R.id.ios_done || bar?.findViewById<View>(id) != null
            }
            popup.show(anchor, items) { menu.performIdentifierAction(it.id, 0) }
            true
        }
    }
}

/** "3 / 120" becomes "3 Selected", like the title of an iOS list in edit mode. */
private fun TextView.showIosSelectionCount() {
    addTextChangedListener(object : TextWatcher {
        private var isUpdating = false

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

        override fun afterTextChanged(s: Editable?) {
            val count = s?.toString()?.substringBefore("/")?.trim()?.toIntOrNull() ?: return
            if (isUpdating) {
                return
            }

            isUpdating = true
            text = context.getString(R.string.ios_selected, count)
            isUpdating = false
            // the bar sized the title for the old, shorter text
            post {
                layoutParams = layoutParams?.apply {
                    width = (paint.measureText(text.toString()) + paddingStart + paddingEnd).toInt() + 1
                }
            }
        }
    })

    text = text
}

/** iOS puts every name that does not start with a letter under "#". */
fun String.toIosSectionLetter(): String {
    val first = trim().firstOrNull() ?: return "#"
    return if (first.isLetter()) first.uppercase() else "#"
}
