package dev.md3.widgets.utility

import android.graphics.Color
import dev.md3.widgets.engine.Contributions
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/* Ports of the shell's GitHub contribution widgets (ii-p3drovfx, GPL-3.0). The original's name is given above each one. */

private const val WEEKS = 44

private val own = listOf(
    choice("colorMode", "Squares", "github", "github" to "GitHub greens", "theme" to "Widget colours"),
    toggle("showStats", "Streaks"), toggle("showLegend", "Legend"), toggle("showLabels", "Months"), toggle("highlightToday", "Mark today"),
)

private fun Pen.palette() =
    if (set.choice("colorMode") == "theme") {
        val low = colors.secondaryContainer
        listOf(colors.inner, low, mix(colors.primary, low, 0.35f), mix(colors.primary, low, 0.68f), colors.primary)
    } else listOf(colors.inner) + listOf("#0e4429", "#006d32", "#26a641", "#39d353").map(Color::parseColor)

/** The days as columns of whole weeks from Sunday on; the last column ends today. */
private class Grid(all: Contributions) {
    private val today = all.until.dayOfWeek.value % 7
    private val first: LocalDate = all.until.minusDays((WEEKS - 1) * 7L + today)
    private val days = all.days.takeLast((WEEKS - 1) * 7 + today + 1)
    private val skipped = (WEEKS - 1) * 7 + today + 1 - days.size
    private val most = maxOf(1, all.days.maxOrNull() ?: 0)

    fun isToday(week: Int, day: Int) = week == WEEKS - 1 && day == today

    /** 0 to 4, or null where there is no day. */
    fun level(week: Int, day: Int): Int? {
        val count = days.getOrNull(week * 7 + day - skipped) ?: return null
        return if (count <= 0) 0 else (((count * 4f) / most).let { kotlin.math.ceil(it) }.toInt()).coerceIn(1, 4)
    }

    /** The weeks in which a month begins, with its name; names too close to the next one are left out. */
    fun months(weeks: IntRange, tail: Int, locale: java.util.Locale): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        for (week in weeks) {
            val day = first.plusWeeks(week.toLong())
            if (week != weeks.first && day.month == day.minusWeeks(1).month || week > weeks.last - tail) continue
            if (out.isNotEmpty() && out.last().first > week - 3) out.removeAt(out.lastIndex)
            out += week to day.format(DateTimeFormatter.ofPattern("MMM", locale)).replace(".", "")
        }
        return out
    }
}

private fun Pen.squares(grid: Grid, step: Float, size: Float, radius: Float, place: (Int, Int) -> Pair<Float, Float>) {
    val palette = palette()
    for (week in 0 until WEEKS) for (day in 0..6) {
        val level = grid.level(week, day) ?: continue
        val (x, y) = place(week, day)
        if (grid.isToday(week, day) && set.bool("highlightToday")) rect(x - 1.1f, y - 1.1f, size + 2.2f, size + 2.2f, radius + 0.9f, colors.text.alpha(0.55f))
        rect(x, y, size, size, radius, palette[level])
    }
}

private val BOLD = plain(10f, bold = true)

/** Draws the legend, its right edge at [right]. */
private fun Pen.legend(right: Float, y: Float) {
    var x = right - measure("More", BOLD)
    text("More", BOLD, colors.subtext, x, y, 0f, 0.5f)
    palette().reversed().forEach { x -= 13; rect(x, y - 5, 10f, 10f, 3f, it) }
    text("Less", BOLD, colors.subtext, x - 3, y, 1f, 0.5f)
}

private fun legendWidth(pen: Pen) = pen.measure("More", BOLD) + pen.measure("Less", BOLD) + 68

private fun Pen.number(value: Int) = NumberFormat.getIntegerInstance(at.locale).format(value)

// GithubContributionsWideWidget
val GithubWide = about("github_contributions_2x1", "GitHub activity", Need.GITHUB, 492f, own = own, opens = Opens.GITHUB, pace = Pace.DAY) { all ->
    card()
    val small = plain(11f, bold = true)
    val big = Type(36f, 760, 75, 100, bold = true)
    val top = 41 - (small.height + 2 + big.height) / 2
    icon(Sym.commit, 15f, colors.subtext, 19.5f, top + small.height / 2)
    text(elide("github.com/${all.login}", small, 280f), small, colors.subtext, 32f, top)
    val wide = text(number(all.total), big, colors.text, 12f, top + small.height + 2)
    text("contributions in the last year", plain(12f, bold = true), colors.subtext, 19 + wide, top + small.height + 2 + big.height - 5, 0f, 1f)
    if (set.bool("showStats")) listOf("Streak" to all.streak, "Longest" to all.longest).forEachIndexed { i, (label, days) ->
        val x = 332f + i * 76
        val l = if (i == 0) Rounding.NORMAL else 4f
        val r = if (i == 1) Rounding.NORMAL else 4f
        corners(x, 16f, 72f, 50f, l, r, r, l, colors.pillBg)
        val name = plain(9f, bold = true)
        val value = Type(20f, 760, 75, 100, bold = true)
        text(label, name, colors.subtext, x + 36, 41 - (name.height + value.height) / 2, 0.5f)
        text("${days}d", value, colors.text, x + 36, 41 - (name.height + value.height) / 2 + name.height, 0.5f)
    }
    val grid = Grid(all)
    val step = 474f / WEEKS
    val head = if (set.bool("showLabels")) 15f else 0f
    val y = 74 + (132 - head - 7 * step + 2) / 2
    if (head > 0) grid.months(0 until WEEKS, 2, at.locale).forEach { (week, name) -> text(name, plain(9f, bold = true), colors.subtext, 10 + week * step, y) }
    squares(grid, step, step - 2, minOf(2.4f, (step - 2) * 0.32f)) { week, day -> 10 + week * step to y + head + day * step }
    text("Last 365 days", Type(10f, 500, 100, 100), colors.subtext, 12f, 217f, 0f, 0.5f)
    if (set.bool("showLegend")) legend(480f, 217f)
}

// GithubContributionsTallWidget: two strips of half the weeks each
val GithubTall = about("github_contributions_1x2", "GitHub activity, tall", Need.GITHUB, 240f, 492f, own = own, opens = Opens.GITHUB, pace = Pace.DAY) { all ->
    card()
    val small = plain(10f, bold = true)
    val big = Type(27f, 760, 75, 100, bold = true)
    icon(Sym.commit, 13f, colors.subtext, 18.5f, 10 + small.height / 2)
    text(elide("github.com/${all.login}", small, 198f), small, colors.subtext, 29f, 10f)
    val wide = text(number(all.total), big, colors.text, 12f, 10 + small.height)
    text("last year", plain(11f, bold = true), colors.subtext, 17 + wide, 10 + small.height + big.height - 4, 0f, 1f)
    val stats = set.bool("showStats")
    if (stats) listOf("Streak" to all.streak, "Longest" to all.longest).forEachIndexed { i, (label, days) ->
        val x = 12f + i * 110
        val l = if (i == 0) 16f else 4f
        val r = if (i == 1) 16f else 4f
        corners(x, 60f, 106f, 28f, l, r, r, l, colors.pillBg)
        val name = plain(9f, bold = true)
        val value = Type(14f, 760, 75, 100, bold = true)
        val left = x + 53 - (measure(label, name) + 5 + measure("${days}d", value)) / 2
        text("${days}d", value, colors.text, left + 5 + text(label, name, colors.subtext, left, 74f, 0f, 0.5f), 74f, 0f, 0.5f)
    }
    val grid = Grid(all)
    val label = if (set.bool("showLabels")) 16f else 0f
    val gap = if (label > 0) 4f else 8f
    val top = if (stats) 94f else 58f
    val room = 464 - top
    val step = minOf(((220 - 2 * label - gap) / 2 + 2) / 7, (room + 2) / 22).coerceAtLeast(10f)
    val strip = 7 * step - 2
    val x = 10 + maxOf(0f, (220 - 2 * (label + strip) - gap) / 2)
    val y = top + maxOf(0f, (room - 22 * step + 2) / 2)
    val month = plain(8f, bold = true)
    if (label > 0) for (half in 0..1) grid.months(half * 22 until half * 22 + 22, 1, at.locale).forEach { (week, name) ->
        text(name, fit(name, month, 15f, 20f, 6f), colors.subtext, x + half * (label + strip + gap), y + (week - half * 22) * step + (step - 2) / 2, 0f, 0.5f)
    }
    squares(grid, step, step - 2, minOf(3f, (step - 2) * 0.27f)) { week, day -> x + label + week / 22 * (strip + gap + label) + day * step to y + week % 22 * step }
    if (set.bool("showLegend")) legend(120 + legendWidth(this) / 2, 475f)
}
