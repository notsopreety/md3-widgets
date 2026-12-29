package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.SecondHand
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/* The hands and dials several of the shell's clocks share (its HourHand, MinuteHand, SecondHand…). */

internal val HOUR_HANDS = arrayOf("classic" to "Classic", "fill" to "Filled", "hollow" to "Hollow", "hide" to "Hidden")
internal val MINUTE_HANDS =
    arrayOf("thin" to "Thin", "medium" to "Medium", "bold" to "Bold", "classic" to "Classic", "hide" to "Hidden")
internal val SECOND_HANDS = arrayOf("hide" to "Hidden", "line" to "Line", "dot" to "Dot", "classic" to "Classic")

internal const val HANDS = "Hands"

/** Draws a hand pointing right, from [from] to [to] along the turned x axis. */
private fun Pen.bar(angle: Float, from: Float, to: Float, thick: Float, radius: Float, color: Int) =
    turned(angle - 90) { rect(cx + from, cy - thick / 2, to - from, thick, radius, color) }

internal fun Pen.hourHand(style: String, color: Int) = when (style) {
    "classic" -> bar(at.hourAngle, -25f, 47f, 8f, 2f, color)
    "fill" -> bar(at.hourAngle, -10f, 62f, 20f, 10f, color)
    "hollow" -> turned(at.hourAngle - 90) { border(cx - 10, cy - 10, 72f, 20f, 10f, 4f, color) }
    else -> Unit
}

internal fun Pen.minuteHand(style: String, color: Int) = when (style) {
    "thin" -> bar(at.minuteAngle, -2.5f, 92.5f, 5f, 2.5f, color)
    "medium" -> bar(at.minuteAngle, -6f, 89f, 12f, 6f, color)
    "bold" -> bar(at.minuteAngle, -10f, 85f, 20f, 10f, color)
    "classic" -> bar(at.minuteAngle, -17.5f, 77.5f, 5f, 2f, color)
    else -> Unit
}

/** The hour hand goes over the minute hand, except a hollow one, which goes under it. */
internal fun Pen.hands(hour: String, hourColor: Int, minute: String, minuteColor: Int) {
    if (hour == "hollow") hourHand(hour, hourColor)
    minuteHand(minute, minuteColor)
    if (hour != "hollow") hourHand(hour, hourColor)
}

internal fun Pen.secondHand(style: String, color: Int, length: Float = 95f): SecondHand? = when (style) {
    "line" -> SecondHand(cx, cy, 110f, 2f) { rect(cx - 1, cy - 110, 2f, length, 1f, color) }
    "dot" -> SecondHand(cx, cy, 90f, 20f) { circle(cx, cy - 80, 10f, color) }
    "classic" -> SecondHand(cx, cy, 110f, 14f) {
        rect(cx - 1, cy - 110, 2f, length, 1f, color)
        circle(cx, cy - 73, 7f, color)
    }
    else -> null
}

/** Calls [draw] for every step of a full turn. */
internal inline fun Pen.ticks(count: Int, draw: (index: Int, angle: Float) -> Unit) {
    for (i in 0 until count) draw(i, i * 360f / count)
}

internal fun Pen.tick(angle: Float, outer: Float, length: Float, thick: Float, color: Int, radius: Float = thick / 2) =
    turned(angle) { rect(cx - thick / 2, cy - outer, thick, length, radius, color) }

/** Where a ray from the centre of a rounded square meets its edge. */
internal fun rayDistance(degrees: Float, half: Float, radius: Float): Float {
    val a = degrees * PI / 180
    val dx = sin(a)
    val dy = -cos(a)
    val r = radius.coerceIn(0f, half)
    val t = half / max(abs(dx), abs(dy))
    val inner = half - r
    if (abs(dx * t) <= inner || abs(dy * t) <= inner) return t.toFloat()
    val ox = sign(dx) * inner
    val oy = sign(dy) * inner
    val dot = dx * ox + dy * oy
    return (dot + sqrt(max(0.0, dot * dot - (ox * ox + oy * oy) + r * r))).toFloat()
}

internal fun polarX(cx: Float, degrees: Float, r: Float) = cx + (sin(degrees * PI / 180) * r).toFloat()

internal fun polarY(cy: Float, degrees: Float, r: Float) = cy - (cos(degrees * PI / 180) * r).toFloat()

