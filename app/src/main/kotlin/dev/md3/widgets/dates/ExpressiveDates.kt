package dev.md3.widgets.dates

import android.graphics.Path
import dev.md3.widgets.engine.NeuralKit
import dev.md3.widgets.engine.NeuralKit.Companion.title
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private val NEURAL = listOf(NeuralKit.PLAIN, toggle("showEvents", "Events"))

/** What the neural cards say about the calendar: symbol, words, and when it is. */
private fun Pen.summary(d: Dates, none: String): Triple<Char, String, String> {
    val next = d.next
    return when {
        !set.bool("showEvents") || d.agenda == null -> Triple(Sym.date_range, "Week ${d.weekNumber}", "")
        next == null -> Triple(Sym.event_available, none, "")
        else -> Triple(Sym.event, next.title, d.whenIs(next))
    }
}

// NeuralCalendarWidget
val NeuralDate = events("calendar_neural", "Neural week", 492f, own = NEURAL, bleed = 5f, without = setOf("shadow")) { d ->
    val kit = NeuralKit(this)
    kit.card()
    val month = d.title("LLLL")
    val pill = 31 + measure(month, Type(13f, 550, 100, 100)) + 11
    val big = title(40f, 880, 118)
    val x = 26 + text(elide(d.title("EEEE"), big, 440 - pill - 12), big, kit.text, 26f, 44f, 0f, 0.5f) + 12
    kit.pill(month, Sym.calendar_month, x, 30f, kit.tag, kit.tag.fade(0.16f))

    val (symbol, words, time) = summary(d, "No upcoming events")
    icon(symbol, 20f, kit.tag, 36f, 90f, 1)
    val style = plain(16f)
    val room = 440f - 20 - 16 - if (time.isEmpty()) 0f else 42 + measure(time, Type(13f, 550, 100, 100))
    val end = 54 + text(elide(words, style, room), style, kit.text, 54f, 90f, 0f, 0.5f)
    if (time.isNotEmpty()) kit.pill(time, Sym.schedule, end + 8, 76f, kit.text, kit.text.fade(0.08f))

    val narrow = (492f - 44 - 36 - 88) / 6
    var left = 22f
    val lights = listOf(listOf(0.07f, 0.10f, 0.86f, 0.94f), listOf(0.10f, 0.90f, 0.60f, 1f), listOf(0.50f, 0.02f, 0.95f, 0.14f))
    d.week.forEachIndexed { i, day ->
        val today = day == d.today
        val wide = if (today) 88f else narrow
        val color = if (today) kit.onPrimaryTile else kit.onTonalTile
        kit.tile(left, 126f, wide, 92f, if (today) 30f else wide / 2, today, lights[i % 3])
        val middle = left + wide / 2
        text(if (today) d.title(day, "EEE") else d.text(day, "EEEEE"), title(15f, 700, 104), color, middle, 138f, 0.5f, 0f, if (today) 1f else 0.8f)
        val number = if (today) title(44f, 900, 116) else title(24f, 760, 104)
        text("${day.dayOfMonth}", number, color, middle, if (today) 152f else 160f, 0.5f)
        if (set.bool("showEvents") && d.on(day).isNotEmpty()) circle(middle, 205f, 3f, color)
        left += wide + 6
    }
}

// NeuralSquareCalendarWidget
val NeuralSquareDate = events("calendar_neural_square", "Neural day", own = NEURAL, bleed = 5f, without = setOf("shadow")) { d ->
    val kit = NeuralKit(this)
    kit.card()
    val month = d.title("LLL")
    val pill = 22 + measure(month, Type(13f, 550, 100, 100))
    kit.pill(month, null, 224 - pill, 18f, kit.tag, kit.tag.fade(0.16f))
    val room = 240 - 22 - pill - 8 - 16
    val weekday = fit(d.title("EEEE"), title(19f, 820, 112), room, 100f, 15f)
    text(elide(d.title("EEEE"), weekday, room), weekday, kit.text, 22f, 32f, 0f, 0.5f)
    center("${d.today.dayOfMonth}", title(122f, 920, 118), kit.text, cx, 102f)
    kit.tile(16f, 166f, 208f, 58f, 26f, true)
    val (symbol, words, time) = summary(d, "No events")
    icon(symbol, 24f, kit.onPrimaryTile, 44f, 195f, 1)
    val style = title(16f, 780, 100)
    if (time.isEmpty()) {
        text(elide(words, style, 142f), style, kit.onPrimaryTile, 66f, 195f, 0f, 0.5f)
    } else {
        val top = 195 - (style.height + plain(12f).height) / 2
        text(elide(words, style, 142f), style, kit.onPrimaryTile, 66f, top)
        text(time, plain(12f), kit.onPrimaryTile, 66f, top + style.height)
    }
}

// DateStackWidget
val StackDate = date(
    "calendar_date_stack", "Day on a cookie", own = listOf(toggle("showShape", "Shape"), toggle("showWeekNumber", "Week number")),
) { d ->
    card()
    val weekday = Type(19f, 650, 100, 100)
    val badge = "W${d.weekNumber}"
    val room = 204 - if (set.bool("showWeekNumber")) measure(badge, mono(12f, 1f)) + 8 else 0f
    text(elide(d.text("EEEE"), weekday, room), weekday, colors.text, 18f, 16f)
    if (set.bool("showWeekNumber")) text(badge, mono(12f, 1f), colors.subtext, 222f, 16 + weekday.height / 2, 1f, 0.5f)
    val shaped = set.bool("showShape")
    if (shaped) shape("Cookie9Sided", 41f, 46f, 158f, colors.accent)
    center(d.text("dd"), Type(112f, 820, 28, 100, 144), if (shaped) colors.onAccent else colors.accent, cx, 123f)
    monthChip(d, Type(16f, 650, 100, 100), 190f, 36f, 32f, centred = true)
}

/** Month and year on a pill. */
private fun Pen.monthChip(d: Dates, style: Type, y: Float, tall: Float, padding: Float, centred: Boolean) {
    val month = d.text("LLLL")
    val year = "${d.today.year}"
    val inner = measure(month, style) + 8 + measure(year, mono(12f))
    val wide = if (centred) min(inner + padding, 204f) else inner + padding
    val left = if (centred) cx - wide / 2 else 22f
    rect(left, y, wide, tall, tall / 2, colors.pillFill)
    val x = left + (wide - inner) / 2
    val next = x + text(month, style, colors.onPillFill, x, y + tall / 2, 0f, 0.5f) + 8
    text(year, mono(12f), colors.onPillFill, next, y + tall / 2, 0f, 0.5f, 0.7f)
}

// DateBannerWidget
val BannerDate = events(
    "calendar_date_banner", "Banner", 492f,
    own = listOf(toggle("italicHeadline", "Slanted headline"), toggle("showNextEvent", "Next event")),
) { d ->
    card()
    val label = mono(12f)
    val value = mono(16f)
    val row = label.height + 1 + value.height
    val top = 222 - row * 2 - 12
    val slanted = set.bool("italicHeadline")
    val word = d.text("EEEE").uppercase(at.locale)
    val style = Type(150f, 900, 82, if (slanted) 0 else 100, 144, if (slanted) -10 else 0)
    text(word, fit(word, style, 452f, top - 12, 40f), colors.accent, 20f, (10 + top - 2) / 2, 0f, 0.5f)
    val length = d.today.lengthOfYear()
    val next = d.next
    val last = when {
        !set.bool("showNextEvent") || d.agenda == null -> "Year" to "${(d.today.dayOfYear * 100f / length).roundToInt()}% done"
        next == null -> "Next" to "Free week"
        else -> "Next" to "${next.title} · ${d.time(next)}"
    }
    val facts = listOf("Date" to d.text("dd LLL yyyy"), "Week" to "${d.weekNumber}", "Day" to "${d.today.dayOfYear} of $length", last)
    facts.forEachIndexed { i, (name, fact) ->
        val x = 20 + (i % 2) * 238f
        val y = top + (i / 2) * (row + 12)
        text(name, label, colors.subtext, x, y)
        text(elide(fact, value, 214f), value, colors.text, x, y + label.height + 1)
    }
}

// WeekStripWidget
val WeekStripDate = events(
    "calendar_week_strip", "Week strip", 492f, 120f,
    own = listOf(toggle("showEventDots", "Event dots"), toggle("dimPastDays", "Dim past days")),
) { d ->
    card()
    val narrow = 432 / 8.2f
    var x = 12f
    for (day in d.week) {
        val today = day == d.today
        val wide = if (today) narrow * 2.2f else narrow
        val content = if (today) colors.onAccent else if (d.isWeekend(day)) colors.subtext else colors.text
        faded(if (set.bool("dimPastDays") && day < d.today) 0.55f else 1f) {
            rect(x, 12f, wide, 96f, if (today) Rounding.LARGE else wide / 2, if (today) colors.accent else colors.pillBg)
            val name = mono(12f, if (today) 1.5f else 0f)
            val number = if (today) Type(46f, 820, 40, 100) else Type(30f, 600, 70, 100)
            val middle = x + wide / 2
            val top = 60 - (name.height + number.height + 6) / 2
            text(if (today) d.text(day, "EEE").uppercase(at.locale) else d.text(day, "EEEEE"), name, content, middle, top, 0.5f)
            text("${day.dayOfMonth}", number, content, middle, top + name.height, 0.5f)
            val dots = if (set.bool("showEventDots")) min(3, d.on(day).size) else 0
            repeat(dots) {
                circle(middle + (it - (dots - 1) / 2f) * 9, top + name.height + number.height + 3, 3f, if (today) colors.onAccent else colors.accent)
            }
        }
        x += wide + 6
    }
}

// WeekAgendaWidget
val WeekAgendaDate = events(
    "calendar_week_agenda", "Week agenda", 492f, 492f, must = true,
    own = listOf(range("maxEventsPerDay", "Events per day", 2, 1, 3, 1), toggle("dimPastDays", "Dim past days")),
) { d ->
    card()
    val heading = Type(32f, 700, 110, 100)
    text(d.text("LLLL"), heading, colors.text, 18f, 14f)
    text("Week ${d.weekNumber} · ${d.today.year}", mono(12f, 1f), colors.subtext, 18f, 14 + heading.height)
    shape("Cookie7Sided", 428f, 24f, 46f, colors.pillFill)
    icon(Sym.calendar_view_week, 22f, colors.onPillFill, 451f, 47f)
    val tall = (492 - 36 - 58 - 24) / 7f
    d.week.forEachIndexed { i, day ->
        val y = 76 + i * (tall + 4)
        val middle = y + tall / 2
        val today = day == d.today
        faded(if (set.bool("dimPastDays") && day < d.today) 0.5f else 1f) {
            if (today) {
                rect(18f, y, 456f, tall, Rounding.NORMAL, colors.pillFill)
                rect(22f, y + 4, 58f, tall - 8, Rounding.SMALL, colors.accent)
            }
            val number = Type(28f, 780, 35, 100)
            val name = d.text(day, "EEEEE")
            val left = 51 - (measure("${day.dayOfMonth}", number) + 4 + measure(name, mono(12f))) / 2
            val x = left + text("${day.dayOfMonth}", number, if (today) colors.onAccent else colors.text, left, middle, 0f, 0.5f) + 4
            text(name, mono(12f), if (today) colors.onAccent else colors.subtext, x, middle, 0f, 0.5f)
            val events = d.on(day)
            val shown = min(events.size, set.int("maxEventsPerDay"))
            if (shown == 0) {
                text(if (today) "Nothing planned" else "—", plain(15f), if (today) colors.onPillFill else colors.subtext, 90f, middle, 0f, 0.5f)
            } else {
                val more = if (events.size > shown) 36f else 0f
                val wide = (378 - more - 5 * (shown - if (more > 0) 0 else 1)) / shown
                for (n in 0 until shown) {
                    val at = 90 + n * (wide + 5)
                    rect(at, middle - 16, wide, 32f, 16f, if (today) colors.card else colors.pillBg)
                    val time = d.time(events[n])
                    val after = at + 12 + text(time, mono(11f), colors.accent, at + 12, middle, 0f, 0.5f) + 6
                    text(elide(events[n].title, plain(12f), at + wide - 10 - after), plain(12f), colors.text, after, middle, 0f, 0.5f)
                }
                if (more > 0) {
                    rect(468 - more, middle - 16, more, 32f, 16f, colors.accent)
                    center("+${events.size - shown}", plain(12f), colors.onAccent, 468 - more / 2, middle)
                }
            }
        }
    }
}

// MonthTallWidget
val MonthTallDate = events(
    "calendar_month_tall", "Tall month", 240f, 492f,
    own = listOf(toggle("showEventDots", "Event dots"), toggle("showOtherMonths", "Days of other months", false)),
) { d ->
    card()
    val name = d.text("LLL").uppercase(at.locale)
    text(name, fit(name, Type(150f, 860, 25, 100, 144), 212f, 1000f, 60f), colors.accent, 14f, 79f, 0f, 0.5f)
    val line = Type(22f, 650, 100, 100)
    text(elide(d.text("EEEE d"), line, 204f), line, colors.text, 18f, 156f)
    val below = mono(12f, 1f)
    text("${d.today.year} · week ${d.weekNumber}", below, colors.subtext, 18f, 156 + line.height)
    val rows = d.month.size / 7
    val cell = 204 / 7f
    val row = min(40f, (492 - 18 - (156 + line.height + below.height + 14) - 22) / rows)
    val top = 478 - 22 - rows * row
    d.month.forEachIndexed { i, day ->
        val x = 18 + cell * (i % 7 + 0.5f)
        if (i < 7) center(d.text(day, "EEEEE"), mono(11f), colors.subtext, x, top + 11)
        val inside = day.month == d.today.month
        if (!inside && !set.bool("showOtherMonths")) return@forEachIndexed
        val today = day == d.today
        val dot = inside && !today && set.bool("showEventDots") && d.on(day).isNotEmpty()
        val y = top + 22 + row * (i / 7 + 0.5f)
        if (today) shape("Sunny", x - cell / 2 - 1, y - cell / 2 - 1, cell + 2, colors.accent)
        val color = if (today) colors.onAccent else if (!inside || d.isWeekend(day)) colors.subtext else colors.text
        val style = if (today) Type(13f, 800, 80, 100) else Type(13f, 520, 90, 100)
        center("${day.dayOfMonth}", style, color, x, if (dot) y - 2 else y, if (inside) 1f else 0.5f)
        if (dot) circle(x, y + row / 2 - 5, 2f, colors.accent)
    }
}

// DateTypeWidget
val TypeDate = date(
    "calendar_date_type", "Changing weights", 492f,
    own = listOf(toggle("heavyFirst", "Heavy letters first"), toggle("accentWord", "Coloured word", false)),
) { d ->
    card()
    val top = mono(12f, 1.5f)
    text(d.text("dd/MM/yyyy").replace('/', '.'), top, colors.subtext, 22f, 20f)
    text("WEEK ${d.weekNumber}", top, colors.subtext, 470f, 20f, 1f)
    val word = d.text("EEEE")
    // A script whose letters join would fall apart letter by letter.
    val letters = if (word.all { it.code < 0x590 || it.code > 0x2E80 }) word.map { it.toString() } else listOf(word)
    fun style(i: Int, size: Float): Type {
        val along = i / maxOf(1f, letters.size - 1f)
        val t = ((if (set.bool("heavyFirst")) along else 1 - along) * 3).roundToInt() / 3f
        return Type(size, (920 - 800 * t).roundToInt(), (125 - 80 * t).roundToInt(), 100, 144)
    }
    val natural = letters.indices.sumOf { measure(letters[it], style(it, 100f)).toDouble() }.toFloat()
    val size = floor(min(100 * 448 / natural, 128f))
    var x = 20f
    letters.forEachIndexed { i, letter ->
        x += text(letter, style(i, size), if (set.bool("accentWord")) colors.accent else colors.text, x, 116f, 0f, 0.5f)
    }
    val long = Type(22f, 480, 100, slnt = -10)
    val line = 222 - long.height + long.ascent
    baseline(elide(d.text("d MMMM"), long, 295f), long, if (set.bool("accentWord")) colors.text else colors.accent, 22f, line)
    baseline("${d.today.dayOfYear}/${d.today.lengthOfYear()}", mono(12f), colors.subtext, 470f, line, 1f)
}

// DateShapesWidget
val ShapesDate = date(
    "calendar_date_shapes", "Big shape", 492f,
    own = listOf(
        choice(
            "dayShape", "Shape", "Clover4Leaf", "Clover4Leaf" to "4-leaf clover", "Clover8Leaf" to "8-leaf clover",
            "Cookie9Sided" to "9-sided cookie", "Cookie12Sided" to "12-sided cookie", "Cookie4Sided" to "4-sided cookie",
            "Sunny" to "Sunny", "Flower" to "Flower", "SoftBurst" to "Soft burst", "Circle" to "Circle",
        ),
        toggle("showWeekShapes", "Week"),
    ),
) { d ->
    card()
    val left = 492 - 270 * 0.74f
    val top = 240 - 270 * 0.74f
    // The number stays on its shape, and both in the corner.
    masked(rounded(0f, 0f, width, height, 24f)) { still(492f, 240f) {
        shape(set.choice("dayShape"), left, top, 270f, colors.accent)
        center("${d.today.dayOfMonth}", Type(124f, 860, 30, 100, 144), colors.onAccent, (left + 492) / 2, (top + 240) / 2)
    } }
    val word = d.text("EEEE").uppercase(at.locale)
    text(word, fit(word, Type(72f, 900, 112, 100, 144), 250f, 84f, 28f), colors.text, 22f, 100f, 0f, 1f)
    monthChip(d, Type(19f, 650, 100, 100), 108f, 38f, 30f, centred = false)
    if (!set.bool("showWeekShapes")) return@date
    var x = 24f
    for (day in d.week) {
        val today = day == d.today
        val size = if (today) 26f else 14f
        shape(if (today) "Sunny" else "Circle", x, 205 - size / 2, size, if (day <= d.today) colors.accent else colors.pillBg)
        x += size + 9
    }
}
