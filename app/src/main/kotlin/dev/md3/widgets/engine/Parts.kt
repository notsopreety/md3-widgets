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
    path(Path().apply { 
        // A side that was all curve stays so.
        val grow = minOf(w * ease.kx, h * ease.ky) / minOf(w, h)
        fun radius(r: Float) = if (r >= minOf(w, h) / 2) r * grow else r
        val radii = listOf(tl, tr, br, bl).flatMap { listOf(radius(it) / ease.kx, radius(it) / ease.ky) }
        addRoundRect(RectF(x, y, x + w, y + h), radii.toFloatArray(), Path.Direction.CW)
     }, color)

/** The size of a round thing where the tile leaves less room than the design. */
fun Pen.snug(size: Float) = size * minOf(1f, ease.kx, ease.ky)

/** The shell's WidgetButton: a filled pill with a symbol, a label or both. Taps on it do [action]. */
fun Pen.button(
    x: Float, y: Float, w: Float, h: Float, symbol: Char?, label: String, fill: Int, content: Int, action: Action?, reads: String = label,
    symbolSize: Float = 22f, style: Type = Type(16f, 600, 100, 100), on: Boolean = true,
    /** Radii of the left and the right side. */
    left: Float = minOf(w, h) / 2, right: Float = left,
) {
    corners(x, y, w, h, left, right, right, left, fill)
    val alpha = if (on) 1f else 0.38f
    val lead = if (symbol != null) symbolSize / ease.kx else 0f
    val gap = if (symbol != null && label.isNotEmpty()) 6f / ease.kx else 0f
    val fitted = if (label.isEmpty()) style else fit(label, style, w - lead - gap - 20, 1000f, 9f)
    val shown = if (label.isEmpty()) "" else elide(label, fitted, w - lead - gap - 12)
    val wide = lead + gap + if (shown.isEmpty()) 0f else measure(shown, fitted)
    val start = x + (w - wide) / 2
    if (symbol != null) icon(symbol, symbolSize, content, start + lead / 2, y + h / 2, 1, alpha)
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
    val across = w * ease.kx / bitmap.width
    val down = h * ease.ky / bitmap.height
    val by = if (whole) minOf(across, down) else maxOf(across, down)
    val wide = bitmap.width * by / ease.kx
    val tall = bitmap.height * by / ease.ky
    val left = x + (w - wide) * ax
    val top = y + (h - tall) * ay
    if (whole) stretched(bitmap, left, top, wide, tall, alpha) else clipped(Path().apply { addRect(x, y, x + w, y + h, Path.Direction.CW) }) {
        stretched(bitmap, left, top, wide, tall, alpha)
    }
}

/**
 * The largest size, from the style's own down to [min], at which the wrapped text fits the box, as
 * Qt's Text.Fit does; at [min] it is cut short. Draw the result with [lines].
 */
fun Pen.fitted(text: String, style: Type, w: Float, h: Float, min: Float, leading: Float = 1f, most: Int = 99): Pair<Type, List<String>> {
    var size = style.size * ease.boost
    val h = h * ease.ky
    val letters = text.count { it != ' ' }
    while (true) {
        val now = style.copy(size = size)
        val room = (h / (now.line * leading)).toInt().coerceIn(1, most)
        val all = wrap(text, now, w, room + 1)
        if (size <= min) return now to wrap(text, now, w, room)
        if (all.size <= room && all.sumOf { line -> line.count { it != ' ' } } == letters && all.none { it.endsWith('…') } && all.size * now.line * leading <= h) return now to all
        size = maxOf(min, size - 1)
    }
}

/** Draws what [fitted] returned. Returns the height used. */
fun Pen.lines(fitted: Pair<Type, List<String>>, color: Int, x: Float, y: Float, leading: Float = 1f): Float {
    val (style, all) = fitted
    val step = style.line * leading / ease.ky
    all.forEachIndexed { i, line -> text(line, style, color, x, y + step * i - (style.line / ease.ky - step)) }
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
