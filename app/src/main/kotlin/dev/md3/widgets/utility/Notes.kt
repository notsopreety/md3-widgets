package dev.md3.widgets.utility

import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Launch
import dev.md3.widgets.engine.Mail
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Note
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import java.time.Duration

/* Ports of the shell's note, quote and mail widgets (ii-p3drovfx, GPL-3.0). The original's name is given above each one. */

// QuoteWidget
val Quote = tool("quote", "Quote", own = listOf(Setting.Input("quoteText", "Your quote", "This widget"), range("fontSize", "Text size", 16, 12, 28, 1))) {
    card(Rounding.WINDOW)
    turned(180f, 40f, 40f) { icon(Sym.format_quote, 56f, colors.subtext, 40f, 40f, 1) }
    icon(Sym.format_quote, 56f, colors.subtext, 200f, 200f, 1)
    val quote = set.text("quoteText").ifEmpty { "Tap to add your favourite quote" }
    val (style, all) = fitted(quote, Type(set.int("fontSize").toFloat(), 500, 125, 100, slnt = -10), 176f, 144f, 11f, 1.3f, 6)
    val step = style.height * 1.3f
    all.forEachIndexed { i, line -> center(line, style, colors.text, 120f, 120 + (i - (all.size - 1) / 2f) * step) }
}

/** The notes from [y] down, one under the other; what does not fit is cut by the edge of the card. */
private fun Pen.notes(all: List<Note>, x: Float, y: Float, w: Float, h: Float) = clipped(rounded(0f, 0f, width, height, Rounding.WINDOW)) {
    var top = y
    for (note in all) {
        if (top >= height) break
        rect(x, top, w, h, Rounding.WINDOW, colors.inner)
        val title = plain(16f, bold = true)
        text(elide(note.title.ifBlank { "Untitled note" }, title, w - 24 - 28), title, colors.text, x + 12, top + 24, 0f, 0.5f)
        icon(Sym.open_in_new, 16f, colors.accent, x + w - 24, top + 24)
        clipped(rounded(x, top, w, h - 8, 0f)) {
            var line = top + 42
            for (text in note.text.lines().filter { it.isNotBlank() }) {
                if (line >= top + h) break
                val item = text.trim().startsWith("- ")
                val style = plain(15f)
                if (item) icon(Sym.check_box_outline_blank, 14f, colors.subtext, x + 19, line + 9)
                line += 4 + paragraph(if (item) text.trim().drop(2) else text.trim(), style, colors.subtext, x + if (item) 32 else 12, line, w - if (item) 44 else 24, 8)
            }
        }
        zone(x, top, w, minOf(h, height - top), if (note.keep) Action(Action.LAUNCH, "keep") else edit("note:${note.id}"), note.title.ifBlank { "Untitled note" })
        top += h + 8
    }
}

private fun Pen.noNotes() {
    icon(Sym.sticky_note_2, 32f, colors.subtext, cx, cy - 14)
    center("No notes yet", plain(15f), colors.subtext, cx, cy + 18)
}

// NotesWidget
val Notes = about("notes_widget", "Notes", Need.NOTES, opens = Opens.NOTES) { all ->
    card(Rounding.WINDOW)
    if (all.isEmpty()) noNotes() else notes(all, 6f, 6f, 228f, 163.8f)
    button(190f, 190f, 40f, 40f, Sym.add, "", colors.accent, colors.onAccent, edit("note:0"), "New note", left = Rounding.SMALL)
}

// NotesWidget2x1
val NotesWide = about("notes_widget_2x1", "Notes, wide", Need.NOTES, 492f, opens = Opens.NOTES) { all ->
    card(Rounding.WINDOW)
    text("Notes", plain(17f, bold = true), colors.text, 12f, 28f, 0f, 0.5f)
    button(408f, 12f, 32f, 32f, Sym.add, "", colors.accent, colors.onAccent, edit("note:0"), "New note", 18f, left = Rounding.SMALL)
    icon(Sym.open_in_new, 18f, colors.accent, 464f, 28f)
    if (all.isEmpty()) noNotes() else notes(all, 12f, 52f, 468f, 141f)
}

private fun Pen.inbox(all: List<Mail>, margin: Float) {
    card(Rounding.WINDOW)
    val title = plain(17f, bold = true)
    text(if (all.isEmpty()) "Inbox" else "Inbox (${all.size})", title, colors.text, 12f, 31f, 0f, 0.5f)
    button(width - 50, 12f, 38f, 38f, Sym.edit, "", colors.accent, colors.onAccent, Action(Action.LAUNCH, "compose"), "Write a mail", 20f, left = Rounding.SMALL)
    if (all.isEmpty()) {
        icon(Sym.inbox, 32f, colors.subtext, cx, 134f)
        center("No new mail", plain(15f), colors.subtext, cx, 164f)
        return
    }
    clipped(rounded(0f, 0f, width, height, Rounding.WINDOW)) {
        all.take(4).forEachIndexed { i, mail ->
            val y = 58f + i * 58
            rect(12f, y, width - 24, 52f, Rounding.NORMAL, colors.inner)
            val ago = Duration.between(mail.time, at.now).toMinutes()
            val time = if (ago < 1) "Now" else if (ago < 60) "$ago min" else if (ago < 24 * 60) "${ago / 60} h" else "${ago / 1440} d"
            val small = plain(12f)
            text(time, small, colors.subtext, width - 12 - margin, y + 26, 1f, 0.5f)
            val room = width - 24 - 2 * margin - 6 - measure(time, small)
            val from = plain(16f, bold = true)
            text(elide(mail.from.ifBlank { "Unknown" }, from, room), from, colors.text, 12 + margin, y + 16, 0f, 0.5f)
            text(elide(mail.subject.ifBlank { "No subject" }, plain(15f), room), plain(15f), colors.subtext, 12 + margin, y + 36, 0f, 0.5f)
        }
    }
    zone(12f, 58f, width - 24, height - 58, Launch.MAIL.action, "Open mail")
}

// EmailWidget and EmailWidget2x1: the mail comes from the notifications of the user's mail app
val Inbox = about("email_inbox", "Inbox", Need.MAIL, opens = Opens.MAIL, pace = Pace.QUARTER) { inbox(it, 10f) }
val InboxWide = about("email_inbox_2x1", "Inbox, wide", Need.MAIL, 492f, opens = Opens.MAIL, pace = Pace.QUARTER) { inbox(it, 12f) }
