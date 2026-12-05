package org.fossify.phone.helpers

import android.app.Activity
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.children
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.views.MyTextView
import org.fossify.phone.R

private const val IOS_VALUE = "ios_value"
private const val IOS_LINK = "ios_link"
private const val IOS_VALUE_MAX_WIDTH_RATIO = 0.42f

/** Puts the value of a "label above value" row at its end and gives navigation rows a chevron, like iOS cells. */
internal fun Activity.prepareIosSettingsRow(row: View) {
    when (row) {
        is RelativeLayout -> prepareIosRelativeRow(row)
        is ConstraintLayout -> prepareIosConstraintRow(row)
    }
}

private fun Activity.prepareIosRelativeRow(row: RelativeLayout) {
    val texts = row.children.filterIsInstance<MyTextView>().toList()
    val hasSwitch = row.children.any { it is SwitchCompat }
    when {
        hasSwitch -> Unit
        texts.size == 2 -> moveIosValueToEnd(label = texts[0], value = texts[1])
        texts.size == 1 -> texts.first().apply {
            layoutParams = (layoutParams as RelativeLayout.LayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
            }
            setTag(R.id.ios_settings_grouped, IOS_LINK)
        }
    }
}

private fun Activity.moveIosValueToEnd(label: TextView, value: TextView) {
    val valueParams = value.layoutParams as RelativeLayout.LayoutParams
    if (valueParams.getRule(RelativeLayout.BELOW) != label.id) {
        return
    }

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
    value.ellipsize = TextUtils.TruncateAt.END
    value.maxWidth = (resources.displayMetrics.widthPixels * IOS_VALUE_MAX_WIDTH_RATIO).toInt()
    value.setTag(R.id.ios_settings_grouped, IOS_VALUE)
}

private fun prepareIosConstraintRow(row: ConstraintLayout) {
    val label = row.getChildAt(0) as? MyTextView
    if (row.childCount != 1 || label == null) {
        return
    }

    label.layoutParams = (label.layoutParams as ConstraintLayout.LayoutParams).apply {
        width = 0
        endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
    }

    label.setTag(R.id.ios_settings_grouped, IOS_LINK)
}

internal fun Activity.styleIosSettingsRow(row: View) {
    if (row !is ViewGroup) {
        return
    }

    val secondaryColor = getIosSecondaryTextColor()
    val chevronColor = getIosTertiaryTextColor()
    row.children.forEach { child ->
        val tag = child.getTag(R.id.ios_settings_grouped)
        when {
            child is SwitchCompat -> styleIosSwitch(child)
            child is TextView && tag == IOS_VALUE -> {
                child.setTextColor(secondaryColor)
                child.setIosChevron(chevronColor)
            }

            child is TextView && tag == IOS_LINK -> child.setIosChevron(chevronColor)
        }
    }
}

private fun TextView.setIosChevron(color: Int) {
    val chevron = context.resources.getColoredDrawableWithColor(R.drawable.ic_ios_disclosure, color)
    compoundDrawablePadding = context.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
    setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, chevron, null)
}

internal fun Activity.getIosSettingsDivider(): Drawable {
    val hairline = GradientDrawable().apply {
        setColor(getIosSeparatorColor())
        setSize(1, resources.getDimensionPixelSize(R.dimen.ios_hairline).coerceAtLeast(1))
    }

    return InsetDrawable(hairline, resources.getDimensionPixelSize(R.dimen.ios_card_row_horizontal_padding), 0, 0, 0)
}
