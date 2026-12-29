package dev.md3.widgets.wellbeing

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.range
import kotlin.math.abs

private val LIMIT = range("limit", "Too much from", 5, 1, 12, 1, " h")

/** Screen time of the last seven days. */
val ScreenWeek = screen("screen_week", "Screen time week", 492f) { use ->
    card(Rounding.VERY_LARGE)
    text("Screen time", LABEL, colors.subtext, 24f, 22f)
    amount(short(use.total / 60), "", FIGURE, 23f, 88f, 170f)
    val by = (use.total - use.average) / 60
    if (use.average > 0) {
        val words = if (abs(by) < 5) "Like most days" else "${short(abs(by))} ${if (by > 0) "above" else "below"} average"
        wrap(words, SMALL.copy(size = 14f), 150f, 2).forEachIndexed { i, line -> text(line, SMALL.copy(size = 14f), if (by > 5) colors.warning else colors.accent, 24f, 102f + i * 17) }
    }
    icon(Sym.lock_open, 20f, colors.accent, 34f, 206f, 1)
    text("${use.unlocks} unlocks", LABEL, colors.text, 50f, 206f, 0f, 0.5f)
    val peak = maxOf(use.week.max(), 3600)
    pillars(use.week, peak, 206f, 26f, 262f, 162f, 8f, colors.pillBg) { if (it == 6) colors.accent else soft }
    weekdays(206f, 216f, 262f, 8f)
}

/** Today, hour by hour. */
val ScreenHours = screen("screen_hours", "Screen time by hour", 492f) { use ->
    card(Rounding.VERY_LARGE)
    badge("Cookie7Sided", 20f, 18f, 52f, colors.pillFill, Sym.smartphone, 26f, colors.onPillFill)
    text("Screen time today", LABEL, colors.subtext, 84f, 44f, 0f, 0.5f)
    val total = short(use.total / 60)
    text(total, fit(total, FIGURE.copy(size = 40f), 200f, 1000f, 18f), colors.text, 468f, 44f, 1f, 0.5f)
    pillars(use.hours, maxOf(1800, use.hours.max()), 24f, 88f, 444f, 104f, 4f, colors.pillBg) { if (it == at.hour24) colors.accent else soft }
    clockMarks(24f, 218f, 444f)
}

/** The three apps that took the most of the day. */
val ScreenApps = screen("screen_apps", "Top apps") { use ->
    card(Rounding.VERY_LARGE)
    val apps = use.apps.take(3)
    val most = maxOf(1, apps.firstOrNull()?.seconds ?: 1)
    val total = short(use.total / 60)
    text("Today", LABEL, colors.subtext, 20f, 30f, 0f, 0.5f)
    text(total, fit(total, Type(20f, 750, 90, 100), 130f, 1000f, 12f), colors.accent, 220f, 30f, 1f, 0.5f)
    apps.forEachIndexed { i, app ->
        val y = 54f + i * 58
        rect(16f, y, 208f, 52f, 18f, colors.pillBg)
        rect(16f, y, maxOf(52f, 208f * app.seconds / most), 52f, 18f, if (i == 0) colors.pillFill else colors.surfaceVariant)
        val ink = if (i == 0) colors.onPillFill else colors.text
        appIcon(app, 42f, y + 26, 30f, ink)
        val time = short(app.seconds / 60)
        val wide = measure(time, LABEL.copy(size = 14f))
        text(elide(app.name, LABEL, 142 - wide), LABEL, ink, 66f, y + 26, 0f, 0.5f)
        text(time, LABEL.copy(size = 14f), colors.text, 214f, y + 26, 1f, 0.5f)
    }
    if (apps.isEmpty()) center("Nothing yet today", LABEL, colors.subtext, cx, 140f)
}

/** The apps of the day as bubbles, the larger the longer. */
val ScreenBubbles = screen("screen_bubbles", "App bubbles", flow = Flow.CENTRE) { use ->
    card(Rounding.VERY_LARGE)
    val places = listOf(Triple(88f, 92f, 72f), Triple(178f, 166f, 52f), Triple(186f, 62f, 40f), Triple(72f, 192f, 34f), Triple(124f, 214f, 18f))
    val fills = listOf(colors.accent, colors.pillFill, colors.highlight, colors.pillFill, colors.pillBg)
    val inks = listOf(colors.onAccent, colors.onPillFill, colors.onHighlight, colors.onPillFill, colors.text)
    val shapes = listOf("Cookie9Sided", "Circle", "Clover8Leaf", "Circle", "Circle")
    val most = maxOf(1, use.apps.firstOrNull()?.seconds ?: 1)
    places.forEachIndexed { i, (x, y, radius) ->
        val app = use.apps.getOrNull(i)
        if (app == null) return@forEachIndexed circle(x, y, radius * 0.7f, colors.pillBg)
        val r = radius * (0.72f + 0.28f * app.seconds / most * (if (i == 0) 1f else 1.6f)).coerceAtMost(1f)
        shape(shapes[i], x - r, y - r, r * 2, fills[i])
        val named = i < 3
        appIcon(app, x, if (named) y - r * 0.2f else y, r * if (named) 0.72f else 1.05f, inks[i])
        if (named) text(short(app.seconds / 60), fit(short(app.seconds / 60), Type(r * 0.32f, 750, 90, 100), r * 1.4f, 1000f, 8f), inks[i], x, y + r * 0.48f, 0.5f, 0.5f)
    }
}

/** Screen time in one line. */
val ScreenPill = screen("screen_pill", "Screen time pill", 240f, 110f, own = listOf(LIMIT)) { use ->
    card(55f)
    val share = use.total / 3600f / set.int("limit")
    progressRing(55f, 55f, snugly(86f), share, 9f, 9, true, if (share >= 1) colors.warning else colors.accent, colors.pillBg)
    icon(Sym.smartphone, 30f, colors.text, 55f, 55f, 1)
    val time = short(use.total / 60)
    text(time, fit(time, Type(30f, 780, 85, 100), 118f, 1000f, 14f), colors.text, 108f, 46f, 0f, 0.5f)
    text("on screen", SMALL.copy(size = 14f), colors.subtext, 109f, 74f, 0f, 0.5f)
}

/** A shape that fills up while the phone is in use. */
val ScreenFill = screen(
    "screen_fill", "Screen time shape", flow = Flow.WHOLE,
    own = listOf(LIMIT, choice("shape", "Shape", "Cookie9Sided", "Cookie9Sided" to "Cookie", "Clover4Leaf" to "Clover", "Flower" to "Flower", "Puffy" to "Puffy", "Gem" to "Gem", "Circle" to "Circle")),
) { use ->
    val share = (use.total / 3600f / set.int("limit")).coerceIn(0f, 1f)
    val outline = placed(Shapes.unit(set.choice("shape")), 4f, 4f, 232f)
    path(outline, tint(colors.card))
    clipped(outline) { rect(0f, 236 - 232 * share, 240f, 240f, 0f, if (share >= 1) colors.warning else colors.pillFill) }
    val ink = if (share >= 1) colors.contentOn(colors.warning) else if (share > 0.5f) colors.onPillFill else colors.text
    icon(Sym.hourglass_top, 34f, ink, cx, 74f, 1)
    val time = short(use.total / 60)
    center(time, fit(time, FIGURE.copy(size = 42f), 160f, 1000f, 18f), ink, cx, 122f)
    center("of ${set.int("limit")} h", LABEL, ink, cx, 160f)
}

/** How often the phone was unlocked. */
val ScreenUnlocks = screen("screen_unlocks", "Unlocks", flow = Flow.CENTRE) { use ->
    card(Rounding.VERY_LARGE)
    shape("SoftBurst", 28f, 16f, 184f, colors.pillFill)
    icon(Sym.lock_open, 30f, colors.onPillFill, cx, 68f, 1)
    center("${use.unlocks}", fit("${use.unlocks}", Type(62f, 820, 80, 100), 110f, 1000f, 20f), colors.onPillFill, cx, 114f)
    val between = if (use.unlocks > 0) (at.now.hour * 60 + at.now.minute) / use.unlocks else 0
    val words = if (use.unlocks == 0) "Not unlocked today" else if (between < 1) "unlocks today" else "every ${span(between)}"
    center(words, fit(words, LABEL, 200f, 1000f, 11f), colors.subtext, cx, 220f)
}

/** The day as one bar, cut into the apps that filled it. */
val ScreenSplit = screen("screen_split", "Screen time split", 492f) { use ->
    card(Rounding.VERY_LARGE)
    amount(short(use.total / 60), "today", FIGURE, 23f, 62f, 320f)
    text("${use.unlocks} unlocks", LABEL, colors.subtext, 468f, 46f, 1f, 0.5f)
    val top = use.apps.take(4)
    val sum = maxOf(1, use.total, use.apps.sumOf { it.seconds })
    val fills = listOf(colors.accent, soft, colors.highlight, colors.pillFill)
    val rest = sum - top.sumOf { it.seconds }
    val parts = (top.map { it.seconds } + rest).map { maxOf(it / sum.toFloat(), if (it > 0) 0.05f else 0f) }
    val whole = parts.sum()
    var x = 24f
    parts.forEachIndexed { i, part ->
        if (part <= 0) return@forEachIndexed
        val wide = 444 * part / whole
        rect(x, 84f, maxOf(4f, wide - 4), 48f, if (i == 0) 16f else JOINED, fills.getOrElse(i) { colors.pillBg })
        x += wide
    }
    top.forEachIndexed { i, app ->
        val left = 24f + i % 2 * 226
        val y = 160f + i / 2 * 38
        rect(left, y - 9, 18f, 18f, 7f, fills[i])
        val time = short(app.seconds / 60)
        val wide = measure(time, LABEL.copy(wght = 750))
        text(elide(app.name, LABEL, 182 - wide), LABEL, colors.text, left + 26, y, 0f, 0.5f)
        text(time, LABEL.copy(wght = 750), colors.subtext, left + 214, y, 1f, 0.5f)
    }
}

/** A round thing in a tile that may be lower than the design. */
internal fun Pen.snugly(size: Float) = size * minOf(1f, ease.kx, ease.ky)
