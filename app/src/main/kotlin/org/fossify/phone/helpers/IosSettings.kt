package org.fossify.phone.helpers

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import androidx.core.view.isVisible
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.setSystemBarsAppearance
import org.fossify.commons.views.MyTextView
import org.fossify.phone.R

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
    val chevronColor = getIosTertiaryTextColor()
    holder.children.forEach { child ->
        if (child.getTag(R.id.ios_settings_grouped) == IOS_CARD) {
            val card = child as LinearLayout
            card.background = iosRoundedDrawable(cellColor)
            card.dividerDrawable = getIosSettingsDivider()
            card.children.forEach { row -> styleIosSettingsRow(row, secondaryColor, chevronColor) }
        } else if (child is TextView) {
            child.setTextColor(secondaryColor)
        }
    }
}

private const val IOS_CARD = "ios_card"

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
    val menu = toolbar.menu
    for (i in 0 until menu.size()) {
        menu.getItem(i).icon?.mutate()?.setTint(accentColor)
    }
}

private fun Activity.groupIntoIosCards(holder: LinearLayout) {
    val horizontalMargin = resources.getDimensionPixelSize(R.dimen.ios_grouped_horizontal_margin)
    var card: LinearLayout? = null
    holder.children.toList().forEach { child ->
        when {
            child.isIosDivider() -> {
                // the cards are separated by space, like on iOS
                child.layoutParams = child.layoutParams.apply { height = 0 }
                child.visibility = View.GONE
            }

            child is TextView -> {
                styleIosSectionHeader(child)
                card = null
            }

            else -> {
                val currentCard = card ?: LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
                    clipToOutline = true
                    setTag(R.id.ios_settings_grouped, IOS_CARD)
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginStart = horizontalMargin
                        marginEnd = horizontalMargin
                    }
                    holder.addView(this, holder.indexOfChild(child))
                    keepSectionHeaderInSync(holder)
                }

                card = currentCard
                holder.removeView(child)
                currentCard.addView(child)
                prepareIosSettingsRow(child)
            }
        }
    }

    // some room below the last card
    holder.setPadding(holder.paddingLeft, holder.paddingTop, holder.paddingRight, resources.getDimensionPixelSize(R.dimen.ios_card_page_bottom_padding))
}

private fun View.isIosDivider(): Boolean {
    val name = if (id != View.NO_ID) resources.getResourceEntryName(id) else ""
    return this is ImageView && name.endsWith("_divider")
}

/** A section header without rows, because the activity hid all of them, is hidden too. */
private fun LinearLayout.keepSectionHeaderInSync(holder: LinearLayout) {
    addOnLayoutChangeListener { card, _, _, _, _, _, _, _, _ ->
        val index = holder.indexOfChild(card)
        val header = holder.getChildAt(index - 1) as? TextView ?: return@addOnLayoutChangeListener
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
    header.letterSpacing = 0.02f
    (header.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
        it.marginStart = 0
        it.topMargin = 0
        it.bottomMargin = 0
        header.layoutParams = it
    }

    val start = resources.getDimensionPixelSize(R.dimen.ios_grouped_horizontal_margin) + resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding)
    header.setPaddingRelative(start, (IOS_SECTION_TOP_DP * density).toInt(), start, (IOS_SECTION_BOTTOM_DP * density).toInt())
}

private const val IOS_SECTION_TOP_DP = 24
private const val IOS_SECTION_BOTTOM_DP = 7

/** Puts the value of a "label above value" row at its end, like iOS table cells. */
private fun Activity.prepareIosSettingsRow(row: View) {
    if (row is RelativeLayout) {
        val texts = row.children.filterIsInstance<MyTextView>().toList()
        val switch = row.children.filterIsInstance<SwitchCompat>().firstOrNull()
        if (switch == null && texts.size == 2) {
            val (label, value) = texts
            val valueParams = value.layoutParams as RelativeLayout.LayoutParams
            if (valueParams.getRule(RelativeLayout.BELOW) == label.id) {
                valueParams.removeRule(RelativeLayout.BELOW)
                valueParams.width = ViewGroup.LayoutParams.WRAP_CONTENT
                valueParams.addRule(RelativeLayout.ALIGN_PARENT_END)
                valueParams.addRule(RelativeLayout.CENTER_VERTICAL)
                value.layoutParams = valueParams

                val labelParams = label.layoutParams as RelativeLayout.LayoutParams
                labelParams.addRule(RelativeLayout.CENTER_VERTICAL)
                labelParams.addRule(RelativeLayout.ALIGN_PARENT_START)
                labelParams.addRule(RelativeLayout.START_OF, value.id)
                labelParams.marginEnd = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.normal_margin)
                label.layoutParams = labelParams

                value.alpha = 1f
                value.maxLines = 1
                value.ellipsize = android.text.TextUtils.TruncateAt.END
                value.maxWidth = (resources.displayMetrics.widthPixels * IOS_VALUE_MAX_WIDTH_RATIO).toInt()
                value.setTag(R.id.ios_settings_grouped, IOS_VALUE)
            }
        } else if (switch == null && texts.size == 1) {
            texts.first().apply {
                layoutParams = (layoutParams as RelativeLayout.LayoutParams).apply { width = ViewGroup.LayoutParams.MATCH_PARENT }
                setTag(R.id.ios_settings_grouped, IOS_LINK)
            }
        }
    } else if (row is ConstraintLayout) {
        val texts = row.children.filterIsInstance<MyTextView>().toList()
        if (texts.size == 1 && row.childCount == 1) {
            texts.first().apply {
                layoutParams = (layoutParams as ConstraintLayout.LayoutParams).apply {
                    width = 0
                    endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                }
                setTag(R.id.ios_settings_grouped, IOS_LINK)
            }
        }
    }
}

private const val IOS_VALUE = "ios_value"
private const val IOS_LINK = "ios_link"
private const val IOS_VALUE_MAX_WIDTH_RATIO = 0.42f

private fun Activity.styleIosSettingsRow(row: View, secondaryColor: Int, chevronColor: Int) {
    if (row !is ViewGroup) {
        return
    }

    row.children.forEach { child ->
        when {
            child is SwitchCompat -> styleIosSwitch(child)
            child is TextView && child.getTag(R.id.ios_settings_grouped) == IOS_VALUE -> {
                child.setTextColor(secondaryColor)
                child.setIosChevron(chevronColor)
            }

            child is TextView && child.getTag(R.id.ios_settings_grouped) == IOS_LINK -> child.setIosChevron(chevronColor)
        }
    }
}

private fun TextView.setIosChevron(color: Int) {
    val chevron = context.resources.getColoredDrawableWithColor(R.drawable.ic_ios_disclosure, color)
    compoundDrawablePadding = context.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
    setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, chevron, null)
}

private fun Activity.getIosSettingsDivider(): Drawable {
    val hairline = GradientDrawable().apply {
        setColor(getIosSeparatorColor())
        setSize(1, resources.getDimensionPixelSize(R.dimen.ios_hairline).coerceAtLeast(1))
    }

    return InsetDrawable(hairline, resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding), 0, 0, 0)
}

/** A pill track in the accent color when on and a round white knob, like an iOS switch. */
fun Activity.styleIosSwitch(switch: SwitchCompat) {
    val density = resources.displayMetrics.density
    val knobInset = (IOS_SWITCH_KNOB_INSET_DP * density).toInt()
    val knobSize = ((IOS_SWITCH_HEIGHT_DP - 2 * IOS_SWITCH_KNOB_INSET_DP) * density).toInt()
    val offColor = ColorUtils.blendARGB(getProperBackgroundColor(), getProperTextColor(), if (isIosDark()) 0.24f else 0.11f)
    val pill = GradientDrawable().apply {
        cornerRadius = IOS_SWITCH_HEIGHT_DP / 2 * density
        setSize((IOS_SWITCH_WIDTH_DP * density).toInt(), (IOS_SWITCH_HEIGHT_DP * density).toInt())
        color = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(getProperPrimaryColor(), offColor)
        )
    }

    // the padding keeps the knob off the ends of the track
    val track = LayerDrawable(arrayOf(pill)).apply {
        setPadding(knobInset, 0, knobInset, 0)
    }

    val shadow = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.argb(IOS_SWITCH_SHADOW_ALPHA, 0, 0, 0))
        setSize(knobSize, knobSize)
    }

    val knob = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.WHITE)
        setSize(knobSize, knobSize)
    }

    val shadowOffset = (IOS_SWITCH_SHADOW_OFFSET_DP * density).toInt()
    val knobWithShadow = LayerDrawable(arrayOf(shadow, knob)).apply {
        setLayerInset(0, 0, shadowOffset, 0, -shadowOffset)
    }

    // the inset is reported as padding, so the switch moves the knob by the track width minus the knob
    val thumb = InsetDrawable(knobWithShadow, knobInset)
    if (switch is MaterialSwitch) {
        switch.thumbIconDrawable = null
        switch.trackDecorationDrawable = null
    }

    switch.thumbTintList = null
    switch.trackTintList = null
    switch.thumbDrawable = thumb
    switch.trackDrawable = track
    switch.switchMinWidth = (IOS_SWITCH_WIDTH_DP * density).toInt()
}

private const val IOS_SWITCH_WIDTH_DP = 51f
private const val IOS_SWITCH_HEIGHT_DP = 31f
private const val IOS_SWITCH_KNOB_INSET_DP = 2f
private const val IOS_SWITCH_SHADOW_OFFSET_DP = 1f
private const val IOS_SWITCH_SHADOW_ALPHA = 30
