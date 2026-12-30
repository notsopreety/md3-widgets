package dev.md3.widgets.utility

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle
import java.time.ZoneId

/*
 * Ports of the shell's timer widgets (ii-p3drovfx, GPL-3.0). The original's name is given above
 * each one. While one runs, the launcher counts the digits; what moves slowly, such as the ring,
 * is drawn again each minute.
 */

private fun Pen.millis() = at.now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** "04:59", or "1:04:59" from an hour on; [pad] is for the minutes. */
private fun time(seconds: Long, pad: Int = 2): String {
    val minutes = (seconds / 60 % 60).toString()
    val rest = (seconds % 60).toString().padStart(2, '0')
    return if (seconds >= 3600) "${seconds / 3600}:${minutes.padStart(2, '0')}:$rest" else "${minutes.padStart(pad, '0')}:$rest"
}

/** Rounded up, as a timer does. */
private fun seconds(left: Long) = (left + 999) / 1000

// PomodoroWidget
val PomodoroTimer = about(
    "timer_pomodoro", "Pomodoro", Need.TIMERS, opens = Opens.TIMER, flow = Flow.CENTRE,
    own = listOf(
        range("focus", "Focus", 25, 5, 90, 5, " min"), range("break", "Break", 5, 1, 30, 1, " min"),
        range("longBreak", "Long break", 15, 5, 60, 5, " min"), range("cycles", "Rounds before it", 4, 1, 8, 1), toggle("wavyRing", "Wavy ring"),
    ),
    pace = Pace.MINUTE,
) { timers ->
    card()
    val plan = listOf("focus", "break", "longBreak", "cycles").map(set::int)
    // A phase that runs keeps the length it was started with.
    val one = timers.pomodoro.let { if (it.running) it else it.copy(plan = plan) }
    val left = one.left(millis())
    val progress = 1 - left.toFloat() / one.length
    val color = if (one.long) colors.success else if (one.rest) colors.highlight else colors.accent
    val content = if (one.rest) (if (one.long) colors.contentOn(color) else colors.onHighlight) else colors.onAccent
    val label = if (one.long) "Long break" else if (one.rest) "Break" else "Focus"
    val symbol = if (one.long) Sym.self_improvement else if (one.rest) Sym.coffee else Sym.psychiatry
    shape(if (one.long) "Flower" else if (one.rest) "SoftBurst" else "Cookie12Sided", 45f, 37f, 150f, color.alpha(0.16f), (one.round * 2 + (if (one.rest) 1 else 0) + progress) * 90)
    progressRing(120f, 120f, 224f, 1 - progress, 8f, 16, set.bool("wavyRing"), color, colors.pillBg)
    val small = Type(12f, 650, 100, 100)
    val wide = 20 + measure(label, small) + 20
    rect(120 - wide / 2, 44f, wide, 26f, 13f, color)
    icon(symbol, 16f, content, 120 - wide / 2 + 18, 57f, 1)
    text(label, small, content, 120 - wide / 2 + 30, 57f, 0f, 0.5f)
    val digits = Type(60f, if (one.running) 760 else 520, 40, 100, 144)
    if (one.running) ticking(time(seconds(left)), digits, colors.text, 120f, 72 + digits.ascent, one.end, down = true, centred = true)
    else text(time(seconds(left)), digits, colors.text, 120f, 72f, 0.5f)
    val rounds = one.plan[3]
    var x = 120 - ((rounds - 1) * 10 + 18) / 2f
    repeat(rounds) { i ->
        val w = if (i == one.round) 18f else 6f
        rect(x, 144f, w, 6f, 3f, if (i <= one.round) color else colors.pillBg)
        x += w + 4
    }
    val order = plan.joinToString(":")
    button(52f, 160f, 36f, 36f, Sym.restart_alt, "", colors.pillBg, colors.text, desk("pomodoro:reset:$order"), "Start over", 18f)
    button(
        94f, 160f, 52f, 36f, if (one.running) Sym.pause else Sym.play_arrow, "", color, content, desk("pomodoro:toggle:$order"), if (one.running) "Pause" else "Start",
        left = if (one.running) Rounding.SMALL else 18f,
    )
    button(152f, 160f, 36f, 36f, Sym.skip_next, "", colors.pillBg, colors.text, desk("pomodoro:skip:$order"), "Skip to the next phase", 18f)
}

// StopwatchWidget; hundredths only show while it stands
val StopwatchTimer = about("timer_stopwatch", "Stopwatch", Need.TIMERS, opens = Opens.TIMER, pace = Pace.MINUTE) { timers ->
    card()
    val watch = timers.stopwatch
    val time = watch.time(millis())
    val started = time > 0
    text("STOPWATCH", CAPTION, colors.subtext, 18f, 16f)
    if (watch.laps > 0) chip("Lap ${watch.laps}", 224f, 12f, colors.pillBg, colors.text)
    val shown = time(time / 1000)
    val base = Type(92f, if (watch.running) 760 else 560, 40, 100, 144)
    val style = if (time >= 3_600_000) base.copy(size = 66f) else base
    val line = 34 + style.ascent
    if (watch.running) ticking(shown, style, colors.text, 14f, line, millis() - time, down = false) else {
        val wide = baseline(shown, style, if (started) colors.text else colors.subtext, 14f, line)
        baseline((time / 10 % 100).toString().padStart(2, '0'), Type(22f), colors.accent, 16 + wide, line)
    }
    val fill = if (watch.running) colors.accent else if (started) colors.pillFill else colors.pillBg
    shape("Cookie9Sided", 16f, 140f, 84f, fill, time % 60_000 / 60_000f * 360)
    icon(if (watch.running) Sym.pause else Sym.play_arrow, 36f, if (watch.running) colors.onAccent else if (started) colors.onPillFill else colors.text, 58f, 182f, 1)
    zone(16f, 140f, 84f, 84f, desk("stopwatch:toggle"), if (watch.running) "Pause" else "Start")
    button(110f, 140f, 114f, 39f, Sym.flag, "Lap", colors.pillBg, colors.text, desk("stopwatch:lap"), symbolSize = 18f, on = watch.running)
    button(110f, 185f, 114f, 39f, Sym.restart_alt, "Reset", colors.pillBg, colors.text, desk("stopwatch:reset"), symbolSize = 18f, on = started && !watch.running)
}

// CountdownWidget
val CountdownTimer = about(
    "timer_countdown", "Timer", Need.TIMERS, opens = Opens.TIMER,
    own = listOf(
        range("preset1", "First preset", 1, 1, 120, 1, " min"), range("preset2", "Second preset", 5, 1, 120, 1, " min"),
        range("preset3", "Third preset", 10, 1, 120, 1, " min"), range("preset4", "Fourth preset", 25, 1, 120, 1, " min"),
    ),
    pace = Pace.MINUTE,
) { timers ->
    card()
    val now = millis()
    val one = timers.countdowns.firstOrNull { !it.finished } ?: timers.countdowns.firstOrNull()
    if (one == null) {
        text("TIMER", CAPTION, colors.subtext, 18f, 16f)
        text("Start a timer", TITLE.copy(size = 26f), colors.text, 18f, 40f)
        repeat(4) { i ->
            val minutes = set.int("preset${i + 1}")
            val x = 16f + i % 2 * 108
            val y = 92f + i / 2 * 70
            rect(x, y, 100f, 62f, Rounding.NORMAL, if (i == 0) colors.pillFill else colors.pillBg)
            center(if (minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m", Type(34f, 700, 60, 100, 72), if (i == 0) colors.onPillFill else colors.text, x + 50, y + 31)
            zone(x, y, 100f, 62f, desk("countdown:start:${minutes * 60}"), "Start $minutes minutes")
        }
        return@about
    }
    val left = one.left(now)
    val fill = if (one.finished) colors.warning else colors.accent
    val content = if (one.finished) colors.contentOn(colors.warning) else colors.onAccent
    val share = if (one.finished) 1f else (left / 1000f / one.seconds).coerceIn(0f, 1f)
    val top = 240 * (1 - share)
    val base = Type(84f, if (one.paused) 480 else 760, 40, 100, 144)
    val style = if (left >= 3_600_000) base.copy(size = 62f) else base
    val label = if (one.finished) "Time's up" else time(one.seconds.toLong(), 1)
    val runs = !one.paused && !one.finished
    fun readout(main: Int, sub: Int) {
        text(label, Type(15f, 600, 100, 100), sub, 18f, 16f)
        if (!runs) text(time(seconds(left), 1), style, main, 14f, 30f)
    }
    readout(colors.text, colors.subtext)
    clipped(rounded(0f, 0f, 240f, 240f, Rounding.LARGE)) {
        clipped(rounded(0f, top, 240f, 240 - top, 0f)) {
            rect(0f, top, 240f, 240 - top, 0f, fill)
            readout(content, content)
        }
    }
    // Counting digits have one colour: that of where most of them stand.
    if (runs) ticking(time(seconds(left), 1), style, if (top < 30 + style.height / 2) content else colors.text, 14f, 30 + style.ascent, one.end, down = true)
    val others = timers.countdowns.count { !it.finished && it != one }
    if (others > 0) chip("+$others", 224f, 12f, colors.pillBg, colors.text, room = 16f)
    val each = (208 - 12) / 3f
    // Low liquid leaves the keys on the bare card, where they need another colour to be seen.
    val high = top <= 184
    val on = if (high) content else colors.accent
    val key = on.alpha(0.18f)
    button(16f, 180f, each, 44f, if (one.finished) Sym.close else Sym.delete, "", key, on, desk("countdown:delete:${one.id}"), "Remove", 20f)
    button(
        22 + each, 180f, each, 44f, if (one.finished) Sym.replay else if (one.paused) Sym.play_arrow else Sym.pause, "", on, if (high) fill else colors.onAccent,
        desk("countdown:${if (one.finished) "restart" else "toggle"}:${one.id}"), if (one.finished) "Again" else if (one.paused) "Resume" else "Pause", 24f, left = if (runs) Rounding.SMALL else 22f,
    )
    button(28 + 2 * each, 180f, each, 44f, null, "+1:00", key, on, desk("countdown:add:${one.id}"), "One minute more", style = Type(16f, 650, 90, 100), on = !one.finished)
}
