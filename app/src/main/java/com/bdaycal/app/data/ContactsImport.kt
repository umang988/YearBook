package com.bdaycal.app.data

import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import com.bdaycal.app.domain.colorIndexFor
import com.bdaycal.app.domain.maxDaysIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactDate(val month: Int, val day: Int, val year: Int?)

object ContactsImport {

    /**
     * Contacts store birthdays in a few shapes: "1995-12-14", "--12-14" (no year), "19951214",
     * sometimes with a time attached. Years before 1900 are placeholders some apps use for "unknown".
     */
    fun parse(raw: String): ContactDate? {
        val s = raw.trim()
        val full = Regex("""^(\d{4})-?(\d{1,2})-?(\d{1,2})""").find(s)
        val noYear = Regex("""^--(\d{1,2})-?(\d{1,2})""").find(s)
        val (y, m, d) = when {
            noYear != null -> Triple(null, noYear.groupValues[1].toInt(), noYear.groupValues[2].toInt())
            full != null -> Triple(
                full.groupValues[1].toInt(),
                full.groupValues[2].toInt(),
                full.groupValues[3].toInt(),
            )
            else -> return null
        }
        if (m !in 1..12 || d !in 1..maxDaysIn(m)) return null
        return ContactDate(m, d, y?.takeIf { it >= 1900 })
    }

    /**
     * What a contact's event becomes here: birthdays stay birthdays, anniversaries are marriage
     * anniversaries, and custom events keep their label as an Other. Unlabelled "other" events are skipped.
     */
    fun kindFor(type: Int, label: String?): Pair<Kind, String>? = when (type) {
        Event.TYPE_BIRTHDAY -> Kind.BIRTHDAY to ""
        Event.TYPE_ANNIVERSARY -> Kind.MARRIAGE to ""
        Event.TYPE_CUSTOM -> label?.trim()?.takeIf { it.isNotEmpty() }?.let { Kind.OTHER to it }
        else -> null
    }

    suspend fun read(context: Context): List<Birthday> = withContext(Dispatchers.IO) {
        val found = mutableListOf<Birthday>()
        val projection = arrayOf(
            ContactsContract.Data.DISPLAY_NAME,
            Event.START_DATE,
            Event.TYPE,
            Event.LABEL,
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ?"
        val args = arrayOf(Event.CONTENT_ITEM_TYPE)
        context.contentResolver.query(ContactsContract.Data.CONTENT_URI, projection, selection, args, null)
            ?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0)?.trim().orEmpty()
                    val date = c.getString(1)?.let(::parse) ?: continue
                    val (kind, label) = kindFor(c.getInt(2), c.getString(3)) ?: continue
                    if (name.isEmpty()) continue
                    found += Birthday(
                        name = name, month = date.month, day = date.day, year = date.year,
                        colorIndex = colorIndexFor(name), kind = kind, label = label,
                    )
                }
            }
        found
    }

    /** Drops anything already saved (same name, kind and day), and duplicates within the contacts themselves. */
    fun newOnly(found: List<Birthday>, existing: List<Birthday>): List<Birthday> {
        fun key(b: Birthday) = listOf(b.name.trim().lowercase(), b.kind, b.month, b.day)
        val seen = existing.map(::key).toMutableSet()
        return found.filter { seen.add(key(it)) }
    }
}
