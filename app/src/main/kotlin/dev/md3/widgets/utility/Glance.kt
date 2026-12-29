package dev.md3.widgets.utility

import android.graphics.Color
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle

/* A port of the shell's At a Glance (ii-p3drovfx, GPL-3.0). */

// AtAGlancePage
private class Page(val title: String, val symbol: Char?, val subtitle: String)

/** What there is to say right now, the date always first. */
private fun Pen.pages(): List<Page> = buildList {
    val weather = at.status.weather
    add(Page(at.date("EEEE, d MMMM"), weather?.sky?.symbol, weather?.let { "${it.temperature}${it.unit} · ${it.sky.label}" }.orEmpty()))
    val today = at.now.toLocalDate()
    if (set.bool("showEvents")) at.status[Need.AGENDA]?.firstOrNull { it.over > at.now && it.start.toLocalDate() <= today.plusDays(1) }?.let { event ->
        val day = if (event.start.toLocalDate() > today) "Tomorrow" else "Today"
        add(Page(event.title, Sym.event, if (event.allDay) day else (if (day == "Today") "" else "$day, ") + at.clock(event.start.hour * 60 + event.start.minute) + " - " + at.clock(event.end.hour * 60 + event.end.minute)))
    }
    if (set.bool("showTasks")) at.status[Need.TASKS]?.open?.firstOrNull { it.due != null && it.due <= today }?.let { add(Page(it.text, Sym.task_alt, if (it.due == today) "Due today" else "Overdue")) }
    val alarm = at.status.alarm
    if (set.bool("showAlarm") && alarm.second.isNotEmpty()) add(Page(alarm.second, Sym.alarm, "Next alarm"))
    val battery = at.status.battery
    if (set.bool("showBattery") && battery != null && (at.status.charging || battery <= 20)) {
        add(Page("$battery%", if (at.status.charging) Sym.battery_charging_full else Sym.battery_alert, if (at.status.charging) "Charging" else "Battery low"))
    }
}

private fun Pen.pad() = if (set.bool("extraPadding")) 16f else 6f

// AtAGlanceWidget
val AtAGlance = WidgetSpec(
    "at_a_glance", "At a Glance", width = 372f, height = 96f,
    own = listOf(
        choice("widthCells", "Width", "3", "2" to "Small", "3" to "Medium", "4" to "Large"),
        choice("layout", "Pages", "horizontal", "horizontal" to "One at a time", "vertical" to "All"),
        toggle("materialYouStyle", "Card background", false), toggle("extraPadding", "More padding", false),
        choice("tintColour", "Text colour", "automatic", "automatic" to "Automatic", "white" to "White", "black" to "Black") { !it.bool("materialYouStyle") },
        toggle("showEvents", "Next event"), toggle("showTasks", "Tasks that are due"), toggle("showAlarm", "Next alarm"), toggle("showBattery", "Battery"),
        hidden("page"),
    ),
    needs = setOf(Need.STATUS, Need.WEATHER, Need.AGENDA, Need.TASKS), opens = Opens.CALENDAR,
    extent = {
        val rows = if (set.choice("layout") == "vertical") pages().size else 1
        Extent(set.choice("widthCells").toInt() * 120f + 2 * pad(), rows * 72f + (rows - 1) * 2 + (if (rows == 1) 12 else 0) + 2 * pad())
    },
    without = WidgetSpec.BACKGROUND,
) {
    val framed = set.bool("materialYouStyle")
    if (framed) card()
    val title = if (framed) colors.text else when (set.choice("tintColour")) { "white" -> Color.WHITE; "black" -> Color.BLACK; else -> colors.text }
    val sub = if (framed) colors.subtext else title.alpha(0.9f)
    val accent = if (framed) colors.accent else title
    val all = pages()
    val pad = pad()
    fun page(page: Page, y: Float) {
        val big = plain(23f)
        val small = plain(15f)
        val tall = big.height + if (page.subtitle.isEmpty()) 0f else 2 + small.height
        val top = y + 36 - tall / 2
        val style = fit(page.title, big, width - 2 * pad, 100f, 17f)
        text(elide(page.title, style, width - 2 * pad), style, title, pad, top + big.height / 2, 0f, 0.5f)
        if (page.subtitle.isEmpty()) return
        val middle = top + big.height + 2 + small.height / 2
        if (page.symbol != null) icon(page.symbol, 18f, accent, pad + 9, middle, 1)
        text(elide(page.subtitle, small, width - 2 * pad - 24), small, sub, pad + if (page.symbol != null) 24 else 0, middle, 0f, 0.5f)
    }
    shadowed(shadows) {
        if (set.choice("layout") == "vertical") all.forEachIndexed { i, one -> page(one, pad + i * 74) } else {
            val index = (set.text("page").toIntOrNull() ?: 0) % all.size
            page(all[index], pad)
            if (all.size > 1) {
                var x = pad
                all.indices.forEach { i ->
                    val w = if (i == index) 16f else 6f
                    rect(x, pad + 75, w, 6f, 3f, title.alpha(if (i == index) 1f else 0.45f))
                    x += w + 6
                }
                // The dots are too small to hit: the right part of the widget turns the page.
                zone(width - 96, 0f, 96f, height, Action(Action.SET, "page=${(index + 1) % all.size}"), "Next page")
            }
        }
    }
}
