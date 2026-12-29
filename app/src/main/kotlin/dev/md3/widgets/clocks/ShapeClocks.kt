package dev.md3.widgets.clocks

import android.graphics.Path
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val SHAPES = "Shapes"

private fun caps(size: Float, wght: Int, wdth: Int, spacing: Float = 1.5f) = Type(size, wght, wdth, spacing = spacing)

// BloomClockWidget
val BloomClock = WidgetSpec(
    "clock_bloom", "Bloom", SHAPES, flow = Flow.WHOLE, own = listOf(toggle("filled", "Filled with the accent colour", false)),
) {
    val filled = set.bool("filled")
    shadowed(shadows) {
        shape("Sunny", cx - 118, cy - 118, 236f, if (filled) colors.accent else tint(colors.card))
    }
    val hours = Type(112f, 760, 40, 100, 144)
    val minutes = Type(76f, 300, 120, 0, 144, -10)
    val top = cy + 2 - (hours.height + minutes.height - 30) / 2
    text(at.hours, hours, if (filled) colors.onAccent else colors.accent, cx, top, 0.5f)
    val color = if (filled) colors.onAccent else colors.text
    text(at.minutes, minutes, color, cx, top + hours.height - 30, 0.5f)
    if (!at.is24h) text(at.meridiem, caps(10f, 700, 125), color, cx, 20f, 0.5f)
}

// CapsuleClockWidget
val CapsuleClock = WidgetSpec(
    "clock_capsule", "Capsule", SHAPES, 492f, flow = Flow.WHOLE, own = listOf(toggle("showDate", "Date")),
) {
    shadowed(shadows) { path(capsulePath(width - 8, 196f, 4f, 30), tint(colors.card)) }
    val hours = Type(150f, 760, 40, 100, 144)
    val minutes = Type(150f, 300, 110, 0, 144)
    var x = 40f
    x += text(at.hours, hours, colors.accent, x, cy, 0f, 0.5f) + 16
    x += text(at.minutes, minutes, colors.text, x, cy, 0f, 0.5f)
    if (set.bool("showDate")) {
        val top = caps(12f, 800, 120)
        val day = Type(40f, 700, 60, 100)
        val bottom = caps(12f, 600, 120)
        var y = cy - (top.height + day.height + bottom.height - 4) / 2
        text(at.upper("EEE"), top, colors.accent, width - 46, y, 1f)
        y += top.height - 2
        text(at.now.dayOfMonth.toString(), day, colors.text, width - 46, y, 1f)
        y += day.height - 2
        text(at.upper("MMM"), bottom, colors.subtext, width - 46, y, 1f)
    }
    if (!at.is24h) text(at.meridiem, caps(12f, 700, 125), colors.subtext, x + 8, cy - hours.height / 2 + 34)
}

// DomeClockWidget: a day-long arc with one hand.
val DomeClock = WidgetSpec("clock_dome", "Dome", SHAPES, 492f, flow = Flow.WHOLE, own = listOf(toggle("showDate", "Date"))) {
    val foot = Rounding.LARGE
    val reach = sqrt(240f * 240f - foot * foot)
    val dome = Path().apply {
        moveTo(cx - reach + foot, height)
        lineTo(cx + reach - foot, height)
        quadTo(cx + reach, height, cx + reach, height - foot)
        // Through both feet with radius 240, so its centre is a little below them.
        val centre = height
        val start = -Math.toDegrees(kotlin.math.asin(foot / 240.0)).toFloat()
        arcTo(cx - 240, centre - 240, cx + 240, centre + 240, start, -180 - 2 * start, false)
        quadTo(cx - reach, height, cx - reach + foot, height)
        close()
    }
    shadowed(shadows) { path(dome, tint(colors.card)) }
    val py = height - 14 - 39
    val progress = (at.hour24 + at.minute / 60f) / 24
    for (i in 0..24) {
        val lived = i / 24f <= progress
        val angle = (-90 + i * 7.5) * PI / 180
        val x = cx + (sin(angle) * 158).toFloat()
        val y = py - (cos(angle) * 158).toFloat()
        val color = if (lived) colors.text else colors.subtext
        if (i == 6 || i == 12 || i == 18) {
            center("$i", Type(20f, 700, 80, 100), color, x, y, if (lived) 1f else 0.6f)
        } else {
            circle(x, y, if (i % 3 == 0) 4f else 2.5f, if (lived) color else color.fade(0.45f))
        }
    }
    hand(cx, py, -90 + progress * 180, 138f, 20f, colors.accent, 20f)
    rect(cx - 86, py - 39, 172f, 78f, 39f, colors.accent)
    val hours = Type(64f, 760, 40, 100, 144)
    val colon = Type(52f, 500, 40, 100)
    val minutes = Type(64f, 560, 40, 100, 144)
    val meridiem = Type(10f, 700, 120)
    val wide = measure(at.hours, hours) + measure(":", colon) + measure(at.minutes, minutes) + 4 +
        if (at.is24h) 0f else 6 + measure(at.meridiem, meridiem)
    var x = cx - wide / 2
    val base = py - minutes.height / 2 + minutes.ascent
    x += baseline(at.hours, hours, colors.onAccent, x, base) + 2
    x += baseline(":", colon, colors.onAccent, x, base, alpha = 0.6f) + 2
    x += baseline(at.minutes, minutes, colors.onAccent, x, base) + 6
    if (!at.is24h) baseline(at.meridiem, meridiem, colors.onAccent, x, base)
    if (set.bool("showDate")) {
        val style = caps(15f, 800, 120)
        text(at.upper("EEE"), style, colors.accent, 44f, height - 38, 0f, 0.5f)
        text(at.upper("d MMM"), style, colors.text, width - 44, height - 38, 1f, 0.5f)
    }
}

// TotemClockWidget
val TotemClock = WidgetSpec("clock_totem", "Totem", SHAPES, 240f, 492f, own = listOf(toggle("showWeek", "Week"))) {
    val minutesY = 12f + 204 - 34
    val week = set.bool("showWeek")
    val weekY = height - 12 - 104
    shadowed(shadows) {
        shape("Cookie12Sided", width - 12 - 172, minutesY, 172f, colors.inner)
        shape("Arch", 12f, 12f, 204f, colors.accent)
        if (week) rect(12f, weekY, 216f, 104f, 24f, tint(colors.card))
    }
    val hours = Type(150f, 900, 35, 100, 144)
    val meridiem = caps(12f, 700, 125)
    val tall = hours.height + if (at.is24h) 0f else meridiem.height - 12
    val top = 12 + 102 - tall / 2 + 8
    text(at.hours, hours, colors.onAccent, 114f, top, 0.5f)
    if (!at.is24h) text(at.meridiem, meridiem, colors.onAccent, 114f, top + hours.height - 12, 0.5f)
    center(at.minutes, Type(84f, 750, 110, 100, 144), colors.text, width - 12 - 86, (216f + minutesY + 172) / 2)
    if (!week) return@WidgetSpec
    text(at.upper("MMMM d"), caps(16f, 750, 115, 1.2f), colors.text, 34f, weekY + 14)
    val dot = 22f
    val today = 50f
    val gap = (216 - 36 - dot * 6 - today) / 6
    val first = WeekFields.of(at.locale).firstDayOfWeek
    // The row is as tall as today's pill, and its top is where the shell puts it.
    val middle = weekY + 104 - 18 - dot - 4 + (dot + 8) / 2
    var x = 12 + 18f
    for (i in 0 until 7) {
        val day = first.plus(i.toLong())
        val isToday = day == at.now.dayOfWeek
        val w = if (isToday) today else dot
        val h = if (isToday) dot + 8 else dot
        rect(x, middle - h / 2, w, h, h / 2, if (isToday) colors.accent else colors.pillBg)
        center(
            day.getDisplayName(TextStyle.NARROW, at.locale).uppercase(at.locale),
            Type(if (isToday) 16f else 10f, if (isToday) 800 else 600, 110),
            if (isToday) colors.onAccent else colors.subtext, x + w / 2, middle,
        )
        x += w + gap
    }
}

// HourShapeClockWidget: another shape every hour, with the minutes in orbit.
val HourShapeClock = WidgetSpec(
    "clock_hour_shape", "Hour shape", SHAPES, flow = Flow.WHOLE, own = listOf(toggle("showMinutes", "Orbiting minutes")),
) {
    val names = listOf(
        "Circle", "Cookie4Sided", "Clover4Leaf", "Pentagon", "Cookie6Sided", "Sunny", "Cookie7Sided", "Flower",
        "Clover8Leaf", "Cookie9Sided", "SoftBurst", "Cookie12Sided",
    )
    val moon = set.bool("showMinutes")
    val angle = at.minuteAngle * PI / 180
    val mx = cx + (sin(angle) * 84).toFloat()
    val my = cy - (cos(angle) * 84).toFloat()
    shadowed(shadows) {
        shape(names[at.hour24 % 12], cx - 90, cy - 90, 180f, colors.accent)
        if (moon) circle(mx, my, 36f, tint(colors.card))
    }
    center(at.hours, Type(100f, 900, 30, 100, 144), colors.onAccent, cx, cy + 3)
    if (!at.is24h) center(at.meridiem, caps(12f, 700, 125), colors.onAccent, cx, cy + 64)
    if (moon) center(at.minutes, Type(34f, 800, 75, 100), colors.text, mx, my)
}

// WordClockWidget
val WordClock = WidgetSpec(
    "clock_word", "Words", SHAPES, flow = Flow.WHOLE,
    own = listOf(
        choice("backgroundStyle", "Background", "shape", "transparent" to "None", "shape" to "Shape"),
        choice(
            "backgroundShape", "Shape", "Circle", "Circle" to "Circle", "Square" to "Square",
            "Cookie12Sided" to "Cookie",
        ) { it.choice("backgroundStyle") == "shape" },
    ),
) {
    val words = listOf(
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve",
        "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen", "Twenty", "Thirty",
        "Forty", "Fifty",
    )
    fun word(n: Int) = if (n <= 19) words[n] else words[18 + n / 10]
    if (set.choice("backgroundStyle") == "shape") {
        shadowed(shadows) { shape(set.choice("backgroundShape"), 0f, 0f, width, tint(colors.card)) }
    }
    val m = at.minute
    val teen = m in 10..19
    val lines = buildList {
        add(word((at.hour24 % 12).let { if (it == 0) 12 else it }) to colors.accent)
        add((if (teen) word(m) else word(m / 10 * 10)) to colors.text)
        if (!teen && m % 10 != 0) add(word(m % 10) to colors.text)
    }
    val styles = lines.map { (line, _) -> plain(min(height * 0.16f, width * 1.05f / line.length), bold = true) }
    val gap = -height * 0.025f
    var y = cy - (styles.sumOf { it.size * 1.08 }.toFloat() + gap * (lines.size - 1)) / 2
    lines.forEachIndexed { i, (line, color) ->
        val box = styles[i].size * 1.08f
        val right = i == 2
        text(line, styles[i], color, if (right) width * 0.8f else width * 0.2f, y + box / 2, if (right) 1f else 0f, 0.5f)
        y += box + gap
    }
}
