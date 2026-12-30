package dev.md3.widgets.engine

import android.graphics.Bitmap
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.LocalDateTime

// What the sources read. All of these are compared by value, see Status.

/** The odds and ends on the clocks. Percentages; null means unknown. */
data class Phone(
    val battery: Int? = null,
    val charging: Boolean = false,
    val memory: Int? = null,
    val storage: Int? = null,
    val online: Boolean = true,
    /** Title and time of the next event today; the title says so when there is none. */
    val event: Pair<String, String> = "" to "",
    val alarm: Pair<String, String> = "" to "",
)

data class Battery(
    val name: String,
    /** Percent. */
    val level: Int,
    val charging: Boolean,
    /** Until full while charging, otherwise until empty; null when Android has no estimate. */
    val minutes: Int?,
)

data class Amount(val used: Long, val total: Long) {
    val share get() = if (total > 0) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
}

data class Resources(
    /** How fast the processor runs, from 0 to its top speed 1. Apps may not see how busy it is. */
    val cpu: Float?,
    val megahertz: Int,
    val memory: Amount,
    val swap: Amount?,
    val disk: Amount,
    val battery: Int,
    val plugged: Boolean,
    /** Of the battery, in °C. */
    val heat: Float?,
)

/** A connected Bluetooth device. */
data class Device(val name: String, val battery: Int?, val symbol: Char, val audio: Boolean)

data class Switches(
    val muted: Boolean,
    /** Percent. */
    val volume: Int,
    val micMuted: Boolean,
    val wifi: Boolean,
    val bluetooth: Boolean,
    /** The device sound comes out of. */
    val output: String,
    val outputSymbol: Char,
    val playing: Boolean,
    val recording: Boolean,
    val night: Boolean,
    val torch: Boolean = false,
    /** Do not disturb, in any of its degrees. */
    val quiet: Boolean = false,
    val ringer: Ringer = Ringer.RING,
    val rotation: Boolean = false,
    val airplane: Boolean = false,
    val hotspot: Boolean = false,
    val location: Boolean = false,
    val mobileData: Boolean = false,
)

enum class Ringer(val key: String, val label: String) { RING("ring", "Ring"), VIBRATE("vibrate", "Vibrate"), SILENT("silent", "Silent") }

/** Bytes sent and received by all apps together. */
data class DataUse(val mobileToday: Long, val mobileMonth: Long, val wifiToday: Long, val wifiMonth: Long)

/** The next time an alarm rings. */
data class NextAlarm(val time: LocalDateTime)

/** Where the top of the phone points, in degrees from north; null before it was ever asked. [live] while it still turns. */
data class Heading(val degrees: Int?, val live: Boolean)

/** What is playing, or was until just now. */
data class Track(
    val title: String,
    val artist: String,
    /** The app that plays it. */
    val player: String,
    val icon: Bitmap?,
    val art: Bitmap?,
    /** The mean colour of [art]. */
    val tone: Int?,
    val playing: Boolean,
    /** In seconds, when it was read; [length] is 0 for a live stream. */
    val position: Int,
    val length: Int,
    val previous: Boolean,
    val next: Boolean,
    val output: String,
    val outputSymbol: Char,
    /** [position] to the millisecond, and how many of them pass in one. */
    val millis: Long = position * 1000L,
    val speed: Float = 1f,
) {
    val progress get() = share(millis)

    fun share(millis: Long) = if (length > 0) (millis / 1000f / length).coerceIn(0f, 1f) else 0f

    /** Without what changes by itself while a song plays. */
    fun still() = copy(position = 0, millis = 0)

    companion object {
        val NONE = Track("Nothing playing", "Play something to see it here", "", null, null, null, false, 0, 0, false, false, "", Sym.speaker)
    }
}

/** The words of a song; [now] is the line being sung, -1 before the first. */
data class Lyrics(val lines: List<String>, val now: Int)

/** One entry of the calendar. An all-day event starts at midnight and ends on the same day. */
data class Event(val title: String, val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean) {
    /** When it stops being "next". */
    val over: LocalDateTime get() = if (allDay) start.toLocalDate().plusDays(1).atStartOfDay() else end

    fun isOn(day: LocalDate) = start.toLocalDate() == day
}

/** How long the screen was used, in seconds, without the home screen. */
data class ScreenUse(
    /** Today's apps, the most used first. */
    val apps: List<AppUse>,
    /** Today, by hour. */
    val hours: List<Int>,
    /** Of the days before today that are known, 0 when none is. */
    val average: Int,
    /** The nights before the last seven mornings, the oldest first: when the phone was last used, null when unknown. */
    val nights: List<LocalDateTime?>,
    /** When the screen was last taken up after a pause of five minutes or more. */
    val since: LocalDateTime,
    /** The last seven days, today last; 0 where Android remembers nothing. */
    val week: List<Int>,
    /** How often the phone was unlocked today. */
    val unlocks: Int,
) {
    val total get() = hours.sum()
}

data class AppUse(val key: String, val name: String, val icon: Bitmap?, val seconds: Int)

/** Steps, counted by the phone and by whatever else the user wears. */
data class Steps(
    val today: Int,
    /** The last seven days, today last; null where nobody counted. */
    val week: List<Int?>,
    /** Today, by hour. */
    val hours: List<Int>,
)

data class Person(val name: String, val photo: Bitmap?, val number: String)

/** A day that returns every year or, without [yearly], comes once. */
data class Occasion(val id: Long, val title: String, val date: LocalDate, val yearly: Boolean, val person: Person? = null) {
    fun next(today: LocalDate): LocalDate =
        if (!yearly) date else date.withYear(today.year).let { if (it < today) date.withYear(today.year + 1) else it }

    fun days(today: LocalDate) = ChronoUnit.DAYS.between(today, next(today)).toInt()

    /** Null when the year is not known. */
    fun age(today: LocalDate) = (next(today).year - date.year).takeIf { yearly && date.year > UNKNOWN && it > 0 }

    companion object {
        /** Stands for a year that was left out; a leap year, for the 29th of February. */
        const val UNKNOWN = 1604
    }
}

/** From the contacts. */
data class People(val birthdays: List<Occasion>, val favorites: List<Person>)

/** Glasses of water by day. */
data class Water(val days: Map<LocalDate, Int>) {
    fun on(day: LocalDate) = days[day] ?: 0
}

data class Task(val id: Long, val text: String, val due: LocalDate?)

data class Tasks(
    /** What is left to do: what is due first comes first, then the rest as it was written down. */
    val open: List<Task>,
    val doneToday: Int,
)

/** With [keep] it came from Google Keep, where it is changed too. */
data class Note(val id: Long, val title: String, val text: String, val keep: Boolean = false)

/** A timer. Times are milliseconds since 1970, [left] milliseconds. */
data class Countdown(val id: Long, val seconds: Int, val end: Long, val left: Long, val paused: Boolean, val finished: Boolean) {
    fun left(now: Long) = if (finished) 0 else if (paused) left else (end - now).coerceAtLeast(0)
}

data class Stopwatch(val start: Long, val kept: Long, val laps: Int) {
    val running get() = start > 0

    fun time(now: Long) = kept + if (running) now - start else 0
}

/** Work and rest in turns; [round] counts the work phases from 0. [plan] is minutes of work, rest and long rest, and the rounds before that. */
data class Pomodoro(val end: Long, val left: Long, val round: Int, val rest: Boolean, val plan: List<Int>) {
    val running get() = end > 0
    val long get() = rest && round == plan[3] - 1
    val length get() = plan[if (long) 2 else if (rest) 1 else 0] * 60_000L

    fun left(now: Long) = if (running) (end - now).coerceIn(0, length) else left.coerceAtMost(length)
}

data class Timers(val countdowns: List<Countdown>, val stopwatch: Stopwatch, val pomodoro: Pomodoro)

/** A file the user put on the shelf; [address] is its content URI. */
data class Item(val address: String, val name: String, val thumb: Bitmap?)

/** An unread mail, as its notification tells. */
data class Mail(val from: String, val subject: String, val time: LocalDateTime)

/** A lamp of Home Assistant. [level] is 0 to 1; [color] is what it shines in. */
data class Light(val id: String, val name: String, val on: Boolean, val level: Float, val color: Int, val online: Boolean)

/** A year of contributions on GitHub, day by day; the last one is today. */
data class Contributions(val login: String, val days: List<Int>, val until: LocalDate) {
    val total get() = days.sum()

    /** Days in a row up to now; today may still be empty. */
    val streak get() = days.dropLast(if (days.lastOrNull() == 0) 1 else 0).takeLastWhile { it > 0 }.size
    val longest get() = days.fold(0 to 0) { (best, run), n -> (if (n > 0) run + 1 else 0).let { maxOf(best, it) to it } }.first
}

/** The last text put into the translator. Languages are codes; [from] may be "auto". */
data class Translation(
    val from: String, val to: String, val text: String, val result: String,
    /** What "auto" turned out to be. */
    val found: String = "",
    val failed: Boolean = false,
)
