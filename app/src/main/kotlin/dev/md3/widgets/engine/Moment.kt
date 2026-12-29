package dev.md3.widgets.engine

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the phone knows, as far as the clocks show it. Null means unknown or not asked for. */
data class Status(
    /** Percent. */
    val battery: Int? = null,
    val charging: Boolean = false,
    val memory: Int? = null,
    val storage: Int? = null,
    val online: Boolean = true,
    /** Title and time of the next event today; the title says so when there is none. */
    val event: Pair<String, String> = "" to "",
    val alarm: Pair<String, String> = "" to "",
    val weather: Weather? = null,
)

data class Weather(
    val city: String,
    val temperature: Int,
    /** Name of a picture in assets/weather. */
    val icon: String,
    /** Minutes after midnight. */
    val sunrise: Int,
    val sunset: Int,
)

/** The instant a clock is drawn at, with the texts nearly every clock needs. */
class Moment(
    val now: LocalDateTime,
    val is24h: Boolean,
    val locale: Locale,
    val status: Status = Status(),
) {
    val hour24 = now.hour
    val minute = now.minute
    val second = now.second
    val hours = two(if (is24h) hour24 else if (hour24 % 12 == 0) 12 else hour24 % 12)
    val minutes = two(minute)
    val seconds = two(second)
    val meridiem = if (hour24 < 12) "AM" else "PM"

    /** Degrees from twelve o'clock. */
    val hourAngle = (hour24 % 12 + minute / 60f) * 30f
    val minuteAngle = minute * 6f

    val partOfDay = when {
        hour24 < 5 -> "Night"
        hour24 < 12 -> "Morning"
        hour24 < 18 -> "Afternoon"
        hour24 < 22 -> "Evening"
        else -> "Night"
    }

    /** A date text without the dots some languages put after short names. */
    fun date(pattern: String): String = now.format(DateTimeFormatter.ofPattern(pattern, locale)).replace(".", "")

    fun upper(pattern: String): String = date(pattern).uppercase(locale)

    private fun two(value: Int) = value.toString().padStart(2, '0')
}
