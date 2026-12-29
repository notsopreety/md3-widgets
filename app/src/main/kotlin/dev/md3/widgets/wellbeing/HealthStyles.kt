package dev.md3.widgets.wellbeing

import android.graphics.Path
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Health
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sleep
import dev.md3.widgets.engine.Stage
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.range
import java.time.Duration
import java.util.Locale
import kotlin.math.roundToInt

private fun health(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), flow: Flow = Flow.SPREAD,
    also: Set<Need<*>> = emptySet(), draw: Pen.(Health) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, needs = also + Need.HEALTH, requires = Need.HEALTH, pace = Pace.NEWS, opens = Opens.HEALTH, flow = flow,
) { draw(at.status[Need.HEALTH] ?: Need.HEALTH.sample(at.now)) }

private val MOVE = range("moveGoal", "Exercise a day", 30, 10, 180, 5, " min")
private val BURN = range("burnGoal", "Active calories a day", 400, 100, 2000, 50, " kcal")
private val SLEEP = range("sleepGoal", "Sleep", 8, 4, 12, 1, " h")
private val UNITS = choice("miles", "Distance in", "auto", "auto" to "As usual here", "km" to "Kilometres", "mi" to "Miles")
private val POUNDS = choice("pounds", "Weight in", "auto", "auto" to "As usual here", "kg" to "Kilograms", "lb" to "Pounds")

private fun Pen.imperial() = at.locale.country in setOf("US", "LR", "MM")

private fun Pen.miles() = set.choice("miles").let { it == "mi" || it == "auto" && (imperial() || at.locale.country == Locale.UK.country) }

private fun Pen.distance(meters: Int): Pair<String, String> {
    val miles = miles()
    val far = meters / if (miles) 1609.344f else 1000f
    return (if (far >= 100) "%.0f" else "%.1f").format(at.locale, far) to if (miles) "mi" else "km"
}

/** What was burned by moving or, where only that is known, all in all. */
private fun energy(health: Health) = health.today.run { active ?: burned }

private fun energyLabel(health: Health) = if (health.today.active == null && health.today.burned != null) "kcal in all" else "active kcal"

private class Goal(val symbol: Char, val value: Int, val goal: Int, val label: String, val color: Int)

private fun Pen.goals(health: Health) = listOf(
    Goal(Sym.directions_walk, health.today.steps ?: 0, set.int("goal"), "steps", colors.accent),
    Goal(Sym.local_fire_department, energy(health) ?: 0, set.int("burnGoal"), "kcal", colors.highlight),
    Goal(Sym.fitness_center, health.today.exercise ?: 0, set.int("moveGoal"), "min", soft),
)

private fun Pen.goalRings(goals: List<Goal>, x: Float, y: Float, outer: Float) = goals.forEachIndexed { i, goal ->
    val thick = outer * 0.2f
    val radius = outer - thick / 2 - i * (thick + outer * 0.05f)
    val share = (goal.value.toFloat() / goal.goal).coerceIn(0f, 1f)
    ring(x, y, radius, thick, colors.pillBg)
    if (share > 0) arc(x, y, radius, -90f, 360 * share, thick, goal.color)
}

/** Steps, calories and exercise as rings to close. */
val HealthRings = health("health_rings", "Activity rings", own = listOf(GOAL, BURN, MOVE), flow = Flow.CENTRE) { health ->
    card(Rounding.VERY_LARGE)
    goalRings(goals(health), cx, cy, 104f)
    icon(if (goals(health).all { it.value >= it.goal }) Sym.trophy else Sym.directions_run, 36f, colors.accent, cx, cy, 1)
}

/** The rings with their figures. */
val HealthRingsWide = health("health_rings_wide", "Activity rings, wide", 492f, own = listOf(GOAL, BURN, MOVE)) { health ->
    card(Rounding.VERY_LARGE)
    val goals = goals(health)
    goalRings(goals, 122f, 120f, snugly(100f))
    goals.forEachIndexed { i, goal ->
        val y = 52f + i * 68
        rect(246f, y - 25, 50f, 50f, 18f, goal.color)
        icon(goal.symbol, 28f, colors.contentOn(goal.color), 271f, y, 1)
        amount(count(goal.value), goal.label, Type(30f, 780, 85, 100), 308f, y + 3, 162f)
        text("of ${count(goal.goal)}", SMALL.copy(size = 13f), colors.subtext, 309f, y + 15, 0f, 0.5f)
    }
}

/** The last heartbeat a watch has told, on a heart. */
val HeartRate = health("health_heart", "Heart rate", flow = Flow.CENTRE) { health ->
    val pulse = health.pulse ?: return@health notice(Missing(Sym.cardiology, "No heart rate yet"))
    card(Rounding.VERY_LARGE)
    shape("Heart", 36f, 12f, 168f, colors.accent)
    center("${pulse.bpm}", Type(56f, 820, 80, 100), colors.onAccent, cx, 88f)
    center("bpm", LABEL, colors.onAccent, cx, 124f)
    val today = health.today
    val words = if (today.low != null && today.high != null) "${today.low}–${today.high} today" else "at ${at.clock(pulse.at.hour * 60 + pulse.at.minute)}"
    center(words, LABEL, colors.text, cx, 194f)
    val ago = Duration.between(pulse.at, at.now).toMinutes().toInt().coerceAtLeast(0)
    val since = health.today.resting?.let { "$it at rest" } ?: if (ago < 5) "just now" else "${span(ago)} ago"
    center(since, SMALL.copy(size = 14f), colors.subtext, cx, 216f)
}

/** The pulse through the day. */
val HeartDay = health("health_heart_day", "Heart rate today", 492f) { health ->
    if (health.pulses.all { it == 0 } && health.pulse == null) return@health notice(Missing(Sym.cardiology, "No heart rate yet"))
    card(Rounding.VERY_LARGE)
    badge("Heart", 18f, 16f, 60f, colors.accent, Sym.cardiology, 26f, colors.onAccent)
    amount("${health.pulse?.bpm ?: health.pulses.last { it > 0 }}", "bpm", FIGURE.copy(size = 42f), 90f, 62f, 180f)
    val today = health.today
    val range = listOfNotNull(if (today.low != null && today.high != null) "${today.low}–${today.high}" else null, today.resting?.let { "$it at rest" })
    range.forEachIndexed { i, words -> text(words, LABEL, if (i == 0) colors.text else colors.subtext, 468f, if (range.size == 1) 46f else 35f + i * 21, 1f, 0.5f) }
    val known = health.pulses.filter { it > 0 }
    if (known.isNotEmpty()) {
        val low = known.min() - 8
        val high = maxOf(known.max() + 4, low + 40)
        fun place(hour: Int) = 24 + 444 * (hour + 0.5f) / 24 to 192 - 98f * (health.pulses[hour] - low) / (high - low)
        // One line for every stretch without a gap.
        val parts = (0..23).filter { health.pulses[it] > 0 }.fold(listOf<List<Int>>()) { all, hour ->
            if (all.isNotEmpty() && all.last().last() == hour - 1) all.dropLast(1) + listOf(all.last() + hour) else all + listOf(listOf(hour))
        }
        for (part in parts) {
            val spots = part.map(::place)
            if (spots.size == 1) {
                circle(spots[0].first, spots[0].second, 4f, colors.accent)
                continue
            }
            val line = Path().apply {
                moveTo(spots[0].first, spots[0].second)
                spots.zipWithNext { a, b -> cubicTo((a.first + b.first) / 2, a.second, (a.first + b.first) / 2, b.second, b.first, b.second) }
            }
            path(Path(line).apply { lineTo(spots.last().first, 196f); lineTo(spots.first().first, 196f); close() }, colors.accent.fade(0.18f))
            stroke(line, 5f, colors.accent)
        }
        val (x, y) = place(health.pulses.indexOfLast { it > 0 })
        circle(x, y, 9f, colors.card)
        circle(x, y, 6f, colors.accent)
    }
    clockMarks(24f, 222f, 444f)
}

private fun Pen.stageColor(stage: Stage) = when (stage) {
    Stage.AWAKE -> colors.warning
    Stage.REM -> colors.highlight
    Stage.LIGHT -> soft
    Stage.DEEP -> colors.accent
}

private fun Pen.clockOf(time: java.time.LocalDateTime) = at.clock(time.hour * 60 + time.minute)

/** Last night, from falling asleep to waking up. */
val SleepNight = health("health_sleep_night", "Last night", 492f) { health ->
    val night = health.night ?: return@health notice(Missing(Sym.bedtime, "No sleep recorded last night"))
    card(Rounding.VERY_LARGE)
    amount(short(night.minutes), "asleep", FIGURE.copy(size = 42f), 23f, 58f, 270f)
    text("${clockOf(night.from)} – ${clockOf(night.to)}", LABEL, colors.subtext, 468f, 44f, 1f, 0.5f)
    val whole = Duration.between(night.from, night.to).toMinutes().toFloat().coerceAtLeast(1f)
    if (night.phases.isEmpty()) {
        rect(24f, 96f, 444f, 68f, 24f, colors.accent)
        icon(Sym.bedtime, 34f, colors.onAccent, cx, 130f, 1)
    } else for (phase in night.phases) {
        val x = 24 + 444 * Duration.between(night.from, phase.from).toMinutes() / whole
        val wide = 444 * phase.minutes / whole
        rect(x, 80f + phase.stage.ordinal * 27, maxOf(3f, wide - 1.5f), 24f, 7f, stageColor(phase.stage))
    }
    if (night.phases.isNotEmpty()) Stage.entries.forEachIndexed { i, stage ->
        val x = 24f + i * 113
        circle(x + 6, 214f, 6f, stageColor(stage))
        val words = "${stage.name.lowercase().replaceFirstChar(Char::uppercase).replace("Rem", "REM")} ${short(night.of(stage))}"
        text(words, fit(words, SMALL.copy(size = 13f), 92f, 1000f, 8f), colors.text, x + 17, 214f, 0f, 0.5f)
    }
}

/** Seven nights against the goal. */
val SleepWeek = health("health_sleep_week", "Sleep week", 492f, own = listOf(SLEEP)) { health ->
    val nights = health.nights.map { it?.minutes ?: 0 }
    val known = nights.filter { it > 0 }
    if (known.isEmpty()) return@health notice(Missing(Sym.bedtime, "No sleep recorded this week"))
    card(Rounding.VERY_LARGE)
    val goal = set.int("sleepGoal") * 60
    text("Sleep", LABEL, colors.subtext, 24f, 22f)
    val average = known.average().roundToInt()
    amount(short(average), "", FIGURE, 23f, 88f, 170f)
    text("a night on average", SMALL.copy(size = 14f), colors.subtext, 24f, 102f)
    icon(Sym.bedtime, 22f, colors.accent, 35f, 205f, 1)
    val last = health.night?.let { "Last: ${short(it.minutes)}" } ?: "Last: none"
    text(last, fit(last, LABEL, 138f, 1000f, 11f), colors.text, 54f, 205f, 0f, 0.5f)
    val peak = maxOf(goal * 9 / 8, nights.max())
    pillars(nights, peak, 206f, 26f, 262f, 162f, 8f, null) { if (nights[it] >= goal * 15 / 16) colors.accent else soft }
    goalLine(206f, 188 - 162f * goal / peak, 262f)
    weekdays(206f, 216f, 262f, 8f)
}

/** Last night on a ring around the moon. */
val SleepRing = health("health_sleep_ring", "Sleep ring", own = listOf(SLEEP), flow = Flow.CENTRE) { health ->
    card()
    val night: Sleep? = health.night
    val goal = set.int("sleepGoal")
    progressRing(cx, cy, 212f, (night?.minutes ?: 0) / 60f / goal, 18f, 14, true, colors.accent, colors.pillBg)
    badge("Puffy", cx - 32, 42f, 64f, colors.pillFill, Sym.bedtime, 34f, colors.onPillFill)
    val words = night?.let { short(it.minutes) } ?: "–"
    center(words, fit(words, FIGURE.copy(size = 38f), 150f, 1000f, 18f), colors.text, cx, 134f)
    center(if (night == null) "not recorded" else "of $goal h", LABEL, colors.subtext, cx, 166f)
}

/** Six figures at once. */
val HealthTiles = health("health_tiles", "Health at a glance", 492f, own = listOf(UNITS)) { health ->
    card(Rounding.VERY_LARGE)
    val today = health.today
    val (far, unit) = distance(today.meters ?: 0)
    val tiles = listOf(
        Triple(Sym.directions_walk, today.steps?.let { count(it) }, "steps"),
        Triple(Sym.route, today.meters?.let { far }, unit),
        Triple(Sym.local_fire_department, energy(health)?.let { count(it) }, energyLabel(health)),
        Triple(Sym.cardiology, health.pulse?.let { "${it.bpm}" }, "bpm"),
        Triple(Sym.bedtime, health.night?.let { short(it.minutes) }, "asleep"),
        if (today.floors != null) Triple(Sym.floor, "${today.floors}", "floors") else Triple(Sym.fitness_center, today.exercise?.let { "$it" }, "min exercise"),
    )
    tiles.forEachIndexed { i, (symbol, value, label) ->
        val x = 14f + i % 3 * 157
        val y = 14f + i / 3 * 108
        val strong = i == 0 || i == 4
        val ink = if (strong) colors.onPillFill else colors.text
        rect(x, y, 150f, 104f, Rounding.LARGE, if (strong) colors.pillFill else colors.pillBg)
        icon(symbol, 26f, if (strong) ink else colors.accent, x + 26, y + 27, 1)
        text(value ?: "–", fit(value ?: "–", Type(28f, 780, 85, 100), 126f, 1000f, 14f), ink, x + 13, y + 61, 0f, 0.5f)
        text(label, SMALL.copy(size = 13f), if (strong) ink else colors.subtext, x + 14, y + 87, 0f, 0.5f)
    }
}

/** How far the user has come today. */
val Distance = health("health_distance", "Distance", own = listOf(UNITS)) { health ->
    card(Rounding.VERY_LARGE)
    val (far, unit) = distance(health.today.meters ?: 0)
    badge("Pill", 16f, 14f, 92f, colors.accent, Sym.route, 44f, colors.onAccent)
    amount(far, unit, FIGURE.copy(size = 56f), 20f, 168f, 200f)
    val whole = health.days.sumOf { it.meters ?: 0 }
    val (sum, same) = distance(whole)
    val words = "$sum $same in 7 days"
    text(words, fit(words, LABEL, 200f, 1000f, 11f), colors.subtext, 21f, 208f, 0f, 0.5f)
}

/** Calories on a flame-coloured burst. */
val Calories = health("health_calories", "Calories", own = listOf(BURN), flow = Flow.CENTRE) { health ->
    card(Rounding.VERY_LARGE)
    val burned = energy(health) ?: 0
    val label = energyLabel(health)
    val share = burned.toFloat() / set.int("burnGoal")
    shape("Cookie12Sided", 22f, 14f, 196f, colors.pillFill)
    icon(Sym.local_fire_department, 46f, colors.onPillFill, cx, 70f, 1)
    center(count(burned), fit(count(burned), Type(48f, 820, 80, 100), 140f, 1000f, 20f), colors.onPillFill, cx, 122f)
    center(label, LABEL.copy(size = 14f), colors.onPillFill, cx, 158f)
    // Against all calories the goal says nothing.
    if (health.today.active != null) center("${(share * 100).roundToInt()}% of ${count(set.int("burnGoal"))}", LABEL, colors.subtext, cx, 223f)
}

/** Which days had exercise. */
val Exercise = health("health_exercise", "Exercise", own = listOf(MOVE)) { health ->
    card(Rounding.VERY_LARGE)
    val goal = set.int("moveGoal")
    val days = health.days.map { it.exercise ?: 0 }
    text("Exercise", LABEL, colors.subtext, 20f, 30f, 0f, 0.5f)
    icon(Sym.fitness_center, 26f, colors.accent, 206f, 30f, 1)
    amount("${days.last()}", "min", FIGURE.copy(size = 52f), 19f, 96f, 200f)
    text("${short(days.sum())} in 7 days", LABEL, colors.subtext, 20f, 118f, 0f, 0.5f)
    days.forEachIndexed { i, minutes ->
        val x = 34f + i * 28.7f
        val size = snugly(26f)
        if (minutes >= goal) shape("Sunny", x - size / 2, 166 - size / 2, size, colors.accent)
        else circle(x, 166f, if (minutes > 0) size * 0.42f else size * 0.25f, if (minutes > 0) soft else colors.pillBg)
    }
    weekdays(20f, 214f, 200f, 0f)
}

/** The newest weight, with the oxygen in the blood if a watch measures it. */
val Body = health("health_body", "Weight and oxygen", own = listOf(POUNDS)) { health ->
    card(Rounding.VERY_LARGE)
    val pounds = set.choice("pounds").let { it == "lb" || it == "auto" && imperial() }
    val weight = health.grams?.let { "%.1f".format(at.locale, it / if (pounds) 453.592f else 1000f) }
    rect(14f, 14f, 212f, 102f, Rounding.LARGE, colors.pillFill)
    icon(Sym.monitor_weight, 32f, colors.onPillFill, 44f, 65f, 1)
    text(weight ?: "–", fit(weight ?: "–", Type(38f, 780, 85, 100), 104f, 1000f, 16f), colors.onPillFill, 74f, 65f, 0f, 0.5f)
    text(if (pounds) "lb" else "kg", LABEL, colors.onPillFill, 212f, 67f, 1f, 0.5f)
    rect(14f, 124f, 212f, 102f, Rounding.LARGE, colors.pillBg)
    icon(Sym.spo2, 32f, colors.accent, 44f, 175f, 1)
    val air = health.oxygen?.let { "$it%" } ?: "–"
    text(air, Type(38f, 780, 85, 100), colors.text, 74f, 175f, 0f, 0.5f)
    text("O₂", LABEL, colors.subtext, 212f, 177f, 1f, 0.5f)
}

/** Movement, heart, sleep and screen time in one tall view. */
val HealthDayTall = health("health_day", "Health day", 240f, 492f, own = listOf(GOAL, SLEEP, UNITS), also = setOf(Need.SCREEN)) { health ->
    card(Rounding.VERY_LARGE)
    val steps = health.today.steps ?: 0
    progressRing(cx, 106f, snugly(180f), steps.toFloat() / set.int("goal"), 16f, 14, true, colors.accent, colors.pillBg)
    icon(Sym.directions_walk, 30f, colors.accent, cx, 72f, 1)
    center(count(steps), fit(count(steps), Type(36f, 780, 85, 100), 124f, 1000f, 16f), colors.text, cx, 108f)
    val (far, unit) = distance(health.today.meters ?: 0)
    center(if (health.today.meters != null) "$far $unit" else "steps", LABEL.copy(size = 14f), colors.subtext, cx, 136f)
    val screen = at.status[Need.SCREEN]
    val rows = listOf(
        Triple(Sym.cardiology, health.pulse?.let { "${it.bpm} bpm" }, "Heart"),
        Triple(Sym.bedtime, health.night?.let { short(it.minutes) }, "Sleep"),
        Triple(Sym.local_fire_department, energy(health)?.let { "${count(it)} kcal" }, "Energy"),
        Triple(Sym.smartphone, screen?.let { short(it.total / 60) }, "Screen"),
    )
    rows.forEachIndexed { i, (symbol, value, label) ->
        val y = 208f + i * 68
        val strong = i == 1
        val ink = if (strong) colors.onPillFill else colors.text
        rect(14f, y, 212f, 62f, 22f, if (strong) colors.pillFill else colors.pillBg)
        icon(symbol, 26f, if (strong) ink else colors.accent, 40f, y + 31, 1)
        text(label, SMALL.copy(size = 13f), if (strong) ink else colors.subtext, 64f, y + 31, 0f, 0.5f)
        text(value ?: "–", fit(value ?: "–", Type(20f, 750, 90, 100), 104f, 1000f, 11f), ink, 214f, y + 31, 1f, 0.5f)
    }
}
