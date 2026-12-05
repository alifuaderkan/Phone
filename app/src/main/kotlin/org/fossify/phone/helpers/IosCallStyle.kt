package org.fossify.phone.helpers

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

const val IOS_CALL_SECONDARY_TEXT_ALPHA = 0.6f

private const val KEYPAD_KEY_DARK_TINT = 0.2f
private const val KEYPAD_KEY_LIGHT_TINT = 0.1f
private const val CALL_GRADIENT_TOP_SHADE = 0.5f
private const val CALL_GRADIENT_MIDDLE_SHADE = 0.75f
private const val CALL_GRADIENT_BOTTOM_SHADE = 0.9f

/** Fill of the round keypad keys, a bit stronger than the other fills, like on iOS. */
fun Context.getIosKeypadKeyColor(): Int {
    val tint = if (isIosDark()) KEYPAD_KEY_DARK_TINT else KEYPAD_KEY_LIGHT_TINT
    return ColorUtils.blendARGB(getProperBackgroundColor(), getProperTextColor(), tint)
}

/** The call screen is always dark like on iOS, with a gradient tinted by the (Material You) accent color. */
fun Context.getIosCallBackground(): Drawable {
    val primary = getProperPrimaryColor()
    return GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(
            ColorUtils.blendARGB(primary, Color.BLACK, CALL_GRADIENT_TOP_SHADE),
            ColorUtils.blendARGB(primary, Color.BLACK, CALL_GRADIENT_MIDDLE_SHADE),
            ColorUtils.blendARGB(primary, Color.BLACK, CALL_GRADIENT_BOTTOM_SHADE)
        )
    )
}
