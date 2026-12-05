package org.fossify.phone.helpers

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.helpers.SORT_BY_FIRST_NAME
import org.fossify.commons.helpers.SORT_BY_SURNAME
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.views.IosMonogramDrawable
import java.util.Locale

/**
 * iOS-like look and feel. All colors are derived from the current app theme,
 * so Material You (dynamic colors) keeps working: only shapes, spacing and
 * typography follow iOS.
 */
object IosColors {
    const val RED = 0xFFFF3B30.toInt()
    const val RED_DARK = 0xFFFF453A.toInt()
    const val GREEN = 0xFF34C759.toInt()
    const val GREEN_DARK = 0xFF30D158.toInt()
}

const val IOS_CARD_RADIUS_DP = 12f
const val IOS_SEARCH_RADIUS_DP = 10f

fun Context.isIosDark() = getProperBackgroundColor().getContrastColor() == Color.WHITE

private fun Int.isNearlyBlack() = Color.red(this) < 20 && Color.green(this) < 20 && Color.blue(this) < 20

/** Page color behind grouped (inset, rounded) sections, like iOS systemGroupedBackground. */
fun Context.getIosGroupedBackgroundColor(): Int {
    val background = getProperBackgroundColor()
    return when {
        !isIosDark() -> ColorUtils.blendARGB(background, Color.BLACK, 0.05f)
        background.isNearlyBlack() -> background
        else -> ColorUtils.blendARGB(background, Color.BLACK, 0.55f)
    }
}

/** Color of the cells inside grouped sections, like iOS secondarySystemGroupedBackground. */
fun Context.getIosCellColor(): Int {
    val background = getProperBackgroundColor()
    return if (isIosDark() && background.isNearlyBlack()) {
        ColorUtils.blendARGB(background, Color.WHITE, 0.11f)
    } else {
        background
    }
}

/** Opaque color of the navigation and tab bars. */
fun Context.getIosBarColor(): Int {
    val background = getProperBackgroundColor()
    return when {
        !isIosDark() -> ColorUtils.blendARGB(background, Color.BLACK, 0.025f)
        background.isNearlyBlack() -> ColorUtils.blendARGB(background, Color.WHITE, 0.07f)
        else -> ColorUtils.blendARGB(background, Color.WHITE, 0.035f)
    }
}

fun Context.getIosSeparatorColor() = getProperTextColor().adjustAlpha(if (isIosDark()) 0.2f else 0.22f)

fun Context.getIosSecondaryTextColor() = getProperTextColor().adjustAlpha(0.6f)

fun Context.getIosTertiaryTextColor() = getProperTextColor().adjustAlpha(0.3f)

/** Unselected tab bar items and similar inactive glyphs, like iOS systemGray. */
fun Context.getIosInactiveColor() = getProperTextColor().adjustAlpha(0.45f)

/** Fill of search fields, keypad keys and similar controls, like iOS tertiarySystemFill. */
fun Context.getIosFillColor() = getProperTextColor().adjustAlpha(if (isIosDark()) 0.14f else 0.09f)

/** Fill of the round keypad keys, a bit stronger than the other fills, like on iOS. */
fun Context.getIosKeypadKeyColor(): Int {
    return ColorUtils.blendARGB(getProperBackgroundColor(), getProperTextColor(), if (isIosDark()) 0.2f else 0.1f)
}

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
    val pressedColor = ColorUtils.blendARGB(color, overlay, 0.18f)
    val normal = if (oval) iosOvalDrawable(color) else iosRoundedDrawable(color, radiusDp)
    val pressed = if (oval) iosOvalDrawable(pressedColor) else iosRoundedDrawable(pressedColor, radiusDp)
    return StateListDrawable().apply {
        setExitFadeDuration(250)
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(), normal)
    }
}

/** A round control with an explicit pressed color, for translucent fills. */
fun Context.iosOvalStateDrawable(color: Int, pressedColor: Int): Drawable {
    return StateListDrawable().apply {
        setExitFadeDuration(250)
        addState(intArrayOf(android.R.attr.state_pressed), iosOvalDrawable(pressedColor))
        addState(intArrayOf(), iosOvalDrawable(color))
    }
}

/** The call screen is always dark like on iOS, with a gradient tinted by the (Material You) accent color. */
fun Context.getIosCallBackground(): Drawable {
    val primary = getProperPrimaryColor()
    return GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(
            ColorUtils.blendARGB(primary, Color.BLACK, 0.5f),
            ColorUtils.blendARGB(primary, Color.BLACK, 0.75f),
            ColorUtils.blendARGB(primary, Color.BLACK, 0.9f)
        )
    )
}

const val IOS_CALL_SECONDARY_TEXT_ALPHA = 0.6f

fun Int.toColorStateList(): ColorStateList = ColorStateList.valueOf(this)

/**
 * Bolds the part of the name the list is sorted by, like the iOS contact list does.
 */
fun Contact.getIosStyledName(sorting: Int): CharSequence {
    val name = getNameToDisplay()
    val nameParts = listOf(prefix, firstName, middleName, surname, suffix).count { it.isNotBlank() }
    val boldPart = when {
        nameParts <= 1 -> name
        sorting and SORT_BY_SURNAME != 0 -> surname.ifBlank { firstName }
        sorting and SORT_BY_FIRST_NAME != 0 -> firstName.ifBlank { surname }
        // sorted by the full name, so by whatever is shown first
        Contact.startWithSurname -> surname.ifBlank { firstName }
        else -> firstName.ifBlank { surname }
    }

    val start = name.indexOf(boldPart)
    if (boldPart.isBlank() || start == -1) {
        return name
    }

    return SpannableString(name).apply {
        setSpan(StyleSpan(Typeface.BOLD), start, start + boldPart.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

/** Up to two initials, like the monograms iOS shows for contacts without a photo. */
fun getIosInitials(name: String): String {
    val words = name.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() && it.first().isLetter() }
    val initials = when {
        words.isEmpty() -> ""
        words.size == 1 -> words.first().take(1)
        else -> words.first().take(1) + words.last().take(1)
    }

    return initials.uppercase(Locale.getDefault())
}

private val WHITESPACE_REGEX = "\\s+".toRegex()

/** Neutral monogram gradient, tinted by the theme colors so it follows Material You. */
fun Context.getIosAvatarColors(): Pair<Int, Int> {
    val background = getProperBackgroundColor()
    val text = getProperTextColor()
    return if (isIosDark()) {
        Pair(ColorUtils.blendARGB(background, text, 0.5f), ColorUtils.blendARGB(background, text, 0.34f))
    } else {
        Pair(ColorUtils.blendARGB(background, text, 0.3f), ColorUtils.blendARGB(background, text, 0.46f))
    }
}

fun Context.getIosAvatarDrawable(name: String): Drawable {
    val (topColor, bottomColor) = getIosAvatarColors()
    return IosMonogramDrawable(getIosInitials(name), topColor, bottomColor)
}
