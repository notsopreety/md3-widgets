package dev.md3.widgets.engine

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** How round and how uneven each pebble is: the strength and the turn of its second and third wave. */
private val WORN = listOf(
    floatArrayOf(0.050f, 0.4f, 0.030f, 1.1f), floatArrayOf(0.040f, 2.2f, 0.034f, 0.2f), floatArrayOf(0.055f, 1.3f, 0.022f, 2.6f),
    floatArrayOf(0.036f, 2.9f, 0.036f, 1.9f), floatArrayOf(0.048f, 0.9f, 0.030f, 0.5f), floatArrayOf(0.044f, 1.8f, 0.026f, 3.0f),
)

/** The outline of a stone from the river that fills the box; [kind] picks one of six. */
fun pebbleOf(kind: Int, x: Float, y: Float, w: Float, h: Float): Path {
    val (second, turn, third, twist) = WORN[kind.mod(WORN.size)]
    val steps = 90
    val points = List(steps) { i ->
        val a = 2 * PI * i / steps
        // Between an ellipse and a rounded box, then worn unevenly.
        val r = 1 + second * sin(2 * a + turn) + third * sin(3 * a + twist)
        fun out(v: Double) = sign(v) * abs(v).pow(2 / 2.45) * r
        out(cos(a)) to out(sin(a))
    }
    val left = points.minOf { it.first }
    val top = points.minOf { it.second }
    val kx = w / (points.maxOf { it.first } - left)
    val ky = h / (points.maxOf { it.second } - top)
    fun at(i: Int) = points[i.mod(steps)].let { (px, py) -> (x + (px - left) * kx).toFloat() to (y + (py - top) * ky).toFloat() }
    return Path().apply {
        at(0).let { moveTo(it.first, it.second) }
        // Curves through every third point keep the path short and smooth.
        for (i in 0 until steps step 3) {
            val (ax, ay) = at(i - 3); val (bx, by) = at(i); val (cx, cy) = at(i + 3); val (dx, dy) = at(i + 6)
            cubicTo(bx + (cx - ax) / 6, by + (cy - ay) / 6, cx - (dx - bx) / 6, cy - (dy - by) / 6, cx, cy)
        }
        close()
    }
}

fun Pen.pebble(kind: Int, x: Float, y: Float, w: Float, h: Float, color: Int) = path(pebbleOf(kind, x, y, w, h), color)
