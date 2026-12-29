package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TYPE = "Type"

private fun big(size: Float, wght: Int, wdth: Int) = Type(size, wght, wdth, 100, 144)

// WeightClockWidget: the minutes grow bolder as the hour goes by.
val WeightClock = WidgetSpec(
    "clock_type_weight", "Weight", TYPE, grows = false,
    own = listOf(toggle("weightFollowsMinutes", "Weight follows the minutes")) + BACKGROUND,
) {
    frame {
        val x = 14f
        text(at.hours, big(118f, 900, 62), colors.accent, x, -12f / ease.ky)
        val weight = if (set.bool("weightFollowsMinutes")) 90 + 810 * at.minute / 59f else 260f
        text(at.minutes, big(118f, (weight / 20).roundToInt() * 20, 62), colors.text, x, 84f)
        val small = mono(12f, 1.5f)
        val large = mono(19f, 1.5f)
        var y = height - 16 - small.height * 2 - large.height
        text(at.upper("EEE"), small, colors.subtext, width - 18, y, 1f)
        y += small.height
        text(at.date("dd"), large, colors.text, width - 18, y, 1f)
        y += large.height
        text(at.upper("MMM"), small, colors.subtext, width - 18, y, 1f)
        if (!at.is24h) text(at.meridiem, mono(15f, 1.5f), colors.accent, width - 18, 18f, 1f)
    }
}

// WidthClockWidget: the hour narrows and the minutes widen over the hour.
val WidthClock = WidgetSpec(
    "clock_type_width", "Width", TYPE, 492f, grows = false,
    own = listOf(
        toggle("widthFollowsHour", "Width follows the hour"),
        toggle("showPartOfDay", "Part of the day"),
    ) + BACKGROUND,
) {
    val progress = at.minute / 59f
    val follows = set.bool("widthFollowsHour")
    fun axes(wdth: Float, wght: Int) = big(100f, wght, (wdth / 5).roundToInt() * 5)
    val hours = axes(if (follows) 151 - 126 * progress else 125f, 820)
    val colon = axes(60f, 600)
    val minutes = axes(if (follows) 25 + 126 * progress else 60f, 820)
    frame {
        val word = Type(22f, 450, 100, 0, slnt = -10)
        if (set.bool("showPartOfDay")) text(at.partOfDay, word, colors.accent, 22f, 18f)
        text(at.upper("EEE dd MMM"), mono(12f, 1.5f), colors.subtext, width - 22, 18 + word.height / 2, 1f, 0.5f)
        val meridiem = mono(16f, 1.5f)
        val extra = if (at.is24h) 0f else measure(at.meridiem, meridiem) + 16
        val wide = measure(at.hours, hours) + measure(":", colon) + measure(at.minutes, minutes)
        val size = floor(min(168f, 100 * (width - 44 - extra) / max(1f, wide)))
        val base = height + (size * 0.16f).roundToInt() / ease.ky - hours.copy(size = size).height + hours.copy(size = size).ascent
        var x = 20f
        x += baseline(at.hours, hours.copy(size = size), colors.text, x, base)
        x += baseline(":", colon.copy(size = size), colors.accent, x, base)
        x += baseline(at.minutes, minutes.copy(size = size), colors.text, x, base)
        if (!at.is24h) baseline(at.meridiem, meridiem, colors.accent, x + 8, base)
    }
}

// StackClockWidget: four wide digits, from heavy to light.
val StackClock = WidgetSpec(
    "clock_type_stack", "Stack", TYPE, 240f, 492f,
    own = listOf(toggle("heavyTop", "Heaviest at the top")) + BACKGROUND,
) {
    frame {
        val step = (height - 36 - 34) / 4
        val size = (step * 1.24f).roundToInt().toFloat()
        val weights = listOf(920, 680, 420, 150).let { if (set.bool("heavyTop")) it else it.reversed() }
        (at.hours + at.minutes).forEachIndexed { i, digit ->
            val slot = 18 + i * step + if (i >= 2) 34 else 0
            text(
                digit.toString(), big(size, weights[i], 151), if (i < 2) colors.accent else colors.text,
                cx, slot + (step - size * 0.74f) / 2 - size * 0.23f, 0.5f,
            )
        }
        val style = mono(12f, 1.5f)
        val date = at.upper("EEE dd")
        val middle = 18 + step * 2 + 17
        val wide = 20 + 8 + measure(date, style) + if (at.is24h) 0f else 8 + measure(at.meridiem, style)
        var x = cx - wide / 2
        shape("Sunny", x, middle - 10, 20f, colors.accent)
        x += 28
        x += text(date, style, colors.subtext, x, middle, 0f, 0.5f) + 8
        if (!at.is24h) text(at.meridiem, style, colors.accent, x, middle, 0f, 0.5f)
    }
}

// DuoClockWidget: one dial for the hour, one for the minute.
val DuoClock = WidgetSpec(
    "clock_duo", "Duo", TYPE, 492f, flow = Flow.CENTRE,
    own = listOf(toggle("wavyRing", "Wavy minute ring"), toggle("showNumerals", "Numerals")) + BACKGROUND,
) {
    frame {
        val dial = 208f
        val left = 16 + dial / 2
        shape("Cookie12Sided", 16f, cy - dial / 2, dial, colors.pillFill)
        if (set.bool("showNumerals")) {
            listOf("12", "3", "6", "9").forEachIndexed { i, numeral ->
                val angle = i * PI / 2
                center(
                    numeral, Type(22f, 700, 70, 100), colors.onPillFill,
                    left + (sin(angle) * 74).toFloat(), cy - (cos(angle) * 74).toFloat(), 0.75f,
                )
            }
        }
        hand(left, cy, at.hourAngle, dial * 0.3f, 18f, colors.accent, 9f)
        circle(left, cy, 13f, colors.accent)

        val small = mono(11f, 1f)
        val large = mono(19f, 1f)
        val rows = buildList {
            add(Triple(at.upper("EEE"), small, colors.subtext))
            add(Triple(at.date("dd"), large, colors.text))
            if (!at.is24h) add(Triple(at.meridiem, small, colors.subtext))
        }
        var y = cy - (rows.sumOf { it.second.height.toDouble() }.toFloat() + 2 * (rows.size - 1)) / 2
        for ((label, style, color) in rows) {
            text(label, style, color, cx, y, 0.5f)
            y += style.height + 2
        }

        val right = width - 16 - dial / 2
        progressRing(right, cy, dial, at.minute / 60f, 10f, 12, set.bool("wavyRing"), colors.accent, colors.pillBg)
        circle(right, cy, dial / 2 - 22, colors.pillBg)
        hand(right, cy, at.minuteAngle, dial / 2 - 34, 8f, colors.text, 4f)
        shape("Sunny", right - 11, cy - 11, 22f, colors.accent)
    }
}

// NumeralClockWidget: the numerals swell around the hour.
val NumeralClock = WidgetSpec(
    "clock_numeral", "Numerals", TYPE, flow = Flow.CENTRE,
    own = listOf(
        toggle("romanNumerals", "Roman numerals", false),
        toggle("showDate", "Date"),
    ) + BACKGROUND,
) {
    val romans = listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
    val roman = set.bool("romanNumerals")
    frame {
        for (i in 0 until 12) {
            val raw = abs(i - at.hourAngle / 30) % 12
            val t = max(0f, 1 - min(raw, 12 - raw) / 2.6f)
            val near = t * t * (3 - 2 * t)
            // The shell only uses four steps of weight here.
            val weight = (120 + 830 * (near * 3).roundToInt() / 3f).roundToInt()
            val angle = i * PI / 6
            center(
                if (roman) romans[i] else if (i == 0) "12" else "$i",
                big((17 + 23 * near).roundToInt().toFloat(), weight, if (roman) 70 else 90),
                if (near > 0.55f) colors.accent else if (near > 0.05f) colors.text else colors.subtext,
                cx + (sin(angle) * 90).toFloat(), cy - (cos(angle) * 90).toFloat(),
            )
        }
        if (set.bool("showDate")) {
            val below = at.minute in 16..44
            text(
                at.upper("EEE dd"), mono(11f, 1.5f), colors.subtext, cx, if (below) cy - 26 else cy + 26, 0.5f,
                if (below) 1f else 0f,
            )
        }
        hand(cx, cy, at.minuteAngle, 60f, 7f, colors.text)
        shape("Sunny", cx - 11, cy - 11, 22f, colors.accent)
    }
}

// GridCardClockWidget
val GridCardClock = WidgetSpec("grid_card_clock", "Grid card", TYPE) {
    card()
    val hourStyle = Type(210f, 400, 25)
    val x = 16 + text(at.hours, hourStyle, colors.text, 16f, cy, 0f, 0.5f) + 4
    val middle = (x + width - 16) / 2
    val minuteStyle = Type(100f, 400, 25)
    text(at.minutes, minuteStyle, colors.subtext, middle, 16f, 0.5f)
    val top = 16 + minuteStyle.height + 4
    val pill = min(64f, width - 16 - x)
    rect(middle - pill / 2, top, pill, height - 16 - top, Rounding.NORMAL, colors.inner)
    center(at.meridiem, Type(32f, 600, 25), colors.text, middle, (top + height - 16) / 2)
}

// ExpressiveCardClockWidget
val ExpressiveCardClock = WidgetSpec(
    "clock_expressive_card", "Expressive card", TYPE, grows = false, needs = setOf(Need.WEATHER),
) {
    card()
    val margin = 14.4f
    val weather = at.status.weather
    val time = plain(60f, bold = true)
    val words = plain(48f, bold = true)
    val number = digits(48f, bold = true)
    val temperature = digits(52.8f, bold = true)
    val place = plain(16.3f)
    val placeHeight = if (weather == null) 0f else 21.6f
    val timeHeight = time.height * 0.85f
    val used = placeHeight + timeHeight + words.height + temperature.height
    val gap = (height - margin * 2 - used) / if (weather == null) 2 else 3
    var y = margin
    if (weather != null) {
        icon(Sym.airwave, 18f, colors.subtext, margin + 9, y + placeHeight / 2)
        text(elide(weather.city, place, width - margin * 2 - 22), place, colors.subtext, margin + 22, y + placeHeight / 2, 0f, 0.5f)
        y += placeHeight + gap
    }
    text("${at.hours}:${at.minutes}", time, colors.text, margin, y + timeHeight / 2, 0f, 0.5f)
    y += timeHeight + gap
    var x = margin
    val space = 4.8f
    x += text(at.upper("MMM"), words, colors.text, x, y) + space
    x += text("/", words, mix(colors.text, colors.card, 0.4f), x, y) + space
    x += text(at.date("dd"), number, colors.text, x, y) + space
    text(
        at.upper("EEE"), plain(16.8f, bold = true), mix(colors.text, colors.card, 0.3f),
        x, y + words.height / 2, 0f, 0.5f,
    )
    y += words.height + gap
    x = margin + text(weather?.temperature?.toString() ?: "--", temperature, colors.text, margin, y) + 1
    x += text("°", plain(36f, bold = true), colors.text, x, y) + 7.2f
    weatherIcon(weather?.icon ?: "clear_day", x, y + temperature.height / 2 - 19.2f, 38.4f)
}

internal fun Pen.capsulePath(w: Float, h: Float, amplitude: Float, bumps: Int) = Shapes.polyline(720) { i ->
    val iw = w - amplitude * 2
    val ih = h - amplitude * 2
    val r = ih / 2
    val straight = iw - ih
    val bend = (PI * r).toFloat()
    val perimeter = straight * 2 + bend * 2
    val s = i / 720f * perimeter
    val x: Float
    val y: Float
    val nx: Float
    val ny: Float
    if (s < straight) {
        x = r + s; y = 0f; nx = 0f; ny = -1f
    } else if (s < straight + bend) {
        val t = (s - straight) / r - PI.toFloat() / 2
        nx = cos(t); ny = sin(t)
        x = iw - r + nx * r; y = r + ny * r
    } else if (s < straight * 2 + bend) {
        x = iw - r - (s - straight - bend); y = ih; nx = 0f; ny = 1f
    } else {
        val t = (s - straight * 2 - bend) / r + PI.toFloat() / 2
        nx = cos(t); ny = sin(t)
        x = r + nx * r; y = r + ny * r
    }
    val wave = cos(s / perimeter * bumps * 2 * PI.toFloat()) * amplitude
    (cx - w / 2 + amplitude + x + nx * wave) to (cy - h / 2 + amplitude + y + ny * wave)
}
