package dev.md3.widgets.wellbeing

import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.mix
import java.time.format.DateTimeFormatter

/* What several wellbeing widgets draw. */

internal val FIGURE = Type(46f, 780, 85, 100)
internal val LABEL = Type(15f, 600, 100, 100)
internal val SMALL = Type(12f, 600, 100, 100)

/** For what is not today: between the accent and its pale fill, so that it stands out from any card. */
internal val Pen.soft get() = mix(colors.accent, colors.pillFill, 0.45f)

/** Pillars side by side, each as high as its value; empty ones stay a dot. With [track] the way up is shown as well. */
internal fun Pen.pillars(values: List<Int>, peak: Int, x: Float, y: Float, w: Float, h: Float, gap: Float, track: Int?, color: (Int) -> Int) {
    val wide = (w - gap * (values.size - 1)) / values.size
    val round = minOf(wide / 2, 14f)
    values.forEachIndexed { i, value ->
        val left = x + i * (wide + gap)
        if (track != null) rect(left, y, wide, h, round, track)
        val high = maxOf(minOf(wide, h), h * value / maxOf(1, peak)).coerceAtMost(h)
        if (value > 0) rect(left, y + h - high, wide, high, round, color(i))
        else if (track == null) rect(left, y + h - minOf(wide, 8f), wide, minOf(wide, 8f), minOf(wide, 8f) / 2, colors.pillBg)
    }
}

/** The first letters of the last seven days under as many columns, today's stands out. */
internal fun Pen.weekdays(x: Float, y: Float, w: Float, gap: Float) {
    val wide = (w - gap * 6) / 7
    val format = DateTimeFormatter.ofPattern("EEEEE", at.locale)
    repeat(7) { i ->
        val day = at.now.toLocalDate().minusDays(6L - i).format(format).uppercase(at.locale)
        text(day, SMALL, if (i == 6) colors.accent else colors.subtext, x + i * (wide + gap) + wide / 2, y, 0.5f, 1f)
    }
}

/** The hours 0, 6, 12 and 18 under a day of 24 columns. */
internal fun Pen.clockMarks(x: Float, y: Float, w: Float) = listOf(0, 6, 12, 18).forEach { hour ->
    text(if (at.is24h) "$hour" else "${if (hour % 12 == 0) 12 else hour % 12} ${if (hour < 12) "AM" else "PM"}", SMALL, colors.subtext, x + w * hour / 24, y, 0f, 1f)
}

/** A line across the chart where the goal is. */
internal fun Pen.goalLine(x: Float, y: Float, w: Float) {
    val dashes = 24
    val step = w / dashes
    repeat(dashes) { rect(x + it * step, y - 1, step * 0.5f, 2f, 1f, colors.subtext.fade(0.5f)) }
}

/** A big number with a small word behind it, both on [line]. Returns where it ends. */
internal fun Pen.amount(number: String, unit: String, style: Type, x: Float, line: Float, most: Float, color: Int = colors.text): Float {
    val small = Type((style.size * 0.4f).coerceAtLeast(13f), 600, 100, 100)
    val tail = if (unit.isEmpty()) 0f else measure(unit, small) + 5
    val big = fit(number, style, most - tail, 1000f, 14f)
    val end = x + baseline(number, big, color, x, line)
    if (unit.isNotEmpty()) baseline(unit, small, colors.subtext, end + 5, line)
    return end + tail
}

internal fun Pen.count(n: Int) = "%,d".format(at.locale, n)

/** Hours and minutes as short as they can be. */
internal fun short(minutes: Int) = if (minutes < 60) "${minutes}m" else "${minutes / 60}h ${minutes % 60}m"
