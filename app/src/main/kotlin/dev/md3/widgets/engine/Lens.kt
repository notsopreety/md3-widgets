package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Where a tile lies on the screen, in pixels. [scale] is how large the launcher shows a pixel of it; [shift] which part of a wide wallpaper is there, in percent. */
class Spot(val left: Float, val top: Float, val width: Float, val height: Float, val scale: Float = 1f)

/** What a glass is like, in pixels; [prism] from 0 to 1 is how far it takes colours apart. */
data class Optics(val blur: Float, val height: Float, val amount: Float, val prism: Float)

/** A wave through the glass from ([x], [y]), [age] from 0 to 1. */
class Wave(val x: Float, val y: Float, val age: Float)

/**
 * Thick glass with a rounded rim, over the wallpaper and over whatever lies on it. How deep a point is
 * inside the outline says how steep the glass is there: flat in the middle, ever steeper within
 * [Optics.height] of the edge. Light through the steep part comes from further inside, by up to
 * [Optics.amount], and red bends less than blue.
 *
 * All of it happens on the thread that draws, for a picture that then stands still, so it costs nothing
 * while the home screen is just shown.
 */
class Lens(private val context: Context, private val spot: Spot, private val shift: Int, private val optics: Optics, private val sheet: Bitmap, private val wave: Wave?, private val quick: Boolean) {
    /** From a pixel of the picture to one of the screen. */
    private val left = spot.left + (spot.width - sheet.width * spot.scale) / 2
    private val top = spot.top + (spot.height - sheet.height * spot.scale) / 2

    /** Fills [outline], in pixels of the picture, with the bent wallpaper, below what is there already. */
    fun pane(canvas: Canvas, outline: Path) {
        val at = RectF().also { @Suppress("DEPRECATION") outline.computeBounds(it, true) }
        if (at.width() < 8 || at.height() < 8) return
        val box = Rect().also(at::roundOut)
        val step = if (quick) 2 else 1
        val key = if (wave == null) listOf(Backdrop.version, shift, optics, quick, (left + box.left * spot.scale).roundToInt(), (top + box.top * spot.scale).roundToInt(), spot.scale, box.width(), box.height(), hash(outline)) else null
        val glass = key?.let(done::get) ?: run {
            val behind = source(box) ?: return
            val field = field(outline, box, optics)
            bend(behind, field, box.width(), box.height(), step, optics, wave?.let { Wave(it.x - box.left, it.y - box.top, it.age) }).also { if (key != null) done.put(key, it) }
        }
        lay(canvas, outline, glass, box, step, PorterDuff.Mode.DST_OVER)
    }

    /** Whether nothing is drawn yet where [outline] will be. */
    fun free(outline: Path): Boolean {
        val at = RectF().also { @Suppress("DEPRECATION") outline.computeBounds(it, true) }
        return SPOTS.all { (u, v) ->
            val x = (at.left + at.width() * u).toInt()
            val y = (at.top + at.height() * v).toInt()
            x !in 0 until sheet.width || y !in 0 until sheet.height || Color.alpha(sheet.getPixel(x, y)) < 40
        }
    }

    /** Bends what is drawn so far under a smaller pane that will lie on it. */
    fun drop(canvas: Canvas, outline: Path) {
        val at = RectF().also { @Suppress("DEPRECATION") outline.computeBounds(it, true) }
        val box = Rect().also(at::roundOut)
        if (!box.intersect(0, 0, sheet.width, sheet.height) || box.width() < 8 || box.height() < 8) return
        val size = minOf(box.width(), box.height())
        val own = Optics(0f, minOf(optics.height * 0.6f, size * 0.32f), minOf(optics.amount * 0.6f, size * 0.4f), optics.prism)
        if (own.amount < 1) return
        val step = if (quick) 2 else 1
        val pixels = IntArray(box.width() * box.height()).also { sheet.getPixels(it, 0, box.width(), box.left, box.top, box.width(), box.height()) }
        val glass = bend(Source(pixels, box.width(), box.height(), 1f, 0f, 0f), field(outline, box, own), box.width(), box.height(), step, own, null)
        lay(canvas, outline, glass, box, step, PorterDuff.Mode.SRC_OVER)
    }

    private fun lay(canvas: Canvas, outline: Path, glass: Bitmap, box: Rect, step: Int, mode: PorterDuff.Mode) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(glass, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(step.toFloat(), step.toFloat()); postTranslate(box.left.toFloat(), box.top.toFloat()) }) }
            xfermode = PorterDuffXfermode(mode)
        }
        canvas.save()
        canvas.setMatrix(null)
        canvas.drawPath(outline, paint)
        canvas.restore()
    }

    /** The blurred wallpaper behind [box] and a little around it. */
    private fun source(box: Rect): Source? {
        val s = spot.scale
        val edge = (optics.blur * 2 + 6).roundToInt()
        val area = Rect((left + box.left * s).roundToInt() - edge, (top + box.top * s).roundToInt() - edge, (left + box.right * s).roundToInt() + edge, (top + box.bottom * s).roundToInt() + edge)
        val step = if (optics.blur >= 14) 4 else if (optics.blur >= 5) 2 else 1
        return behind.getOrPut(listOf(Backdrop.version, shift, area, optics.blur)) {
            val picture = Backdrop.behind(context, area, shift, step) ?: return null
            val w = picture.width
            val h = picture.height
            val pixels = IntArray(w * h).also { picture.getPixels(it, 0, w, 0, 0, w, h) }
            picture.recycle()
            blur(pixels, w, h, (optics.blur * 0.5f / step).roundToInt())
            lively(pixels)
            Source(pixels, w, h, s / step, edge / step.toFloat(), edge / step.toFloat())
        }
    }

    /** Pixels of what is behind; a point (x, y) of the box is at x × [scale] + [dx]. */
    private class Source(val pixels: IntArray, val w: Int, val h: Int, val scale: Float, val dx: Float, val dy: Float)

    /** For every second pixel, how far and where to the light is bent: [x] and [y] are parts of the amount. */
    private class Field(val w: Int, val h: Int, val x: FloatArray, val y: FloatArray)

    companion object {
        private const val COARSE = 2
        private val SPOTS = listOf(0.5f to 0.5f, 0.25f to 0.5f, 0.75f to 0.5f, 0.5f to 0.25f, 0.5f to 0.75f)
        private val done = object : LruCache<List<Any?>, Bitmap>(12 * 1024 * 1024) { override fun sizeOf(key: List<Any?>, value: Bitmap) = value.byteCount }
        private val behind = object : LinkedHashMap<List<Any?>, Source>(8, 0.75f, true) { override fun removeEldestEntry(eldest: Map.Entry<List<Any?>, Source>?) = size > 3 }
        private val fields = object : LruCache<List<Any?>, Field>(10 * 1024 * 1024) { override fun sizeOf(key: List<Any?>, value: Field) = value.w * value.h * 8 }

        /** Frees what can be made again; on the thread that draws. */
        fun trim() { done.evictAll(); behind.clear(); fields.evictAll() }

        private fun hash(outline: Path) = outline.approximate(0.5f).contentHashCode()

        private fun field(outline: Path, box: Rect, optics: Optics): Field = listOf(hash(outline), box, optics.height).let { key -> fields[key] ?: make(outline, box, optics).also { fields.put(key, it) } }

        private fun make(outline: Path, box: Rect, optics: Optics): Field {
            val w = box.width() / COARSE + 3
            val h = box.height() / COARSE + 3
            val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(mask).apply {
                // A frame of one stays empty, so that the edge of the box counts as the edge of the glass.
                translate(1f, 1f)
                scale(1f / COARSE, 1f / COARSE)
                translate(-box.left.toFloat(), -box.top.toFloat())
                drawPath(outline, Paint(Paint.ANTI_ALIAS_FLAG))
            }
            val pixels = IntArray(w * h).also { mask.getPixels(it, 0, w, 0, 0, w, h) }
            mask.recycle()
            val deep = depth(pixels, w, h)
            // Distances have creases where two edges are equally far; glass has none.
            repeat(2) { smooth(deep, w, h, 2) }
            val rim = maxOf(1f, optics.height / COARSE)
            val x = FloatArray(w * h)
            val y = FloatArray(w * h)
            for (j in 1 until h - 1) for (i in 1 until w - 1) {
                val at = j * w + i
                val d = deep[at]
                if (d <= 0f || d >= rim) continue
                val gx = deep[at + 1] - deep[at - 1]
                val gy = deep[at + w] - deep[at - w]
                val long = hypot(gx, gy)
                if (long < 1e-3f) continue
                // The rim is a quarter of a circle: level inside, upright at the very edge.
                val t = 1 - d / rim
                val slope = 1 - sqrt(1 - t * t)
                val by = slope * minOf(1f, long / 1.2f) / long
                x[at] = gx * by
                y[at] = gy * by
            }
            return Field(w, h, x, y)
        }

        /** How far each point is from the nearest one outside, by Felzenszwalb and Huttenlocher's transform. */
        private fun depth(pixels: IntArray, w: Int, h: Int): FloatArray {
            val far = 1e9f
            val d = FloatArray(w * h) { if (Color.alpha(pixels[it]) >= 128) far else 0f }
            val most = maxOf(w, h)
            val f = FloatArray(most); val v = IntArray(most); val z = FloatArray(most + 1); val out = FloatArray(most)
            fun line(n: Int) {
                var k = 0
                v[0] = 0; z[0] = -far; z[1] = far
                for (q in 1 until n) {
                    var s: Float
                    while (true) {
                        val p = v[k]
                        s = ((f[q] + q.toFloat() * q) - (f[p] + p.toFloat() * p)) / (2f * (q - p))
                        if (s <= z[k] && k > 0) k-- else break
                    }
                    k++
                    v[k] = q; z[k] = s; z[k + 1] = far
                }
                k = 0
                for (q in 0 until n) { while (z[k + 1] < q) k++; val p = v[k]; out[q] = (q - p).toFloat() * (q - p) + f[p] }
            }
            for (i in 0 until w) { for (j in 0 until h) f[j] = d[j * w + i]; line(h); for (j in 0 until h) d[j * w + i] = out[j] }
            for (j in 0 until h) { for (i in 0 until w) f[i] = d[j * w + i]; line(w); for (i in 0 until w) d[j * w + i] = out[i] }
            for (i in d.indices) d[i] = sqrt(d[i])
            return d
        }

        private fun smooth(a: FloatArray, w: Int, h: Int, r: Int) {
            val line = FloatArray(maxOf(w, h))
            fun run(start: Int, step: Int, n: Int) {
                for (i in 0 until n) line[i] = a[start + i * step]
                var sum = 0f
                for (i in -r..r) sum += line[i.coerceIn(0, n - 1)]
                for (i in 0 until n) { a[start + i * step] = sum / (2 * r + 1); sum += line[minOf(n - 1, i + r + 1)] - line[maxOf(0, i - r)] }
            }
            for (j in 0 until h) run(j * w, 1, w)
            for (i in 0 until w) run(i, w, h)
        }

        /** Three times a plain mean comes close to a real blur. */
        private fun blur(a: IntArray, w: Int, h: Int, r: Int) {
            if (r < 1) return
            val line = IntArray(maxOf(w, h))
            val n1 = 2 * r + 1
            fun run(start: Int, step: Int, n: Int) {
                for (i in 0 until n) line[i] = a[start + i * step]
                var red = 0; var green = 0; var blue = 0
                for (i in -r..r) line[i.coerceIn(0, n - 1)].let { red += it shr 16 and 255; green += it shr 8 and 255; blue += it and 255 }
                for (i in 0 until n) {
                    a[start + i * step] = 0xFF shl 24 or (red / n1 shl 16) or (green / n1 shl 8) or blue / n1
                    val next = line[minOf(n - 1, i + r + 1)]
                    val last = line[maxOf(0, i - r)]
                    red += (next shr 16 and 255) - (last shr 16 and 255); green += (next shr 8 and 255) - (last shr 8 and 255); blue += (next and 255) - (last and 255)
                }
            }
            repeat(3) {
                for (j in 0 until h) run(j * w, 1, w)
                for (i in 0 until w) run(i, w, h)
            }
        }

        /** Thick glass makes colours a little stronger. */
        private fun lively(a: IntArray) {
            for (i in a.indices) {
                val c = a[i]
                val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
                val grey = (r * 54 + g * 183 + b * 19) shr 8
                fun up(v: Int) = (grey + (v - grey) * 5 / 4).coerceIn(0, 255)
                a[i] = 0xFF shl 24 or (up(r) shl 16) or (up(g) shl 8) or up(b)
            }
        }

        /** One channel, [bits] from the right, between the four nearest pixels. */
        private fun pick(s: Source, x: Float, y: Float, bits: Int): Int {
            val px = (x * s.scale + s.dx).coerceIn(0f, s.w - 1.001f)
            val py = (y * s.scale + s.dy).coerceIn(0f, s.h - 1.001f)
            val i = px.toInt(); val j = py.toInt()
            val u = ((px - i) * 256).toInt(); val v = ((py - j) * 256).toInt()
            val at = j * s.w + i
            val right = if (i + 1 < s.w) 1 else 0
            val down = if (j + 1 < s.h) s.w else 0
            val a = s.pixels[at] shr bits and 255; val b = s.pixels[at + right] shr bits and 255
            val c = s.pixels[at + down] shr bits and 255; val d = s.pixels[at + down + right] shr bits and 255
            return ((a * (256 - u) + b * u) * (256 - v) + (c * (256 - u) + d * u) * v) shr 16
        }

        private fun bend(s: Source, field: Field, w: Int, h: Int, step: Int, optics: Optics, wave: Wave?): Bitmap {
            val across = (w + step - 1) / step
            val down = (h + step - 1) / step
            val out = IntArray(across * down)
            val apart = optics.prism * 0.5f
            val reach = hypot(w.toFloat(), h.toFloat())
            val front = (wave?.age ?: 0f) * reach * 1.15f
            val broad = reach * 0.13f
            val power = wave?.let { (1 - it.age) * (1 - it.age) * broad * 0.55f } ?: 0f
            for (j in 0 until down) {
                val y = j * step.toFloat()
                val fy = y / COARSE + 1
                val row = fy.toInt().coerceIn(0, field.h - 2)
                val v = fy - row
                for (i in 0 until across) {
                    val x = i * step.toFloat()
                    val fx = x / COARSE + 1
                    val column = fx.toInt().coerceIn(0, field.w - 2)
                    val u = fx - column
                    val at = row * field.w + column
                    fun mean(a: FloatArray) = (a[at] * (1 - u) + a[at + 1] * u) * (1 - v) + (a[at + field.w] * (1 - u) + a[at + field.w + 1] * u) * v
                    var bx = mean(field.x) * optics.amount
                    var by = mean(field.y) * optics.amount
                    if (wave != null) {
                        val dx = x - wave.x
                        val dy = y - wave.y
                        val r = hypot(dx, dy).coerceAtLeast(1f)
                        val near = (r - front) / broad
                        if (abs(near) < 2.4f) {
                            val push = power * exp(-near * near) * sin(near * 2.6f)
                            bx += dx / r * push
                            by += dy / r * push
                        }
                    }
                    out[j * across + i] = if (abs(bx) + abs(by) < 0.3f) {
                        if (s.pixels[0] ushr 24 == 255 && s.dx > 0) 0xFF shl 24 or (pick(s, x, y, 16) shl 16) or (pick(s, x, y, 8) shl 8) or pick(s, x, y, 0)
                        else pick(s, x, y, 24) shl 24 or (pick(s, x, y, 16) shl 16) or (pick(s, x, y, 8) shl 8) or pick(s, x, y, 0)
                    } else {
                        val less = 1 - apart
                        val more = 1 + apart
                        pick(s, x + bx, y + by, 24) shl 24 or (pick(s, x + bx * less, y + by * less, 16) shl 16) or (pick(s, x + bx, y + by, 8) shl 8) or pick(s, x + bx * more, y + by * more, 0)
                    }
                }
            }
            return Bitmap.createBitmap(out, across, down, Bitmap.Config.ARGB_8888)
        }

        /** Whether light texts read better on the wallpaper behind [spot]. */
        fun dim(context: Context, spot: Spot, shift: Int): Boolean? = dims.getOrPut(listOf(Backdrop.version, shift, spot.left.roundToInt(), spot.top.roundToInt(), spot.width.roundToInt(), spot.height.roundToInt())) {
            val picture = Backdrop.behind(context, Rect(spot.left.roundToInt(), spot.top.roundToInt(), (spot.left + spot.width).roundToInt(), (spot.top + spot.height).roundToInt()), shift, 16) ?: return null
            val pixels = IntArray(picture.width * picture.height).also { picture.getPixels(it, 0, picture.width, 0, 0, picture.width, picture.height) }
            picture.recycle()
            pixels.sumOf { ((it shr 16 and 255) * 54 + (it shr 8 and 255) * 183 + (it and 255) * 19 shr 8).toLong() } / pixels.size < 140
        }

        private val dims = object : LinkedHashMap<List<Any?>, Boolean>(16, 0.75f, true) { override fun removeEldestEntry(eldest: Map.Entry<List<Any?>, Boolean>?) = size > 60 }
    }
}
