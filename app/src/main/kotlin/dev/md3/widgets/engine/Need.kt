package dev.md3.widgets.engine

import java.time.LocalDateTime
import java.time.ZoneId

/**
 * A kind of information some widgets show besides the time. Only what the placed widgets need is
 * ever read. [sample] stands in for it in the gallery until the real thing is set up.
 *
 * A new kind takes one line here and one Source in widget/, which reads it.
 */
class Need<T : Any>(val name: String, private val make: (LocalDateTime) -> T) {
    /** [now] is the time the drawing shows; dates in the sample count from it. */
    fun sample(now: LocalDateTime = LocalDateTime.now()) = make(now)

    override fun toString() = name

    companion object {
        val STATUS = Need("status") { Samples.phone }
        val BATTERY = Need("battery") { Samples.battery }
        val WEATHER = Need("weather") { Samples.weather }
        val AGENDA = Need("agenda") { Samples.agenda(it.toLocalDate()) }
        val RESOURCES = Need("resources") { Samples.resources }
        val BLUETOOTH = Need("bluetooth") { Samples.bluetooth }
        val SWITCHES = Need("switches") { Samples.switches }
        val TRACK = Need("track") { Samples.track }
        val LYRICS = Need("lyrics") { Samples.lyrics }
        val SCREEN = Need("screen") { Samples.screen(it) }
        val STEPS = Need("steps") { Samples.steps }
        val HEALTH = Need("health") { Samples.health(it) }
        val WATER = Need("water") { Samples.water(it.toLocalDate()) }
        val PEOPLE = Need("people") { Samples.people(it.toLocalDate()) }
        val HOLIDAY = Need("holiday") { Samples.holiday(it.toLocalDate()) }
        val OCCASIONS = Need("occasions") { Samples.occasions(it.toLocalDate()) }
        val TASKS = Need("tasks") { Samples.tasks(it.toLocalDate()) }
        val NOTES = Need("notes") { Samples.notes }
        val TIMERS = Need("timers") { Samples.timers(it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()) }
        val SHELF = Need("shelf") { Samples.shelf }
        val MAIL = Need("mail") { Samples.mail(it) }
        val LIGHTS = Need("lights") { Samples.lights }
        val GITHUB = Need("github") { Samples.contributions(it.toLocalDate()) }
        val DATA = Need("data") { Samples.data }
        val ALARM = Need("alarm") { NextAlarm(it.toLocalDate().plusDays(1).atTime(7, 0)) }
        val HEADING = Need("heading") { Heading(312, false) }
        val TRANSLATION = Need("translation") { Samples.translation }
    }
}

/** What was read for one drawing. Compared with the last one to skip drawing the same again. */
data class Status(
    private val facts: Map<Need<*>, Any> = emptyMap(),
    /** Why something is missing, for the widgets that are about nothing else. */
    val missing: Map<Need<*>, Missing> = emptyMap(),
) {
    /** Null when it is unknown or was not asked for. */
    @Suppress("UNCHECKED_CAST")
    operator fun <T : Any> get(need: Need<T>): T? = facts[need] as T?

    fun <T : Any> with(need: Need<T>, value: T) = Status(facts + (need to value), missing - need)

    /** Only the part [needs] name. */
    fun only(needs: Set<Need<*>>) = Status(facts.filterKeys { it in needs }, missing.filterKeys { it in needs })

    /** Without what moves by itself while music plays, so that alone draws nothing again. */
    fun still(): Status {
        val track = this[Need.TRACK]?.takeIf { it.playing && it.length > 0 } ?: return this
        val out = with(Need.TRACK, track.still())
        return this[Need.LYRICS]?.let { out.with(Need.LYRICS, it.copy(now = if (it.now < 0 && it.lines.isEmpty()) -1 else 0)) } ?: out
    }

    // For the clocks, which show a little of everything.
    val weather get() = this[Need.WEATHER]
    val battery get() = this[Need.STATUS]?.battery
    val charging get() = this[Need.STATUS]?.charging ?: false
    val memory get() = this[Need.STATUS]?.memory
    val storage get() = this[Need.STATUS]?.storage
    val online get() = this[Need.STATUS]?.online ?: true
    val event get() = this[Need.STATUS]?.event ?: ("" to "")
    val alarm get() = this[Need.STATUS]?.alarm ?: ("" to "")
}

/** What to tell the user in place of a widget that has nothing to show yet. */
data class Missing(val symbol: Char, val text: String, val action: String = Action.SETTINGS)
