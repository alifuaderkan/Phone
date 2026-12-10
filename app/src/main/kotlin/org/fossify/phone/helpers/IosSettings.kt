package org.fossify.phone.helpers

import android.app.Activity
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.setSystemBarsAppearance
import org.fossify.phone.R

internal const val IOS_CARD = "ios_card"

private const val IOS_SECTION_TOP_DP = 24
private const val IOS_SECTION_BOTTOM_DP = 7
private const val IOS_SECTION_LETTER_SPACING = 0.02f

/**
 * Turns a flat Fossify settings list (section labels, rows and dividers in one LinearLayout) into
 * iOS grouped sections: small gray section headers above inset rounded cards, values on the right
 * with a disclosure chevron and iOS-like switches. The views stay the same objects, so the
 * activity code keeps working. Call it at the end of onResume, after the generic text colors.
 */
fun Activity.applyIosSettingsStyle(holder: LinearLayout, toolbar: MaterialToolbar?) {
    val pageColor = getIosGroupedBackgroundColor()
    window.setSystemBarsAppearance(pageColor)
    var page: View? = holder
    while (page != null && page.id != android.R.id.content) {
        page.setBackgroundColor(pageColor)
        page = page.parent as? View
    }

    toolbar?.let { applyIosToolbarStyle(it, pageColor) }

    if (holder.getTag(R.id.ios_settings_grouped) != true) {
        groupIntoIosCards(holder)
        holder.setTag(R.id.ios_settings_grouped, true)
    }

    val cellColor = getIosCellColor()
    val secondaryColor = getIosSecondaryTextColor()
    holder.children.forEach { child ->
        if (child.getTag(R.id.ios_settings_grouped) == IOS_CARD) {
            val card = child as LinearLayout
            card.background = iosRoundedDrawable(cellColor)
            card.dividerDrawable = getIosSettingsDivider()
            card.children.forEach { row -> styleIosSettingsRow(row) }
        } else if (child is TextView) {
            child.setTextColor(secondaryColor)
        }
    }
}

/** A plain iOS navigation bar: the page color, a centered title and accent bar buttons. */
fun Activity.applyIosToolbarStyle(toolbar: MaterialToolbar, pageColor: Int) {
    val accentColor = getProperPrimaryColor()
    (toolbar.parent as? AppBarLayout)?.apply {
        setBackgroundColor(pageColor)
        isLiftOnScroll = false
        elevation = 0f
    }

    toolbar.setBackgroundColor(pageColor)
    toolbar.isTitleCentered = true
    toolbar.setTitleTextColor(getProperTextColor())
    toolbar.navigationIcon = resources.getColoredDrawableWithColor(R.drawable.ic_arrow_left_vector, accentColor)
    toolbar.overflowIcon = resources.getColoredDrawableWithColor(R.drawable.ic_ios_ellipsis_circle, accentColor)
    toolbar.setupIosOverflowMenu()
    toolbar.menu.children.forEach { it.icon?.mutate()?.setTint(accentColor) }
}

private fun Activity.groupIntoIosCards(holder: LinearLayout) {
    var card: LinearLayout? = null
    holder.children.toList().forEach { child ->
        when {
            child.isIosDivider() -> hideIosDivider(child)
            child is TextView -> {
                styleIosSectionHeader(child)
                card = null
            }

            else -> {
                val currentCard = card ?: createIosCard(holder, before = child)
                card = currentCard
                holder.removeView(child)
                currentCard.addView(child)
                prepareIosSettingsRow(child)
            }
        }
    }

    // some room below the last card
    val bottomPadding = resources.getDimensionPixelSize(R.dimen.ios_card_page_bottom_padding)
    holder.setPadding(holder.paddingLeft, holder.paddingTop, holder.paddingRight, bottomPadding)
}

private fun View.isIosDivider(): Boolean {
    val name = if (id != View.NO_ID) resources.getResourceEntryName(id) else ""
    return this is ImageView && name.endsWith("_divider")
}

/** The cards are separated by space, like on iOS. */
private fun hideIosDivider(divider: View) {
    divider.layoutParams = divider.layoutParams.apply { height = 0 }
    divider.visibility = View.GONE
}

private fun Activity.createIosCard(holder: LinearLayout, before: View): LinearLayout {
    val horizontalMargin = resources.getDimensionPixelSize(R.dimen.ios_grouped_horizontal_margin)
    val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    params.marginStart = horizontalMargin
    params.marginEnd = horizontalMargin

    val card = LinearLayout(this)
    card.orientation = LinearLayout.VERTICAL
    card.showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    card.clipToOutline = true
    card.layoutParams = params
    card.setTag(R.id.ios_settings_grouped, IOS_CARD)
    holder.addView(card, holder.indexOfChild(before))
    card.keepSectionHeaderInSync(holder)
    return card
}

/** A section header without rows, because the activity hid all of them, is hidden too. */
private fun LinearLayout.keepSectionHeaderInSync(holder: LinearLayout) {
    addOnLayoutChangeListener { card, _, _, _, _, _, _, _, _ ->
        val header = holder.getChildAt(holder.indexOfChild(card) - 1) as? TextView ?: return@addOnLayoutChangeListener
        val hasRows = (card as ViewGroup).children.any { it.isVisible }
        if (header.isVisible != hasRows) {
            header.post { header.isVisible = hasRows }
        }
    }
}

private fun Activity.styleIosSectionHeader(header: TextView) {
    val density = resources.displayMetrics.density
    header.isAllCaps = true
    header.typeface = Typeface.DEFAULT
    header.setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.ios_footnote_text_size))
    header.letterSpacing = IOS_SECTION_LETTER_SPACING
    (header.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
        it.marginStart = 0
        it.topMargin = 0
        it.bottomMargin = 0
        header.layoutParams = it
    }

    val start = resources.getDimensionPixelSize(R.dimen.ios_grouped_horizontal_margin) +
        resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding)
    val top = (IOS_SECTION_TOP_DP * density).toInt()
    val bottom = (IOS_SECTION_BOTTOM_DP * density).toInt()
    header.setPaddingRelative(start, top, start, bottom)
}
