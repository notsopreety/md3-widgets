package dev.md3.widgets.utility

import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Task
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.rounded
import dev.md3.widgets.engine.toggle
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/* Ports of the shell's task widgets (ii-p3drovfx, GPL-3.0). The original's name is given above each one. */

private val DUE = Type(10f, 450, 100, 100, spacing = 1f)

/** "TODAY", "TUE 4 MAR" or nothing, and whether it is over. */
private fun Pen.due(task: Task): Pair<String, Boolean> {
    val due = task.due ?: return "" to false
    val today = at.now.toLocalDate()
    val text = when (due) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> due.format(DateTimeFormatter.ofPattern("EEE d MMM", at.locale)).replace(".", "")
    }
    return text.uppercase(at.locale) to (due < today)
}

// TodoRow with its TodoCheck. Returns the height used.
private fun Pen.row(task: Task, x: Float, y: Float, w: Float, check: Float, most: Int): Float {
    val style = Type(16f, 560, 96, 100)
    val left = x + 6 + check + 10
    val lines = wrap(task.text, style, w - (6 + check + 10) - 8, most)
    val (due, late) = due(task)
    val tall = lines.size * style.height + if (due.isEmpty()) 0f else 1 + DUE.height
    val h = maxOf(check, tall) + 12
    circle(x + 6 + check / 2, y + h / 2, check / 2, colors.pillBg)
    val top = y + (h - tall) / 2
    lines.forEachIndexed { i, line -> text(line, style, colors.text, left, top + i * style.height) }
    if (due.isNotEmpty()) text(due, DUE, if (late) colors.warning else colors.subtext, left, top + lines.size * style.height + 1)
    zone(x, y, 6 + check + 6, h, desk("done:${task.id}"), "Complete ${task.text}")
    return h
}

// TodoAddField
private fun Pen.addField(x: Float, y: Float, w: Float, h: Float) {
    rect(x, y, w, h, h / 2, colors.pillBg)
    badge("Clover4Leaf", x + 7, y + 7, h - 14, colors.pillFill, Sym.add, ((h - 14) * 0.62f).roundToInt().toFloat(), colors.onPillFill, 0)
    text("Add a task", Type(16f, 500, 100, 100), colors.subtext, x + 7 + h - 14 + 10, y + h / 2, 0f, 0.5f)
    zone(x, y, w, h, edit("tasks"), "Add a task")
}

// TodoFocusWidget
val TodoFocus = about("todo_focus", "One task", Need.TASKS, own = listOf(toggle("showPosition", "Position"), hidden("index")), opens = Opens.TASKS, pace = Pace.DAY) { tasks ->
    card()
    text("TO DO", CAPTION, colors.subtext, 18f, 16f)
    val count = tasks.open.size
    if (count == 0) {
        val label = if (tasks.doneToday > 0) "${tasks.doneToday} done today" else "Nothing left to do"
        val tall = 84 + 10 + TITLE.height + 10 + plain(15f).height
        val top = 114 - tall / 2
        badge("Sunny", 78f, top, 84f, colors.accent, Sym.done_all, 38f, colors.onAccent, 0)
        text("All clear", TITLE, colors.text, 120f, top + 94, 0.5f)
        text(label, plain(15f), colors.subtext, 120f, top + 104 + TITLE.height, 0.5f)
        return@about
    }
    val index = (set.text("index").toIntOrNull() ?: 0) % count
    val task = tasks.open[index]
    if (set.bool("showPosition")) chip("${index + 1}/$count", 224f, 12f, colors.pillBg, colors.text)
    val (due, late) = due(task)
    val room = 116f - if (due.isEmpty()) 0f else DUE.height + 4
    val (style, lines) = fitted(task.text, Type(32f, 680, 84, 100, 36), 204f, room, 15f, 0.92f)
    val step = style.height * 0.92f
    lines.forEachIndexed { i, line -> text(line, style, colors.text, 18f, 46 + room - (lines.size - i) * step - (style.height - step)) }
    if (due.isNotEmpty()) text(due, DUE, if (late) colors.warning else colors.subtext, 18f, 162 - DUE.height)
    button(16f, 172f, 52f, 52f, Sym.arrow_forward, "", colors.pillBg, colors.text, put("index=${(index + 1) % count}"), "Next task", on = count > 1)
    button(76f, 172f, 148f, 52f, Sym.check, "Complete", colors.accent, colors.onAccent, desk("done:${task.id}"), "Complete ${task.text}", 24f, Type(16f, 650, 100, 100))
}

// TodoBoardWidget
val TodoBoard = about("todo_board", "Task board", Need.TASKS, 492f, opens = Opens.TASKS, pace = Pace.DAY) { tasks ->
    card()
    val count = tasks.open.size
    rect(12f, 12f, 148f, 216f, Rounding.NORMAL, colors.pillFill)
    text("TO DO", CAPTION, colors.onPillFill, 28f, 26f, alpha = 0.8f)
    val left = Type(16f, 600, 100, 100)
    val done = plain(10f)
    val captions = 214 - done.height - 2 - left.height
    val number = Type(118f, 300 + (600 * minOf(1f, count / 8f)).roundToInt(), 40, 100, 144)
    text("$count", fit("$count", number, 124f, 200f, 60f), colors.onPillFill, 24f, captions + 17, 0f, 1f)
    text(if (count == 1) "task left" else "tasks left", left, colors.onPillFill, 28f, captions)
    text("${tasks.doneToday} done today", done, colors.onPillFill, 28f, 214 - done.height, alpha = 0.75f)
    if (count == 0) {
        val style = plain(16f)
        val x = 324 - (54 + measure("Nothing left to do", style)) / 2
        badge("Cookie7Sided", x, 73f, 44f, colors.pillBg, Sym.done_all, 22f, colors.subtext, 0)
        text("Nothing left to do", style, colors.subtext, x + 54, 95f, 0f, 0.5f)
    } else {
        var y = 12f
        for (task in tasks.open) {
            // A row that would be cut in half is left for the next time.
            if (y + 40 > 178) break
            y += 2 + row(task, 168f, y, 312f, 28f, 1)
        }
    }
    addField(168f, 184f, 312f, 44f)
}

// TodoColumnWidget
val TodoColumn = about("todo_column", "Task list", Need.TASKS, 240f, 492f, own = listOf(toggle("showProgress", "Progress")), opens = Opens.TASKS, pace = Pace.DAY) { tasks ->
    card()
    val title = TITLE.copy(size = 28f)
    val small = plain(15f)
    text("To Do", title, colors.text, 18f, 18f)
    val line = if (tasks.open.isEmpty()) "All done for now" else "${tasks.open.size} left · ${tasks.doneToday} done today"
    text(elide(line, small, 204f), small, colors.subtext, 18f, 20 + title.height)
    var y = 20 + title.height + small.height + 12
    val total = tasks.open.size + tasks.doneToday
    if (total > 0 && set.bool("showProgress")) {
        val count = minOf(12, total)
        val filled = if (total > 12) (tasks.doneToday * 12f / total).roundToInt() else tasks.doneToday
        val each = (204 - 3f * (count - 1)) / count
        repeat(count) { i -> rect(18 + i * (each + 3), y, each, 8f, 4f, if (i < filled) colors.accent else colors.pillBg) }
        y += 20
    }
    if (tasks.open.isEmpty()) {
        badge("SoftBurst", 72f, 200f, 96f, colors.pillBg, Sym.task_alt, 40f, colors.accent, 0)
        text("Nothing left to do", plain(16f), colors.subtext, 120f, 308f, 0.5f)
    } else clipped(rounded(0f, y, 240f, 422 - y, 0f)) {
        for (task in tasks.open) {
            if (y + 38 > 422) break
            y += 2 + row(task, 10f, y, 220f, 26f, 2)
        }
    }
    addField(14f, 430f, 212f, 48f)
}
