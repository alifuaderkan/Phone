package org.fossify.phone.helpers

import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.ActionMenuView
import androidx.core.view.children
import androidx.core.view.isEmpty
import com.google.android.material.appbar.MaterialToolbar
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.phone.R
import org.fossify.phone.views.IosPopupMenu

private const val IOS_MORE_ORDER = 1000

/**
 * Replaces the Material overflow menu of a bar with an iOS "…" button that opens an [IosPopupMenu].
 * The toolbar needs the IosToolbarTheme, which hides the Material overflow button.
 */
fun MaterialToolbar.setupIosOverflowMenu() {
    if (menu.isEmpty() || menu.findItem(R.id.ios_more) != null) {
        return
    }

    // the Material overflow button would show the same actions a second time
    viewTreeObserver.addOnGlobalLayoutListener {
        hideMaterialOverflowButton()
        syncIosMoreVisibility()
    }

    val popup = IosPopupMenu(context)
    val icon = resources.getColoredDrawableWithColor(R.drawable.ic_ios_ellipsis_circle, context.getProperPrimaryColor())
    menu.add(Menu.NONE, R.id.ios_more, IOS_MORE_ORDER, R.string.ios_more).apply {
        setIcon(icon)
        setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        setOnMenuItemClickListener {
            val anchor = findViewById<View>(R.id.ios_more) ?: this@setupIosOverflowMenu
            val items = IosPopupMenu.itemsOf(context, menu) { id -> findViewById<View>(id) != null }
            popup.show(anchor, items) { menu.performIdentifierAction(it.id, 0) }
            true
        }
    }
}

/** The "…" button only shows up when some visible action has no room in the bar. */
private fun MaterialToolbar.syncIosMoreVisibility() {
    val more = menu.findItem(R.id.ios_more) ?: return
    val hasHiddenActions = menu.children.any {
        it.itemId != R.id.ios_more && it.isVisible && findViewById<View>(it.itemId) == null
    }
    if (more.isVisible != hasHiddenActions) {
        more.isVisible = hasHiddenActions
    }
}

internal fun ViewGroup.hideMaterialOverflowButton() {
    children.forEach { child ->
        // the class names are shortened in release builds, the layout params still mark the overflow button
        if ((child.layoutParams as? ActionMenuView.LayoutParams)?.isOverflowButton == true) {
            if (child.visibility != View.GONE) {
                child.visibility = View.GONE
            }
        } else if (child is ViewGroup) {
            child.hideMaterialOverflowButton()
        }
    }
}
