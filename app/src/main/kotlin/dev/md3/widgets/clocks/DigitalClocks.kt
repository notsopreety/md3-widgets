package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle
import kotlin.math.max
import kotlin.math.min

private const val DIGITAL = "Digital"

// DigitalClock: text straight on the wallpaper.
private class DigitalLayout(pen: Pen) {
    val style = with(pen.set) { Type(int("size").toFloat(), int("weight"), int("width"), int("roundness"), tnum = true) }
    val dateStyle = Type(20f, 400, family = Family.EXPRESSIVE, tnum = true)
    val quoteStyle = dateStyle.copy(size = 16f)
    val vertical = pen.set.bool("vertical")
    val parts = if (vertical) listOf(pen.at.hours) else listOfNotNull(pen.at.hours, ":".takeIf { pen.set.bool("showColon") }, pen.at.minutes)
    val rowWidth = parts.sumOf { pen.measure(it, style).toDouble() }.toFloat() + 5 * (parts.size - 1)
    val date = if (pen.set.bool("showDate")) pen.at.date("EEEE, dd/MM") else ""
    val minutesTop = style.line + 4 - 40 + pen.set.int("lineSpacing")
    private val timeBottom = if (vertical) minutesTop + style.line else style.line
    val dateTop = timeBottom + 4 - 20
    val quoteTop = if (date.isEmpty()) timeBottom + 4 else dateTop + dateStyle.line + 4
    val extent = Extent(
        maxOf(rowWidth, if (vertical) pen.measure(pen.at.minutes, style) else 0f, pen.measure(date, dateStyle), pen.measure(pen.quote, quoteStyle)),
        when {
            pen.quote.isNotEmpty() -> quoteTop + quoteStyle.line
            date.isNotEmpty() -> max(timeBottom, dateTop + dateStyle.line)
            else -> timeBottom
        } + 1,
    )
}

val DigitalClock = WidgetSpec(
    "clock_digital", "Digital", DIGITAL, flow = Flow.WHOLE,
    own = listOf(
        toggle("vertical", "Vertical", false),
        range("lineSpacing", "Line spacing", 0, -100, 200, 5) { it.bool("vertical") },
        toggle("showColon", "Colon") { !it.bool("vertical") },
        toggle("showDate", "Date"),
        choice("alignment", "Alignment", "center", "left" to "Left", "center" to "Centre", "right" to "Right"),
        toggle("colorful", "Several colours", false),
        range("size", "Font size", 90, 10, 300, 5, group = "Font"),
        range("weight", "Weight", 350, 100, 900, 50, group = "Font"),
        range("width", "Width", 100, 25, 150, 5, "%", "Font"),
        range("roundness", "Roundness", 0, 0, 100, 5, "%", "Font"),
    ) + QUOTE,
    extent = { DigitalLayout(this).extent },
    without = WidgetSpec.BACKGROUND + "shadow",
) {
    val layout = DigitalLayout(this)
    val side = when (set.choice("alignment")) { "left" -> 0f; "right" -> 1f; else -> 0.5f }
    val colorful = set.bool("colorful")
    /** Qt's "raised" text: a copy one unit lower in the shadow colour. */
    fun raised(text: String, style: Type, color: Int, x: Float, y: Float, ax: Float = 0f): Float {
        text(text, style, android.graphics.Color.BLACK.alpha(0.3f), x, y + 1, ax)
        return text(text, style, color, x, y, ax)
    }
    var x = cx - layout.rowWidth / 2
    layout.parts.forEachIndexed { i, part ->
        val color = if (!colorful || i == 0) colors.text else if (part == ":") colors.subtext else colors.accent
        x += raised(part, layout.style, color, x, 0f) + 5
    }
    if (layout.vertical) {
        raised(at.minutes, layout.style, if (colorful) colors.accent else colors.text, cx, layout.minutesTop, 0.5f)
    }
    raised(layout.date, layout.dateStyle, if (colorful) colors.subtext else colors.text, width * side, layout.dateTop, side)
    raised(quote, layout.quoteStyle, colors.subtext, width * side, layout.quoteTop, side)
}

/** Four overlapping digits; each is cut back where a later one, widened by [gap], covers it. */
private fun Pen.interlocked(style: Type, gap: Float, centers: List<Pair<Float, Float>>, tones: List<Int>) {
    val digits = (at.hours + at.minutes).map(Char::toString)
    shadowed(shadows) {
        for (i in digits.indices) {
            val layer = canvas.saveLayer(null, null)
            center(digits[i], style, tones[i], centers[i].first, centers[i].second)
            for (j in i + 1..digits.lastIndex) punch(digits[j], style, centers[j].first, centers[j].second, gap)
            canvas.restoreToCount(layer)
        }
    }
}

// FlexClock
val FlexClock = WidgetSpec(
    "clock_flex", "Flex", DIGITAL, flow = Flow.WHOLE, own = listOf(toggle("useAltColors", "Use the card's background colour")),
    without = WidgetSpec.BACKGROUND,
) {
    val soft = if (set.bool("useAltColors")) colors.card else colors.text
    interlocked(
        Type(158.4f, 1000, bold = true), 4.8f,
        listOf(79.2f to 69.6f, 151.2f to 69.6f, 79.2f to 180f, 151.2f to 180f),
        listOf(soft, colors.accent, colors.accent, soft),
    )
}

// HoriClock
val HoriClock = WidgetSpec(
    "clock_hori", "Hori", DIGITAL, 320f, 200f, flow = Flow.WHOLE,
    own = listOf(toggle("useAltColors", "Use the card's background colour", false)), bleed = 6f,
    without = WidgetSpec.BACKGROUND,
) {
    val soft = if (set.bool("useAltColors")) colors.card else colors.text
    interlocked(
        Type(120f, 1000, bold = true), 4f,
        listOf(35.2f, 89.6f, 188.8f, 243.2f).map { it to 100f },
        listOf(soft, colors.accent, colors.accent, soft),
    )
    circle(144.6f, 85f, 7f, colors.accent)
    circle(144.6f, 115f, 7f, colors.accent)
}

private val WEIGHTS = listOf(
    "ultralight" to "Ultralight", "thin" to "Thin", "light" to "Light", "regular" to "Regular", "medium" to "Medium",
    "semibold" to "Semibold", "bold" to "Bold", "heavy" to "Heavy", "black" to "Black",
)

// IosClockWidget
private class IosLayout(private val pen: Pen) {
    private fun weight(key: String) = (WEIGHTS.indexOfFirst { it.first == pen.set.choice(key) } + 1) * 100
    val time = "${pen.at.hours}:${pen.at.minutes}"
    val meridiem = if (pen.at.is24h) "" else pen.at.meridiem
    val date = if (pen.set.bool("showDate")) pen.at.date("EEEE, dd/MM") else ""
    private val reference = Type(100f, weight("clockFontVariant"), family = Family.SF, spacing = -2f)
    private val size = min(72f, 100 * 208 * (if (meridiem.isEmpty()) 1f else 0.86f) / max(1f, pen.measure(time, reference)))
    val style = reference.copy(size = size, spacing = -0.02f * size)
    val small = reference.copy(size = size * 0.38f, spacing = 0.06f * size)
    val dateStyle = Type(20f, weight("dateFontVariant"), family = Family.SF)
    val gap = Math.round(size * 0.12f).toFloat()
    val rowWidth = pen.measure(time, style) + if (meridiem.isEmpty()) 0f else gap + pen.measure(meridiem, small)
    val dateHeight = if (date.isEmpty()) 0f else max(0f, dateStyle.line + pen.set.int("dateSpacing"))
    val extent = Extent(max(rowWidth, pen.measure(date, dateStyle)) + 24, 24 + style.line + dateHeight)
}

val IosClock = WidgetSpec(
    "clock_ios", "iOS lock screen", DIGITAL, flow = Flow.WHOLE,
    own = listOf(
        toggle("showDate", "Date"),
        range("dateSpacing", "Date spacing", -8, -40, 60, 2) { it.bool("showDate") },
        choice("clockFontVariant", "Clock weight", "bold", *WEIGHTS.toTypedArray(), group = "Font"),
        choice("dateFontVariant", "Date weight", "medium", *WEIGHTS.toTypedArray(), group = "Font") { it.bool("showDate") },
    ),
    extent = { IosLayout(this).extent },
) {
    val layout = IosLayout(this)
    // Without a card, the background opacity applies to the text.
    val main = tint(colors.text)
    val sub = if (set.bool("tint")) colors.subtext.fade(set.int("tintOpacity") / 100f) else colors.subtext
    text(layout.date, layout.dateStyle, sub, cx, 12f, 0.5f)
    shadowed(shadows, radius = 11f, dy = 2f) {
        val base = 12 + layout.dateHeight + layout.style.ascent
        val x = cx - layout.rowWidth / 2
        val wide = baseline(layout.time, layout.style, main, x, base)
        baseline(layout.meridiem, layout.small, sub, x + wide + layout.gap, base)
    }
}

// IosTileClockWidget
val IosTileClock = WidgetSpec("clock_ios_tile", "iOS tile", DIGITAL, flow = Flow.CENTRE, own = listOf(toggle("showTicks", "Ticks"))) {
    card(Rounding.VERY_LARGE)
    val ticks = set.bool("showTicks")
    if (ticks) ticks(60) { i, angle ->
        val major = i % 5 == 0
        val outer = rayDistance(angle, 108f, 20f)
        tick(angle, outer, if (major) 16f else 10f, if (major) 4f else 2f, if (major) colors.text else colors.subtext)
    }
    val time = "${at.hours}:${at.minutes}"
    val style = Type(100f, 800, 40, tnum = true)
    val size = min(120f, 100 * 240 * (if (ticks) 0.66f else 0.8f) / max(1f, measure(time, style)))
    center(time, style.copy(size = size), colors.text, cx, cy)
}

// NothingDigitalClockWidget
val NothingClock = WidgetSpec(
    "clock_nothing", "Nothing", DIGITAL,
    own = listOf(
        toggle("use24h", "24-hour time"),
        toggle("showAmPmChip", "AM/PM chip") { !it.bool("use24h") },
        toggle("showTopLabel", "“TIME” label"),
        toggle("showDate", "Date"),
        toggle("useAccentColor", "Hours in the accent colour", false),
    ),
) {
    card(18f)
    fun dot(size: Float) = Type(size, family = Family.NDOT)
    val full = set.bool("use24h")
    val chip = !full && set.bool("showAmPmChip")
    if (chip) {
        val style = dot(12f)
        val w = measure(at.meridiem, style) + 12
        val h = style.height + 4
        rect(18f, 18f, w, h, h / 2, colors.pillFill)
        center(at.meridiem, style, colors.onPillFill, 18 + w / 2, 18 + h / 2)
    } else if (set.bool("showTopLabel")) {
        text("TIME", dot(14f), colors.subtext, 18f, 18f)
    }
    val hour = (if (full) at.hour24 else (at.hour24 + 11) % 12 + 1).toString().padStart(2, '0')
    val big = dot(91f)
    val cell = kotlin.math.ceil(measure("0", big))
    val middle = cy - 12
    listOf(hour to if (set.bool("useAccentColor")) colors.accent else colors.text, at.minutes to colors.text)
        .forEachIndexed { row, (digits, color) ->
            val y = middle + (row - 0.5f) * (big.height - 48)
            center(digits.take(1), big, color, cx - cell / 2, y)
            center(digits.drop(1), big, color, cx + cell / 2, y)
        }
    if (set.bool("showDate")) text(at.upper("EEE, d MMM"), dot(14f), colors.subtext, cx, height - 16, 0.5f, 1f)
}

// NothingWheelClockWidget
val NothingWheelClock = WidgetSpec("nothing_wheel_clock", "Nothing wheel", DIGITAL, flow = Flow.CENTRE) {
    card()
    // The three days share the row in proportion to their text, as Qt's layout does.
    val days = List(3) { i ->
        val day = at.now.plusDays(i.toLong())
        val name = day.format(java.time.format.DateTimeFormatter.ofPattern("EEE", at.locale))
        day.dayOfMonth.toString() to name.replaceFirstChar { it.uppercase(at.locale) }
    }
    val widths = days.mapIndexed { i, (number, name) ->
        max(measure(number, digits(14f, i == 0)), measure(name, plain(13f, i == 0)))
    }
    var x = 20f
    days.forEachIndexed { i, (number, name) ->
        val color = if (i == 0) colors.text else colors.subtext
        val alpha = if (i == 0) 1f else 0.65f
        text(number, digits(14f, i == 0), color, x, 18f, alpha = alpha)
        text(name, plain(13f, i == 0), color, x, 18 + 17.5f + 1, alpha = alpha)
        x += 200 * widths[i] / widths.sum()
    }
    val top = 18 + 17.5f + 1 + 16.3f
    val bottom = height - 10
    for (i in 0..2) circle(16 + 3 + i * 11f, bottom - 9, 3f, if (i == 2) colors.accent else colors.subtext.alpha(0.45f))
    val style = digits(74f, bold = true)
    val wheel = listOf((at.minute + 59) % 60, at.minute, (at.minute + 1) % 60).map { it.toString().padStart(2, '0') }
    val hourWidth = measure(at.hours, style)
    val wheelWidth = wheel.maxOf { measure(it, style) }
    val left = cx - (hourWidth + 6 + wheelWidth) / 2
    val middle = (top + bottom) / 2
    val area = android.graphics.Path().apply { addRect(16f, top, width - 16, bottom, android.graphics.Path.Direction.CW) }
    clipped(area) {
        text(at.hours, style, colors.text, left, middle, 0f, 0.5f)
        wheel.forEachIndexed { i, minute ->
            val y = middle + (i - 1) * (style.height - 24)
            text(minute, style, if (i == 1) colors.accent else colors.text, left + hourWidth + 6 + wheelWidth, y, 1f, 0.5f, if (i == 1) 1f else 0.88f)
        }
    }
}
