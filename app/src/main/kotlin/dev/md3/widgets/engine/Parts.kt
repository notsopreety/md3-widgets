package dev.md3.widgets.engine

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

// Pieces that many widgets share, put together from what the Pen can do.

val Color.argb get() = toArgb()

/** The corner radius between buttons that belong together. */
const val JOINED = 8f

/** Corners given one by one: top left, top right, bottom right, bottom left. */
fun Pen.corners(x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float, color: Int) =
    path(Path().apply { addRoundRect(RectF(x, y, x + w, y + h), floatArrayOf(tl, tl, tr, tr, br, br, bl, bl), Path.Direction.CW) }, color)

fun rounded(x: Float, y: Float, w: Float, h: Float, radius: Float) =
    Path().apply { minOf(radius, w / 2, h / 2).let { addRoundRect(x, y, x + w, y + h, it, it, Path.Direction.CW) } }

/** The shell's WidgetButton: a filled pill with a symbol, a label or both. Taps on it do [action]. */
fun Pen.button(
    x: Float, y: Float, w: Float, h: Float, symbol: Char?, label: String, fill: Int, content: Int, action: Action?, reads: String = label,
    symbolSize: Float = 22f, style: Type = Type(16f, 600, 100, 100), on: Boolean = true,
    /** Radii of the left and the right side. */
    left: Float = minOf(w, h) / 2, right: Float = left,
) {
    corners(x, y, w, h, left, right, right, left, fill)
    val alpha = if (on) 1f else 0.38f
    val lead = if (symbol != null) symbolSize else 0f
    val gap = if (symbol != null && label.isNotEmpty()) 6f else 0f
    val fitted = if (label.isEmpty()) style else fit(label, style, w - lead - gap - 20, 1000f, 9f)
    val shown = if (label.isEmpty()) "" else elide(label, fitted, w - lead - gap - 12)
    val wide = lead + gap + if (shown.isEmpty()) 0f else measure(shown, fitted)
    val start = x + (w - wide) / 2
    if (symbol != null) icon(symbol, symbolSize, content, start + symbolSize / 2, y + h / 2, 1, alpha)
    if (shown.isNotEmpty()) text(shown, fitted, content, start + lead + gap, y + h / 2, 0f, 0.5f, alpha)
    if (action != null && on) zone(x, y, w, h, action, reads)
}

/** A symbol on a Material shape. */
fun Pen.badge(name: String, x: Float, y: Float, size: Float, color: Int, symbol: Char, symbolSize: Float, content: Int, fill: Int = 1) {
    shape(name, x, y, size, color)
    icon(symbol, symbolSize, content, x + size / 2, y + size / 2, fill)
}

/** Material's progress bar with a wavy fill, [y] being its middle. */
fun Pen.wavyBar(x: Float, y: Float, w: Float, value: Float, color: Int, track: Int, thickness: Float = 4f, waves: Float = 6f, wavy: Boolean = true) {
    val done = w * value.coerceIn(0f, 1f)
    if (done > thickness) {
        val from = x + thickness / 2
        val steps = maxOf(2, (done / 2).toInt())
        stroke(
            Shapes.polyline(steps) { i ->
                val along = (done - thickness) * i / steps
                from + along to y + if (wavy) thickness * 0.3f * sin(along / w * waves * 2 * PI).toFloat() else 0f
            },
            thickness, color,
        )
    }
    val rest = w - done - 4
    if (rest <= 1) return
    rect(x + w - rest, y - thickness / 2, rest, thickness, thickness / 2, track)
    if (rest > thickness + 2) circle(x + w - thickness, y, maxOf(2f, thickness / 3), color)
}

/** The largest part of [bitmap] with the shape of the box, or with [whole] all of it as large as it fits. */
fun Pen.image(bitmap: Bitmap?, x: Float, y: Float, w: Float, h: Float, whole: Boolean = false, ax: Float = 0.5f, ay: Float = 0.5f, alpha: Float = 1f) {
    if (bitmap == null) return
    val across = w / bitmap.width
    val down = h / bitmap.height
    val by = if (whole) minOf(across, down) else maxOf(across, down)
    val wide = bitmap.width * by
    val tall = bitmap.height * by
    val left = x + (w - wide) * ax
    val top = y + (h - tall) * ay
    if (whole) bitmap(bitmap, left, top, wide, tall, alpha) else clipped(Path().apply { addRect(x, y, x + w, y + h, Path.Direction.CW) }) {
        bitmap(bitmap, left, top, wide, tall, alpha)
    }
}

/**
 * The largest size, from the style's own down to [min], at which the wrapped text fits the box, as
 * Qt's Text.Fit does; at [min] it is cut short. Draw the result with [lines].
 */
fun Pen.fitted(text: String, style: Type, w: Float, h: Float, min: Float, leading: Float = 1f, most: Int = 99): Pair<Type, List<String>> {
    var size = style.size
    val letters = text.count { it != ' ' }
    while (true) {
        val now = style.copy(size = size)
        val room = (h / (now.height * leading)).toInt().coerceIn(1, most)
        val all = wrap(text, now, w, room + 1)
        if (size <= min) return now to wrap(text, now, w, room)
        if (all.size <= room && all.sumOf { line -> line.count { it != ' ' } } == letters && all.none { it.endsWith('…') } && all.size * now.height * leading <= h) return now to all
        size = maxOf(min, size - 1)
    }
}

/** Draws what [fitted] returned. Returns the height used. */
fun Pen.lines(fitted: Pair<Type, List<String>>, color: Int, x: Float, y: Float, leading: Float = 1f): Float {
    val (style, all) = fitted
    val step = style.height * leading
    all.forEachIndexed { i, line -> text(line, style, color, x, y + step * i - (style.height - step)) }
    return step * all.size
}

/** A heavily blurred copy: shrunk until only its colours are left, then smoothly enlarged. */
fun soften(bitmap: Bitmap, blur: Float): Bitmap {
    var small = bitmap
    val target = (60 - 48 * blur.coerceIn(0f, 1f)).toInt()
    while (small.width / 2 > target && small.height / 2 > 1) small = small.scale(small.width / 2, small.height / 2)
    small = small.scale(target, maxOf(1, target * bitmap.height / bitmap.width))
    repeat(3) { small = small.scale(small.width * 2, small.height * 2) }
    return small
}

/** Contour lines of slow hills, as on the shell's sound cards. The hills never change, so each size is worked out once. */
fun Pen.topography(w: Float, h: Float, color: Int, levels: Float, hill: Float, thin: Float, thick: Float) {
    val (lines, index) = contours.getOrPut(listOf(w, h, levels, hill)) { contour(w, h, levels, hill) }
    stroke(lines, thin, color.fade(0.8f))
    stroke(index, thick, color)
}

private val contours = HashMap<List<Float>, Pair<Path, Path>>()

private fun contour(w: Float, h: Float, levels: Float, hill: Float): Pair<Path, Path> {
    val cell = 6f
    val across = (w / cell).toInt() + 2
    val down = (h / cell).toInt() + 2
    val heights = Array(down) { j ->
        FloatArray(across) { i ->
            val x = i * cell / hill
            val y = j * cell / hill
            val height = Noise.hills(x + 1.9f * Noise.hills(x * 0.9f, y * 0.9f, 0f), y + 1.9f * Noise.hills(x * 0.9f + 7.3f, y * 0.9f + 7.3f, 3.1f), 0f)
            ((height - 0.5f) * 3.2f + 0.5f) * levels
        }
    }
    val lines = Path()
    val index = Path()
    for (j in 0 until down - 1) for (i in 0 until across - 1) {
        val a = heights[j][i]; val b = heights[j][i + 1]; val c = heights[j + 1][i + 1]; val d = heights[j + 1][i]
        val low = floor(minOf(a, b, c, d)).toInt() + 1
        val high = floor(maxOf(a, b, c, d)).toInt()
        for (level in low..high) {
            // Where this level crosses the four sides of the cell.
            var px = 0f
            var py = 0f
            var open = false
            fun side(from: Float, to: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
                if ((from < level) == (to < level)) return
                val t = (level - from) / (to - from)
                val x = (x1 + (x2 - x1) * t) * cell
                val y = (y1 + (y2 - y1) * t) * cell
                if (open) (if (level % 5 == 0) index else lines).run { moveTo(px, py); lineTo(x, y) }
                px = x; py = y; open = !open
            }
            val x = i.toFloat(); val y = j.toFloat()
            side(a, b, x, y, x + 1, y); side(b, c, x + 1, y, x + 1, y + 1); side(d, c, x, y + 1, x + 1, y + 1); side(a, d, x, y, x, y + 1)
        }
    }
    return lines to index
}

private object Noise {
    private fun fract(v: Float) = v - floor(v)

    private fun hash(x: Float, y: Float, z: Float): Float {
        val a = fract(x * 0.3183099f + 0.1f) * 17
        val b = fract(y * 0.3183099f + 0.2f) * 17
        val c = fract(z * 0.3183099f + 0.3f) * 17
        return fract(a * b * c * (a + b + c))
    }

    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun at(x: Float, y: Float, z: Float): Float {
        val i = floor(x); val j = floor(y); val k = floor(z)
        fun ease(t: Float) = t * t * (3 - 2 * t)
        val u = ease(x - i); val v = ease(y - j); val w = ease(z - k)
        fun plane(k: Float) = mix(mix(hash(i, j, k), hash(i + 1, j, k), u), mix(hash(i, j + 1, k), hash(i + 1, j + 1, k), u), v)
        return mix(plane(k), plane(k + 1), w)
    }

    fun hills(x: Float, y: Float, z: Float): Float {
        var px = x; var py = y; var pz = z
        var sum = 0f
        var strength = 0.5f
        repeat(4) {
            sum += strength * at(px, py, pz)
            px = px * 2.03f + 11.7f; py = py * 2.03f + 3.1f; pz = pz * 2.03f + 5.3f
            strength /= 2
        }
        return sum
    }
}
