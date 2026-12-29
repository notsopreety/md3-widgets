package dev.md3.widgets.dates

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Event
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.WidgetSpec
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.WeekFields

/*
 * Ports of the shell's date and calendar widgets (ii-p3drovfx, GPL-3.0), in its design units.
 * The original's name is given above each one.
 */

/** Shows only the date: drawn once a day. */
internal fun date(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), flow: Flow = Flow.SPREAD, draw: Pen.(Dates) -> Unit,
) = WidgetSpec(id, name, width = width, height = height, own = own, pace = Pace.DAY, opens = Opens.CALENDAR, flow = flow) { draw(Dates(this)) }

/** Shows events too, and with [must] nothing without them. */
internal fun events(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), must: Boolean = false,
    bleed: Float = 0f, without: Set<String> = emptySet(), pace: Pace = Pace.QUARTER, flow: Flow = Flow.SPREAD, draw: Pen.(Dates) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, needs = setOf(Need.AGENDA), requires = Need.AGENDA.takeIf { must },
    pace = pace, opens = Opens.CALENDAR, bleed = bleed, without = without, flow = flow,
) { draw(Dates(this)) }

/** Weeks, months and events around the day a widget is drawn on. */
internal class Dates(private val pen: Pen) {
    private val at = pen.at
    val today: LocalDate = at.now.toLocalDate()

    /** Null when the calendar may not be read. */
    val agenda: List<Event>? = at.status[Need.AGENDA]

    fun text(day: LocalDate, pattern: String): String = day.format(DateTimeFormatter.ofPattern(pattern, at.locale)).replace(".", "")

    fun text(pattern: String) = text(today, pattern)

    fun title(day: LocalDate, pattern: String) = text(day, pattern).replaceFirstChar { it.uppercase(at.locale) }

    fun title(pattern: String) = title(today, pattern)

    /** The seven days of the week, from the day the user's region starts it on. */
    val week: List<LocalDate> = weekOf(today)

    private fun weekOf(day: LocalDate): List<LocalDate> {
        val first = day.with(WeekFields.of(at.locale).dayOfWeek(), 1)
        return List(7) { first.plusDays(it.toLong()) }
    }

    /** Whole weeks that cover this month. */
    val month: List<LocalDate> by lazy {
        val last = today.withDayOfMonth(today.lengthOfMonth())
        generateSequence(weekOf(today.withDayOfMonth(1)).first()) { it.plusDays(1) }
            .takeWhile { !it.isAfter(weekOf(last).last()) }.toList()
    }

    val weekNumber = today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    fun isWeekend(day: LocalDate) = day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY

    fun on(day: LocalDate): List<Event> = agenda.orEmpty().filter { it.isOn(day) }

    /** The running or next event of the coming week. */
    val next: Event? by lazy {
        agenda.orEmpty().firstOrNull { it.over >= at.now && ChronoUnit.DAYS.between(today, it.start.toLocalDate()) in 0..6 }
    }

    fun time(event: Event) = if (event.allDay) "All day" else at.clock(event.start.hour * 60 + event.start.minute)

    fun span(event: Event, dash: String = " - ") =
        if (event.allDay) "All day" else time(event) + dash + at.clock(event.end.hour * 60 + event.end.minute)

    /** The time today, otherwise the day. */
    fun whenIs(event: Event) = if (event.isOn(today)) time(event) else title(event.start.toLocalDate(), "EEE")
}

/** The dark inner rim the shell gives its older cards. */
internal fun Pen.rim(radius: Float) {
    if (!set.bool("innerShadow")) return
    val inside = rounded(0f, 0f, width, height, radius)
    innerShadow(inside, 24f, 0.35f)
}
