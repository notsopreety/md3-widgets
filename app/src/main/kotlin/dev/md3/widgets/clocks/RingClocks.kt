package dev.md3.widgets.clocks

import android.graphics.Color
import android.graphics.Path
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.SecondHand
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.toggle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val ANALOG = "Analog"
private const val RINGS = "Rings"

// Two rounded bars per hand: a thin neck at the centre and the hand itself.
private fun Pen.neckedHand(angle: Float, length: Float, thick: Float, neck: Float, core: Boolean) = turned(angle) {
    rect(cx - 1.5f, cy - neck, 3f, neck + 3, 1.5f, colors.text)
    rect(cx - thick / 2, cy - length, thick, length - neck, thick / 2, colors.text)
    if (core) {
        val w = thick * 0.3f
        rect(cx - w / 2, cy - length + thick / 2, w, length - neck - thick, w / 2, colors.card)
    }
}

// IosAnalogClockWidget
val IosAnalogClock = WidgetSpec(
    "clock_ios_analog", "iOS analog", ANALOG, flow = Flow.CENTRE,
    own = listOf(toggle("showDial", "Dial"), toggle("showSeconds", "Second hand")),
    second = {
        if (!set.bool("showSeconds")) null else SecondHand(cx, cy, 96f, 11f) {
            rect(cx - 1, cy - 96, 2f, 114f, 1f, colors.accent)
            circle(cx, cy, 5.5f, colors.accent)
        }
    },
) {
    card(Rounding.VERY_LARGE)
    if (set.bool("showDial")) circle(cx, cy, 104f, tint(colors.inner))
    ticks(12) { _, angle -> tick(angle, 92f, 20f, 7f, colors.text) }
    neckedHand(at.hourAngle, 58f, 8f, 14f, false)
    neckedHand(at.minuteAngle, 88f, 8f, 14f, false)
    if (!set.bool("showSeconds")) circle(cx, cy, 5.5f, colors.text)
}

// CaliforniaClockWidget
val CaliforniaClock = WidgetSpec(
    "clock_california", "California", ANALOG, flow = Flow.CENTRE,
    own = listOf(toggle("showSeconds", "Second hand"), toggle("showDate", "Date")),
    second = {
        if (!set.bool("showSeconds")) null else SecondHand(cx, cy, 106f, 12f) {
            rect(cx - 1, cy - 106, 2f, 128f, 1f, colors.accent)
            circle(cx, cy, 6f, colors.accent)
            circle(cx, cy, 2.16f, colors.card)
        }
    },
) {
    card(Rounding.VERY_LARGE)
    ticks(60) { i, angle ->
        val major = i % 5 == 0
        val outer = rayDistance(angle, 112f, 24f)
        tick(angle, outer, if (major) 10f else 6f, if (major) 2.5f else 1.5f, if (major) colors.text else colors.subtext)
    }
    listOf("XII", "I", "II", "3", "4", "5", "6", "7", "8", "9", "X", "XI").forEachIndexed { i, numeral ->
        val reach = rayDistance(i * 30f, 86f, 0f)
        center(numeral, Type(36f, 700, 25), colors.text, polarX(cx, i * 30f, reach), polarY(cy, i * 30f, reach))
    }
    if (set.bool("showDate")) {
        val style = Type(16f, 600)
        val day = at.upper("EEE")
        val number = at.now.dayOfMonth.toString()
        val x = cx - (measure(day, style) + 4 + measure(number, style)) / 2
        val wide = text(day, style, colors.accent, x, cy + 46, 0f, 0.5f)
        text(number, style, colors.text, x + wide + 4, cy + 46, 0f, 0.5f)
    }
    neckedHand(at.hourAngle, 62f, 9f, 16f, true)
    neckedHand(at.minuteAngle, 98f, 9f, 16f, true)
    if (!set.bool("showSeconds")) {
        circle(cx, cy, 6f, colors.text)
        circle(cx, cy, 2.16f, colors.card)
    }
}

internal val BLACK_GLASS = listOf(
    toggle("useBlackBg", "Black background", false, "Face"),
    toggle("enableGlassReflection", "Glass reflection", false, "Face"),
)

private fun Pen.face() = tint(if (set.bool("useBlackBg")) Color.BLACK else colors.card)

/** The canvas clocks name no font, so they use the system's. */
private fun Pen.sans(size: Float) = Type(Math.round(size).toFloat(), if (set.bool("boldFont")) 700 else 600, family = Family.SANS)

private fun two(value: Int) = value.toString().padStart(2, '0')

// CirclePointerClock
val CirclePointerClock = WidgetSpec(
    "circle_pointer_clock", "Circle pointer", RINGS, flow = Flow.WHOLE,
    own = listOf(toggle("showDots", "Minute numbers", group = "Face"), toggle("boldFont", "Bold font", group = "Face")) + BLACK_GLASS,
) {
    shadowed(shadows) { circle(cx, cy, 120f, face()) }
    if (set.bool("showDots")) ticks(12) { i, angle ->
        center(two(i * 5), sans(11.52f), colors.subtext.alpha(0.75f), polarX(cx, angle, 97.2f), polarY(cy, angle, 97.2f))
    }
    val middle = -PI / 2 + at.minute / 60.0 * 2 * PI
    val spread = 0.22
    val r = 74.4f
    val tip = 83.52f
    val bend = (r + tip) * 0.51f
    fun px(a: Double, d: Float) = cx + (cos(a) * d).toFloat()
    fun py(a: Double, d: Float) = cy + (sin(a) * d).toFloat()
    path(
        Path().apply {
            arcTo(
                cx - r, cy - r, cx + r, cy + r, Math.toDegrees(middle + spread).toFloat(),
                360 - Math.toDegrees(2 * spread).toFloat(), true,
            )
            quadTo(px(middle - spread * 0.45, bend), py(middle - spread * 0.45, bend), px(middle, tip), py(middle, tip))
            quadTo(px(middle + spread * 0.45, bend), py(middle + spread * 0.45, bend), px(middle + spread, r), py(middle + spread, r))
            close()
        },
        colors.inner.alpha(0.90f),
    )
    circle(cx, cy, 43.2f, colors.pillFill)
    // The original's tone, except in the palettes where nobody could read it.
    val readable = ColorUtils.calculateContrast(colors.inner, colors.pillFill) >= 2
    center(two((at.hour24 + 11) % 12 + 1), sans(33.6f), if (readable) colors.inner.alpha(0.95f) else colors.onPillFill, cx, cy + 1.92f)
    if (set.bool("enableGlassReflection")) glass(placed(Shapes.unit("Circle"), 0f, 0f, 240f), 240f)
}

private val SCALLOP = listOf(
    toggle("showHourHand", "Hour hand", group = "Face"),
    toggle("showMinuteBubble", "Minute bubble", group = "Face"),
    toggle("showDots", "Marks", group = "Face"),
    toggle("boldFont", "Bold font", group = "Face"),
) + BLACK_GLASS

/** The two scallop clocks differ in their marks, the hour's bubble and the badge in the middle. */
private fun Pen.scallop(numbers: Boolean) {
    val outline = placed(Shapes.unit("Cookie12Sided"), 0f, 0f, 240f)
    shadowed(shadows) { path(outline, face()) }
    val outer = 97.2f
    val inner = 55.2f
    val step = at.minute / 5
    val hour = set.bool("showHourHand")
    val minute = set.bool("showMinuteBubble")
    val hx = polarX(cx, at.hourAngle, inner)
    val hy = polarY(cy, at.hourAngle, inner)
    val bubble = if (numbers) 17.28f else 14.88f
    if (set.bool("showDots")) {
        val color = colors.subtext.alpha(0.75f)
        ticks(12) { i, angle ->
            if (!minute || i != step) {
                val x = polarX(cx, angle, outer)
                val y = polarY(cy, angle, outer)
                if (numbers) center(two(i * 5), sans(11.52f), color, x, y) else circle(x, y, 3.6f, color)
            }
            val x = polarX(cx, angle, inner)
            val y = polarY(cy, angle, inner)
            if (!hour || hypot(hx - x, hy - y) >= bubble * if (numbers) 0.95f else 0.9f) {
                if (numbers) center(if (i == 0) "12" else "$i", sans(12.48f), color, x, y) else circle(x, y, 3.6f, color)
            }
        }
    }
    if (hour) {
        if (!numbers) {
            line(cx, cy, hx, hy, 2.2f, colors.pillFill.alpha(0.90f), false)
            circle(cx, cy, 3.6f, colors.pillFill)
        }
        circle(hx, hy, bubble, colors.pillFill)
        center("${(at.hour24 + 11) % 12 + 1}", sans(if (numbers) 12.96f else 12.48f), colors.onPillFill, hx, hy)
    }
    if (minute) {
        val x = polarX(cx, step * 30f, outer)
        val y = polarY(cy, step * 30f, outer)
        circle(x, y, 16.32f, colors.pillFill)
        center(at.minutes, sans(11.52f), colors.onPillFill, x, y)
    }
    if (numbers) {
        shape("Cookie12Sided", cx - 34.8f, cy - 34.8f, 69.6f, colors.pillFill)
        val day = digits(22f, bold = true)
        val name = digits(14f, bold = true)
        val top = cy - (day.height + name.height - 2) / 2
        text(at.date("dd"), day, colors.onPillFill, cx, top, 0.5f)
        text(at.now.format(java.time.format.DateTimeFormatter.ofPattern("EEE", at.locale)).uppercase(at.locale), name, colors.onPillFill, cx, top + day.height - 2, 0.5f)
    }
    if (set.bool("enableGlassReflection")) glass(outline, 240f)
}

// ScallopDotClock
val ScallopDotClock = WidgetSpec("scallop_dot_clock", "Scallop dots", RINGS, flow = Flow.WHOLE, own = SCALLOP) { scallop(false) }

// ScallopNumberClock
val ScallopNumberClock = WidgetSpec("scallop_number_clock", "Scallop numbers", RINGS, flow = Flow.WHOLE, own = SCALLOP) { scallop(true) }

// TripleRingClock: three discs of numbers turn past an arrow on the right.
val TripleRingClock = WidgetSpec(
    "triple_ring_clock", "Triple ring", RINGS, flow = Flow.WHOLE, own = listOf(toggle("boldFont", "Bold font", group = "Face")) + BLACK_GLASS,
) {
    shadowed(shadows) { circle(cx, cy, 120f, face()) }
    val strong = Type(1f, 700, family = Family.EXPRESSIVE)
    val outer = 94.8f
    val middle = 63.6f
    val inner = 34.8f
    ring(cx, cy, (outer + middle) / 2, 1f, colors.subtext.alpha(0.25f))
    ring(cx, cy, (middle + inner) / 2, 1f, colors.subtext.alpha(0.25f))
    fun label(text: String, size: Int, color: Int, degrees: Float, radius: Float, style: Type = strong) =
        turned(degrees) { center(text, style.copy(size = size.toFloat()), color, cx + radius, cy) }
    val dim = colors.subtext.alpha(0.90f)
    for (h in 1..12) {
        label("$h", 18, colors.text, h % 12 * 30 - at.hourAngle, outer)
        label("${two(h)}:30", 10, dim, (h % 12 + 0.5f) * 30 - at.hourAngle, outer)
    }
    ticks(12) { m, angle ->
        label(two(m * 5), 14, colors.text, angle - at.minuteAngle, middle)
        turned(angle + 15 - at.minuteAngle) { line(cx + middle - 8.4f, cy, cx + middle + 8.4f, cy, 1.3f, colors.subtext.alpha(0.45f), false) }
        // The disc of seconds rests at 0: a widget's picture changes once a minute.
        label(two(m * 5), 12, dim, angle, inner, if (set.bool("boldFont")) strong else strong.copy(wght = 500))
    }
    val end = cx + 4.8f
    line(width, cy, end, cy, 2.2f, colors.text.alpha(0.95f), false)
    path(
        Path().apply {
            moveTo(end, cy)
            lineTo(end + 8.4f, cy - 4.8f)
            lineTo(end + 8.4f, cy + 4.8f)
            close()
        },
        colors.text,
    )
    if (set.bool("enableGlassReflection")) glass(placed(Shapes.unit("Circle"), 0f, 0f, 240f), 240f)
}

// MonthClock
val MonthClock = WidgetSpec(
    "month_clock", "Month", RINGS, flow = Flow.WHOLE,
    own = listOf(
        toggle("showMonthRing", "Months", group = "Rings"),
        toggle("showMonthPill", "Mark this month", group = "Rings") { it.bool("showMonthRing") },
        toggle("showDayRing", "Days", group = "Rings"),
        toggle("showDayPill", "Mark today", group = "Rings") { it.bool("showDayRing") },
        toggle("showWeekRing", "Weekdays", group = "Rings"),
        toggle("showWeekPill", "Mark the weekday", group = "Rings") { it.bool("showWeekRing") },
        toggle("showTickMarks", "Ticks", group = "Rings") { it.bool("showWeekRing") },
        toggle("boldFont", "Bold font", group = "Face"),
        toggle("useBlackBg", "Black background", group = "Face"),
        toggle("enableGlassReflection", "Glass reflection", false, "Face"),
        choice("hourHandStyle", "Hour hand", "fill", *HOUR_HANDS, group = HANDS),
        choice("minuteHandStyle", "Minute hand", "medium", *MINUTE_HANDS, group = HANDS),
        choice("secondHandStyle", "Second hand", "line", *SECOND_HANDS, group = HANDS),
    ),
    second = {
        secondHand(set.choice("secondHandStyle"), colors.warning, 110f)?.let { hand ->
            SecondHand(hand.cx, hand.cy, hand.reach, hand.thickness) {
                hand.draw(this)
                circle(cx, cy, 3f, colors.pillFill)
            }
        }
    },
) {
    val outline = placed(Shapes.unit("Circle"), 0f, 0f, 240f)
    shadowed(shadows) { path(outline, face()) }
    val bold = set.bool("boldFont")
    val bright = colors.text.alpha(0.96f)
    if (set.bool("showMonthRing")) monthRing(digits(10f, bold), bright)
    /** A label standing on a ring, with a pill behind it if it is the current one. */
    fun mark(label: String, degrees: Float, radius: Float, current: Boolean, pill: Pair<Float, Float>?) = turned(degrees) {
        val y = cy - radius
        if (current && pill != null) rect(cx - pill.first / 2, y - pill.second / 2, pill.first, pill.second, pill.second / 2, colors.pillFill)
        center(label, digits(9f, bold), if (current) colors.onPillFill else bright, cx, y)
    }
    if (set.bool("showDayRing")) {
        val days = at.now.toLocalDate().lengthOfMonth()
        val pill = if (set.bool("showDayPill")) 15.36f to 12f else null
        for (d in 1..days) mark("$d", (d - 1) * 360f / days, 91.2f, d == at.now.dayOfMonth, pill)
    }
    if (set.bool("showWeekRing")) {
        val pill = if (set.bool("showWeekPill")) 12.48f to 11.04f else null
        val today = at.now.dayOfWeek.value % 7
        "SMTWTFS".forEachIndexed { i, letter -> mark("$letter", -36 + i * 12f, 75.6f, i == today, pill) }
        if (set.bool("showTickMarks")) ticks(120) { i, angle ->
            val turn = if (angle > 180) angle - 360 else angle
            // The shell's own test: it only spares the weekdays, plus a margin of 0.22 radians.
            if (turn < -48.6f || turn > 48.6f) {
                val major = i % 10 == 0
                val medium = i % 5 == 0
                val length = if (major) 6.24f else if (medium) 4.32f else 2.4f
                tick(
                    angle, 75.6f + length / 2, length, if (major) 2f else if (medium) 1.4f else 1f,
                    colors.subtext.alpha(if (major) 0.75f else if (medium) 0.50f else 0.28f), 0f,
                )
            }
        }
    }
    val hour = set.choice("hourHandStyle")
    val minute = set.choice("minuteHandStyle")
    hands(hour, colors.accent, minute, colors.subtext)
    if (hour != "hide" || minute != "hide") circle(cx, cy, 3f, colors.pillFill)
    if (set.bool("enableGlassReflection")) glass(outline, 240f)
}

/** The twelve month names spread evenly around the rim. */
private fun Pen.monthRing(style: Type, color: Int) {
    val names = listOf(
        "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE", "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER",
        "DECEMBER",
    )
    val widths = names.map { name -> name.map { measure(it.toString(), style) } }
    val gap = 5.28f
    val degrees = 360 / (widths.sumOf { it.sum().toDouble() }.toFloat() + 12 * gap)
    val radius = 107.04f
    var angle = 0f
    names.forEachIndexed { m, name ->
        val span = widths[m].sum() * degrees
        val current = m == at.now.monthValue - 1
        if (current && set.bool("showMonthPill")) {
            val inset = min(span / 4, Math.toDegrees(3.36 / radius).toFloat())
            arc(cx, cy, radius, angle - 90 + inset, span - inset * 2, 13.92f, colors.pillFill)
        }
        var letter = angle
        name.forEachIndexed { i, c ->
            val w = widths[m][i] * degrees
            turned(letter + w / 2) { center(c.toString(), style, if (current) colors.onPillFill else color, cx, cy - radius) }
            letter += w
        }
        angle += span + gap * degrees
    }
}
