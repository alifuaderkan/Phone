package org.fossify.phone.helpers

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.PhoneLookup
import android.telecom.Call
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.getIntValue
import org.fossify.commons.extensions.getLongValue
import org.fossify.commons.extensions.getPhoneNumberTypeText
import org.fossify.commons.extensions.getStringValueOrNull
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.phone.R
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.isConference
import org.fossify.phone.models.CallContact
import java.util.concurrent.ConcurrentHashMap

// the call screen and the notification ask for the same caller many times during a call
private val callContactCache = ConcurrentHashMap<String, CallContact>()

fun clearCallContactCache() = callContactCache.clear()

/** Calls back right away if the caller is already known, from a background thread otherwise. */
fun getCallContact(context: Context, call: Call?, callback: (CallContact) -> Unit) {
    if (call.isConference()) {
        callback(CallContact(context.getString(R.string.conference), "", "", ""))
        return
    }

    val handle = try {
        call?.details?.handle?.toString()
    } catch (_: NullPointerException) {
        null
    }

    if (handle == null) {
        callback(CallContact("", "", "", ""))
        return
    }

    val uri = Uri.decode(handle)
    if (!uri.startsWith("tel:")) {
        return
    }

    val number = uri.substringAfter("tel:")
    val cachedContact = callContactCache[number]
    if (cachedContact != null) {
        callback(cachedContact)
        return
    }

    ensureBackgroundThread {
        val formattedNumber = if (context.config.formatPhoneNumbers) number.formatPhoneNumber() else number
        val callContact = lookupContact(context, number)
            ?: lookupPrivateContact(context, number)
            ?: CallContact(name = formattedNumber, photoUri = "", number = "", numberLabel = "")
        callContact.number = formattedNumber
        callContactCache[number] = callContact
        callback(callContact)
    }
}

/** Asks the system for just this number, loading all contacts to find one takes seconds on big address books. */
private fun lookupContact(context: Context, number: String): CallContact? {
    if (number.isEmpty()) {
        return null
    }

    val nameColumn = if (context.config.startNameWithSurname) {
        PhoneLookup.DISPLAY_NAME_ALTERNATIVE
    } else {
        PhoneLookup.DISPLAY_NAME
    }

    return try {
        val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val projection = arrayOf(
            nameColumn,
            PhoneLookup.PHOTO_URI,
            PhoneLookup.TYPE,
            PhoneLookup.LABEL,
            PhoneLookup.CONTACT_ID
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return null
            }

            val name = cursor.getStringValueOrNull(nameColumn)
            if (name.isNullOrBlank()) {
                return null
            }

            val numberLabel = if (hasMultipleNumbers(context, cursor.getLongValue(PhoneLookup.CONTACT_ID))) {
                context.getPhoneNumberTypeText(
                    type = cursor.getIntValue(PhoneLookup.TYPE),
                    label = cursor.getStringValueOrNull(PhoneLookup.LABEL).orEmpty()
                )
            } else {
                ""
            }

            CallContact(
                name = name,
                photoUri = cursor.getStringValueOrNull(PhoneLookup.PHOTO_URI).orEmpty(),
                number = "",
                numberLabel = numberLabel
            )
        }
    } catch (_: Exception) {
        null
    }
}

private fun hasMultipleNumbers(context: Context, contactId: Long): Boolean {
    val selection = "${Phone.CONTACT_ID} = ?"
    return context.contentResolver.query(
        Phone.CONTENT_URI,
        arrayOf(Phone.NORMALIZED_NUMBER, Phone.NUMBER),
        selection,
        arrayOf(contactId.toString()),
        null
    )?.use { cursor ->
        // synced accounts often hold the same number more than once
        val numbers = HashSet<String>()
        while (cursor.moveToNext()) {
            numbers.add(cursor.getString(0) ?: cursor.getString(1).orEmpty())
        }
        numbers.size > 1
    } ?: false
}

/** Contacts stored only in Fossify Contacts are not known to the system. */
private fun lookupPrivateContact(context: Context, number: String): CallContact? {
    return try {
        // arguments: favorites only, with phone numbers only
        val cursor = context.contentResolver.query(
            MyContactsContentProvider.CONTACTS_CONTENT_URI, null, null, arrayOf("0", "1"), null
        )
        val contact = MyContactsContentProvider.getContacts(context, cursor)
            .firstOrNull { it.doesHavePhoneNumber(number) } ?: return null
        val phoneNumber = contact.phoneNumbers.firstOrNull { it.value == number }
        val numberLabel = if (contact.phoneNumbers.size > 1 && phoneNumber != null) {
            context.getPhoneNumberTypeText(phoneNumber.type, phoneNumber.label)
        } else {
            ""
        }

        CallContact(
            name = contact.getNameToDisplay(),
            photoUri = contact.photoUri,
            number = "",
            numberLabel = numberLabel
        )
    } catch (_: Exception) {
        null
    }
}
