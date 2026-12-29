package dev.md3.widgets.people

import android.graphics.Path
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Event
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Occasion
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Person
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.plain
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil

/*
 * Ports of the shell's people and special date widgets (ii-p3drovfx, GPL-3.0), in its design units.
 * The original's name is given above each one.
 */

private fun <T : Any> about(
    id: String, name: String, need: Need<T>, width: Float = 240f, height: Float = 240f, opens: Opens = Opens.CONTACTS, draw: Pen.(T) -> Unit,
) = WidgetSpec(id, name, width = width, height = height, needs = setOf(need), requires = need, pace = Pace.DAY, opens = opens) {
    draw(at.status[need] ?: need.sample(at.now))
}

private val TITLE = Type(19f, 550, 100, 100)

private fun Pen.today(): LocalDate = at.now.toLocalDate()

private fun Pen.text(day: LocalDate, pattern: String) = day.format(DateTimeFormatter.ofPattern(pattern, at.locale))

// PersonAvatar
private fun Pen.face(person: Person, x: Float, y: Float, size: Float) {
    if (person.photo != null) {
        clipped(Path().apply { addCircle(x + size / 2, y + size / 2, size / 2, Path.Direction.CW) }) { image(person.photo, x, y, size, size) }
        return
    }
    val tone = abs(person.name.fold(0) { hash, letter -> hash * 31 + letter.code } % 4)
    circle(x + size / 2, y + size / 2, size / 2, listOf(colors.accent, colors.pillFill, colors.highlight, colors.inner)[tone])
    val initials = person.name.split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }
    center(
        initials, Type(size * 0.4f, 700, 100, 100),
        listOf(colors.onAccent, colors.onPillFill, colors.onHighlight, colors.text)[tone], x + size / 2, y + size / 2,
    )
}

// NextBirthdayWidget
val NextBirthday = about("people_birthday", "Next birthday", Need.PEOPLE) { people ->
    card()
    val next = people.birthdays.firstOrNull()
    val days = next?.days(today())
    if (next == null) {
        circle(64f, 64f, 46f, colors.pillBg)
        icon(Sym.cake, 40f, colors.subtext, 64f, 64f)
    } else {
        face(next.person ?: Person(next.title, null, ""), 18f, 18f, 92f)
        if (days == 0) {
            shape("Sunny", 88f, 10f, 30f, colors.accent)
            shape("Clover4Leaf", 10f, 84f, 22f, colors.pillFill)
            shape("Pill", 96f, 92f, 18f, colors.highlight)
            center("Today", fit("Today", Type(30f, 800, 90, 100), 98f, 100f, 12f), colors.accent, 173f, 64f)
        } else {
            val big = Type(64f, 820, 45, 100)
            val small = Type(14f, 500, 110, 100, slnt = -10)
            val top = 64 - (big.height - 8 + small.height) / 2
            text("$days", big, colors.text, 124f, top)
            text(if (days == 1) "day" else "days", small, colors.subtext, 124f, top + big.height - 8)
        }
    }
    val name = Type(22f, 550, 100, 100)
    val detail = Type(15f, 550, 100, 100)
    val age = next?.age(today())
    val words = if (next == null) listOf("Add birthdays to your", "phone's contacts") else listOf((age?.let { "Turns $it · " } ?: "") + text(next.next(today()), "d MMMM"))
    val top = 222 - words.size * detail.height
    words.forEachIndexed { i, line -> text(elide(line, detail, 204f), detail, colors.subtext, 18f, top + i * detail.height) }
    text(elide(next?.title ?: "No birthdays", name, 204f), name, colors.text, 18f, top, 0f, 1f)
}

// BirthdayTimelineWidget
val Birthdays = about("people_birthdays", "Birthdays", Need.PEOPLE, 492f) { people ->
    card()
    val all = people.birthdays.take(5)
    val span = maxOf(14, all.maxOfOrNull { it.days(today()) } ?: 0)
    text("Birthdays", TITLE, colors.text, 18f, 14f)
    text("next $span days", Type(12f, 500, 100, 100, slnt = -10), colors.subtext, 474f, 18f, 1f)
    if (all.isEmpty()) {
        center("Add birthdays to your phone's contacts", plain(16f), colors.subtext, cx, cy)
        return@about
    }
    val lane = 396f
    val line = 50 + (240 - 50 - 18) / 2f
    rect(24f, line - 2, lane + 50, 4f, 2f, colors.pillBg)
    circle(28f, line, 8f, colors.accent)
    // Close birthdays would lie on top of each other; each keeps clear of the last on its side.
    val free = floatArrayOf(0f, 0f)
    all.forEachIndexed { i, one ->
        val side = i % 2
        val x = maxOf(24 + lane * one.days(today()) / span, free[side]).coerceAtMost(24 + lane)
        val name = one.title.substringBefore(' ')
        val day = if (one.days(today()) == 0) "Today" else text(one.next(today()), "d MMM")
        val bold = Type(13f, 700, 90, 100)
        val small = Type(11f, 500, 100, 100)
        val wide = maxOf(measure(name, bold), measure(day, small))
        val above = side == 0
        rect(x + 24.5f, if (above) line - 14 else line, 3f, 14f, 0f, colors.pillBg)
        val top = if (above) line - 66 else line + 14
        face(one.person ?: Person(one.title, null, ""), x, top, 52f)
        val left = x + 58 + wide > 486
        val at0 = if (left) x - 6 - wide else x + 58
        val y = top + 26 - (bold.height + small.height - 2) / 2
        text(name, bold, colors.text, at0, y)
        text(day, small, if (day == "Today") colors.accent else colors.subtext, at0, y + bold.height - 2)
        free[side] = x + 66 + wide
    }
}

// HolidayWidget
val Holiday = about("people_holiday", "Next holiday", Need.HOLIDAY, opens = Opens.CALENDAR) { event: Event ->
    card()
    val day = event.start.toLocalDate()
    val days = ChronoUnit.DAYS.between(today(), day).toInt()
    rect(18f, 18f, 110f, 124f, Rounding.NORMAL, colors.pillBg)
    corners(18f, 18f, 110f, 34f, Rounding.NORMAL, Rounding.NORMAL, 0f, 0f, colors.accent)
    center(text(day, "MMM").replace(".", "").uppercase(at.locale), Type(15f, 800, 125, 0, spacing = 2f), colors.onAccent, 73f, 35f)
    listOf(0.28f, 0.72f).forEach { circle(18 + 110 * it, 28f, 4f, colors.card) }
    text("${day.dayOfMonth}", Type(72f, 640, 75, 100), colors.text, 73f, 46f, 0.5f)
    if (days == 0) center("Today", Type(28f, 300, 110, 100), colors.accent, 185f, 80f) else {
        val big = Type(48f, 300, 110, 100)
        val small = Type(12f, 500, 100, 100, slnt = -10)
        val top = 80 - (big.height - 6 + small.height) / 2
        text("$days", fit("$days", big, 86f, 100f, 20f), colors.text, 142f, top)
        text(if (days == 1) "day to go" else "days to go", small, colors.subtext, 142f, top + big.height - 6)
    }
    val name = Type(19f, 760, 85, 100)
    val lines = wrap(event.title, name, 204f, 2)
    val step = name.height * 0.9f
    lines.forEachIndexed { i, line -> text(line, name, colors.text, 18f, 222 - (lines.size - i) * step - (name.height - step)) }
}

// CountdownsWidget
val Countdowns = about("people_countdowns", "Countdowns", Need.OCCASIONS, 492f, opens = Opens.DATES) { all: List<Occasion> ->
    card()
    val hero = all.firstOrNull()
    val title = Type(17f, 550, 100, 100, slnt = -10)
    if (hero == null) {
        badge("Cookie7Sided", 18f, 24f, 96f, colors.pillBg, Sym.event_upcoming, 40f, colors.subtext, 0)
        text("Tap to add dates", title, colors.accent, 18f, 132f)
        return@about
    }
    val days = hero.days(today())
    val figure = if (days == 0) "Today" else "$days"
    val big = fit(figure, Type(96f, 900, 151, 100), 246f, 1000f, 40f)
    text(figure, big, colors.text, 15f, 4f)
    text(elide(if (days == 0) hero.title else "${if (days == 1) "day" else "days"} until ${hero.title}", title, 246f), title, colors.accent, 18f, 4 + big.height - 12)
    val weeks = minOf(52, ceil(days / 7f).toInt())
    val rows = (weeks + 14) / 15
    repeat(weeks) { i -> circle(24f + i % 15 * 17, 222 - 6 - (rows - 1 - i / 15) * 17f, 6f, if (i == 0) colors.accent else colors.pillBg) }
    all.drop(1).take(3).forEachIndexed { i, one ->
        val y = 18f + i * 68
        rect(278f, y, 196f, 60f, Rounding.NORMAL, colors.pillBg)
        val wide = text("${one.days(today())}", Type(30f, 760, 50, 100), colors.text, 290f, y + 30, 0f, 0.5f)
        val name = Type(13f, 650, 100, 100)
        val date = plain(11f)
        val top = y + 30 - (name.height + date.height - 2) / 2
        text(elide(one.title, name, 164 - wide), name, colors.text, 300 + wide, top)
        text(text(one.next(today()), "d MMM yyyy"), date, colors.subtext, 300 + wide, top + name.height - 2)
    }
}

// FavoritePeopleWidget
val Favorites = about("people_favorites", "Starred people", Need.PEOPLE, 240f, 492f) { people ->
    card()
    val title = Type(22f, 550, 100, 100)
    text("People", title, colors.text, 16f, 14f)
    if (people.favorites.isEmpty()) {
        icon(Sym.star, 40f, colors.subtext, cx, cy - 34)
        paragraph("Star contacts in the contacts app to see them here", plain(15f), colors.subtext, cx, cy - 4, 200f, 4, ax = 0.5f)
        return@about
    }
    val top = 14 + title.height + 10
    val wide = 100f
    val tall = (492 - top - 16 - 12) / 3
    people.favorites.take(6).forEachIndexed { i, person ->
        val x = 16f + i % 2 * 108
        val y = top + i / 2 * (tall + 6)
        val size = minOf(wide - 8, tall - 38)
        face(person, x + (wide - size) / 2, y + 4, size)
        val birthday = people.birthdays.any { it.title == person.name && it.days(today()) == 0 }
        val name = Type(13f, 650, 95, 100)
        val shown = elide(person.name.substringBefore(' '), name, wide - if (birthday) 34 else 14)
        val chip = measure(shown, name) + if (birthday) 34 else 14
        val middle = y + 4 + size + 18
        if (birthday) {
            rect(x + (wide - chip) / 2, middle - 12, chip, 24f, 12f, colors.accent)
            icon(Sym.cake, 14f, colors.onAccent, x + (wide - chip) / 2 + 16, middle, 1)
        }
        text(shown, name, if (birthday) colors.onAccent else colors.text, x + (wide + chip) / 2 - if (birthday) 8.5f else 7f, middle, 1f, 0.5f)
        if (person.number.isNotEmpty()) zone(x, y, wide, tall, Action(Action.DIAL, person.number), "Call ${person.name}")
    }
}
