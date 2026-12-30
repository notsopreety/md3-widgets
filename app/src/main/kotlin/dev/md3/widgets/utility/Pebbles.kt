package dev.md3.widgets.utility

import dev.md3.widgets.engine.*
import dev.md3.widgets.media.Look
import dev.md3.widgets.media.albumColors
import dev.md3.widgets.media.media
import dev.md3.widgets.media.nextKey
import dev.md3.widgets.media.playKey
import dev.md3.widgets.media.previousKey
import java.time.format.DateTimeFormatter

/* Everyday things on smooth stones, and keys for the AIs. */

/** The hour on one stone, the minute on another. */
val PebbleClock = WidgetSpec("clock_pebbles", "Pebbles", "Digital") {
    pebble(1, 0f, 0f, 168f, 132f, tint(colors.card))
    pebble(4, 72f, 108f, 168f, 132f, colors.accent)
    pebble(2, 176f, 24f, 60f, 60f, colors.pillFill)
    val style = Type(84f, 850, 85, 100)
    center(at.hours, style, colors.text, 84f, 64f)
    center(at.minutes, style, colors.onAccent, 156f, 174f)
    center("${at.now.dayOfMonth}", Type(26f, 750, 90, 100), colors.onPillFill, 206f, 54f)
}

/** Day and date on two stones. */
val PebbleDate = WidgetSpec("date_pebble", "Pebble", pace = Pace.DAY, opens = Opens.CALENDAR) {
    pebble(5, 0f, 44f, 240f, 196f, tint(colors.card))
    pebble(0, 24f, 0f, 150f, 68f, colors.accent)
    fun say(pattern: String) = at.now.format(DateTimeFormatter.ofPattern(pattern, at.locale)).replaceFirstChar { it.uppercase(at.locale) }
    center(say("EEEE"), fit(say("EEEE"), Type(21f, 750, 95, 100), 122f, 1000f, 11f), colors.onAccent, 99f, 34f)
    center("${at.now.dayOfMonth}", Type(104f, 850, 88, 100), colors.text, cx, 138f)
    center(say("MMMM"), fit(say("MMMM"), Type(20f, 650, 100, 100), 150f, 1000f, 12f), colors.subtext, cx, 204f)
}

/** A stone that is as full as the battery. */
val PebbleBattery = about("battery_pebble", "Battery pebble", Need.BATTERY, opens = Opens.BATTERY) { battery ->
    val outline = pebbleOf(3, 0f, 0f, 240f, 240f)
    val low = battery.level <= 15 && !battery.charging
    masked(outline) {
        rect(0f, 0f, 240f, 240f, 0f, tint(colors.card))
        rect(0f, 240f * (1 - battery.level / 100f), 240f, 240f, 0f, if (low) colors.warning else colors.pillFill)
    }
    val ink = if (battery.level > 55) colors.onPillFill else colors.text
    icon(if (battery.charging) Sym.bolt else Sym.battery_full, 36f, ink, cx, 62f, 1)
    center("${battery.level}%", Type(66f, 850, 88, 100), ink, cx, 126f)
    val words = if (battery.charging) "Charging" else "Battery"
    center(words, Type(17f, 650, 100, 100), if (battery.level > 24) colors.onPillFill else colors.text, cx, 180f)
}

/** Steps on a stone, the share of the goal on a smaller one. */
val PebbleSteps = about("steps_pebble", "Steps pebble", Need.STEPS, own = listOf(range("goal", "Steps for a day", 8000, 1000, 30000, 500)), opens = Opens.HEALTH) { steps ->
    val goal = set.int("goal")
    pebble(2, 0f, 40f, 240f, 200f, tint(colors.card))
    pebble(5, 142f, 0f, 98f, 88f, if (steps.today >= goal) colors.accent else colors.pillFill)
    val ink = if (steps.today >= goal) colors.onAccent else colors.onPillFill
    center("${steps.today * 100L / goal}%", fit("${steps.today * 100L / goal}%", Type(25f, 780, 90, 100), 76f, 1000f, 12f), ink, 191f, 44f)
    icon(Sym.directions_walk, 42f, colors.accent, 76f, 94f, 1)
    val number = "%,d".format(at.locale, steps.today)
    center(number, fit(number, Type(62f, 850, 85, 100), 184f, 1000f, 24f), colors.text, cx, 148f)
    center("of ${"%,d".format(at.locale, goal)} steps", Type(16f, 600, 100, 100), colors.subtext, cx, 192f)
}

/** The cover as a stone beside the title and the keys. */
val PebblePlayer = media("media_pebble", "Pebbles", 492f, own = listOf(albumColors())) { track ->
    val look = Look(this, track)
    val cover = pebbleOf(0, 0f, 0f, 226f, 240f)
    if (track.art == null) {
        path(cover, look.inner)
        icon(Sym.music_note, 80f, look.text, 113f, 120f, 1)
    } else masked(cover) { image(track.art, 0f, 0f, 226f, 240f) }
    pebble(3, 234f, 0f, 258f, 132f, tint(look.card))
    val title = fit(track.title, Type(25f, 780, 95, 100), 206f, 1000f, 15f)
    center(elide(track.title, title, 206f), title, look.text, 363f, 52f)
    val artist = Type(17f, 550, 100, 100)
    center(elide(track.artist, artist, 190f), artist, look.text, 363f, 84f, 0.8f)
    previousKey(track, look, 236f, 152f, 70f, 76f)
    playKey(track, look, 314f, 144f, 98f, 92f, 38f)
    nextKey(track, look, 420f, 152f, 70f, 76f)
}

/** Three AIs side by side, any the user likes. */
val AiTrio = tool(
    "ai_trio", "Three AIs", 492f, 120f, opens = Opens.ASSISTANT,
    own = listOf(Launch.mind("mind1", "Left", Launch.GEMINI), Launch.mind("mind2", "Middle", Launch.CHATGPT), Launch.mind("mind3", "Right", Launch.CLAUDE)),
) {
    val fills = listOf(colors.accent to colors.onAccent, colors.pillFill to colors.onPillFill, colors.highlight to colors.onHighlight)
    listOf("mind1", "mind2", "mind3").forEachIndexed { i, key ->
        val mind = pick(key)
        val x = i * 166f
        val (fill, ink) = fills[i]
        pebble(i * 2, x, 0f, 160f, 120f, fill)
        logo(Logos.spark, 34f, ink, x + 80, 42f)
        center(mind.label, fit(mind.label, Type(18f, 700, 95, 100), 122f, 1000f, 10f), ink, x + 80, 82f)
        launch(mind, x, 0f, 160f, 120f)
    }
}

/** One question field for an AI, with voice and camera. */
val AiBar = tool("ai_bar", "AI bar", 492f, 120f, own = listOf(Launch.mind("mind")), opens = Opens.ASSISTANT) {
    val mind = pick("mind")
    zone(0f, 0f, width, height, mind.action, mind.label)
    card(60f)
    badge("Cookie9Sided", 16f, 16f, 88f, colors.accent, ' ', 1f, colors.onAccent)
    logo(Logos.spark, 42f, colors.onAccent, 60f, 60f)
    val words = if (mind == Launch.ASSISTANT) "Ask anything" else "Ask ${mind.label}"
    text(words, fit(words, Type(24f, 600, 100, 100), 200f, 1000f, 13f), colors.subtext, 122f, 60f, 0f, 0.5f)
    listOf(Launch.VOICE to 342f, Launch.LENS to 414f).forEach { (one, x) ->
        rect(x, 28f, 64f, 64f, 32f, colors.pillFill)
        icon(one.symbol, 28f, colors.onPillFill, x + 32, 60f, 1)
        launch(one, x, 28f, 64f, 64f)
    }
}

/** A key for one AI. */
val AiShape = tool(
    "ai_shape", "AI in a shape", flow = Flow.WHOLE, opens = Opens.ASSISTANT,
    own = listOf(Launch.mind("mind"), choice("shape", "Shape", "Cookie12Sided", "Cookie12Sided" to "Cookie", "Sunny" to "Sunny", "Clover8Leaf" to "Clover", "Flower" to "Flower", "Circle" to "Circle")),
) {
    val mind = pick("mind")
    zone(0f, 0f, width, height, mind.action, mind.label)
    shape(set.choice("shape"), 4f, 4f, 232f, colors.accent)
    logo(Logos.spark, 92f, colors.onAccent, cx, 104f)
    center(mind.label, fit(mind.label, Type(22f, 700, 95, 100), 130f, 1000f, 12f), colors.onAccent, cx, 174f)
}

/** The newest note as a sticky one. */
val StickyNote = about("notes_sticky", "Sticky note", Need.NOTES, opens = Opens.NOTES) { all ->
    corners(0f, 0f, 240f, 240f, 36f, 36f, 84f, 36f, colors.highlight)
    val note = all.firstOrNull()
    val ink = colors.onHighlight
    if (note == null) {
        icon(Sym.sticky_note_2, 44f, ink, cx, 96f, 1)
        center("Tap to write a note", Type(17f, 600, 100, 100), ink, cx, 146f)
        return@about zone(0f, 0f, width, height, edit("note:0"), "New note")
    }
    val title = Type(23f, 780, 95, 100)
    val named = note.title.isNotBlank()
    if (named) text(elide(note.title, title, 200f), title, ink, 20f, 36f, 0f, 0.5f)
    var y = if (named) 62f else 24f
    val style = Type(18f, 550, 100, 100)
    for (line in note.text.lines().filter { it.isNotBlank() }) {
        val item = line.trim().startsWith("- ")
        val left = if (item) 42f else 20f
        val rows = wrap(line.trim().removePrefix("- "), style, 220 - left, if (item) 1 else 5)
        if (y + style.height > 192) break
        if (item) icon(Sym.check_box_outline_blank, 17f, ink, 28f, y + style.height / 2)
        for (row in rows) {
            if (y + style.height > 196) break
            text(row, style, ink, left, y)
            y += style.height * 1.12f
        }
        y += 4
    }
    icon(if (note.keep) Sym.open_in_new else Sym.edit, 22f, ink, 32f, 214f, 1)
    zone(0f, 0f, width, height, if (note.keep) Action(Action.LAUNCH, "keep") else edit("note:${note.id}"), note.title.ifBlank { "Note" })
}
