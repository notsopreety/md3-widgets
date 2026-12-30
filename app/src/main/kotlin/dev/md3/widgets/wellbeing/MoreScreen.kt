package dev.md3.widgets.wellbeing

import dev.md3.widgets.engine.*
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/* More ways to see the time spent on the phone. */

private val DAILY = range("limit", "Your limit for a day", 4, 1, 12, 1, " h")
private val HERO = Type(56f, 820, 85, 100)

private fun Pen.minutes() = set.int("limit") * 60

/** The most used apps as stones, the first one the largest. */
val ScreenPebbles = screen("screen_pebbles", "App pebbles", 492f) { use ->
    pebble(0, 0f, 0f, 224f, 240f, tint(colors.card))
    icon(Sym.hourglass_top, 32f, colors.accent, 112f, 50f, 1)
    val total = short(use.total / 60)
    center(total, fit(total, HERO, 160f, 1000f, 20f), colors.text, 112f, 112f)
    center("on screen today", LABEL, colors.subtext, 112f, 160f)
    val places = listOf(floatArrayOf(232f, 0f, 146f, 130f), floatArrayOf(384f, 0f, 108f, 114f), floatArrayOf(232f, 136f, 118f, 104f), floatArrayOf(356f, 120f, 136f, 120f))
    val fills = listOf(colors.accent to colors.onAccent, colors.pillFill to colors.onPillFill, colors.highlight to colors.onHighlight, tint(colors.card) to colors.text)
    places.forEachIndexed { i, (x, y, w, h) ->
        val (fill, ink) = fills[i]
        pebble(i + 1, x, y, w, h, fill)
        val app = use.apps.getOrNull(i) ?: return@forEachIndexed
        appIcon(app, x + w / 2, y + h * 0.38f, 36f, ink)
        val time = short(app.seconds / 60)
        center(time, fit(time, Type(19f, 750, 92, 100), w - 34, 1000f, 10f), ink, x + w / 2, y + h * 0.72f)
    }
}

/** How much of the day's limit is gone, on a half circle. */
val ScreenGauge = screen("screen_gauge", "Limit gauge", own = listOf(DAILY), flow = Flow.CENTRE) { use ->
    card(Rounding.VERY_LARGE)
    val share = use.total / 60f / minutes()
    val hot = if (share >= 1) colors.warning else colors.accent
    val steps = 16
    repeat(steps) { i ->
        val on = share * steps > i
        arc(cx, 132f, 92f, 160 + i * 220f / steps + 1.5f, 220f / steps - 3, 22f, if (on) hot else colors.pillBg, round = false)
    }
    val left = minutes() - use.total / 60
    val words = short(abs(left))
    center(words, fit(words, Type(44f, 820, 85, 100), 130f, 1000f, 18f), colors.text, cx, 126f)
    center(if (left >= 0) "left today" else "over the limit", LABEL, if (left >= 0) colors.subtext else colors.warning, cx, 160f)
    center("${short(use.total / 60)} of ${set.int("limit")} h", SMALL.copy(size = 14f), colors.subtext, cx, 210f)
}

/** The hours of the day around a clock with 24 hours. */
val ScreenDial = screen("screen_dial", "Day dial", flow = Flow.CENTRE) { use ->
    card(Rounding.VERY_LARGE)
    val peak = maxOf(1200, use.hours.max())
    use.hours.forEachIndexed { hour, seconds ->
        val long = 34f * seconds / peak
        val angle = -90 + hour * 15f + 1.5f
        arc(cx, cy, 66f, angle, 12f, 6f, if (hour == at.hour24) colors.text else colors.pillBg, round = false)
        if (seconds > 0) arc(cx, cy, 72 + maxOf(4f, long) / 2, angle, 12f, maxOf(4f, long), if (hour == at.hour24) colors.accent else soft, round = false)
    }
    val total = short(use.total / 60)
    center(total, fit(total, Type(30f, 800, 85, 100), 104f, 1000f, 14f), colors.text, cx, cy - 6)
    center("today", SMALL.copy(size = 13f), colors.subtext, cx, cy + 20)
}

/** Today next to a usual day. */
val ScreenCompare = screen("screen_compare", "Today and usual") { use ->
    card(Rounding.VERY_LARGE)
    text("Screen time", LABEL, colors.subtext, 20f, 28f, 0f, 0.5f)
    val most = maxOf(use.total, use.average, 60)
    fun bar(y: Float, seconds: Int, label: String, fill: Int, ink: Int) {
        rect(16f, y, 208f, 66f, 26f, colors.pillBg)
        rect(16f, y, maxOf(60f, 208f * seconds / most), 66f, 26f, fill)
        text(label, SMALL.copy(size = 13f), ink, 32f, y + 20, 0f, 0.5f)
        val time = short(seconds / 60)
        text(time, fit(time, Type(25f, 780, 88, 100), 120f, 1000f, 12f), if (208f * seconds / most > 130) ink else colors.text, 31f, y + 44, 0f, 0.5f)
    }
    bar(50f, use.total, "Today", colors.accent, colors.onAccent)
    bar(122f, use.average, "Usual", colors.pillFill, colors.onPillFill)
    val by = (use.total - use.average) / 60
    val words = when { use.average == 0 -> "No earlier days yet"; abs(by) < 5 -> "Like most days"; by > 0 -> "${short(by)} more than usual"; else -> "${short(-by)} less so far" }
    text(words, fit(words, LABEL, 204f, 1000f, 11f), colors.text, 20f, 212f, 0f, 0.5f)
}

/** The app that took the most of the day. */
val ScreenTop = screen("screen_top", "Most used app") { use ->
    val app = use.apps.firstOrNull()
    card(Rounding.VERY_LARGE, colors.pillFill)
    if (app == null) return@screen Unit.also { center("Nothing yet today", LABEL, colors.onPillFill, cx, cy) }
    shape("Cookie12Sided", 16f, 16f, 104f, colors.accent)
    appIcon(app, 68f, 68f, 58f, colors.onAccent)
    text("${app.seconds * 100L / maxOf(1, use.total)}%", Type(28f, 780, 90, 100), colors.onPillFill, 220f, 44f, 1f, 0.5f)
    text("of today", SMALL.copy(size = 13f), colors.onPillFill, 220f, 70f, 1f, 0.5f, 0.8f)
    val time = short(app.seconds / 60)
    text(time, fit(time, HERO, 200f, 1000f, 20f), colors.onPillFill, 20f, 164f, 0f, 0.5f)
    text(elide(app.name, Type(19f, 650, 100, 100), 200f), Type(19f, 650, 100, 100), colors.onPillFill, 21f, 210f, 0f, 0.5f)
}

/** The day as a strip: the brighter an hour, the longer the phone was on. */
val ScreenStrip = screen("screen_strip", "Day strip", 492f, 120f) { use ->
    card(Rounding.VERY_LARGE)
    val total = short(use.total / 60)
    text(total, fit(total, Type(22f, 780, 90, 100), 200f, 1000f, 12f), colors.text, 22f, 25f, 0f, 0.5f)
    text("${use.unlocks} unlocks", LABEL, colors.subtext, 470f, 25f, 1f, 0.5f)
    val wide = 448f / 24
    use.hours.forEachIndexed { hour, seconds ->
        val now = hour == at.hour24
        val fill = if (seconds == 0) colors.pillBg else mix(colors.pillFill, colors.accent, (seconds / 2700f).coerceIn(0f, 1f))
        rect(22 + hour * wide + 1.5f, if (now) 44f else 48f, wide - 3, if (now) 44f else 36f, 7f, fill)
    }
    clockMarks(23f, 110f, 448f)
}

/** The day in a sentence. */
val ScreenSentence = screen("screen_sentence", "Screen time in words", 492f) { use ->
    card(Rounding.VERY_LARGE)
    val style = Type(31f, 720, 92, 100)
    val top = use.apps.firstOrNull()
    val time = span(use.total / 60)
    text("Today you spent", style, colors.subtext, 26f, 50f, 0f, 0.5f)
    text(time, style.copy(size = 42f, wght = 850), colors.accent, 25f, 98f, 0f, 0.5f)
    text(if (top == null) "on your phone." else "on your phone, mostly", style, colors.subtext, 26f, 146f, 0f, 0.5f)
    if (top != null) {
        appIcon(top, 48f, 194f, 40f, colors.accent)
        text(elide("in ${top.name}.", style, 380f), style, colors.text, 80f, 194f, 0f, 0.5f)
    }
}

/** A dot for every time the phone was picked up. */
val UnlockDots = screen("screen_unlock_dots", "Unlock dots") { use ->
    card(Rounding.VERY_LARGE)
    val end = 20 + text("${use.unlocks}", Type(46f, 820, 88, 100), colors.text, 20f, 42f, 0f, 0.5f)
    text(if (use.unlocks == 1) "unlock" else "unlocks", LABEL, colors.subtext, end + 8, 50f, 0f, 0.5f)
    val across = 10
    val step = 20f
    val room = 70
    repeat(room) { i ->
        val on = i < use.unlocks
        val last = i == use.unlocks - 1 || use.unlocks > room && i == room - 1
        circle(30 + i % across * step, 92 + i / across * 21f, if (last) 9f else 7f, if (last) colors.warning else if (on) colors.accent else colors.pillBg)
    }
}

/** What is left of the day's limit, in one line. */
val ScreenLeft = screen("screen_left", "Time left", 240f, 110f, own = listOf(DAILY)) { use ->
    val left = minutes() - use.total / 60
    val over = left < 0
    masked(rounded(0f, 0f, 240f, 110f, 46f)) {
        rect(0f, 0f, 240f, 110f, 0f, tint(colors.card))
        rect(0f, 0f, 240f * (left / minutes().toFloat()).coerceIn(0f, 1f), 110f, 0f, colors.pillFill)
    }
    val ink = if (over) colors.warning else colors.text
    icon(if (over) Sym.hourglass_bottom else Sym.hourglass_top, 34f, ink, 42f, 55f, 1)
    val time = short(abs(left))
    text(time, fit(time, Type(32f, 800, 88, 100), 140f, 1000f, 14f), ink, 74f, 44f, 0f, 0.5f)
    text(if (over) "over the limit" else "left today", LABEL, ink, 75f, 75f, 0f, 0.5f, 0.85f)
}

/** Seven days, a tick for each that stayed below the limit. */
val ScreenStreak = screen("screen_streak", "Days within limit", 492f, 120f, own = listOf(DAILY)) { use ->
    card(Rounding.VERY_LARGE)
    val letter = DateTimeFormatter.ofPattern("EEEEE", at.locale)
    val good = use.week.count { it in 1..minutes() * 60 }
    center("$good", Type(48f, 840, 88, 100), colors.accent, 58f, 50f)
    center(if (good == 1) "good day" else "good days", SMALL.copy(size = 14f), colors.subtext, 58f, 88f)
    use.week.forEachIndexed { i, seconds ->
        val x = 144f + i * 52
        val fine = seconds <= minutes() * 60
        if (seconds == 0) circle(x, 46f, 19f, colors.pillBg)
        else badge(if (fine) "Cookie9Sided" else "Circle", x - 21, 25f, 42f, if (fine) colors.accent else colors.pillBg, if (fine) Sym.check else Sym.close, 24f, if (fine) colors.onAccent else colors.subtext)
        center(at.now.toLocalDate().minusDays(6L - i).format(letter).uppercase(at.locale), LABEL, if (i == 6) colors.accent else colors.subtext, x, 90f)
    }
}

/** When the phone was put down on the last nights. */
val ScreenNights = screen("screen_nights", "Phone down at night", 492f) { use ->
    card(Rounding.VERY_LARGE)
    icon(Sym.bedtime, 28f, colors.accent, 36f, 34f, 1)
    text("Phone down at", LABEL, colors.subtext, 60f, 34f, 0f, 0.5f)
    val last = use.nights.lastOrNull()
    text(last?.let { at.clock(it.hour * 60 + it.minute) } ?: "–", Type(28f, 800, 90, 100), colors.text, 468f, 34f, 1f, 0.5f)
    // From eight in the evening to four in the morning.
    fun place(hour: Int, minute: Int) = ((hour + 4) % 24 + minute / 60f).let { if (it > 14) 0f else it }.coerceIn(0f, 8f) / 8
    for (hour in listOf(20, 0, 4)) {
        val y = 78 + 100 * place(hour, 0)
        rect(76f, y - 1, 392f, 2f, 1f, colors.pillBg)
        text(at.clock(hour * 60), SMALL, colors.subtext, 66f, y, 1f, 0.5f)
    }
    use.nights.takeLast(7).forEachIndexed { i, night ->
        val x = 106f + i * 55
        val new = i == 6
        if (night != null) circle(x, 78 + 100 * place(night.hour, night.minute), if (new) 14f else 11f, if (new) colors.accent else soft)
        center(at.now.toLocalDate().minusDays(6L - i).format(DateTimeFormatter.ofPattern("EEE", at.locale)).replace(".", ""), SMALL.copy(size = 13f), if (new) colors.accent else colors.subtext, x, 214f)
    }
}
