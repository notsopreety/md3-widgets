package dev.md3.widgets.engine

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** What one day brought. Null is what nobody measured, which is not the same as zero. */
data class HealthDay(
    val steps: Int? = null,
    val meters: Int? = null,
    /** Calories burned by moving. */
    val active: Int? = null,
    /** All calories, those the body needs anyway included. */
    val burned: Int? = null,
    val floors: Int? = null,
    /** Minutes of exercise. */
    val exercise: Int? = null,
    val milliliters: Int? = null,
    val low: Int? = null,
    val high: Int? = null,
    val resting: Int? = null,
)

enum class Stage { AWAKE, REM, LIGHT, DEEP }

data class Phase(val stage: Stage, val from: LocalDateTime, val to: LocalDateTime) {
    val minutes get() = Duration.between(from, to).toMinutes().toInt()
}

/** One night. [phases] is empty when only its length is known. */
data class Sleep(val from: LocalDateTime, val to: LocalDateTime, val minutes: Int, val phases: List<Phase>) {
    fun of(stage: Stage) = phases.filter { it.stage == stage }.sumOf { it.minutes }
}

data class Pulse(val bpm: Int, val at: LocalDateTime)

/** From Health Connect, where watches and fitness apps put what they measure. */
data class Health(
    /** The day it was read on. */
    val day: LocalDate,
    /** The last seven days, that one last. */
    val days: List<HealthDay>,
    /** Steps by hour of that day. */
    val hours: List<Int>,
    /** The average pulse by hour of that day, 0 where there is none. */
    val pulses: List<Int>,
    val pulse: Pulse?,
    /** The nights before the last seven mornings. */
    val nights: List<Sleep?>,
    val grams: Int?,
    /** In percent. */
    val oxygen: Int?,
) {
    val today get() = days.last()

    /** The night before today or, until that is known, none. */
    val night get() = nights.last()

    val empty get() = days.all { it == HealthDay() } && nights.all { it == null } && pulse == null && grams == null && oxygen == null

    /** The same on a later day, of which nothing is known yet. */
    fun on(date: LocalDate): Health {
        val later = ChronoUnit.DAYS.between(day, date).toInt()
        if (later <= 0) return this
        fun <T> List<T>.shift(blank: T) = (this + List(later.coerceAtMost(7)) { blank }).takeLast(7)
        return copy(day = date, days = days.shift(HealthDay()), hours = List(24) { 0 }, pulses = List(24) { 0 }, nights = nights.shift(null))
    }
}
