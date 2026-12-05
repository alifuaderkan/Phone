package org.fossify.phone.helpers

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperTextColor

const val IOS_CARD_RADIUS_DP = 12f
const val IOS_SEARCH_RADIUS_DP = 10f

private const val FILL_DARK_ALPHA = 0.14f
private const val FILL_LIGHT_ALPHA = 0.09f
private const val PRESSED_OVERLAY = 0.18f
private const val PRESS_FADE_DURATION = 250

/** Fill of search fields, keypad keys and similar controls, like iOS tertiarySystemFill. */
fun Context.getIosFillColor() = getProperTextColor().adjustAlpha(if (isIosDark()) FILL_DARK_ALPHA else FILL_LIGHT_ALPHA)

fun Context.getIosRed() = if (isIosDark()) IosColors.RED_DARK else IosColors.RED

fun Context.getIosGreen() = if (isIosDark()) IosColors.GREEN_DARK else IosColors.GREEN

fun Context.iosDp(dp: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)

fun Context.iosRoundedDrawable(color: Int, radiusDp: Float = IOS_CARD_RADIUS_DP): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = iosDp(radiusDp)
        setColor(color)
    }
}

fun Context.iosOvalDrawable(color: Int): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }
}

/**
 * iOS controls do not ripple, they briefly darken (or lighten) while pressed.
 */
fun Context.iosPressableDrawable(color: Int, radiusDp: Float = IOS_CARD_RADIUS_DP, oval: Boolean = false): Drawable {
    val overlay = if (color.getContrastColor() == Color.WHITE) Color.WHITE else Color.BLACK
    val pressedColor = ColorUtils.blendARGB(color, overlay, PRESSED_OVERLAY)
    val normal = if (oval) iosOvalDrawable(color) else iosRoundedDrawable(color, radiusDp)
    val pressed = if (oval) iosOvalDrawable(pressedColor) else iosRoundedDrawable(pressedColor, radiusDp)
    return StateListDrawable().apply {
        setExitFadeDuration(PRESS_FADE_DURATION)
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(), normal)
    }
}

/** A round control with an explicit pressed color, for translucent fills. */
fun Context.iosOvalStateDrawable(color: Int, pressedColor: Int): Drawable {
    return StateListDrawable().apply {
        setExitFadeDuration(PRESS_FADE_DURATION)
        addState(intArrayOf(android.R.attr.state_pressed), iosOvalDrawable(pressedColor))
        addState(intArrayOf(), iosOvalDrawable(color))
    }
}

fun Int.toColorStateList(): ColorStateList = ColorStateList.valueOf(this)
