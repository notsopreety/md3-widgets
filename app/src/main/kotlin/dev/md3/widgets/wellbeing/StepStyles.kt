package dev.md3.widgets.wellbeing

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Steps
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.choice

private fun steps(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), flow: Flow = Flow.SPREAD, draw: Pen.(Steps, Int) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = listOf(GOAL) + own, needs = setOf(Need.STEPS), requires = Need.STEPS, pace = Pace.NEWS, opens = Opens.NOTHING, flow = flow,
) { draw(at.status[Need.STEPS] ?: Need.STEPS.sample(at.now), set.int("goal")) }

/** A week of steps against the goal. */
val StepWeek = steps("steps_week", "Steps week", 492f) { steps, goal ->
    card(Rounding.VERY_LARGE)
    val days = steps.week.map { it ?: 0 }
    val reached = days.count { it >= goal }
    text("Steps", LABEL, colors.subtext, 24f, 22f)
    amount(count(steps.today), "", FIGURE, 23f, 88f, 170f)
    text("of ${count(goal)}", SMALL.copy(size = 14f), colors.subtext, 24f, 102f)
    badge(if (reached > 0) "Sunny" else "Circle", 20f, 176f, 44f, if (reached > 0) colors.accent else colors.pillBg, Sym.trophy, 22f, if (reached > 0) colors.onAccent else colors.subtext)
    val words = if (reached == 1) "1 day at goal" else "$reached days at goal"
    text(words, fit(words, LABEL, 124f, 1000f, 11f), colors.text, 72f, 198f, 0f, 0.5f)
    val peak = maxOf(goal * 5 / 4, days.max())
    pillars(days, peak, 206f, 26f, 262f, 162f, 8f, null) { if (days[it] >= goal) colors.accent else soft }
    goalLine(206f, 188 - 162f * goal / peak, 262f)
    weekdays(206f, 216f, 262f, 8f)
}

/** Where in the day the steps were. */
val StepHours = steps("steps_hours", "Steps by hour", 492f) { steps, goal ->
    card(Rounding.VERY_LARGE)
    badge("Cookie9Sided", 20f, 18f, 52f, colors.accent, Sym.directions_walk, 28f, colors.onAccent)
    val end = amount(count(steps.today), "steps", FIGURE.copy(size = 38f), 84f, 58f, 260f)
    val share = "${steps.today * 100L / goal}%"
    if (end < 390) text(share, Type(22f, 750, 90, 100), colors.accent, 468f, 45f, 1f, 0.5f)
    pillars(steps.hours, maxOf(500, steps.hours.max()), 24f, 88f, 444f, 104f, 4f, colors.pillBg) { if (it == at.hour24) colors.accent else soft }
    clockMarks(24f, 218f, 444f)
}

/** Steps in one line, the pill fills up to the goal. */
val StepPill = steps("steps_pill", "Steps pill", 240f, 110f) { steps, goal ->
    val share = (steps.today.toFloat() / goal).coerceIn(0f, 1f)
    masked(rounded(0f, 0f, width, height, 55f)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        if (share > 0) rect(0f, 0f, width * share, height, 0f, colors.pillFill)
    }
    badge("Cookie9Sided", 15f, 15f, 80f, colors.accent, Sym.directions_walk, 42f, colors.onAccent)
    val figure = count(steps.today)
    val ink = if (share > 0.7f) colors.onPillFill else colors.text
    text(figure, fit(figure, Type(32f, 780, 85, 100), 118f, 1000f, 14f), ink, 106f, 46f, 0f, 0.5f)
    text("steps", SMALL.copy(size = 14f), ink, 107f, 75f, 0f, 0.5f)
}

/** A shape that fills up with every step. */
val StepFill = steps(
    "steps_fill", "Steps shape", flow = Flow.WHOLE,
    own = listOf(choice("shape", "Shape", "Clover4Leaf", "Clover4Leaf" to "Clover", "Flower" to "Flower", "Cookie9Sided" to "Cookie", "Sunny" to "Sun", "Gem" to "Gem", "Circle" to "Circle")),
) { steps, goal ->
    val share = (steps.today.toFloat() / goal).coerceIn(0f, 1f)
    val outline = placed(Shapes.unit(set.choice("shape")), 4f, 4f, 232f)
    path(outline, tint(colors.card))
    clipped(outline) { rect(0f, 236 - 232 * share, 240f, 240f, 0f, colors.accent) }
    // The text is half in and half out of what has filled up.
    fun words(ink: Int) {
        icon(Sym.directions_walk, 38f, ink, cx, 72f, 1)
        val figure = count(steps.today)
        center(figure, fit(figure, FIGURE.copy(size = 44f), 164f, 1000f, 18f), ink, cx, 122f)
        center("${steps.today * 100L / goal}%", LABEL, ink, cx, 162f)
    }
    words(colors.text)
    if (share > 0) clipped(rounded(0f, 236 - 232 * share, 240f, 240f, 0f)) { words(colors.onAccent) }
}

/** Seven days, seven rings. */
val StepDays = steps("steps_days", "Step days", 492f, 110f, flow = Flow.CENTRE) { steps, goal ->
    card(55f)
    repeat(7) { i ->
        val x = 55f + i * 63.6f
        val n = steps.week[i] ?: 0
        val size = snugly(54f)
        if (n >= goal) {
            shape("Cookie9Sided", x - size / 2, 40 - size / 2, size, colors.accent)
            icon(Sym.check, size * 0.5f, colors.onAccent, x, 40f)
        } else {
            progressRing(x, 40f, size, n.toFloat() / goal, 7f, 7, false, if (i == 6) colors.accent else soft, colors.pillBg)
        }
        val day = at.now.toLocalDate().minusDays(6L - i).format(java.time.format.DateTimeFormatter.ofPattern("EEEEE", at.locale)).uppercase(at.locale)
        text(day, SMALL, if (i == 6) colors.accent else colors.subtext, x, 86f, 0.5f, 0.5f)
    }
}
