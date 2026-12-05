package org.fossify.phone.helpers

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.helpers.SORT_BY_FIRST_NAME
import org.fossify.commons.helpers.SORT_BY_SURNAME
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.views.IosMonogramDrawable
import java.util.Locale

private val WHITESPACE_REGEX = "\\s+".toRegex()

private const val AVATAR_DARK_TOP = 0.5f
private const val AVATAR_DARK_BOTTOM = 0.34f
private const val AVATAR_LIGHT_TOP = 0.3f
private const val AVATAR_LIGHT_BOTTOM = 0.46f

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

/** Neutral monogram gradient, tinted by the theme colors so it follows Material You. */
fun Context.getIosAvatarColors(): Pair<Int, Int> {
    val background = getProperBackgroundColor()
    val text = getProperTextColor()
    val (top, bottom) = if (isIosDark()) {
        AVATAR_DARK_TOP to AVATAR_DARK_BOTTOM
    } else {
        AVATAR_LIGHT_TOP to AVATAR_LIGHT_BOTTOM
    }

    return ColorUtils.blendARGB(background, text, top) to ColorUtils.blendARGB(background, text, bottom)
}

fun Context.getIosAvatarDrawable(name: String): Drawable {
    val (topColor, bottomColor) = getIosAvatarColors()
    return IosMonogramDrawable(getIosInitials(name), topColor, bottomColor)
}
