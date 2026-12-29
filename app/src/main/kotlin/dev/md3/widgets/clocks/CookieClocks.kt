package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle

private const val ANALOG = "Analog"

private val READING = Type(17f, 400, family = Family.READING)

internal val QUOTE = listOf(
    toggle("quoteEnable", "Quote", false, "Quote"),
    Setting.Input("quoteText", "Text", "Quote") { it.bool("quoteEnable") },
)

internal val Pen.quote: String get() = if (set.bool("quoteEnable")) set.text("quoteText").trim() else ""

/** Room for a quote ten units under a 240×240 clock. */
internal fun Pen.withQuote(): Extent =
    if (quote.isEmpty()) Extent(240f, 240f) else Extent(maxOf(240f, measure(quote, READING) + 42), 240f + 10 + 34.4f)

/** CookieQuote: the text in a small rounded box. [top] is its upper edge. */
internal fun Pen.drawQuote(top: Float) {
    if (quote.isEmpty()) return
    val w = measure(quote, READING) + 42
    shadowed(true, radius = 7f, dy = 2f) { rect(cx - w / 2, top, w, 34.4f, Rounding.SMALL, tint(colors.inner)) }
    icon(Sym.format_quote, 22f, colors.accent, cx - w / 2 + 19, top + 4 + 13.2f)
    text(quote, READING, colors.text, cx - w / 2 + 34, top + 4)
}

// CookieClock
val CookieClock = WidgetSpec(
    "clock_cookie", "Cookie", ANALOG, flow = Flow.WHOLE,
    own = listOf(
        choice("backgroundStyle", "Shape", "cookie", "cookie" to "Cookie", "sine" to "Sine", "shape" to "Shape", group = "Face"),
        range("sides", "Sides", 14, 3, 24, 1, group = "Face") { it.choice("backgroundStyle") != "shape" },
        choice(
            "backgroundShape", "Material shape", "Arch", "Arch" to "Arch", "Circle" to "Circle", "Square" to "Square",
            "Cookie12Sided" to "Cookie", "Clover4Leaf" to "Clover", "Sunny" to "Sunny", "Flower" to "Flower",
            "Pentagon" to "Pentagon", "Gem" to "Gem", group = "Face",
        ) { it.choice("backgroundStyle") == "shape" },
        choice(
            "dialNumberStyle", "Dial", "full", "none" to "None", "dots" to "Dots", "shapes" to "Shapes",
            "numbers" to "Numbers", "full" to "Lines", group = "Face",
        ),
        toggle("timeIndicators", "Digits in the middle", group = "Face"),
        toggle("hourMarks", "Hour marks", false, "Face"),
        choice("hourHandStyle", "Hour hand", "fill", *HOUR_HANDS, group = HANDS),
        choice("minuteHandStyle", "Minute hand", "medium", *MINUTE_HANDS, group = HANDS),
        choice("secondHandStyle", "Second hand", "dot", *SECOND_HANDS, group = HANDS),
        choice(
            "dateStyle", "Date", "bubble", "hide" to "Hidden", "bubble" to "Bubbles", "rect" to "Box",
            "border" to "Around", group = "Date",
        ),
    ) + QUOTE,
    extent = { withQuote() },
    second = { onClock { secondHand(set.choice("secondHandStyle"), colors.surfaceVariant) } },
) {
    onClock {
        val face = when (set.choice("backgroundStyle")) {
            "sine" -> Shapes.sine(set.int("sides"))
            "shape" -> Shapes.unit(set.choice("backgroundShape"))
            else -> Shapes.cookie(set.int("sides"))
        }
        shadowed(shadows) { shape(face, 0f, 0f, 240f, tint(colors.card)) }
        cookieDial(set.choice("dialNumberStyle"), colors.subtext)
        val marks = set.bool("hourMarks")
        if (marks) {
            circle(cx, cy, 67.5f, colors.subtext)
            val color = mix(colors.inner, colors.text, 0.5f)
            ticks(12) { _, angle -> tick(angle, 59.5f, 12f, 4f, color) }
        }
        if (set.bool("timeIndicators")) {
            val rows = listOfNotNull(at.hours, at.minutes, at.meridiem.takeIf { !at.is24h }).map { word ->
                val size = if (word[0].isDigit()) if (marks) 40f else 68f else if (marks) 20f else 26f
                word to Type(size, 900, bold = true)
            }
            var y = cy - (rows.sumOf { it.second.height.toDouble() }.toFloat() - 16 * (rows.size - 1)) / 2
            for ((word, style) in rows) {
                text(word, style, colors.onPillBg.alpha(0.5f), cx, y, 0.5f)
                y += style.height - 16
            }
        }
        val hour = set.choice("hourHandStyle")
        val minute = set.choice("minuteHandStyle")
        if (hour == "hollow") hourHand(hour, colors.accent)
        cookieDate(set.choice("dateStyle"))
        minuteHand(minute, colors.subtext)
        if (hour != "hollow") hourHand(hour, colors.accent)
        if (minute != "bold") circle(cx, cy, 3f, if (minute == "medium") colors.card else colors.pillFill)
    }
    drawQuote(250f)
}

/** Runs [block] with a 240×240 clock's own centre, whatever is drawn around it. */
internal fun <T> Pen.onClock(block: Pen.() -> T): T {
    if (width == 240f && height == 240f) return block()
    val clock = Pen(context, canvas, scale, 240f, 240f, colors, set, at)
    clock.placement = android.graphics.Matrix(placement).apply { preTranslate((width - 240) / 2, 0f) }
    val saved = canvas.save()
    canvas.translate((width - 240) / 2, 0f)
    return clock.block().also { canvas.restoreToCount(saved) }
}

private fun Pen.cookieDial(style: String, color: Int) {
    when (style) {
        "dots" -> ticks(12) { _, angle -> circle(polarX(cx, angle, 92f), polarY(cy, angle, 92f), 6f, color) }
        "full" -> {
            ticks(12) { _, angle -> tick(angle, 98f, 18f, 4f, color) }
            ticks(60) { _, angle -> tick(angle, 98f, 7f, 2f, color) }
        }
        "shapes" -> {
            val names = listOf(
                "Circle", "Pill", "Cookie6Sided", "Cookie9Sided", "Cookie12Sided", "Clover4Leaf", "Clover8Leaf",
                "Burst", "SoftBurst", "Puffy", "Gem", "Cookie4Sided",
            )
            // The first one sits at nine o'clock.
            ticks(12) { i, angle ->
                turned(angle) { shape(names[i], cx - 98, cy - 12, 24f, if (i % 3 == 0) mix(color, colors.accent, 0.3f) else color) }
            }
        }
        "numbers" -> for (n in listOf(3, 6, 9, 12)) {
            center("$n", Type(80f, 700, family = Family.READING), color, polarX(cx, n * 30f, 70f), polarY(cy, n * 30f, 70f))
        }
    }
}

private fun Pen.cookieDate(style: String) {
    val strong = Type(30f, 700, family = Family.EXPRESSIVE)
    when (style) {
        "bubble" -> {
            shape("Pentagon", 0f, 0f, 64f, colors.pillFill)
            center(at.now.dayOfMonth.toString(), strong, colors.onPillFill, 32f, 32f)
            shape("Pill", 176f, 176f, 64f, colors.pillBg)
            center(at.date("MM"), strong, colors.onPillBg, 208f, 208f)
        }
        "rect" -> {
            rect(185f, cy - 15, 45f, 30f, Rounding.SMALL, colors.inner)
            center(at.date("dd"), strong.copy(size = 20f), colors.accent, 207.5f, cy)
        }
        "border" -> at.date("EEE dd").forEachIndexed { i, letter ->
            turned(i * 12f) { center(letter.toString(), Type(30f, 550, 100, 100), colors.inner, cx, cy - 90) }
        }
    }
}

// DialClock
val DialClock = WidgetSpec(
    "clock_dial", "Dial", ANALOG, flow = Flow.WHOLE,
    own = listOf(
        toggle("showTicks", "Ticks", group = "Face"),
        toggle("showNumberRing", "Numbers", false, "Face"),
        toggle("enableInnerShadow", "Inner shadow", false, "Face"),
        choice("hourHandStyle", "Hour hand", "fill", *HOUR_HANDS, group = HANDS),
        toggle("showMinuteHand", "Minute hand", group = HANDS),
        choice("minuteHandStyle", "Minute hand style", "medium", *MINUTE_HANDS, group = HANDS) { it.bool("showMinuteHand") },
        toggle("showSecondHand", "Second hand", false, HANDS),
        choice("secondHandStyle", "Second hand style", "dot", *SECOND_HANDS, group = HANDS) { it.bool("showSecondHand") },
    ),
    second = { if (set.bool("showSecondHand")) secondHand(set.choice("secondHandStyle"), colors.success) else null },
) {
    shadowed(shadows) { circle(cx, cy, 120f, tint(colors.card)) }
    if (set.bool("enableInnerShadow")) innerShadow(cx, cy, 120f, 14f, 0.35f)
    ring(cx, cy, 113f, 2f, colors.text)
    ring(cx, cy, 104f, 8f, colors.text.alpha(0.15f))
    if (set.bool("showTicks")) ticks(120) { _, angle -> tick(angle, 108f, 6f, 1.5f, colors.text, 0f) }
    if (set.bool("showNumberRing")) {
        val style = Type(67.2f, 1000, bold = true)
        text("12", style, colors.text, cx, 12f, 0.5f, 0f, 0.8f)
        text("6", style, colors.text, cx, height - 12, 0.5f, 1f, 0.8f)
        text("3", style, colors.text, width - 16.8f, cy, 1f, 0.5f, 0.8f)
        text("9", style, colors.text, 16.8f, cy, 0f, 0.5f, 0.8f)
    }
    val minute = if (set.bool("showMinuteHand")) set.choice("minuteHandStyle") else "hide"
    hands(set.choice("hourHandStyle"), colors.accent, minute, colors.subtext)
}
