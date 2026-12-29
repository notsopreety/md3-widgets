package dev.md3.widgets.widget

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.CalendarContract.Instances
import android.provider.ContactsContract.CommonDataKinds.Event as Day
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import androidx.core.net.toUri
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Event
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Occasion
import dev.md3.widgets.engine.People
import dev.md3.widgets.engine.Person
import dev.md3.widgets.engine.Sym
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Birthdays and starred contacts. They never leave the phone. */
object PeopleSource : Source<People>(Need.PEOPLE) {
    private const val PERMISSION = Manifest.permission.READ_CONTACTS

    override fun setup(context: Context) =
        if (allowed(context, PERMISSION)) null else Setup(Sym.contacts, R.string.need_contacts, R.string.need_contacts_hint, PERMISSION)

    override fun plan(context: Context, wanted: Boolean) = ContentJob.Watch.CONTACTS.plan(context, wanted && allowed(context, PERMISSION))

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): People? {
        if (!allowed(context, PERMISSION)) return null
        val today = LocalDate.now()
        return People(birthdays(context).sortedBy { it.days(today) }.take(12), favorites(context))
    }

    private fun birthdays(context: Context): List<Occasion> {
        val found = LinkedHashMap<Long, Occasion>()
        context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(Data.CONTACT_ID, Data.DISPLAY_NAME, Day.START_DATE, Data.PHOTO_THUMBNAIL_URI),
            "${Data.MIMETYPE} = ? AND ${Day.TYPE} = ${Day.TYPE_BIRTHDAY}", arrayOf(Day.CONTENT_ITEM_TYPE), null,
        )?.use { rows ->
            while (rows.moveToNext()) {
                val date = date(rows.getString(2)) ?: continue
                val name = rows.getString(1) ?: continue
                found[rows.getLong(0)] = Occasion(rows.getLong(0), name, date, true, Person(name, face(context, rows.getString(3)), ""))
            }
        }
        return found.values.toList()
    }

    private fun favorites(context: Context): List<Person> {
        val found = LinkedHashMap<Long, Person>()
        context.contentResolver.query(
            Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.DISPLAY_NAME, Phone.NUMBER, Phone.PHOTO_URI),
            "${Contacts.STARRED} = 1", null, "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.SORT_KEY_PRIMARY}",
        )?.use { rows ->
            while (rows.moveToNext() && found.size < 6) {
                val id = rows.getLong(0)
                if (id !in found) found[id] = Person(rows.getString(1).orEmpty(), face(context, rows.getString(3)), rows.getString(2).orEmpty())
            }
        }
        return found.values.toList()
    }

    /** 1990-05-17, 19900517, or --05-17 when the year is left out. */
    internal fun date(text: String?): LocalDate? {
        val digits = text.orEmpty().substringBefore('T').filter(Char::isDigit)
        return try {
            when (digits.length) {
                8 -> LocalDate.of(digits.take(4).toInt(), digits.substring(4, 6).toInt(), digits.takeLast(2).toInt())
                4 -> LocalDate.of(Occasion.UNKNOWN, digits.take(2).toInt(), digits.takeLast(2).toInt())
                else -> null
            }
        } catch (_: DateTimeException) {
            null
        }
    }

    /** By address, so that an unchanged picture is the same object and nothing is drawn again. */
    private val faces = HashMap<String, Bitmap?>()

    private fun face(context: Context, address: String?): Bitmap? = if (address == null) null else faces.getOrPut(address) {
        try {
            val bytes = context.contentResolver.openInputStream(address.toUri())?.use { it.readBytes() } ?: return@getOrPut null
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = maxOf(1, size.outWidth / 256) })
        } catch (_: Exception) {
            null // Removed meanwhile, or not a picture.
        }
    }

    internal fun forget() = faces.clear()
}

/** The next day off, from a holiday calendar, such as the one Google adds for the user's country. */
object HolidaySource : Source<Event>(Need.HOLIDAY) {
    override fun setup(context: Context) = CalendarSource.setup(context)

    override fun missing(context: Context) = Missing(Sym.celebration, context.getString(R.string.no_holidays), Action.OPEN)

    override fun plan(context: Context, wanted: Boolean) = Unit // The calendar rarely changes; the widget is drawn anew every day.

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Event? {
        if (setup(context) != null) return null
        val today = LocalDate.now()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
            ContentUris.appendId(it, today.plusDays(366).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        }.build()
        val holidays = "(${Instances.OWNER_ACCOUNT} LIKE '%#holiday%' OR ${Instances.CALENDAR_DISPLAY_NAME} LIKE '%holiday%')"
        context.contentResolver.query(uri, arrayOf(Instances.TITLE, Instances.BEGIN), "$holidays AND ${Instances.ALL_DAY} = 1", null, Instances.BEGIN)?.use { rows ->
            while (rows.moveToNext()) {
                val start = LocalDateTime.ofEpochSecond(rows.getLong(1) / 1000, 0, ZoneOffset.UTC)
                if (start.toLocalDate() >= today) return Event(rows.getString(0).orEmpty(), start, start, true)
            }
        }
        return null
    }
}
