package dev.md3.widgets.engine

import android.graphics.Color
import android.graphics.Path
import android.os.Build
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** One stroke of the [Pen]: what it is, where, and in which colour. */
class Stroke(val kind: Int, val key: Any?, val style: Type?, val color: Int, val path: Path?, val at: FloatArray) {
    /** Looks exactly the same. */
    fun same(o: Stroke) = kind == o.kind && key == o.key && style == o.style && color == o.color && at.contentEquals(o.at) &&
        (path == null || o.path == null || path === o.path || Outlines.same(path, o.path))

    companion object {
        const val BOX = 0
        const val BORDER = 1
        const val CIRCLE = 2
        const val RING = 3
        const val LINE = 4
        const val ARC = 5
        const val PATH = 6
        const val OUTLINE = 7
        const val TEXT = 8
        const val TURN = 9
        const val IMAGE = 10
        const val CUT = 11
    }
}

/** All strokes of one picture, in order. */
class Film {
    val strokes = ArrayList<Stroke>(64)
}

private object Outlines {
    fun same(a: Path, b: Path) = a.approximate(0.5f).contentEquals(b.approximate(0.5f))

    /** Between two outlines made of the same steps; older phones and other outlines jump. */
    fun between(a: Path, b: Path, share: Float): Path =
        if (Build.VERSION.SDK_INT >= 34 && a.isInterpolatable(b)) Path().also { b.interpolate(a, share.coerceIn(0f, 1f), it) } else b // Counts from the other end.
}

/**
 * The way from one picture of a widget to the next. Each stroke of the new picture starts where
 * its counterpart in the old one was: bars grow, dots travel, colours change over, and a text that
 * reads differently rolls on. Nothing in a widget has to know of it.
 */
class Tween(private val before: Film, after: Film) {
    /** For each stroke of the new picture its counterpart in the old one, or -1. */
    private val pairs = match(before.strokes, after.strokes)

    /** Whether there is anything to see. */
    val moves = pairs == null || before.strokes.size != after.strokes.size ||
        after.strokes.indices.any { i -> pairs[i] < 0 || !after.strokes[i].same(before.strokes[pairs[i]]) }

    /** False if the two have too little in common. */
    val possible = pairs != null

    /** How far things have moved; a little more than 1 where the spring swings over. */
    var share = 0f
        private set

    /** How far colours have changed, always from 0 to 1. */
    var tint = 0f
        private set

    private var next = 0

    /** Starts the picture [millis] after the beginning. */
    fun seek(millis: Long) {
        next = 0
        share = spring(millis / 1000f)
        tint = (millis / (MILLIS * 0.45f)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
    }

    /** The counterpart of the stroke that is drawn now; null for one that is new. */
    fun old(): Stroke? = pairs?.getOrNull(next++)?.takeIf { it >= 0 }?.let(before.strokes::get)

    fun mix(a: Float, b: Float) = a + (b - a) * share

    fun mix(a: FloatArray, b: FloatArray) = FloatArray(b.size) { mix(a[it], b[it]) }

    fun color(a: Int, b: Int): Int {
        if (a == b) return b
        fun part(x: Int, y: Int) = (x + (y - x) * tint).toInt().coerceIn(0, 255)
        return Color.argb(part(Color.alpha(a), Color.alpha(b)), part(Color.red(a), Color.red(b)), part(Color.green(a), Color.green(b)), part(Color.blue(a), Color.blue(b)))
    }

    fun path(a: Path?, b: Path) = if (a == null) b else Outlines.between(a, b, share)

    companion object {
        /** By then the spring is at rest. */
        const val MILLIS = 600L

        // Material's expressive default for things that move: damping 0.8, stiffness 200 for the larger ones.
        private const val DAMPING = 0.8f
        private val SPEED = sqrt(200f)

        private fun spring(t: Float): Float {
            val swing = SPEED * sqrt(1 - DAMPING * DAMPING)
            return 1 - exp(-DAMPING * SPEED * t) * (cos(swing * t) + DAMPING * SPEED / swing * sin(swing * t))
        }

        /** The longest common order of strokes, preferring those that look alike. Null if that is too much work. */
        private fun match(a: List<Stroke>, b: List<Stroke>): IntArray? {
            if (a.size == b.size && a.indices.all { a[it].kind == b[it].kind }) return IntArray(b.size) { it }
            if (a.size.toLong() * b.size > 160_000) return null
            fun score(x: Stroke, y: Stroke): Int {
                if (x.kind != y.kind) return 0
                var points = 2
                if (x.key == y.key) points += 3
                if (x.color == y.color) points++
                if (x.at.size >= 2 && y.at.size >= 2 && abs(x.at[0] - y.at[0]) + abs(x.at[1] - y.at[1]) < 12) points += 3
                return points
            }
            val width = b.size + 1
            val best = IntArray((a.size + 1) * width)
            for (i in a.indices.reversed()) for (j in b.indices.reversed()) {
                val points = score(a[i], b[j])
                val skip = maxOf(best[(i + 1) * width + j], best[i * width + j + 1])
                best[i * width + j] = if (points > 0) maxOf(skip, points + best[(i + 1) * width + j + 1]) else skip
            }
            val pairs = IntArray(b.size) { -1 }
            var i = 0
            var j = 0
            while (i < a.size && j < b.size) {
                val points = score(a[i], b[j])
                val here = best[i * width + j]
                if (points > 0 && here == points + best[(i + 1) * width + j + 1]) pairs[j++] = i++
                else if (here == best[(i + 1) * width + j]) i++ else j++
            }
            return pairs
        }
    }
}
