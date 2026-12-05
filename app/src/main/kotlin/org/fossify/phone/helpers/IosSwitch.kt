package org.fossify.phone.helpers

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import androidx.appcompat.widget.SwitchCompat
import androidx.core.graphics.ColorUtils
import com.google.android.material.materialswitch.MaterialSwitch
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

private const val IOS_SWITCH_WIDTH_DP = 51f
private const val IOS_SWITCH_HEIGHT_DP = 31f
private const val IOS_SWITCH_KNOB_INSET_DP = 2f
private const val IOS_SWITCH_SHADOW_OFFSET_DP = 1f
private const val IOS_SWITCH_SHADOW_ALPHA = 30
private const val IOS_SWITCH_OFF_DARK_TINT = 0.24f
private const val IOS_SWITCH_OFF_LIGHT_TINT = 0.11f

/** A pill track in the accent color when on and a round white knob, like an iOS switch. */
fun Activity.styleIosSwitch(switch: SwitchCompat) {
    val density = resources.displayMetrics.density
    val knobInset = (IOS_SWITCH_KNOB_INSET_DP * density).toInt()
    val offTint = if (isIosDark()) IOS_SWITCH_OFF_DARK_TINT else IOS_SWITCH_OFF_LIGHT_TINT
    val offColor = ColorUtils.blendARGB(getProperBackgroundColor(), getProperTextColor(), offTint)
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

    if (switch is MaterialSwitch) {
        switch.thumbIconDrawable = null
        switch.trackDecorationDrawable = null
    }

    switch.thumbTintList = null
    switch.trackTintList = null
    switch.thumbDrawable = getIosSwitchKnob(density, knobInset)
    switch.trackDrawable = track
    switch.switchMinWidth = (IOS_SWITCH_WIDTH_DP * density).toInt()
}

/** The inset is reported as padding, so the switch moves the knob by the track width minus the knob. */
private fun getIosSwitchKnob(density: Float, knobInset: Int): InsetDrawable {
    val knobSize = ((IOS_SWITCH_HEIGHT_DP - 2 * IOS_SWITCH_KNOB_INSET_DP) * density).toInt()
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

    return InsetDrawable(knobWithShadow, knobInset)
}
