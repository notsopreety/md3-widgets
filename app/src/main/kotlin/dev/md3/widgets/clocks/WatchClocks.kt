package dev.md3.widgets.clocks

import androidx.core.graphics.withScale
import android.graphics.Color
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private const val WATCH = "Watch"

private fun two(value: Int) = value.toString().padStart(2, '0')

private fun Pen.round() = placed(Shapes.unit("Circle"), 0f, 0f, 240f)

/** Numbers that follow the ring but are never upside down, as on a watch bezel. */
private fun Pen.upright(label: String, style: Type, color: Int, degrees: Float, radius: Float) {
    val lower = degrees > 90 && degrees < 270
    turned(if (lower) degrees - 180 else degrees) { center(label, style, color, cx, if (lower) cy + radius else cy - radius) }
}

private fun Pen.shortTicks(radius: Float, color: Int, long: Float, short: Float, wide: Float, thin: Float, strong: Float, weak: Float) =
    ticks(60) { i, angle ->
        val k = i % 5
        if (k == 0) return@ticks
        val middle = k == 2 || k == 3
        val length = if (middle) long else short
        tick(angle, radius + length / 2, length, if (middle) wide else thin, color.alpha(if (middle) strong else weak), 0f)
    }

// ConcentricClockWidget
val ConcentricClock = WidgetSpec(
    "concentric_clock", "Concentric", WATCH, flow = Flow.WHOLE, needs = setOf(Need.WEATHER, Need.STATUS),
    own = listOf(
        choice(
            "dialStyle", "Dial", "concentric", "concentric" to "Concentric", "outer_only" to "Outer ring",
            "inner_only" to "Inner ring", "full_pixel3" to "Pixel Watch 3", "full_dense" to "Dense",
            "minimal_arc" to "Minimal arc", "dots" to "Dots", "numbers" to "Numbers", "full" to "Lines",
            "shapes" to "Shapes", "none" to "None", group = "Face",
        ),
        range("dialMarginOffset", "Dial margin", 3, -10, 20, 1, "%", "Face"),
        choice(
            "frameStyle", "Frame", "none", "none" to "None", "ring_thin" to "Thin ring", "ring_thick" to "Thick ring",
            "dot_ring" to "Dots", group = "Face",
        ),
        toggle("boldFont", "Bold dial", false, "Face"),
        toggle("showHourMarks", "Hour marks", false, "Face"),
        toggle("showMinuteDot", "Minute dot", false, "Face"),
        toggle("useBlackBg", "Black background", false, "Face"),
        toggle("enableGlassReflection", "Glass reflection", false, "Face"),
        toggle("showHourText", "Hour", group = "Hour"),
        toggle("use24h", "24-hour time", group = "Hour"),
        range("hourPixelSize", "Size", 30, 10, 80, 1, "%", "Hour") { it.bool("showHourText") },
        range("hourFontWeight", "Weight", 600, 100, 900, 100, group = "Hour") { it.bool("showHourText") },
        range("hourFontWidth", "Width", 85, 50, 150, 5, "%", "Hour") { it.bool("showHourText") },
        range("hourFontRound", "Roundness", 100, 0, 100, 5, "%", "Hour") { it.bool("showHourText") },
        choice(
            "minuteStyle", "Minute", "pill_horizontal", "pill_horizontal" to "Pill", "pill_round" to "Circle",
            "text_only" to "Text only", "hide" to "Hidden", group = "Minute",
        ),
        range("minutePillLeftMargin", "Position", 67, 20, 90, 1, "%", "Minute") { it.choice("minuteStyle") != "hide" },
        choice("hourHandStyle", "Hour hand", "hide", *HOUR_HANDS, group = HANDS),
        choice("minuteHandStyle", "Minute hand", "hide", *MINUTE_HANDS, group = HANDS),
        choice("secondHandStyle", "Second hand", "hide", *SECOND_HANDS, group = HANDS),
        toggle("showArc24h", "Day progress arc", false, "Complications"),
        toggle("showHourSubDial", "Small hour", false, "Complications"),
        toggle("showSunsetDial", "Sunset", false, "Complications"),
        choice(
            "bottomSubDialContent", "Bottom", "weather_temp", "battery" to "Battery", "weather_temp" to "Temperature",
            "none" to "None", group = "Complications",
        ),
        range("subdialMarginOffset", "Margin", 5, -10, 20, 1, "%", "Complications"),
    ) + QUOTE,
    extent = { withQuote() },
    second = {
        onClock { secondHand(set.choice("secondHandStyle"), colors.surfaceVariant) }
    },
) {
    onClock { concentric() }
    drawQuote(250f)
}

private fun Pen.concentric() {
    val face = round()
    shadowed(shadows) { path(face, tint(if (set.bool("useBlackBg")) Color.BLACK else colors.card)) }
    val dial = set.choice("dialStyle")
    val margin = set.int("dialMarginOffset") / 100f
    val minuteStyle = set.choice("minuteStyle")
    clipped(face) {
        concentricDial(dial, margin, minuteStyle != "hide")
        if (dial == "numbers") for (n in listOf(3, 6, 9, 12)) {
            val r = 120 - Math.round(240 * (0.05f - margin)) - 36f
            center("$n", Type(67f, 700, family = Family.READING), colors.text, polarX(cx, n * 30f, r), polarY(cy, n * 30f, r))
        }
        when (set.choice("frameStyle")) {
            "ring_thin" -> ring(cx, cy, 119.25f, 1.5f, colors.subtext.alpha(0.2f))
            "ring_thick" -> ring(cx, cy, 118f, 4f, colors.subtext.alpha(0.35f))
            "dot_ring" -> ticks(60) { i, angle ->
                val r = if (i % 5 == 0) 1.5f else 0.75f
                circle(polarX(cx, angle, 118 - r), polarY(cy, angle, 118 - r), r, colors.subtext.alpha(if (i % 5 == 0) 0.6f else 0.3f))
            }
        }
        if (set.bool("showArc24h")) {
            arc(cx, cy, 103.2f, 207f, 126f, 1.5f, colors.subtext.alpha(0.25f), false)
            arc(cx, cy, 103.2f, 207f, 126 * (at.hour24 * 60 + at.minute) / 1440f, 2.5f, colors.accent, false)
            text("≈24", plain(8.4f, true), colors.subtext, cx, 9.6f, 0.5f)
        }
        val inset = (if (dial == "concentric" || dial == "inner_only" || dial == "full_dense") 0.08f else 0.02f) +
            set.int("subdialMarginOffset") / 100f
        if (set.bool("showHourSubDial")) {
            center("${(at.hour24 + 11) % 12 + 1}", digits(16.9f, true), colors.text, 240 * (0.16f + inset) + 26.4f, 240 * (0.80f - inset) - 26.4f)
        }
        if (set.bool("showSunsetDial")) {
            val label = at.status.weather?.sunset?.let(::clockTime) ?: "--:--"
            val style = plain(16.9f, true)
            val left = cx - (18 + 3 + measure(label, style)) / 2
            icon(Sym.sunny, 18f, colors.text, left + 9, 26.4f, 1)
            text(label, style, colors.text, left + 21, 26.4f, 0f, 0.5f)
        }
        val bottom = set.choice("bottomSubDialContent")
        if (bottom != "none") {
            val y = 240 * (0.94f - inset) - 10.8f
            rect(cx - 21.6f, y - 10.8f, 43.2f, 21.6f, 10.8f, colors.pillBg.alpha(0.85f))
            val battery = bottom == "battery"
            val label = if (battery) "${at.status.battery ?: "--"}%" else "${at.status.weather?.temperature ?: "--"}°"
            val style = plain(10.8f, true)
            val left = cx - (12 + 3 + measure(label, style)) / 2
            icon(if (!battery) Sym.device_thermostat else if (at.status.charging) Sym.battery_charging_full else Sym.battery_full, 12f, colors.accent, left + 6, y)
            text(label, style, colors.onPillBg, left + 15, y, 0f, 0.5f)
        }
        if (set.bool("showHourText")) {
            val hour = if (set.bool("use24h")) two(at.hour24) else "${(at.hour24 + 11) % 12 + 1}"
            val style = Type(
                Math.round(2.4f * set.int("hourPixelSize")).toFloat(), set.int("hourFontWeight"), set.int("hourFontWidth"),
                set.int("hourFontRound"), bold = set.int("hourFontWeight") >= 600,
            )
            center(hour, style, colors.text, cx, cy)
        }
        concentricMinute(minuteStyle)
    }
    if (set.bool("showHourMarks")) {
        circle(cx, cy, 66f, colors.accent)
        ticks(12) { _, angle -> tick(angle, 58f, 12f, 4f, colors.pillFill) }
    }
    val hour = set.choice("hourHandStyle")
    val minute = set.choice("minuteHandStyle")
    hands(hour, colors.accent, minute, colors.subtext)
    if (hour != "hide" || minute != "hide" || set.choice("secondHandStyle") != "hide") circle(cx, cy, 3f, colors.pillFill)
    if (set.bool("enableGlassReflection")) glass(face, 240f)
}

private fun Pen.concentricMinute(style: String) {
    if (style == "hide") return
    val left = 240 * set.int("minutePillLeftMargin") / 100f
    val bold = set.bool("boldFont")
    when (style) {
        "pill_horizontal" -> {
            val w = min(124.8f, max(0f, 240 - left - 3.6f))
            border(left, cy - 21.6f, w, 43.2f, 21.6f, 1.5f, colors.subtext)
            text(at.minutes, digits(23.76f, bold), colors.text, left + 15.12f, cy, 0f, 0.5f)
        }
        "pill_round" -> {
            circle(left + 24, cy, 24f, colors.pillBg)
            center(at.minutes, digits(26.4f, bold), colors.text, left + 24, cy)
        }
        else -> text(at.minutes, digits(26.4f, bold), colors.text, left + 8, cy, 0f, 0.5f)
    }
}

private fun Pen.concentricDial(style: String, margin: Float, sparePill: Boolean) {
    val bold = set.bool("boldFont")
    val outer = 240 * (0.44f + margin)
    fun at(label: String, size: Int, color: Int, degrees: Float, radius: Float, strong: Boolean = bold) =
        center(label, digits(size.toFloat(), strong), color, polarX(cx, degrees, radius), polarY(cy, degrees, radius))
    when (style) {
        "concentric" -> {
            val r = outer - 4
            for (i in 0 until 30) {
                val value = i * 2
                // The shell skips the number and the dot after it where the minute pill goes.
                if (sparePill && (value == 14 || value == 16)) continue
                at(two(value), 8, colors.subtext, i * 12f, r)
                circle(polarX(cx, i * 12f + 6, r), polarY(cy, i * 12f + 6, r), 1.5f, colors.subtext.alpha(0.4f))
            }
            val inner = 240 * (0.38f + margin)
            ticks(12) { i, angle ->
                if (!sparePill || i != 3) upright(two(i * 5), digits(12f, bold), colors.text, angle, inner)
            }
            shortTicks(inner, colors.text, 6f, 3.5f, 2f, 1.2f, 0.28f, 0.15f)
        }
        "outer_only" -> ticks(60) { i, angle ->
            if (i % 5 == 0) at(two(i), 9, colors.text, angle, outer)
            else circle(polarX(cx, angle, outer), polarY(cy, angle, outer), 1.2f, colors.subtext.alpha(0.35f))
        }
        "inner_only" -> ticks(12) { i, angle -> upright(two(i * 5), digits(12f, bold), colors.text, angle, 240 * (0.38f + margin)) }
        "full_dense" -> {
            ticks(30) { i, angle -> at(two(i * 2), 7, colors.subtext, angle, outer) }
            ticks(12) { i, angle -> at(two(i * 5), 11, colors.text, angle, 240 * (0.35f + margin)) }
        }
        "minimal_arc" -> {
            ring(cx, cy, outer, 2f, colors.subtext.alpha(0.15f))
            // The shell sweeps this arc with the seconds; here it follows the minutes.
            arc(cx, cy, outer, -90f, this.at.minute * 6f, 3f, colors.accent, false)
            for (n in listOf(3, 6, 9, 12)) at(two(n), 10, colors.text, n * 30f, outer - 14)
        }
        "full_pixel3" -> pixelWatchDial(sparePill)
        "dots" -> ticks(12) { _, angle -> circle(polarX(cx, angle, outer), polarY(cy, angle, outer), 4f, colors.text) }
        "full" -> {
            ticks(12) { _, angle -> tick(angle, outer, 12f, 3f, colors.text, 0f) }
            ticks(60) { i, angle -> if (i % 5 != 0) tick(angle, outer, 6f, 1.5f, colors.subtext.alpha(0.4f), 0f) }
        }
        "shapes" -> ticks(12) { i, angle ->
            val main = i % 3 == 0
            circle(polarX(cx, angle, outer), polarY(cy, angle, outer), if (main) 5f else 3f, if (main) colors.accent else colors.text)
        }
    }
    if (set.bool("showMinuteDot") && style !in listOf("none", "minimal_arc", "full_pixel3")) {
        circle(polarX(cx, this.at.minuteAngle, outer - 4), polarY(cy, this.at.minuteAngle, outer - 4), 3.5f, colors.accent)
    }
}

private fun Pen.pixelWatchDial(sparePill: Boolean) {
    val outer = 110.4f
    val track = 96f
    val inner = 81.6f
    ticks(60) { i, angle ->
        if (i % 5 == 0) {
            center(two(i), digits(10f, true), colors.subtext, polarX(cx, angle, outer), polarY(cy, angle, outer))
        } else {
            tick(angle, outer + 2.16f, 4.32f, 2.2f, colors.subtext.alpha(0.50f), 0f)
        }
    }
    /** An arc with a bead at [value] and a label before it. Angles in half turns, 0 is right. */
    fun gauge(from: Float, to: Float, label: String, value: Float?) {
        arc(cx, cy, track, from * 180, (to - from) * 180, 2.8f, colors.subtext.alpha(0.45f))
        val style = plain(8f, true)
        val length = Math.toDegrees(measure(label, style) / track + 0.08).toFloat()
        curved(label, style, colors.text, cx, cy, track, from * 180 - length / 2)
        if (value == null) return
        val bead = (from + (to - from) * value.coerceIn(0f, 1f)) * 180 + 90
        circle(polarX(cx, bead, track), polarY(cy, bead, track), 4.2f, colors.accent)
    }
    fun percent(value: Int?) = "${value ?: "--"}%"
    val status = at.status
    gauge(-0.85f, -0.60f, "≈ ${status.weather?.temperature ?: "--"}°", 0.65f)
    // The shell shows its paired phone here; this is the phone, so it is the storage instead.
    gauge(-0.40f, -0.15f, "SD ${percent(status.storage)}", status.storage?.div(100f))
    gauge(0.15f, 0.40f, "BAT ${percent(status.battery)}", status.battery?.div(100f))
    gauge(0.60f, 0.85f, "RAM ${percent(status.memory)}", status.memory?.div(100f))
    // The inner ring turns so that the current minute is always on the right.
    ticks(60) { i, angle ->
        var turn = angle - at.minuteAngle
        if (turn > 180) turn -= 360
        if (turn < -180) turn += 360
        if (sparePill && kotlin.math.abs(turn) < 12.6f) return@ticks
        turned(turn + 90) {
            if (i % 5 == 0) center(two(i), digits(11f, true), colors.text, cx, cy - inner)
            else rect(cx - 0.8f, cy - inner - 2.16f, 1.6f, 4.32f, 0f, colors.subtext.alpha(0.35f))
        }
    }
}

/** Minutes after midnight as the phone writes a time. */
private fun Pen.clockTime(minutes: Int): String {
    val hour = minutes / 60 % 24
    return "${two(if (at.is24h) hour else (hour + 11) % 12 + 1)}:${two(minutes % 60)}"
}

// WearOSClockWidget
val WearOsClock = WidgetSpec(
    "clock_wearos", "Wear OS", WATCH, flow = Flow.WHOLE, needs = setOf(Need.WEATHER, Need.STATUS),
    own = listOf(
        toggle("showBezelRing", "Bezel", group = "Face"),
        toggle("showOuterNumbers", "Outer numbers", group = "Face"),
        toggle("showInnerNumbers", "Inner numbers", group = "Face"),
        toggle("showMinuteHand", "Minute hand", group = "Face"),
        toggle("enableGlassReflection", "Glass reflection", group = "Face"),
        toggle("showDistroLogo", "Android logo", group = "Complications"),
        toggle("showSunsetComplication", "Sunset", group = "Complications"),
        toggle("showDigitalTimePill", "Digital time", group = "Complications"),
        toggle("showBatteryPill", "Battery", group = "Complications"),
        toggle("showHourSubDial", "Hour dial", group = "Complications"),
        toggle("showBedtimeIcon", "Moon", group = "Complications"),
        toggle("showKdeConnect", "Network", group = "Complications"),
        toggle("showDateComplication", "Date", group = "Complications"),
    ),
    without = setOf("scheme"),
) {
    val white = Color.WHITE
    val grey = 0xFFA0A0A0.toInt()
    val black = tint(Color.BLACK)
    val w = 230.4f
    val o = 4.8f
    shadowed(shadows) { circle(cx, cy, if (set.bool("showBezelRing")) 120f else 115.2f, black) }
    val battery = set.bool("showBatteryPill")
    val bedtime = set.bool("showBedtimeIcon")
    if (set.bool("showOuterNumbers")) for (i in 0 until 30) {
        val value = i * 2
        if (battery && (value == 14 || value == 16) || bedtime && value == 30) continue
        val r = w * 0.448f
        center(two(value), digits(8f, true), grey, polarX(cx, i * 12f, r), polarY(cy, i * 12f, r))
        circle(polarX(cx, i * 12f + 6, r), polarY(cy, i * 12f + 6, r), w * 0.006f, grey.alpha(0.4f))
    }
    if (set.bool("showInnerNumbers")) {
        val r = w * 0.39f
        ticks(12) { i, angle -> if (i != 0 && i != 3) upright(two(i * 5), digits(12f, true), white, angle, r) }
        shortTicks(r, white, 7f, 4f, 2.2f, 1.4f, 0.28f, 0.16f)
    }
    if (set.bool("showDistroLogo")) icon(Sym.android, 14f, white, cx, cy - 240 * 0.96f * 0.37f)
    if (set.bool("showSunsetComplication")) sunsetDial(cx + 6, o + w * 0.17f, w * 0.18f)
    if (set.bool("showDigitalTimePill")) {
        val x = o + w * 0.20f
        val y = o + w * 0.36f
        border(x, y, w * 0.20f, w * 0.10f, w * 0.05f, 1f, colors.primaryContainer)
        rect(x + 3.5f, y + 3.5f, w * 0.20f - 7, w * 0.10f - 7, 20f, colors.primaryContainer)
        center("${at.hours}:${at.minutes}", plain((w * 0.10f - 7) * 0.65f, true), colors.onPrimaryContainer, x + w * 0.10f, y + w * 0.05f)
    }
    if (battery) {
        val pw = w * 0.14f
        val ph = w * 0.08f
        val x = o + w * 0.99f - pw
        rect(x, cy - ph / 2, pw, ph, ph / 2, Color.BLACK)
        border(x, cy - ph / 2, pw, ph, ph / 2, 1f, colors.primary)
        center(at.status.battery?.toString() ?: "--", digits(ph / 2, true), colors.primary, x + pw / 2, cy)
    }
    if (set.bool("showHourSubDial")) hourDial(o + w * 0.35f, o + w * 0.63f, w * 0.22f)
    if (bedtime) icon(Sym.bedtime, 11f, white, cx, o + w * 0.994f - 5.5f, 1)
    if (set.bool("showKdeConnect")) {
        val on = at.status.online
        val y = o + w * 0.38f + 19
        circle(cx + 38, y, 19f, colors.secondaryContainer.alpha(if (on) 1f else 0.4f))
        icon(if (on) Sym.mobile else Sym.mobile_off, 22f, colors.onSecondaryContainer.alpha(if (on) 1f else 0.55f), cx + 38, y, 1)
    }
    if (set.bool("showDateComplication")) {
        val y = o + w * 0.58f
        rect(cx + 14, y, 32f, 14f, 7f, colors.primaryContainer)
        center(at.upper("EEE").take(3), plain(8f, true), colors.onPrimaryContainer, cx + 30, y + 7)
        rect(cx + 14, y + 16, 32f, 18f, 4f, colors.primary)
        center("${at.now.dayOfMonth}", digits(13f, true), colors.onPrimary, cx + 30, y + 25)
    }
    if (set.bool("showMinuteHand")) turned(at.minuteAngle) {
        val hw = w * 0.047f
        val hh = w * 0.30f
        rect(cx - hw / 2, cy - hh, hw, hh, hw / 2, Color.BLACK.alpha(0.25f))
        border(cx - hw / 2, cy - hh, hw, hh, hw / 2, 3f, colors.primary)
    }
    circle(cx, cy, w * 0.025f, Color.BLACK)
    ring(cx, cy, w * 0.025f - 1.25f, 2.5f, grey)
    if (set.bool("enableGlassReflection")) glass(round(), 240f)
}

/** A day dial whose lit marks run from nine in the morning to sunset. [y] is its top edge. */
private fun Pen.sunsetDial(x: Float, y: Float, size: Float) {
    val sunset = at.status.weather?.sunset
    val until = (sunset ?: (18 * 60)) / 60f
    val my = y + size / 2
    for (i in 0 until 24) {
        if (i in 4..8) continue
        val lit = i >= 9 && i <= until
        val even = i % 2 == 0
        val mw = if (lit) 1.6f else if (even) 1f else 1.2f
        val mh = if (lit) 4f else if (even) 3f else 1.2f
        turned((i - 18) * 15f, x, my) {
            rect(x - mw / 2, y, mw, mh, if (even) 0f else mw / 2, if (lit) colors.primary else Color.WHITE.alpha(0.20f))
        }
    }
    center(sunset?.let(::clockTime) ?: "--:--", plain(size * 0.22f, true), Color.WHITE, x, my - 2)
    icon(Sym.sunny, 12f, Color.WHITE, x, y + size * 0.98f - 4.5f, 1)
}

private fun Pen.hourDial(x: Float, y: Float, size: Float) {
    val white = Color.WHITE
    val top = y - size / 2
    for (i in 0 until 12) {
        turned(i * 30f, x, y) { rect(x - 1, top, 2f, 5.5f, 0f, white.alpha(0.55f)) }
        turned(i * 30f + 15, x, y) { rect(x - 1, top, 2f, 2f, 0.75f, white.alpha(0.35f)) }
    }
    text("${(at.hour24 + 11) % 12 + 1}", digits(size * 0.28f, true), white, x + size * 0.35f, y, 1f, 0.5f)
    circle(x, y, 2f, white)
    turned(at.hourAngle, x, y) {
        val w = size * 0.08f
        val h = size * 0.35f
        rect(x - w / 2, y - h, w, h, w / 2, Color.BLACK)
        border(x - w / 2, y - h, w, h, w / 2, 1.5f, white)
    }
}

private val SIDES = arrayOf("weather" to "Weather", "battery" to "Battery", "memory_usage" to "Memory", "storage" to "Storage", "none" to "None")

// WearOSArcClock
val WearOsArcClock = WidgetSpec(
    "wearos_arc_clock", "Wear OS arc", WATCH, flow = Flow.WHOLE, needs = setOf(Need.WEATHER, Need.STATUS),
    own = listOf(
        toggle("enableBackgroundPattern", "Dotted background", group = "Face"),
        toggle("blackBackground", "Black background", false, "Face"),
        toggle("enableGlassReflection", "Glass reflection", group = "Face"),
        choice("leftComplication", "Left", "weather", *SIDES, group = "Complications"),
        choice("rightComplication", "Right", "battery", *SIDES, group = "Complications"),
        choice(
            "bottomComplication", "Bottom", "calendar", "calendar" to "Calendar", "alarm" to "Next alarm",
            "none" to "None", group = "Complications",
        ),
    ),
) {
    val dark = set.bool("blackBackground")
    val textColor = if (dark) Color.WHITE else colors.text
    val track = if (dark) 0xFF242424.toInt() else colors.inner
    shadowed(shadows) { circle(cx, cy, 120f, tint(if (dark) Color.BLACK else colors.card)) }
    if (set.bool("enableBackgroundPattern")) {
        for (i in 0 until 22) for (j in 0 until 22) {
            val x = 5.5f + i * 11
            val y = 5.5f + j * 11
            val distance = hypot(x - cx, y - cy)
            if (distance < 118.5f) circle(x, y, 1.1f, textColor.alpha((1 - distance / 118.5f).pow(1.4f) * 0.45f))
        }
    }
    gauge(set.choice("leftComplication"), cx - 60, cy + 48, textColor, track)
    gauge(set.choice("rightComplication"), cx + 64.8f, cy - 4.8f, textColor, track)

    val (title, time) = when (set.choice("bottomComplication")) {
        "calendar" -> at.status.event
        "alarm" -> at.status.alarm
        else -> "" to ""
    }
    if (title.isNotEmpty()) {
        val label = elide(title, plain(10f, true), 130f)
        if (time.isEmpty()) {
            curved(label, plain(10f, true), textColor, cx, cy, 106.08f, 68.4f, true)
        } else {
            val prefix = if (set.choice("bottomComplication") == "calendar") "[${at.now.dayOfMonth}] " else ""
            curved(prefix + time, plain(8f, true), colors.accent, cx, cy, 97.2f, 68.4f, true)
            curved(label, plain(10f, true), textColor, cx, cy, 109.92f, 68.4f, true)
        }
    }

    // The fan of days and minutes, with a U around the current ones.
    val middle = -16f
    val step = 27f
    val dateR = 94.8f
    val minuteR = 64.8f
    turned(middle) {
        val r = 16.32f
        val top = cy - dateR - 7.2f
        val bottom = cy - minuteR + 14.16f - r
        val hook = android.graphics.Path().apply {
            moveTo(cx - r, top)
            lineTo(cx - r, bottom)
            arcTo(cx - r, bottom - r, cx + r, bottom + r, 180f, -180f, false)
            lineTo(cx + r, top)
        }
        stroke(hook, 2.4f, colors.accent)
        circle(cx, cy - (dateR + minuteR) / 2, 1.8f, textColor.alpha(0.45f))
    }
    fun fan(label: String, size: Int, color: Int, i: Int, radius: Float, room: Float) = turned(middle + i * step) {
        val style = digits(size.toFloat(), true)
        val squeeze = min(1f, room / max(1f, measure(label, style)))
        canvas.withScale(squeeze, 1f, cx, cy) { center(label, style, color, cx, cy - radius) }
    }
    for (i in -2..2) {
        val angle = middle + i * step
        if (i != 0) tick(angle, dateR - 7.2f, dateR - 7.2f - minuteR - 9.6f, 1.4f, textColor.alpha(0.32f), 0f)
        tick(angle, dateR + 13.44f, 4.8f, 1.4f, textColor.alpha(0.32f), 0f)
        val room = if (i == 0) 26.16f else 18.72f
        if (i in -1..1) {
            val day = at.now.plusDays(i.toLong()).dayOfMonth
            fan("$day", if (i == 0) 13 else 11, if (i == 0) textColor else textColor.alpha(0.50f), i, dateR, room)
        }
        val near = i == -1 || i == 1
        fan(
            two((at.minute + i + 60) % 60), if (i == 0) 21 else if (near) 15 else 12,
            if (i == 0) textColor else textColor.alpha(if (near) 0.60f else 0.30f), i, minuteR, room,
        )
    }
    center("${if (at.is24h) at.hour24 else (at.hour24 + 11) % 12 + 1}", digits(53f, true), textColor, cx, cy + 16.8f)
    if (set.bool("enableGlassReflection")) glass(round(), 240f)
}

/** A value and an icon under a thick arc. */
private fun Pen.gauge(kind: String, x: Float, y: Float, color: Int, track: Int) {
    if (kind == "none") return
    val status = at.status
    val weather = kind == "weather"
    val (label, share) = when (kind) {
        "weather" -> "${status.weather?.temperature ?: "--"}°" to 0.75f
        "battery" -> (status.battery?.toString() ?: "--") to (status.battery ?: 0) / 100f
        "storage" -> "${status.storage ?: "--"}%" to (status.storage ?: 0) / 100f
        else -> "${status.memory ?: "--"}%" to (status.memory ?: 0) / 100f
    }
    val span = Math.toDegrees(PI * 1.35).toFloat()
    val start = -90 - span / 2
    arc(x, y, 21.12f, start, span, 6.24f, track)
    if (share > 0) arc(x, y, 21.12f, start, span * share.coerceAtMost(1f), 6.24f, colors.accent)
    val style = if (label.all { it.isDigit() }) digits(13f, true) else plain(13f, true)
    val iconHeight = if (weather) 13f else 15.6f
    val top = y - (style.height + 1 + iconHeight) / 2
    text(label, style, color, x, top, 0.5f)
    val middle = top + style.height + 1 + iconHeight / 2
    when (kind) {
        "weather" -> weatherIcon(status.weather?.icon ?: "clear_day", x - 6.5f, middle - 6.5f, 13f)
        "battery" -> icon(if (status.charging) Sym.battery_charging_full else Sym.battery_full, 13f, color, x, middle)
        "storage" -> icon(Sym.storage, 13f, color, x, middle)
        else -> icon(Sym.memory, 13f, color, x, middle)
    }
}
