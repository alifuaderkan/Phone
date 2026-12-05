package org.fossify.phone.helpers

import android.app.Activity
import android.content.Context
import androidx.annotation.DrawableRes
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.isUpsideDownCakePlus
import org.fossify.phone.R
import org.fossify.phone.extensions.config
import org.fossify.phone.views.IosTabBar

/** The visible tabs in their iOS order, a page index of the main view pager is an index of this list. */
fun Context.getVisibleTabs() = tabsList.filter { config.showTabs and it != 0 }

@DrawableRes
fun getIosTabIcon(tab: Int) = when (tab) {
    TAB_CONTACTS -> R.drawable.ic_ios_tab_contacts
    TAB_FAVORITES -> R.drawable.ic_ios_tab_favorites
    else -> R.drawable.ic_ios_tab_recents
}

fun Context.getIosTabLabel(tab: Int): String {
    val stringId = when (tab) {
        TAB_CONTACTS -> R.string.contacts_tab
        TAB_FAVORITES -> R.string.favorites_tab
        else -> R.string.call_history_tab
    }

    return getString(stringId)
}

/**
 * The items of the bottom tab bar: the visible tabs followed by the Keypad. The Keypad is a separate
 * screen, so on the main screen it is an action and on the Keypad screen it is the selected tab.
 */
fun Context.getIosTabBarItems(keypadIsSelectable: Boolean): List<IosTabBar.Item> {
    val tabs = getVisibleTabs().map { tab -> IosTabBar.Item(icon = getIosTabIcon(tab), label = getIosTabLabel(tab)) }
    val keypad = IosTabBar.Item(
        icon = R.drawable.ic_ios_tab_keypad,
        label = getString(R.string.dialpad),
        isAction = !keypadIsSelectable
    )
    return tabs + keypad
}

fun Context.updateIosTabBarColors(tabBar: IosTabBar) {
    tabBar.setColors(
        active = getProperPrimaryColor(),
        inactive = getIosInactiveColor(),
        background = getIosBarColor(),
        separator = getIosSeparatorColor()
    )
}

/**
 * Switching tabs is instant on iOS, so the Keypad screen comes and goes without an activity animation.
 * Newer systems take the override from the Keypad activity itself, see [Activity.overrideActivityTransition].
 */
@Suppress("DEPRECATION")
fun Activity.skipTabTransition() {
    if (!isUpsideDownCakePlus()) {
        overridePendingTransition(0, 0)
    }
}
