package dev.md3.widgets.utility

import android.graphics.Path
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.rounded
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/* Ports of the shell's water widgets (ii-p3drovfx, GPL-3.0). The original's name is given above each one. */

private val goal = listOf(range("dailyGoal", "Glasses a day", 8, 1, 16, 1))

// WaterGlassWidget
val WaterGlass = about("water_glass", "Hydration", Need.WATER, 492f, own = goal, pace = Pace.DAY) { water ->
    card()
    val today = at.now.toLocalDate()
    val goal = set.int("dailyGoal")
    val drunk = water.on(today)
    val level = minOf(1f, drunk.toFloat() / goal)
    val reached = drunk >= goal
    rect(16f, 16f, 118f, 208f, Rounding.LARGE, colors.pillBg)
    clipped(rounded(16f, 16f, 118f, 208f, Rounding.LARGE)) {
        val top = 224 - maxOf(10f, 208 * level)
        path(Path().apply {
            moveTo(16f, 224f)
            for (i in 0..24) lineTo(16 + 118f * i / 24, top + sin(i / 24f * PI * 2).toFloat() * 2)
            lineTo(134f, 224f)
            close()
        }, colors.accent)
    }
    for (i in 1 until goal) {
        val under = i <= drunk
        rect(110f, 224 - 208f * i / goal - 1.5f, 14f, 3f, 1.5f, if (under) colors.onAccent.alpha(0.55f) else colors.subtext.alpha(0.45f))
    }
    icon(if (reached) Sym.check_circle else Sym.water_drop, 28f, if (level > 0.12f) colors.onAccent else colors.accent, 75f, 195f, 1)
    text("HYDRATION", CAPTION, colors.subtext, 152f, 16f)
    chip(if (reached) "Goal reached" else "${goal - drunk} to go", 476f, 12f, if (reached) colors.accent else colors.pillBg, if (reached) colors.onAccent else colors.text, Type(12f, 600, 100, 100))
    val big = Type(112f, 780, 40, 100, 144)
    val wide = text("$drunk", big, colors.text, 148f, 26f)
    val of = Type(28f, 600, 70, 100)
    val bottom = 26 + big.ascent + 6
    text("/ $goal", of, colors.accent, 154 + wide, bottom - plain(15f).height - of.height)
    text("glasses", plain(15f), colors.subtext, 154 + wide, bottom - plain(15f).height)
    repeat(7) { i ->
        val day = today.minusDays(6L - i)
        val share = minOf(1f, water.on(day).toFloat() / goal)
        val x = 152f + i * 20
        rect(x, 176f, 14f, 32f, 7f, colors.pillBg)
        if (share > 0) maxOf(14f, 32 * share).let { rect(x, 208 - it, 14f, it, 7f, if (i == 6) colors.accent else colors.pillFill) }
        text(day.format(DateTimeFormatter.ofPattern("EEEEE", at.locale)), plain(10f), if (i == 6) colors.accent else colors.subtext, x + 7, 224f, 0.5f, 1f)
    }
    button(310f, 176f, 48f, 48f, Sym.remove, "", colors.pillBg, colors.text, desk("water:-1"), "One glass less", on = drunk > 0)
    button(364f, 176f, 112f, 48f, Sym.water_full, "Glass", colors.accent, colors.onAccent, desk("water:1"), "Add a glass of water", style = Type(16f, 650, 100, 100))
}

// WaterReminderWidget
val WaterReminder = about("water_reminder", "Water", Need.WATER, own = goal, pace = Pace.DAY) { water ->
    card()
    val goal = set.int("dailyGoal")
    val filled = water.on(at.now.toLocalDate()).coerceIn(0, goal)
    val reached = filled >= goal
    val size = (196 / (1 + (goal - 1) * 0.65f)).coerceIn(22f, 36f)
    val step = if (goal == 1) 0f else minOf(size * 0.65f, (196 - size) / (goal - 1))
    val start = maxOf(6f, (208 - size - (goal - 1) * step) / 2)
    rect(16f, 16f, 208f, size + 12, (size + 12) / 2, colors.inner)
    val y = 22 + size / 2
    val dot = (size * 0.22f).roundToInt().coerceIn(6, 10) / 2f
    repeat(goal) { i ->
        val x = 16 + start + i * step + size / 2
        if (i >= filled) circle(x, y, dot, colors.accent.alpha(0.45f)) else {
            circle(x, y, size / 2, colors.inner)
            circle(x, y, size / 2 - 2, colors.accent)
            icon(Sym.check, size * 0.58f, colors.onAccent, x, y, 1)
        }
    }
    val style = plain(19f, bold = true)
    val first = if (reached) "Goal reached!" else if (goal - filled == 1) "1 glass" else "${goal - filled} glasses"
    text(first, fit(first, style, 138f, 100f, 12f), colors.text, 18f, 221 - style.height, 0f, 1f)
    text(if (reached) "Well done" else "left to goal", style, colors.subtext, 18f, 222f, 0f, 1f)
    button(
        166f, 166f, 58f, 58f, if (reached) Sym.restart_alt else Sym.water_full, "", colors.accent, colors.onAccent,
        desk(if (reached) "water:0" else "water:1"), if (reached) "Start over" else "Add a glass of water", 30f, left = Rounding.NORMAL,
    )
}
