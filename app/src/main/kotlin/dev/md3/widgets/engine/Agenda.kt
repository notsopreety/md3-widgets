package dev.md3.widgets.engine

import java.time.LocalDate
import java.time.LocalDateTime

/** One entry of the calendar. An all-day event starts at midnight and ends on the same day. */
data class Event(val title: String, val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean) {
    /** When it stops being "next". */
    val over: LocalDateTime get() = if (allDay) start.toLocalDate().plusDays(1).atStartOfDay() else end

    fun isOn(day: LocalDate) = start.toLocalDate() == day
}
