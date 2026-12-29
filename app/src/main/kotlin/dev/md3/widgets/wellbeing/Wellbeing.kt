package dev.md3.widgets.wellbeing

import android.graphics.Path
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.AppUse
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.ScreenUse
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.wavyBar
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ports of the shell's wellbeing widgets (ii-p3drovfx, GPL-3.0), in its design units.
 * The original's name is given above each one.
 */

internal fun screen(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(),
    also: Set<Need<*>> = emptySet(), flow: Flow = Flow.SPREAD, draw: Pen.(ScreenUse) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, needs = also + Need.SCREEN, requires = Need.SCREEN, pace = Pace.NEWS, opens = Opens.SCREEN, flow = flow,
) { draw(at.status[Need.SCREEN] ?: Need.SCREEN.sample(at.now)) }

internal val TITLE = Type(19f, 550, 100, 100)

internal fun span(minutes: Int) = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

internal fun Pen.appIcon(app: AppUse, x: Float, y: Float, size: Float, color: Int) =
    if (app.icon != null) image(app.icon, x - size / 2, y - size / 2, size, size, whole = true) else icon(Sym.apps, size * 0.78f, color, x, y)

// ScreenTimeRingWidget
val ScreenRing = screen("wellbeing_screen_ring", "Screen time ring", flow = Flow.CENTRE) { use ->
    card()
    val total = use.total
    val sum = maxOf(total, use.apps.sumOf { it.seconds })
    if (sum == 0) ring(cx, cy, 84f, 26f, colors.pillBg)
    val tones = listOf(colors.accent, colors.pillFill, colors.highlight, colors.inner)
    val inks = listOf(colors.onAccent, colors.onPillFill, colors.onHighlight, colors.text)
    var start = -90f
    val top = use.apps.take(4)
    (top + null).forEachIndexed { i, app ->
        val seconds = app?.seconds ?: (sum - top.sumOf { it.seconds })
        if (seconds <= 0 || sum == 0) return@forEachIndexed
        val sweep = 360f * seconds / sum
        arc(cx, cy, 84f, start + 1.5f, maxOf(0.5f, sweep - 3), 26f, if (app == null) colors.pillBg else tones[i], round = false)
        if (app != null && sweep >= 24) {
            val middle = (start + sweep / 2) * PI / 180
            appIcon(app, cx + 84 * cos(middle).toFloat(), cy + 84 * sin(middle).toFloat(), 18f, inks[i])
        }
        start += sweep
    }
    val minutes = total / 60
    val hour = "${minutes / 60}"
    val rest = (minutes % 60).toString().padStart(2, '0')
    val big = Type(50f, 820, 45, 100)
    val unit = Type(20f, 500, 100, 100)
    val small = Type(30f, 280, 100, 100)
    val label = Type(12f, 500, 110, 100, slnt = -10)
    val wide = measure(hour, big) + 2 + measure("h", unit) + 6 + measure(rest, small)
    val line = cy - (big.height - 4 + label.height) / 2 + big.ascent
    var x = cx - wide / 2
    x += baseline(hour, big, colors.text, x, line) + 2
    x += baseline("h", unit, colors.subtext, x, line) + 6
    baseline(rest, small, colors.text, x, line)
    text("today", label, colors.subtext, cx, line - big.ascent + big.height - 4, 0.5f)
}

// ScreenTimeLimitsWidget. The shell keeps a list of rules; here one limit counts for everything and one for each app.
val ScreenLimits = screen(
    "wellbeing_limits", "Daily limits", 492f, own = listOf(
        range("limitTotal", "Limit for all apps, 0 for none", 0, 0, 720, 15, " min"),
        range("limitApp", "Limit for each app, 0 for none", 0, 0, 360, 15, " min"),
    ),
) { use ->
    card()
    val all = set.int("limitTotal") * 60
    val each = set.int("limitApp") * 60
    val limited = all > 0 || each > 0
    icon(Sym.hourglass_top, 22f, colors.accent, 27f, 33f, 1)
    text(if (limited) "Daily limits" else "Today's apps", TITLE, colors.text, 44f, 33f, 0f, 0.5f)
    val label = if (limited) "Edit" else "Set a limit"
    val style = Type(12f, 600, 100, 100)
    val wide = measure(label, plain(12f)) + 50
    button(476 - wide, 17f, wide, 32f, if (limited) Sym.tune else Sym.add, label, colors.pillBg, colors.text, Action(Action.SETTINGS), symbolSize = 16f, style = style)
    val rows = (listOfNotNull(if (all > 0) null to use.total else null) + use.apps.map { it to it.seconds }).take(3)
    rows.forEachIndexed { i, (app, used) ->
        val y = 60f + i * 58
        val budget = if (app == null) all else if (each > 0) each else 0
        val share = if (budget > 0) used.toFloat() / budget else used.toFloat() / maxOf(1, use.apps.firstOrNull()?.seconds ?: 1)
        val spent = budget > 0 && share >= 1
        val warn = budget > 0 && !spent && share >= 0.8f
        rect(16f, y + 3, 44f, 44f, Rounding.NORMAL, colors.pillBg)
        if (app != null) appIcon(app, 38f, y + 25, 28f, colors.subtext) else icon(Sym.smartphone, 22f, colors.text, 38f, y + 25)
        val name = Type(15f, 600, 100, 100)
        val line = y + 4 + name.ascent
        val value = if (budget == 0) span(used / 60) else if (spent) "Time's up" else "${span((budget - used) / 60)} left"
        val end = baseline(value, Type(15f, 750, 70, 100), if (warn) colors.warning else colors.text, 476f, line, 1f)
        baseline(elide(app?.name ?: "All apps", name, 404 - end - 8), name, colors.text, 72f, line)
        val thick = if (spent) 4f else 12f
        rect(72f, y + 44 - thick, 404f, thick, thick / 2, colors.pillBg)
        rect(72f, y + 44 - thick, maxOf(thick, 404 * share.coerceAtMost(1f)), thick, thick / 2, if (warn) colors.warning else if (spent) colors.subtext else colors.accent)
    }
    if (rows.isEmpty()) center("No screen time yet today", Type(16f, 450, 100, 100, slnt = -10), colors.subtext, cx, cy + 18)
}

private val BEDTIME = listOf(
    range("bedHour", "Bedtime, hour", 23, 0, 23, 1),
    range("bedMinute", "Bedtime, minute", 0, 0, 55, 5),
)

private fun Pen.bedMinutes() = set.int("bedHour") * 60 + set.int("bedMinute")

/** Bedtime of the evening the moment belongs to; a night ends at noon. */
private fun Pen.bedtime(): LocalDateTime {
    val evening = at.now.minusHours(12).toLocalDate()
    val minutes = bedMinutes()
    return (if (minutes < 12 * 60) evening.plusDays(1) else evening).atStartOfDay().plusMinutes(minutes.toLong())
}

// BedtimeWidget
val Bedtime = screen("wellbeing_bedtime", "Bedtime", 492f, own = BEDTIME) { use ->
    card()
    val go = Duration.between(at.now, bedtime()).toMinutes().toInt()
    val bed = go <= 0 && go > -8 * 60
    val soon = go in 1..30
    val moon = disk(61f, 61f, 39f)
    val left = 22 + 78 * if (bed) 1.2f else if (soon) 0.5f else 0.3f
    val cut = Path().apply { addOval(left, 22 - 78 * 0.12f, left + 78 * 0.86f, 22 + 78 * 0.74f, Path.Direction.CW) }
    path(moon.apply { op(cut, Path.Op.DIFFERENCE) }, if (bed) colors.accent else colors.inner)
    val clock = at.clock(bedMinutes())
    val time = fit(clock, Type(54f, 260, 125, 100), 212f, 100f, 24f)
    text(clock, time, colors.text, 16f, 102f)
    val until = when {
        bed -> "Time to sleep"
        soon -> "Wind down · ${span(go)}"
        go < 0 || go > 16 * 60 -> "Tonight"
        else -> "In ${span(go)}"
    }
    text(until, Type(16f, 620, 92, 100), if (bed || soon) colors.accent else colors.subtext, 18f, 100 + time.height)

    // The last seven nights: up is late, down is early.
    val x = 236f
    val wide = 238f
    rect(x, 18f, wide, 204f, Rounding.LARGE, colors.pillBg)
    val middle = 18 + 91 + 4f
    val reach = 79f
    rect(x + 12, middle - 1, wide - 24, 2f, 1f, colors.subtext.fade(0.4f))
    val step = 18 + (wide - 24 - 7 * 18) / 6
    use.nights.forEachIndexed { i, last ->
        val at0 = x + 12 + i * step
        val morning = at.now.toLocalDate().minusDays(6L - i)
        val target = (if (bedMinutes() < 12 * 60) morning else morning.minusDays(1)).atStartOfDay().plusMinutes(bedMinutes().toLong())
        if (last == null) circle(at0 + 9, middle, 4f, colors.subtext.fade(0.4f)) else {
            val late = Duration.between(target, last).toMinutes()
            val swing = (late / 120f).coerceIn(-1f, 1f)
            val long = maxOf(18f, abs(swing) * reach)
            rect(at0, if (swing > 0) middle - long + 5 else middle - 5, 18f, long, 9f, if (late <= 15) colors.accent else colors.warning)
        }
        val day = morning.minusDays(1).format(DateTimeFormatter.ofPattern("EEEEE", at.locale)).uppercase(at.locale)
        text(day, Type(11f, 650, 110, 100), colors.subtext, at0 + 9, 216f, 0.5f, 1f)
    }
}

// VitalsWidget. Without a watch the phone only knows the steps, so they get the whole card, as in the original.
val Vitals = WidgetSpec(
    "wellbeing_vitals", "Steps", width = 492f, own = listOf(range("goal", "Goal", 8000, 1000, 30000, 500, " steps")),
    needs = setOf(Need.STEPS), requires = Need.STEPS, pace = Pace.NEWS, opens = Opens.NOTHING,
) {
    card()
    val steps = (at.status[Need.STEPS] ?: Need.STEPS.sample(at.now)).today
    val goal = set.int("goal")
    icon(Sym.directions_walk, 20f, colors.accent, 32f, 28f, 1)
    text("Steps today", Type(16f, 650, 100, 100), colors.subtext, 48f, 28f, 0f, 0.5f)
    text("%,d".format(at.locale, steps), Type(96f, 760, 40, 100), colors.text, 22f, 40f)
    text(
        if (steps >= goal) "Goal reached" else "%,d to go".format(at.locale, goal - steps), Type(16f, 620, 92, 100),
        if (steps >= goal) colors.accent else colors.subtext, 22f, 200f, 0f, 1f,
    )
    wavyBar(22f, 213f, 448f, steps.toFloat() / goal, colors.accent, colors.pillBg, 6f, 12f)
}

internal val GOAL = range("goal", "Goal", 8000, 1000, 30000, 500, " steps")

/** Today's steps on a card, with a bar towards the goal. */
val StepCard = WidgetSpec(
    "steps_card", "Steps", own = listOf(GOAL), needs = setOf(Need.STEPS), requires = Need.STEPS, pace = Pace.NEWS, opens = Opens.NOTHING,
) {
    card(Rounding.VERY_LARGE)
    val steps = (at.status[Need.STEPS] ?: Need.STEPS.sample(at.now)).today
    val share = (steps.toFloat() / set.int("goal")).coerceIn(0f, 1f)
    masked(rounded(18f, 18f, 204f, 72f, 24f)) {
        rect(18f, 18f, 204f, 72f, 0f, colors.pillFill)
        if (share > 0) rect(18f, 18f, 204f * share, 72f, 12f, colors.accent)
    }
    // The feet walk along with the bar.
    icon(Sym.directions_walk, 38f, if (share > 0.24f) colors.onAccent else colors.onPillFill, if (share > 0.24f) 18 + 204 * share - 26 else 18 + 204 * share + 28, 54f, 1)
    val figure = "%,d".format(at.locale, steps)
    text(figure, fit(figure, Type(58f, 780, 85, 100), 200f, 1000f, 26f), colors.text, 20f, 194f, 0f, 1f)
    val rest = set.int("goal") - steps
    val words = if (rest > 0) "${"%,d".format(at.locale, rest)} to go" else "Goal reached"
    text(words, fit(words, Type(18f, 600, 100, 100), 200f, 1000f, 12f), if (rest > 0) colors.subtext else colors.accent, 21f, 222f, 0f, 1f)
}

/** A thick ring of steps without a card. */
val StepDonut = WidgetSpec(
    "steps_donut", "Steps donut", own = listOf(GOAL), needs = setOf(Need.STEPS), requires = Need.STEPS, pace = Pace.NEWS, opens = Opens.NOTHING, flow = Flow.WHOLE,
) {
    val steps = (at.status[Need.STEPS] ?: Need.STEPS.sample(at.now)).today
    val share = (steps.toFloat() / set.int("goal")).coerceIn(0f, 1f)
    circle(cx, cy, 120f, tint(colors.card))
    ring(cx, cy, 97f, 40f, colors.pillFill)
    if (share > 0) arc(cx, cy, 97f, -90f, 360 * share, 40f, colors.accent)
    icon(Sym.directions_walk, 34f, colors.accent, cx, 88f, 1)
    val figure = "%,d".format(at.locale, steps)
    center(figure, fit(figure, Type(42f, 780, 85, 100), 132f, 1000f, 18f), colors.text, cx, 128f)
    center("steps", Type(16f, 550, 100, 100), colors.subtext, cx, 158f)
}

/** The steps on a ring around the feet. */
val StepRing = WidgetSpec(
    "steps_ring", "Steps ring", own = listOf(range("goal", "Goal", 8000, 1000, 30000, 500, " steps")),
    needs = setOf(Need.STEPS), requires = Need.STEPS, pace = Pace.NEWS, opens = Opens.NOTHING, flow = Flow.CENTRE,
) {
    card()
    val steps = (at.status[Need.STEPS] ?: Need.STEPS.sample(at.now)).today
    val share = steps.toFloat() / set.int("goal")
    progressRing(cx, cy, 212f, share, 18f, 16, true, colors.accent, colors.pillBg)
    badge(if (share >= 1) "Sunny" else "Cookie9Sided", cx - 30, 46f, 60f, colors.pillFill, Sym.directions_walk, 34f, colors.onPillFill)
    val figure = "%,d".format(at.locale, steps)
    center(figure, fit(figure, Type(44f, 780, 85, 100), 150f, 1000f, 20f), colors.text, cx, 134f)
    center("of ${"%,d".format(at.locale, set.int("goal"))}", Type(15f, 550, 100, 100), colors.subtext, cx, 168f)
}

/** Today's screen time with a face that has an opinion on it. */
val ScreenMood = screen("screen_mood", "Screen time mood", own = listOf(range("limit", "Too much from", 5, 1, 12, 1, " h"))) { use ->
    card(Rounding.VERY_LARGE)
    val minutes = use.total / 60
    val share = minutes / 60f / set.int("limit")
    val (face, words) = when {
        share < 0.35f -> Sym.sentiment_very_satisfied to "Well done"
        share < 0.7f -> Sym.sentiment_satisfied to "All good"
        share < 1f -> Sym.sentiment_neutral to "Enough for today?"
        else -> Sym.sentiment_dissatisfied to "Time for a walk"
    }
    val bad = share >= 1
    badge(if (bad) "Cookie4Sided" else "Sunny", 14f, 14f, 124f, if (bad) colors.warning else colors.accent, face, 72f, if (bad) colors.card else colors.onAccent, 0)
    val time = if (minutes >= 60) "${minutes / 60} h ${minutes % 60}" else "$minutes min"
    text(time, fit(time, Type(48f, 780, 85, 100), 200f, 1000f, 24f), colors.text, 20f, 202f, 0f, 1f)
    text(words, fit(words, Type(17f, 600, 100, 100), 200f, 1000f, 12f), colors.subtext, 21f, 224f, 0f, 1f)
}

// BreakWidget
val Break = screen("wellbeing_break", "Break", own = listOf(range("every", "Break every", 50, 10, 180, 5, " min"))) { use ->
    card()
    val minutes = Duration.between(use.since, at.now).toMinutes().toInt().coerceAtLeast(0)
    val progress = minutes / set.int("every").toFloat()
    val due = progress >= 1
    val big = Type(76f, 760, 60, 100)
    val line = 8 + big.ascent
    val wide = baseline("$minutes", big, if (due) colors.warning else colors.text, 15f, line)
    val small = Type(13f, 500, 100, 100, slnt = -10)
    val x = 21 + wide
    val words = wrap(if (due) "min · time for a break" else "min on screen", small, 222 - x, 3)
    words.forEachIndexed { i, word -> baseline(word, small, colors.subtext, x, line + (i - words.size + 1) * small.height * 0.9f) }
    repeat(5) { i ->
        val cell = rounded(18f + i * 42, 100f, 36f, 78f, if (due) JOINED else 18f)
        path(cell, colors.pillBg)
        val fill = (progress * 5 - i).coerceIn(0f, 1f)
        if (fill > 0) clipped(cell) { rect(18f + i * 42, 178 - 78 * fill, 36f, 78 * fill, 0f, if (due) colors.warning else colors.accent) }
    }
    button(
        18f, 190f, 204f, 36f, Sym.self_improvement, "I took a break", if (due) colors.warning else colors.pillBg,
        if (due) colors.contentOn(colors.warning) else colors.text, Action(Action.DESK, "pause:"), symbolSize = 18f, style = Type(15f, 600, 100, 100),
    )
}

// DayBalanceWidget
val DayBalance = screen(
    "wellbeing_day", "Day balance", 240f, 492f, own = listOf(range("waterGoal", "Glasses of water", 8, 1, 12, 1)) + BEDTIME, also = setOf(Need.WATER),
) { use ->
    card()
    val caption = Type(11f, 700, 120, 0, spacing = 1.2f)
    var y = 16f
    val title = at.now.format(DateTimeFormatter.ofPattern("EEEE, d MMM", at.locale)).replaceFirstChar { it.uppercase(at.locale) }
    text(title, fit(title, TITLE, 208f, 100f, 12f), colors.text, 16f, y)
    y += TITLE.height + 14
    text("SCREEN BY HOUR", caption, colors.subtext, 16f, y)
    y += caption.height + 6
    val cell = (208 - 4 * 5) / 6f
    val low = cell * 0.62f
    repeat(24) { hour ->
        val share = (use.hours[hour] / 3600f).coerceAtMost(1f)
        rect(
            16 + hour % 6 * (cell + 4), y + hour / 6 * (low + 4), cell, low, if (hour == at.hour24) low / 2 else JOINED,
            if (share > 0) mix(colors.accent, colors.pillBg, 0.25f + 0.75f * share) else colors.pillBg,
        )
    }
    y += 4 * low + 12 + 14
    text("TODAY VS 7-DAY AVERAGE", fit("TODAY VS 7-DAY AVERAGE", caption, 208f, 100f, 8f), colors.subtext, 16f, y)
    y += caption.height + 6
    val peak = maxOf(1, use.total, use.average)
    listOf(Triple("Today", use.total, true), Triple("Average", use.average, false)).forEach { (label, seconds, own) ->
        rect(16f, y, maxOf(30f, 208f * seconds / peak), 30f, 15f, if (own) colors.accent else colors.pillBg)
        val words = "$label  ${span(seconds / 60)}"
        val style = Type(13f, 650, 90, 100)
        // On a short bar the text runs over its end and has to be readable on both sides.
        text(words, style, colors.text, 28f, y + 15, 0f, 0.5f)
        if (own) clipped(rounded(16f, y, maxOf(30f, 208f * seconds / peak), 30f, 15f)) {
            rect(16f, y, 208f, 30f, 0f, colors.accent)
            text(words, style, colors.onAccent, 28f, y + 15, 0f, 0.5f)
        }
        y += 36
    }
    y += 8
    val water = (at.status[Need.WATER] ?: Need.WATER.sample(at.now)).on(at.now.toLocalDate())
    val goal = set.int("waterGoal")
    text("WATER · $water OF $goal", caption, colors.subtext, 16f, y)
    y += caption.height + 6
    val rows = (goal + 7) / 8
    repeat(goal) { i ->
        corners(16f + i % 8 * 18, y + 20 - (rows * 22 - 4) / 2f + i / 8 * 22, 14f, 18f, 3f, 3f, 7f, 7f, if (i < water) colors.pillFill else colors.pillBg)
    }
    button(184f, y, 40f, 40f, Sym.add, "", colors.pillFill, colors.onPillFill, Action(Action.DESK, "water:1"), "Add a glass of water", 20f)
    rect(16f, 432f, 208f, 44f, 22f, colors.pillBg)
    icon(Sym.bedtime, 20f, colors.accent, 40f, 454f, 1)
    text("Bed at ${at.clock(bedMinutes())}", Type(15f, 600, 100, 100), colors.text, 58f, 454f, 0f, 0.5f)
}
