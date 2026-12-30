package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import dev.md3.widgets.widget.Config
import java.io.File
import kotlin.math.roundToInt

/**
 * The user's copy of the wallpaper, for glass to bend. Android hands the real one only to apps that may
 * read every file, so the user picks the picture, or a screenshot of an empty page, once.
 */
object Backdrop {
    /** When it was picked, 0 without one. */
    var version by mutableLongStateOf(0L)
        private set
    val ready get() = version > 0 && !stale

    /** Whether the wallpaper changed since; then glass had better bend nothing than the old one. */
    var stale by mutableStateOf(false)
        private set
    private var wide = 0
    private var tall = 0

    private fun file(context: Context) = File(context.filesDir, "backdrop.jpg")

    fun start(context: Context) {
        val file = file(context)
        if (!file.exists()) return
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(file.path, it) }
        wide = size.outWidth
        tall = size.outHeight
        version = if (wide > 0) file.lastModified() else 0
        check(context)
    }

    fun screen(context: Context): Rect = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds.let {
        // Launchers stand upright.
        if (it.width() > it.height()) Rect(0, 0, it.height(), it.width()) else Rect(0, 0, it.width(), it.height())
    }

    /** Takes over the picture at [uri], as high as the screen. Slow; throws if it cannot be read. */
    fun put(context: Context, uri: Uri) {
        val screen = screen(context)
        val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = maxOf(screen.width().toFloat() / info.size.width, screen.height().toFloat() / info.size.height)
            decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(screen.width()), (info.size.height * scale).roundToInt().coerceAtLeast(screen.height()))
        }
        val new = File(context.filesDir, "backdrop.new")
        new.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 94, it) }
        picture.recycle()
        new.renameTo(file(context))
        Config.prefs(context).edit(commit = true) { putString(MARK, Wallpaper.mark) }
        start(context)
    }

    /** Compares the wallpaper's colours with those it had when the picture was picked. */
    fun check(context: Context) {
        stale = Config.prefs(context).getString(MARK, null)?.let { it != Wallpaper.mark } ?: false
    }

    private const val MARK = "backdrop_mark"

    fun drop(context: Context) {
        file(context).delete()
        version = 0
    }

    /** Whether the picture is wider than the screen, so that pages of the home screen may show different parts of it. */
    fun wider(context: Context) = ready && wide > screen(context).width() * 1.03f

    /** The part of it behind [area] of the screen, one pixel for each [step]; beyond its edges it goes on in the colour there. */
    fun behind(context: Context, area: Rect, shift: Int, step: Int): Bitmap? {
        if (!ready) return null
        val screen = screen(context)
        val x = area.left + ((wide - screen.width()).coerceAtLeast(0) * shift / 100f).roundToInt()
        val y = area.top + (tall - screen.height()).coerceAtLeast(0) / 2
        val asked = Rect(x, y, x + area.width(), y + area.height())
        val have = Rect(asked)
        if (!have.intersect(0, 0, wide, tall)) return null
        @Suppress("DEPRECATION") val decoder = try { BitmapRegionDecoder.newInstance(file(context).path, false) } catch (_: java.io.IOException) { return null }
        val part = decoder!!.run { decodeRegion(have, BitmapFactory.Options().apply { inSampleSize = step }).also { recycle() } } ?: return null
        val out = Bitmap.createBitmap((area.width() / step).coerceAtLeast(1), (area.height() / step).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            shader = android.graphics.BitmapShader(part, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP).apply {
                setLocalMatrix(android.graphics.Matrix().apply {
                    setScale(have.width() / part.width.toFloat() / step, have.height() / part.height.toFloat() / step)
                    postTranslate((have.left - asked.left) / step.toFloat(), (have.top - asked.top) / step.toFloat())
                })
            }
        }
        Canvas(out).drawPaint(paint)
        part.recycle()
        return out
    }
}
