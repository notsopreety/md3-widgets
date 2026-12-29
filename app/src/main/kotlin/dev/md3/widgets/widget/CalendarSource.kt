package dev.md3.widgets.widget

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract.Instances
import dev.md3.widgets.R
import dev.md3.widgets.engine.Event
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Sym
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** The phone's calendars, read only with the user's permission and never sent anywhere. */
object CalendarSource : Source<List<Event>>(Need.AGENDA) {
    private const val PERMISSION = Manifest.permission.READ_CALENDAR

    override fun setup(context: Context) =
        if (allowed(context, PERMISSION)) null
        else Setup(Sym.calendar_month, R.string.need_calendar, R.string.need_calendar_hint, PERMISSION)

    override fun plan(context: Context, wanted: Boolean) = ContentJob.Watch.CALENDAR.plan(context, wanted && allowed(context, PERMISSION))

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = read(context)

    /** The visible events the widgets can show, by time. Null without the permission. */
    fun read(context: Context): List<Event>? {
        if (!allowed(context, PERMISSION)) return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        // A month view begins with the last days of the month before, and the week may too.
        val from = today.withDayOfMonth(1).minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(35).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
        }.build()
        val columns = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
        val events = mutableListOf<Event>()
        context.contentResolver.query(uri, columns, "${Instances.VISIBLE} = 1", null, Instances.BEGIN)?.use { rows ->
            while (rows.moveToNext()) {
                // All-day events are stored in UTC and can belong to a neighbouring day here.
                val allDay = rows.getInt(3) == 1
                fun time(column: Int) = LocalDateTime.ofInstant(Instant.ofEpochMilli(rows.getLong(column)), if (allDay) ZoneOffset.UTC else zone)
                events += Event(rows.getString(0).orEmpty().ifBlank { context.getString(R.string.event) }, time(1), time(2), allDay)
            }
        }
        return events.sortedWith(compareBy({ it.start.toLocalDate() }, { it.start }))
    }
}
