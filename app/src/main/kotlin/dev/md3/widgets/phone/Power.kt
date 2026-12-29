package dev.md3.widgets.phone

import android.graphics.Path
import dev.md3.widgets.engine.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/* More about batteries, and the data the phone used. */

private fun power(id: String, name: String, own: List<Setting> = emptyList(), flow: Flow = Flow.SPREAD, draw: Pen.(Battery) -> Unit) = WidgetSpec(
    id, name, own = own, needs = setOf(Need.BATTERY), requires = Need.BATTERY, pace = Pace.NEWS, opens = Opens.BATTERY, flow = flow,
) { draw(at.status[Need.BATTERY] ?: Need.BATTERY.sample(at.now)) }

private fun Pen.low(battery: Battery) = battery.level <= 15 && !battery.charging

private fun left(battery: Battery) = battery.minutes?.let { (if (it >= 60) "${it / 60} h " else "") + "${it % 60} min" + if (battery.charging) " to full" else " left" }

/** A wavy ring around the percentage. */
val RingBattery = power("battery_ring", "Battery ring", own = listOf(toggle("wavy", "Wavy ring")), flow = Flow.CENTRE) { battery ->
    card()
    progressRing(cx, cy, 208f, battery.level / 100f, 18f, 14, set.bool("wavy"), if (low(battery)) colors.warning else colors.accent, colors.pillBg)
    icon(if (battery.charging) Sym.bolt else Sym.battery_full, 34f, colors.accent, cx, cy - 46, 1)
    center("${battery.level}%", Type(56f, 760, 90, 100), colors.text, cx, cy + 4)
    left(battery)?.let { center(it, fit(it, Type(15f, 550, 95, 100), 130f, 1000f, 11f), colors.subtext, cx, cy + 46) }
}

/** A dot for each percent. */
val DotsBattery = power("battery_dots", "Battery dots") { battery ->
    card()
    val across = 19.6f
    val step = 14.6f
    for (i in 0 until 100) {
        // They fill up from the bottom, row by row.
        val x = 22 + across * (i % 10 + 0.5f)
        val y = 72 + step * (9 - i / 10 + 0.5f)
        circle(x, y, 5.2f, if (i >= battery.level) colors.pillBg else if (low(battery)) colors.warning else colors.accent)
    }
    val end = 22 + text("${battery.level}", Type(46f, 780, 90, 100), colors.text, 22f, 10f)
    text("%", Type(24f, 600, 100, 100), colors.subtext, end + 4, 58f, 0f, 1f)
    icon(if (battery.charging) Sym.bolt else Sym.battery_full, 30f, if (battery.charging) colors.accent else colors.subtext, 206f, 38f, 1)
}

/** A shape that is as full as the battery. */
val LiquidBattery = power(
    "battery_liquid", "Battery in a shape", flow = Flow.WHOLE,
    own = listOf(
        choice(
            "plate", "Shape", "Cookie9Sided", "Cookie9Sided" to "9-sided cookie", "Cookie4Sided" to "4-sided cookie", "Clover4Leaf" to "4-leaf clover",
            "Flower" to "Flower", "Pentagon" to "Pentagon", "Circle" to "Circle",
        ),
    ),
) { battery ->
    val outline = placed(Shapes.unit(set.choice("plate")), 0f, 0f, 240f)
    fun figures(color: Int) {
        center("${battery.level}%", Type(64f, 800, 90, 100), color, cx, cy)
        if (battery.charging) icon(Sym.bolt, 36f, color, cx, cy - 58, 1)
    }
    masked(outline) {
        path(outline, tint(colors.card))
        figures(colors.text)
        val top = 240 * (1 - battery.level / 100f)
        val water = Path().apply {
            moveTo(0f, 240f)
            for (i in 0..60) lineTo(4f * i, top + if (battery.level in 1..99) 5 * sin(i / 60f * 4 * PI).toFloat() else 0f)
            lineTo(240f, 240f)
            close()
        }
        // The figures change colour where the water reaches them.
        clipped(water) {
            path(outline, if (low(battery)) colors.warning else colors.accent)
            figures(colors.onAccent)
        }
    }
}

/** A connected watch. */
val WatchBattery = WidgetSpec(
    "watch_battery", "Watch", needs = setOf(Need.BLUETOOTH), requires = Need.BLUETOOTH, pace = Pace.NEWS, opens = Opens.BLUETOOTH, flow = Flow.CENTRE,
) {
    card()
    val watch = (at.status[Need.BLUETOOTH] ?: Need.BLUETOOTH.sample(at.now)).firstOrNull { it.symbol == Sym.watch }
    rect(cx - 36, 6f, 72f, 60f, 16f, colors.pillFill)
    rect(cx - 36, 150f, 72f, 60f, 16f, colors.pillFill)
    circle(cx, 108f, 80f, colors.card)
    circle(cx, 108f, 74f, colors.pillBg)
    val level = watch?.battery
    if (level != null) progressRing(cx, 108f, 140f, level / 100f, 11f, 12, true, colors.accent, colors.card)
    if (watch == null) icon(Sym.watch_off, 52f, colors.subtext, cx, 108f) else center(level?.let { "$it%" } ?: "–", Type(40f, 760, 90, 100), colors.text, cx, 108f)
    val name = watch?.name ?: "No watch connected"
    val style = fit(name, Type(17f, 600, 100, 100), 210f, 1000f, 12f)
    text(elide(name, style, 210f), style, colors.text, cx, 232f, 0.5f, 1f)
}

private fun amount(bytes: Long): Pair<String, String> {
    val mega = bytes / 1e6
    return if (mega < 1000) "${mega.roundToInt()}" to "MB" else (if (mega < 100_000) "%.1f" else "%.0f").format(Locale.ROOT, mega / 1000).removeSuffix(".0") to "GB"
}

/** Mobile data and Wi-Fi this month and today. */
val DataUsage = WidgetSpec(
    "data_usage", "Data use", width = 492f, needs = setOf(Need.DATA), requires = Need.DATA, pace = Pace.NEWS, opens = Opens.DATA,
    own = listOf(range("plan", "Mobile data in your plan, 0 for no limit", 0, 0, 200, 1, " GB")),
) {
    val use = at.status[Need.DATA] ?: Need.DATA.sample(at.now)
    card(Rounding.VERY_LARGE)
    val plan = set.int("plan")
    fun pane(x: Float, symbol: Char, label: String, month: Long, today: Long, fill: Int, content: Int, share: Float?) {
        rect(x, 14f, 228f, 212f, Rounding.LARGE, fill)
        icon(symbol, 24f, content, x + 32, 42f, 1)
        text(label, Type(18f, 650, 100, 100), content, x + 52, 42f, 0f, 0.5f)
        val (number, unit) = amount(month)
        val end = x + 20 + text(number, fit(number, Type(68f, 780, 85, 100), 140f, 1000f, 30f), content, x + 20, 146f, 0f, 1f)
        text(unit, Type(20f, 600, 100, 100), content, end + 6, 133f, 0f, 1f, 0.8f)
        text(if (share == null) "this month" else "of $plan GB this month", Type(15f, 500, 100, 100), content, x + 21, 150f, alpha = 0.8f)
        if (share != null) wavyBar(x + 20, 180f, 188f, share, content, content.alpha(0.25f), 6f, 6f)
        val (now, small) = amount(today)
        text("$now $small today", Type(16f, 650, 100, 100), content, x + 21, 214f, 0f, 1f)
    }
    pane(14f, Sym.signal_cellular_alt, "Mobile", use.mobileMonth, use.mobileToday, colors.accent, colors.onAccent, if (plan > 0) use.mobileMonth / (plan * 1e9f) else null)
    pane(250f, Sym.wifi, "Wi-Fi", use.wifiMonth, use.wifiToday, colors.pillBg, colors.onPillBg, null)
}
