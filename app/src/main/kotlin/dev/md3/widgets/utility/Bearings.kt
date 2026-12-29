package dev.md3.widgets.utility

import dev.md3.widgets.engine.*
import java.time.Duration
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val POINTS = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** The direction the phone points in. It is measured for some seconds after a tap. */
val Compass = about("compass", "Compass", Need.HEADING, opens = Opens.COMPASS, flow = Flow.CENTRE) { now ->
    card()
    val degrees = now.degrees ?: 0
    shape("Cookie12Sided", 10f, 10f, 220f, colors.pillBg, -degrees.toFloat())
    // The dial turns so that its north is the real one; the mark at the top is the phone.
    turned(-degrees.toFloat()) {
        for (i in 0 until 24) if (i % 6 != 0) turned(i * 15f) { rect(cx - 1.5f, 24f, 3f, if (i % 3 == 0) 14f else 8f, 1.5f, colors.subtext.alpha(0.5f)) }
        listOf("N", "E", "S", "W").forEachIndexed { i, name ->
            turned(i * 90f) { center(name, Type(24f, 800, 100, 100), if (i == 0) colors.warning else colors.text, cx, 38f) }
        }
        turned(0f) { icon(Sym.navigation, 26f, colors.warning, cx, 64f, 1) }
    }
    rect(cx - 4, 2f, 8f, 20f, 4f, colors.accent)
    circle(cx, cy, 44f, if (now.live) colors.accent else colors.card)
    val color = if (now.live) colors.onAccent else colors.text
    if (now.degrees == null) {
        icon(Sym.touch_app, 36f, color, cx, cy)
        return@about
    }
    center("$degrees°", Type(28f, 780, 95, 100), color, cx, cy - 8)
    center(POINTS[(degrees / 45f).roundToInt() % 8], Type(17f, 650, 100, 100), color, cx, cy + 18, 0.8f)
}

/** When the next alarm rings. */
val NextAlarmClock = WidgetSpec("alarm_next", "Next alarm", needs = setOf(Need.ALARM), requires = Need.ALARM, pace = Pace.MINUTE, opens = Opens.CLOCK) {
    val time = (at.status[Need.ALARM] ?: Need.ALARM.sample(at.now)).time
    card(Rounding.VERY_LARGE)
    badge("Cookie9Sided", 18f, 18f, 76f, colors.accent, Sym.alarm, 38f, colors.onAccent)
    val days = Duration.between(at.now.toLocalDate().atStartOfDay(), time.toLocalDate().atStartOfDay()).toDays()
    val day = when (days) { 0L -> "Today"; 1L -> "Tomorrow"; else -> time.format(DateTimeFormatter.ofPattern("EEEE", at.locale)) }
    text(day, fit(day, Type(20f, 650, 100, 100), 118f, 1000f, 12f), colors.subtext, 222f, 56f, 1f, 0.5f)
    val clock = at.clock(time.hour * 60 + time.minute)
    text(clock, fit(clock, Type(76f, 780, 80, 100), 200f, 100f, 28f), colors.text, 20f, 190f, 0f, 1f)
    val minutes = Duration.between(at.now, time).toMinutes().coerceAtLeast(0)
    val left = "in " + listOfNotNull("${minutes / 1440} d".takeIf { minutes >= 1440 }, "${minutes / 60 % 24} h".takeIf { minutes >= 60 }, "${minutes % 60} min".takeIf { minutes < 1440 }).joinToString(" ")
    text(left, Type(20f, 600, 100, 100), colors.accent, 21f, 220f, 0f, 1f)
}
