package org.fossify.phone.helpers

import android.content.Context
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor

/**
 * iOS-like look and feel. All colors are derived from the current app theme,
 * so Material You (dynamic colors) keeps working: only shapes, spacing and
 * typography follow iOS. Only these semantic colors are fixed, like on iOS.
 */
object IosColors {
    const val RED = 0xFFFF3B30.toInt()
    const val RED_DARK = 0xFFFF453A.toInt()
    const val GREEN = 0xFF34C759.toInt()
    const val GREEN_DARK = 0xFF30D158.toInt()
}

private const val NEARLY_BLACK_CHANNEL = 20
private const val GROUPED_LIGHT_SHADE = 0.05f
private const val GROUPED_DARK_SHADE = 0.55f
private const val CELL_BLACK_TINT = 0.11f
private const val BAR_LIGHT_SHADE = 0.025f
private const val BAR_BLACK_TINT = 0.07f
private const val BAR_DARK_TINT = 0.035f
private const val SEPARATOR_DARK_ALPHA = 0.2f
private const val SEPARATOR_LIGHT_ALPHA = 0.22f
private const val SECONDARY_TEXT_ALPHA = 0.6f
private const val TERTIARY_TEXT_ALPHA = 0.3f
private const val INACTIVE_ALPHA = 0.45f

fun Context.isIosDark() = getProperBackgroundColor().getContrastColor() == Color.WHITE

private fun Int.isNearlyBlack(): Boolean {
    return maxOf(Color.red(this), Color.green(this), Color.blue(this)) < NEARLY_BLACK_CHANNEL
}

/** Page color behind grouped (inset, rounded) sections, like iOS systemGroupedBackground. */
fun Context.getIosGroupedBackgroundColor(): Int {
    val background = getProperBackgroundColor()
    return when {
        !isIosDark() -> ColorUtils.blendARGB(background, Color.BLACK, GROUPED_LIGHT_SHADE)
        background.isNearlyBlack() -> background
        else -> ColorUtils.blendARGB(background, Color.BLACK, GROUPED_DARK_SHADE)
    }
}

/** Color of the cells inside grouped sections, like iOS secondarySystemGroupedBackground. */
fun Context.getIosCellColor(): Int {
    val background = getProperBackgroundColor()
    return if (isIosDark() && background.isNearlyBlack()) {
        ColorUtils.blendARGB(background, Color.WHITE, CELL_BLACK_TINT)
    } else {
        background
    }
}

/** Opaque color of the navigation and tab bars. */
fun Context.getIosBarColor(): Int {
    val background = getProperBackgroundColor()
    return when {
        !isIosDark() -> ColorUtils.blendARGB(background, Color.BLACK, BAR_LIGHT_SHADE)
        background.isNearlyBlack() -> ColorUtils.blendARGB(background, Color.WHITE, BAR_BLACK_TINT)
        else -> ColorUtils.blendARGB(background, Color.WHITE, BAR_DARK_TINT)
    }
}

fun Context.getIosSeparatorColor(): Int {
    return getProperTextColor().adjustAlpha(if (isIosDark()) SEPARATOR_DARK_ALPHA else SEPARATOR_LIGHT_ALPHA)
}

fun Context.getIosSecondaryTextColor() = getProperTextColor().adjustAlpha(SECONDARY_TEXT_ALPHA)

fun Context.getIosTertiaryTextColor() = getProperTextColor().adjustAlpha(TERTIARY_TEXT_ALPHA)

/** Unselected tab bar items and similar inactive glyphs, like iOS systemGray. */
fun Context.getIosInactiveColor() = getProperTextColor().adjustAlpha(INACTIVE_ALPHA)
