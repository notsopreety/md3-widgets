package dev.md3.widgets.clocks

import android.graphics.Path
import dev.md3.widgets.engine.*
import java.time.format.DateTimeFormatter

/* Clocks that are not from the shell. */

private const val DIALS = "Analog"
private const val FORMS = "Shapes"
private const val DIGITS = "Digital"

private val SECONDS = toggle("showSeconds", "Second hand")
private val DATE = toggle("showDate", "Date")

private fun Pen.sweep() = if (set.bool("showSeconds")) SecondHand(cx, cy, 104f, 12f) {
    rect(cx - 1.5f, cy - 100, 3f, 122f, 1.5f, colors.warning)
    circle(cx, cy, 5f, colors.warning)
} else null

private fun Pen.pointers() {
    hand(cx, cy, at.minuteAngle, 84f, 9f, colors.accent)
    hand(cx, cy, at.hourAngle, 56f, 17f, colors.text)
    circle(cx, cy, 11f, colors.text)
}

private fun Pen.nextAlarm(): String = at.status[Need.ALARM]?.time?.let { "${it.format(DateTimeFormatter.ofPattern("EEE", at.locale)).replace(".", "")} ${at.clock(it.hour * 60 + it.minute)}" } ?: "No alarm"

private fun alarm(
    id: String, name: String, group: String, own: List<Setting> = emptyList(), draw: Pen.() -> Unit,
) = WidgetSpec(id, name, group, own = own, needs = setOf(Need.ALARM), flow = Flow.WHOLE, draw = draw)

/** Four huge numbers behind the hands. */
val QuarterClock = WidgetSpec("clock_quarters", "Big quarters", DIALS, own = listOf(SECONDS), flow = Flow.WHOLE, second = { sweep() }) {
    circle(cx, cy, 118f, tint(colors.card))
    val style = Type(82f, 900, 85, 100)
    val color = colors.pillFill
    center("12", style, color, cx, 48f)
    center("3", style, color, 194f, cy)
    center("6", style, color, cx, 192f)
    center("9", style, color, 46f, cy)
    pointers()
}

private val MARKS = listOf("Sunny", "Circle", "Gem", "Square", "Pentagon", "Clover4Leaf", "Cookie6Sided", "Flower", "Cookie4Sided", "Puffy", "Heart", "Cookie9Sided")

/** Another shape for every hour; the one of now is lit. */
val ShapeMarksClock = WidgetSpec("clock_shape_marks", "Shape marks", DIALS, own = listOf(SECONDS), flow = Flow.WHOLE, second = { sweep() }) {
    circle(cx, cy, 118f, tint(colors.card))
    ticks(12) { i, angle ->
        val now = i == at.hour24 % 12
        val size = if (now) 34f else 24f
        shape(MARKS[i], polarX(cx, angle, 96f) - size / 2, polarY(cy, angle, 96f) - size / 2, size, if (now) colors.warning else if (i % 3 == 0) colors.accent else colors.pillFill)
    }
    hand(cx, cy, at.minuteAngle, 70f, 9f, colors.accent)
    hand(cx, cy, at.hourAngle, 46f, 17f, colors.text)
    circle(cx, cy, 11f, colors.text)
}

/** A face for each hour: tired at night, happy at noon. */
private fun Pen.face(hour: Int, x: Float, y: Float, r: Float, skin: Int, ink: Int) {
    val line = r * 0.17f
    circle(x, y, r, skin)
    val eye = r * 0.38f
    val top = y - r * 0.2f
    when (hour) {
        // Asleep: closed eyes.
        0, 1, 2, 3 -> for (side in listOf(-1, 1)) arc(x + side * eye, top, r * 0.2f, 20f, 140f, line, ink)
        // One eye open.
        4, 9 -> {
            circle(x - eye, top, line * 0.9f, ink)
            line(x + eye - r * 0.18f, top, x + eye + r * 0.18f, top, line, ink)
        }
        // Laughing.
        6, 7 -> for (side in listOf(-1, 1)) arc(x + side * eye, top + r * 0.12f, r * 0.2f, 200f, 140f, line, ink)
        else -> for (side in listOf(-1, 1)) circle(x + side * eye, top, line * 0.9f, ink)
    }
    when (hour) {
        0, 2 -> circle(x, y + r * 0.42f, r * 0.2f, ink)
        1, 3, 10 -> line(x - r * 0.25f, y + r * 0.42f, x + r * 0.25f, y + r * 0.42f, line, ink)
        11 -> arc(x, y + r * 0.75f, r * 0.36f, 215f, 110f, line, ink)
        else -> arc(x, y + r * 0.08f, r * 0.45f, 25f, 130f, line, ink)
    }
}

val FacesClock = WidgetSpec("clock_faces", "Faces", DIALS, own = listOf(SECONDS), flow = Flow.WHOLE, second = { sweep() }) {
    shape("Cookie12Sided", 0f, 0f, 240f, tint(colors.card))
    ticks(12) { i, angle ->
        val now = i == at.hour24 % 12
        face(i, polarX(cx, angle, 91f), polarY(cy, angle, 91f), if (now) 21f else 17f, if (now) colors.accent else colors.pillFill, if (now) colors.onAccent else colors.onPillFill)
    }
    hand(cx, cy, at.minuteAngle, 64f, 9f, colors.accent)
    hand(cx, cy, at.hourAngle, 42f, 16f, colors.text)
    circle(cx, cy, 10f, colors.text)
}

/** A small clock with battery, weather and date around it. */
val BubbleClock = WidgetSpec("clock_bubbles", "Four bubbles", DIALS, needs = setOf(Need.BATTERY, Need.WEATHER), flow = Flow.WHOLE) {
    circle(cx, cy, 120f, tint(colors.card))
    shape("Cookie12Sided", 72f, 6f, 96f, colors.accent)
    hand(120f, 54f, at.minuteAngle, 34f, 5f, colors.onAccent)
    hand(120f, 54f, at.hourAngle, 22f, 9f, colors.onAccent)
    circle(120f, 54f, 6f, colors.onAccent)
    val battery = at.status[Need.BATTERY]
    circle(50f, 126f, 38f, colors.pillBg)
    if (battery != null) progressRing(50f, 126f, 76f, battery.level / 100f, 9f, 8, true, colors.accent, colors.pillBg)
    center(battery?.let { "${it.level}" } ?: "–", Type(24f, 750, 90, 100), colors.text, 50f, 126f)
    val weather = at.status.weather
    circle(190f, 126f, 38f, colors.pillBg)
    if (weather == null) icon(Sym.cloud_off, 30f, colors.subtext, 190f, 126f) else {
        weatherIcon(weather.icon, 169f, 92f, 42f)
        center("${weather.temperature}°", Type(20f, 750, 90, 100), colors.text, 191f, 145f)
    }
    shape("Cookie9Sided", 74f, 140f, 92f, colors.pillFill)
    center(at.date("EEE"), Type(17f, 600, 95, 100), colors.onPillFill, 120f, 171f)
    center(at.date("d"), Type(34f, 800, 90, 100), colors.onPillFill, 120f, 196f)
}

/** The hour and the minute as two planets on their tracks. */
val OrbitClock = WidgetSpec("clock_orbits", "Orbits", DIALS, flow = Flow.WHOLE) {
    circle(cx, cy, 118f, tint(colors.card))
    ring(cx, cy, 94f, 24f, colors.pillBg)
    ring(cx, cy, 62f, 24f, colors.pillFill)
    arc(cx, cy, 94f, -90f, maxOf(at.minuteAngle, 0.1f), 24f, colors.accent.alpha(0.35f))
    arc(cx, cy, 62f, -90f, maxOf(at.hourAngle, 0.1f), 24f, colors.accent.alpha(0.35f))
    val mx = polarX(cx, at.minuteAngle, 94f)
    val my = polarY(cy, at.minuteAngle, 94f)
    shape("Cookie9Sided", mx - 19, my - 19, 38f, colors.accent)
    center(at.minutes, Type(17f, 800, 90, 100), colors.onAccent, mx, my)
    val hx = polarX(cx, at.hourAngle, 62f)
    val hy = polarY(cy, at.hourAngle, 62f)
    circle(hx, hy, 18f, colors.text)
    center(at.hours, Type(17f, 800, 90, 100), colors.card, hx, hy)
    center(at.date("EEE"), Type(17f, 600, 95, 100), colors.subtext, cx, cy - 12)
    center(at.date("d"), Type(28f, 800, 90, 100), colors.text, cx, cy + 12)
}

/** The time on a round card, with the next alarm. */
val AlarmRoundClock = alarm("clock_alarm_round", "Alarm, round", FORMS) {
    circle(cx, cy, 118f, tint(colors.card))
    val left = at.hours
    val style = Type(68f, 780, 80, 100)
    val whole = "$left:${at.minutes}"
    center(whole, fit(whole, style, 196f, 1000f, 40f), colors.text, cx, cy)
    center(at.date("EEE d MMM"), Type(18f, 600, 95, 100), colors.subtext, 98f, 76f)
    val next = nextAlarm()
    text(next, fit(next, Type(18f, 600, 95, 100), 118f, 1000f, 11f), colors.accent, 88f, 165f, 0f, 0.5f)
    shape("Cookie4Sided", 160f, 4f, 76f, colors.pillFill)
    center(at.meridiem, Type(24f, 780, 90, 100), colors.onPillFill, 198f, 42f)
    badge("Cookie9Sided", 4f, 156f, 80f, colors.accent, Sym.alarm, 38f, colors.onAccent)
}

/** A slanted capsule: the hour above, the minutes below, an alarm at its foot. */
val AlarmSlantClock = alarm("clock_alarm_slant", "Alarm, slanted", FORMS) {
    line(82f, 158f, 158f, 82f, 164f, tint(colors.card))
    val style = Type(82f, 850, 85, 100)
    center(at.hours, style, colors.accent, 152f, 82f)
    center(at.minutes, style, colors.text, 88f, 156f)
    center(at.date("d MMM"), fit(at.date("d MMM"), Type(17f, 650, 95, 100), 72f, 1000f, 11f), colors.subtext, 66f, 104f)
    val next = nextAlarm()
    val small = fit(next, Type(16f, 650, 95, 100), 84f, 1000f, 10f)
    center(next, small, colors.subtext, 176f, 136f)
    badge("Circle", 6f, 14f, 58f, colors.pillFill, Sym.alarm, 30f, colors.onPillFill)
    shape("Cookie9Sided", 172f, 172f, 64f, colors.accent)
    center(at.meridiem, Type(20f, 780, 90, 100), colors.onAccent, 204f, 204f)
}

/** A drum that turns: the day above, the date below. */
val DrumClock = WidgetSpec("clock_drum", "Drum", FORMS, flow = Flow.WHOLE) {
    masked(disk(cx, cy, 120f)) {
        rect(0f, 0f, 240f, 240f, 0f, tint(colors.card))
        // The bands get flatter towards the edge, as on a real drum.
        fun band(y: Float, h: Float, bulge: Float, color: Int) = path(
            Path().apply {
                moveTo(-10f, y)
                quadTo(cx, y - bulge, 250f, y)
                lineTo(250f, y + h)
                quadTo(cx, y + h + bulge, -10f, y + h)
                close()
            },
            color,
        )
        band(24f, 16f, 4f, colors.pillBg)
        band(48f, 28f, 8f, colors.pillFill)
        band(84f, 72f, 14f, colors.accent)
        band(164f, 28f, 8f, colors.pillFill)
        band(200f, 16f, 4f, colors.pillBg)
        val small = Type(20f, 650, 100, 100)
        val day = at.date("EEEE")
        center(day, fit(day, small, 160f, 1000f, 12f), colors.onPillFill, cx, 62f)
        val hours = Type(58f, 850, 90, 100)
        val minutes = Type(58f, 350, 90, 100)
        val gap = 12f
        val left = cx - (measure(at.hours, hours) + gap + measure(at.minutes, minutes)) / 2
        val end = left + text(at.hours, hours, colors.onAccent, left, cy, 0f, 0.5f)
        text(at.minutes, minutes, colors.onAccent, end + gap, cy, 0f, 0.5f)
        val date = at.date("d MMMM")
        center(date, fit(date, small, 160f, 1000f, 12f), colors.onPillFill, cx, 178f)
    }
}

private val STRIP = Extent(492f, 200f)

private fun digits(id: String, name: String, own: List<Setting> = emptyList(), draw: Pen.() -> Unit) = WidgetSpec(
    id, name, DIGITS, STRIP.width, STRIP.height, own = listOf(DATE) + own, flow = Flow.WHOLE, without = WidgetSpec.BACKGROUND,
) {
    if (set.bool("showDate")) center(at.date("EEEE, d MMMM"), Type(22f, 650, 100, 100), colors.text, cx, 16f)
    draw()
}

/** Digits of which the upper part has another colour than the lower. */
val HalvesClock = digits("clock_halves", "Two halves", own = listOf(toggle("slope", "Slanted cut"))) {
    val style = Type(178f, 900, 110, 100)
    val time = at.hours + at.minutes
    val fitted = fit(time, style, 484f, 1000f, 60f)
    center(time, fitted, colors.accent, cx, 116f)
    val rise = if (set.bool("slope")) 34f else 0f
    clipped(
        Path().apply {
            moveTo(0f, 116 + rise)
            lineTo(492f, 116 - rise)
            lineTo(492f, 240f)
            lineTo(0f, 240f)
            close()
        },
    ) { center(time, fitted, colors.primaryContainer, cx, 116f) }
}

/**
 * Digits of three by five stones. '#' is a square stone; a, b, c and d have their top left, top
 * right, bottom right or bottom left corner rounded; 'o' is a dot.
 */
private val STONES = listOf(
    "a#b#.##.##.#d#c", "ab..#..o..#.a#b", "a#b..#a#cd..##b", "##b..#.o#..###c", "#.##.#d##..#..o",
    "##b#..##b..###c", "a#c#..##b#.#d#c", "##b..#.ac.o..#.", "a#b#.#doc#.#d#c", "a#b#.#d##..#a#c",
)

val StoneClock = digits("clock_stones", "Stones", own = listOf(toggle("tones", "Hour in another colour"))) {
    val side = 31f
    val gap = 3f
    val wide = 3 * side + 2 * gap
    val space = 22f
    var x = cx - (4 * wide + 2 * space + 32) / 2
    (at.hours + at.minutes).forEachIndexed { n, digit ->
        val color = if (n < 2 && set.bool("tones")) colors.accent else colors.text
        STONES[digit - '0'].forEachIndexed { i, stone ->
            val sx = x + (side + gap) * (i % 3)
            val sy = 34 + (side + gap) * (i / 3)
            when (stone) {
                '.' -> Unit
                'o' -> circle(sx + side / 2, sy + side / 2, side / 2, color)
                else -> {
                    fun corner(at: Char) = if (stone == at) side * 0.96f else 3f
                    path(
                        Path().apply {
                            addRoundRect(
                                sx, sy, sx + side, sy + side,
                                floatArrayOf(corner('a'), corner('a'), corner('b'), corner('b'), corner('c'), corner('c'), corner('d'), corner('d')), Path.Direction.CW,
                            )
                        },
                        color,
                    )
                }
            }
        }
        x += wide + if (n == 1) 32f else space
    }
}

/** Heavy digits with a cut through each, like letters sprayed on a crate. */
val StencilClock = digits("clock_stencil", "Stencil") {
    val style = Type(176f, 1000, 100, 100)
    val time = (at.hours + at.minutes).map(Char::toString)
    val wide = 112f
    val open = Path().apply { addRect(0f, 0f, 492f, 220f, Path.Direction.CW) }
    val centers = List(4) { cx + (it - 1.5f) * wide + if (it < 2) -14f else 14f }
    centers.forEachIndexed { i, x ->
        val lean = if (i % 2 == 0) 16f else -16f
        open.op(
            Path().apply {
                moveTo(x - 4 + lean, 20f)
                lineTo(x + 4 + lean, 20f)
                lineTo(x + 4 - lean, 212f)
                lineTo(x - 4 - lean, 212f)
                close()
            },
            Path.Op.DIFFERENCE,
        )
    }
    clipped(open) { time.forEachIndexed { i, digit -> center(digit, style, if (i < 2) colors.accent else colors.text, centers[i], 116f) } }
    circle(cx, 92f, 9f, colors.accent)
    circle(cx, 140f, 9f, colors.accent)
}

/** A lens lies over the middle of the digits. */
val LensClock = digits("clock_lens", "Lens") {
    val style = fit(at.hours + " " + at.minutes, Type(172f, 850, 95, 100), 470f, 1000f, 60f)
    val time = at.hours + " " + at.minutes
    center(time, style, colors.text, cx, 116f)
    val lens = Path().apply {
        addOval(6f, 78f, 486f, 154f, Path.Direction.CW)
    }
    path(lens, colors.accent)
    clipped(lens) { center(time, style, colors.onAccent, cx, 116f) }
}

/** A slim card: the hour over the minutes. */
val SlimClock = WidgetSpec("clock_slim", "Slim", DIGITS, 114f, 240f) {
    card(Rounding.VERY_LARGE)
    val style = Type(64f, 800, 85, 100)
    center(at.hours, style, colors.accent, cx, 82f)
    center(at.minutes, style, colors.text, cx, 158f)
}

/** Hour and minutes with a line between them. */
val SplitClock = WidgetSpec("clock_split", "Split", DIGITS, 240f, 120f) {
    card(Rounding.VERY_LARGE)
    val style = Type(66f, 800, 85, 100)
    center(at.hours, style, colors.accent, 64f, cy)
    rect(cx - 2, 34f, 4f, 52f, 2f, colors.pillFill)
    center(at.minutes, style.copy(wght = 350), colors.text, 176f, cy)
}

/** A pill that fills up through the day. */
val DayPillClock = WidgetSpec("clock_day_pill", "Day pill", DIGITS, 240f, 120f) {
    val share = (at.hour24 * 60 + at.minute) / 1440f
    val edge = 240 * share
    val time = at.clock(at.hour24 * 60 + at.minute)
    val style = fit(time, Type(42f, 800, 85, 100), 150f, 1000f, 22f)
    fun figures(color: Int) {
        icon(if (at.hour24 in 6..18) Sym.wb_sunny else Sym.bedtime, 38f, color, 44f, cy, 1)
        text(time, style, color, 76f, cy, 0f, 0.5f)
    }
    masked(rounded(0f, 0f, width, height, 60f)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        figures(colors.text)
        clipped(rounded(0f, 0f, edge, height, 0f)) {
            rect(0f, 0f, edge, height, 0f, colors.accent)
            figures(colors.onAccent)
        }
    }
}

/** Every digit on a tile of its own colour. */
val FourTonesClock = WidgetSpec("clock_four_tones", "Four tiles", DIGITS) {
    val m = colors.m3
    val tiles = listOf(
        colors.accent to colors.onAccent, m.secondaryContainer.argb to m.onSecondaryContainer.argb,
        m.tertiaryContainer.argb to m.onTertiaryContainer.argb, tint(colors.card) to colors.text,
    )
    (at.hours + at.minutes).forEachIndexed { i, digit ->
        val x = 122f * (i % 2)
        val y = 122f * (i / 2)
        if (i == 0 || i == 3) circle(x + 59, y + 59, snug(118f) / 2, tiles[i].first) else rect(x, y, 118f, 118f, 30f, tiles[i].first)
        center("$digit", Type(92f, 850, 90, 100), tiles[i].second, x + 59, y + 59)
    }
}
