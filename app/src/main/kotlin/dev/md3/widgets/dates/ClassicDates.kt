package dev.md3.widgets.dates

import android.graphics.Path
import androidx.compose.ui.graphics.toArgb
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import java.time.Duration
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private val RIM = listOf(toggle("innerShadow", "Inner shadow"))

private fun cardPath(w: Float, h: Float, r: Float) = Path().apply { addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW) }

// DateWidget
val TileDate = date("date_default", "Tile", own = RIM) { d ->
    card(Rounding.WINDOW)
    rect(10f, 10f, 220f, 70f, Rounding.NORMAL, tint(colors.inner))
    center(d.text("MMM").take(3).uppercase(at.locale), plain(42f, bold = true), colors.subtext, cx, 45f)
    center("${d.today.dayOfMonth}", Type(98f, 800, 100, 100, bold = true), colors.text, cx, 155f)
    rim(Rounding.WINDOW)
}

// CalendarMinimalWidget
val MinimalDate = date("calendar_minimal", "Minimal", own = RIM) { d ->
    card(Rounding.WINDOW)
    text(d.text("EEEE"), plain(22f), colors.text, cx, 20f, 0.5f)
    center("${d.today.dayOfMonth}", Type(96f, 900, bold = true), colors.accent, cx, cy)
    text(d.text("LLLL"), plain(22f), colors.text, cx, 220f, 0.5f, 1f)
    rim(Rounding.WINDOW)
}

// CalendarGrid2x1Widget
val MonthGridDate = date("calendar_grid", "Month grid", 492f, own = RIM) { d ->
    card(Rounding.WINDOW)
    val month = plain(18f)
    val weekday = plain(22f, bold = true)
    text(d.text("LLLL"), month, colors.text, 20f, 20f)
    text(d.text("EEEE"), weekday, colors.text, 20f, 20 + month.height)
    text(d.text("dd"), Type(84f, 900, bold = true), colors.text, 20f, (20 + month.height + weekday.height + 220) / 2, 0f, 0.5f)
    val rows = d.month.size / 7
    val tall = 176f / rows
    d.month.forEachIndexed { i, day ->
        val x = 206 + 38 * (i % 7 + 0.5f)
        if (i < 7) center(d.text(day, "EEEEE"), plain(13f, bold = true), colors.text, x, 32f)
        if (day.month != d.today.month) return@forEachIndexed
        val y = 44 + tall * (i / 7 + 0.5f)
        val today = day == d.today
        if (today) circle(x, y, minOf(38f, tall) * 0.425f, colors.highlight)
        center("${day.dayOfMonth}", digits(13f, bold = today), if (today) colors.onHighlight else colors.text, x, y)
    }
    rim(Rounding.WINDOW)
}

// CalendarAgendaWidget
val AgendaDate = events("calendar_agenda", "Today", own = RIM, must = true) { d ->
    card(Rounding.WINDOW)
    val title = plain(18f, bold = true)
    text(d.text("LLL yyyy"), title, colors.text, 16f, 16f)
    val strip = 18 + title.height
    val cell = 208 / 7f
    d.week.forEachIndexed { i, day ->
        val x = 16 + cell * (i + 0.5f)
        center(d.text(day, "EEEEE"), plain(12f), colors.subtext, x, strip + 9)
        val today = day == d.today
        if (today) {
            shadowed(true, 4f, 2f, 0.18f) { circle(x, strip + 35, 13f, colors.highlight) }
        } else if (d.on(day).isNotEmpty()) {
            circle(x, strip + 49.5f, 1.5f, colors.subtext)
        }
        val y = strip + if (today) 35 else 33
        center("${day.dayOfMonth}", digits(13f, bold = today), if (today) colors.onHighlight else colors.text, x, y)
    }
    val top = strip + 60
    val events = d.on(d.today)
    masked(cardPath(width, height, Rounding.WINDOW)) {
        rect(0f, top, 240f, 240 - top, Rounding.WINDOW, colors.inner)
        val name = plain(13f)
        val time = plain(11f)
        var y = top + 12
        for (event in events) {
            if (y > 240) break
            text(elide(event.title, name, 208f), name, colors.text, 16f, y)
            text(d.span(event), time, colors.subtext, 16f, y + name.height + 2)
            y += name.height + time.height + 2
            if (event !== events.last()) rect(16f, y + 8, 208f, 1f, 0f, colors.subtext.fade(0.15f))
            y += 19
        }
        fadeOut(0f, 208f, 240f, 32f, colors.inner)
    }
    if (events.isEmpty()) {
        val style = plain(12f)
        val y = (top + 240) / 2 - (26.4f + 4 + style.height) / 2
        icon(Sym.event_available, 22f, colors.subtext, cx, y + 13.2f)
        text("No events today", style, colors.subtext, cx, y + 30.4f, 0.5f)
    }
    rim(Rounding.WINDOW)
}

// CalendarNextEventWidget
val NextEventDate = events("calendar_next_event", "Next event", 492f, own = RIM, must = true, pace = Pace.MINUTE) { d ->
    card(Rounding.WINDOW)
    val ahead = d.agenda.orEmpty().filter { it.over > at.now }
    val focus = ahead.firstOrNull()?.start?.toLocalDate()?.takeIf { it > d.today } ?: d.today
    val events = ahead.filter { it.isOn(focus) }
    val offset = ChronoUnit.DAYS.between(d.today, focus)
    val label = if (offset == 1L) "Tomorrow" else d.text(focus, if (offset > 6) "EEE LLL" else "EEE")
    val small = plain(22f)
    text(elide(label, small, 110f), small, colors.subtext, 20f, 20f)
    val number = Type(84f, 800, bold = true)
    text(d.text(focus, "dd"), number, colors.text, 20f, 20 + small.height)
    events.firstOrNull()?.let { event ->
        val minutes = Duration.between(at.now, event.start).toMinutes()
        val until = when {
            event.start <= at.now -> "Now"
            minutes < 60 -> "in ${minutes}m"
            minutes >= 24 * 60 -> "in ${(minutes / 1440f).roundToInt()}d"
            minutes % 60 == 0L -> "in ${minutes / 60}h"
            else -> "in ${minutes / 60}h ${minutes % 60}m"
        }
        val y = (20 + small.height + number.height + 220) / 2
        icon(Sym.north_east, 18f, colors.primary, 29f, y)
        text(until, plain(15f), colors.subtext, 44f, y, 0f, 0.5f)
    }
    masked(cardPath(width, height, Rounding.WINDOW)) {
        val name = plain(15f, bold = true)
        val time = plain(13f)
        val tall = name.height + 4 + time.height + 24
        events.take(4).forEachIndexed { i, event ->
            val y = 20 + i * (tall + 8)
            val first = i == 0
            rect(142f, y, 334f, tall, Rounding.NORMAL, if (first) colors.accent else tint(colors.inner))
            text(elide(event.title, name, 302f), name, if (first) colors.onAccent else colors.text, 158f, y + 12)
            val faint = if (first) colors.onAccent.fade(0.75f) else colors.subtext
            text(d.span(event, " – "), time, faint, 158f, y + 16 + name.height)
        }
        if (events.isEmpty()) rect(142f, 20f, 334f, 220f, Rounding.NORMAL, tint(colors.inner))
        else if (!set.bool("tint")) fadeOut(142f, 204f, 334f, 36f, colors.card)
    }
    if (events.isEmpty()) {
        icon(Sym.event_available, 26f, colors.subtext, 309f, 118f)
        center("No upcoming events", plain(13f), colors.subtext, 309f, 145f)
    }
    rim(Rounding.WINDOW)
    circle(457f, 205f, 23f, colors.m3.tertiaryContainer.toArgb())
    icon(Sym.add, 24f, colors.m3.onTertiaryContainer.toArgb(), 457f, 205f)
    zone(434f, 182f, 46f, 46f, Action(Action.NEW_EVENT), "New event")
}

// CalendarPillWidget
val PillDate = date("calendar_pill", "Pill", 240f, 120f, own = RIM) { d ->
    card(60f)
    val weekday = d.text("EEEE")
    text(weekday, fit(weekday, plain(22f), 98f, 100f, 12f), colors.text, 20f, 60f, 0f, 0.5f)
    circle(176f, 60f, 52f, colors.accent)
    center("${d.today.dayOfMonth}", Type(28f, 800, bold = true), colors.onAccent, 176f, 60f)
    rim(60f)
}

// CalendarUpcoming3DaysWidget
val ThreeDaysDate = events("calendar_upcoming_3days", "Three days", own = RIM, must = true) { d ->
    card(Rounding.WINDOW)
    val head = plain(18f, bold = true)
    val name = plain(16f)
    val time = plain(13f, bold = true)
    masked(cardPath(width, height, Rounding.WINDOW)) {
        var y = 16f
        for (i in 0L..2L) {
            val day = d.today.plusDays(i)
            val tall = if (i == 0L) 28f else head.height
            text(d.text(day, "EEE, LLL d"), head, colors.text, 16f, y + tall / 2, 0f, 0.5f)
            if (i == 0L) {
                rect(184f, y, 40f, 28f, 14f, colors.inner)
                center("+", plain(20f, bold = true), colors.text, 204f, y + 14)
            }
            y += tall + 6
            val events = d.on(day)
            for (event in events) {
                val box = name.height + 2 + time.height + 20
                rect(16f, y, 208f, box, Rounding.NORMAL, colors.inner)
                text(elide(event.title, name, 180f), name, colors.onSurface, 30f, y + 10)
                text(d.span(event), time, colors.m3.onSurfaceVariant.toArgb().fade(0.75f), 30f, y + 12 + name.height)
                y += box + 6
            }
            if (events.isEmpty()) {
                rect(16f, y, 208f, 46f, Rounding.NORMAL, colors.m3.surfaceContainerLow.toArgb())
                center("No events", plain(13f), colors.m3.onSurfaceVariant.toArgb().fade(0.75f), cx, y + 23)
                y += 52
            }
            y += 6
            if (y > 240) break
        }
    }
    rim(Rounding.WINDOW)
    zone(184f, 16f, 40f, 28f, Action(Action.NEW_EVENT), "New event")
}
