package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.os.Process
import android.util.LruCache
import androidx.core.graphics.createBitmap
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The lit, dotted surface of the neural clocks: the shell's neural.frag at rest, computed on
 * the CPU. It only depends on size and colours, so each surface is made once and reused.
 */
object Neural {
    /** Goes up when the drawing below changes. */
    private const val VERSION = 3

    /** How far the card's light reaches past its edge: the room a neural widget needs around itself. */
    const val SPILL = 5f
    private const val MAX_FILES = 24

    private data class Key(
        val w: Int, val h: Int, val scale: Float, val radius: Float, val surface: Int, val accent: Int, val ink: Int,
        val lights: List<Float>?, val emphasis: Float,
    )

    private val cache = object : LruCache<Key, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: Key, value: Bitmap) = value.byteCount
    }

    fun trim() = cache.evictAll()

    /** The card itself: light washes in from both lower corners and spills a little past the edge. */
    fun card(pen: Pen, w: Float, h: Float, radius: Float, surface: Int, accent: Int, ink: Int) =
        draw(pen, 0f, 0f, w, h, SPILL, Key(w.toInt(), h.toInt(), pen.scale, radius, surface, accent, ink, null, 0f))

    /** A tile on the card, lit by two arcs at [lights] (x1, y1, x2, y2 as fractions). */
    fun tile(
        pen: Pen, x: Float, y: Float, w: Float, h: Float, radius: Float, surface: Int, accent: Int, ink: Int,
        lights: List<Float>, emphasis: Float,
    ) = draw(pen, x, y, w * pen.ease.kx, h * pen.ease.ky, 12f, Key((w * pen.ease.kx).toInt(), (h * pen.ease.ky).toInt(), pen.scale, radius, surface, accent, ink, lights, emphasis))

    /** Surfaces also survive on disk: one takes a while to compute, and Android ends idle apps. */
    private inline fun stored(context: Context, key: Key, make: () -> Bitmap): Bitmap {
        val folder = File(context.cacheDir, "neural")
        val name = MessageDigest.getInstance("SHA-1").digest("$VERSION $key".toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(folder, name)
        BitmapFactory.decodeFile(file.path)?.let { return it.apply { file.setLastModified(System.currentTimeMillis()) } }
        return make().also { bitmap ->
            try {
                folder.mkdirs()
                folder.listFiles()?.sortedByDescending(File::lastModified)?.drop(MAX_FILES - 1)?.forEach(File::delete)
                // Written aside and renamed, so a killed app leaves no half picture behind.
                val part = File(folder, "$name.${Process.myPid()}.${Thread.currentThread().id}.part")
                part.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                part.renameTo(file)
            } catch (_: IOException) {
                // A full disk only costs the time to compute it again.
            }
        }
    }

    private fun draw(pen: Pen, x: Float, y: Float, w: Float, h: Float, margin: Float, key: Key) = pen.even(x, y) { x, y ->
        val bitmap = cache[key] ?: stored(pen.context, key) { render(key, w, h, margin) }.also { cache.put(key, it) }
        val matrix = Matrix()
        matrix.setScale(1 / pen.scale, 1 / pen.scale)
        matrix.postTranslate(x - margin, y - margin)
        pen.canvas.drawBitmap(bitmap, matrix, null)
    }

    /** A round light, exp(-(x² + y²)), taken apart into one factor per column and one per row. */
    private class Glow(columns: Int, rows: Int, x: (Int) -> Float, y: (Int) -> Float) {
        private val across = FloatArray(columns) { x(it).let { v -> exp(-v * v) } }
        private val down = FloatArray(rows) { y(it).let { v -> exp(-v * v) } }
        fun at(column: Int, row: Int) = across[column] * down[row]
    }

    private fun smooth(from: Float, to: Float, value: Float): Float {
        val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    private fun halftone(px: Float, y: Float, pitch: Float, amount: Float): Float {
        if (amount <= 0.04f) return 0f
        val row = floor(y / pitch)
        val x = px + (row - 2 * floor(row / 2)) * pitch * 0.5f
        val dx = x - floor(x / pitch) * pitch - pitch / 2
        val dy = y - row * pitch - pitch / 2
        val r = pitch * 0.255f * amount
        return (1 - smooth(r - 0.55f, r + 0.55f, sqrt(dx * dx + dy * dy))) * smooth(0.04f, 0.42f, amount)
    }

    private fun render(key: Key, w: Float, h: Float, margin: Float): Bitmap {
        val outW = ((w + 2 * margin) * key.scale).toInt().coerceAtLeast(1)
        val outH = ((h + 2 * margin) * key.scale).toInt().coerceAtLeast(1)
        val pixels = IntArray(outW * outH)
        val r = min(key.radius, min(w, h) / 2)
        val sr = Color.red(key.surface); val sg = Color.green(key.surface); val sb = Color.blue(key.surface)
        val opacity = Color.alpha(key.surface) / 255f
        val ar = Color.red(key.accent); val ag = Color.green(key.accent); val ab = Color.blue(key.accent)
        val ir = Color.red(key.ink); val ig = Color.green(key.ink); val ib = Color.blue(key.ink)
        val spanX = min(w * 0.25f, 240f)
        val spanY = min(h * 0.48f, 150f)
        val tileX = min(w * 0.24f, 46f) * (1 + 0.2f * key.emphasis)
        val tileY = h * 0.53f * (1 + 0.2f * key.emphasis)
        fun xAt(column: Int) = (column + 0.5f) / key.scale - margin
        fun yAt(row: Int) = (row + 0.5f) / key.scale - margin
        fun glow(x: (Float) -> Float, y: (Float) -> Float) = Glow(outW, outH, { x(xAt(it)) }, { y(yAt(it)) })
        val lights = key.lights?.chunked(2)?.map { (lx, ly) -> glow({ (it - lx * w) / tileX }, { (it - ly * h) / tileY }) }
        // The card's lights, measured from its lower left and lower right corners.
        val sweepGlow = glow({ it / spanX * 0.85f }, { (it - h) / spanY * 1.22f })
        val tipGlow = glow({ ((it - w) / spanX + 0.10f) * 0.95f }, { ((it - h) / spanY + 0.37f) * 0.80f })
        val cornerGlow = glow({ (it / w - 0.04f) * 8 }, { (it / h - 0.16f) * 3 })
        val leftField = glow({ (it / spanX - 0.22f) * 1.42f }, { ((it - h) / spanY + 0.10f) * 1.52f })
        val rightField = glow({ ((it - w) / spanX + 0.25f) * 1.48f }, { ((it - h) / spanY + 0.32f) * 1.12f })
        for (row in 0 until outH) {
            val y = yAt(row)
            val qy = abs(y - h / 2) - h / 2 + r
            for (column in 0 until outW) {
                val x = xAt(column)
                val qx = abs(x - w / 2) - w / 2 + r
                val ox = max(qx, 0f)
                val oy = max(qy, 0f)
                val edge = sqrt(ox * ox + oy * oy) + min(max(qx, qy), 0f) - r
                if (edge >= margin) continue
                var blur = 0.65f
                val light: Float
                var inkWash = 0f
                val dots: Float
                if (lights != null) {
                    val arc = max(lights[0].at(column, row), lights[1].at(column, row))
                    blur += arc * 9
                    light = min(0.85f, (0.54f + 0.22f * key.emphasis) * arc * exp(-abs(edge) / 16))
                    val ring = smooth(-21f, -8f, edge)
                    dots = if (ring == 0f) 0f else (0.45f + 0.12f * key.emphasis) * halftone(x, y, 3.7f, min(arc, 1.3f)) * ring
                } else {
                    val sweep = sweepGlow.at(column, row)
                    val tip = tipGlow.at(column, row)
                    val wash = max(sweep, tip)
                    val rim = exp(-abs(edge) / (23 + 30 * tip))
                    light = min(1f, 0.74f * wash + 0.19f * cornerGlow.at(column, row) + rim * 0.26f * wash)
                    inkWash = (0.19f + 0.22f * tip) * wash * rim
                    blur += max(20 * sweep, 62 * tip)
                    val field = max(leftField.at(column, row), rightField.at(column, row))
                    dots = 0.44f * halftone(x, y, 5.6f, min(field, 1.25f))
                }
                // The card's own light stops a little past its sides.
                val outside = if (key.lights == null) 1 - smooth(0f, SPILL, max(-x, x - w)) else 1f
                val alpha = (1 - smooth(-blur, min(blur, margin), edge)) * outside
                if (alpha <= 0f) continue
                val keep = 1 - dots
                fun channel(s: Int, a: Int, i: Int): Int {
                    var v = s + (a - s) * light
                    v += (i - v) * inkWash
                    return (v * keep + i * dots).toInt().coerceIn(0, 255)
                }
                pixels[row * outW + column] = Color.argb(
                    (alpha * opacity * 255).toInt(), channel(sr, ar, ir), channel(sg, ag, ig), channel(sb, ab, ib),
                )
            }
        }
        return createBitmap(outW, outH).apply { setPixels(pixels, 0, outW, 0, 0, outW, outH) }
    }
}
