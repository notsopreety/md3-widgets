package dev.md3.widgets.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.core.content.ContextCompat
import dev.md3.widgets.widget.WidgetStore
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.Executors

/**
 * The app's own, smaller copies of the pictures the user chose. The photo picker hands over one
 * picture at a time, so no permission is needed, and a widget keeps its picture if the original goes.
 */
object Photos {
    private const val SIZE = 1200
    private val worker = Executors.newSingleThreadExecutor()
    private val open = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun folder(context: Context) = File(context.filesDir, "photos")

    fun load(context: Context, name: String): Bitmap? {
        if (name.isEmpty()) return null
        return open[name] ?: BitmapFactory.decodeFile(File(folder(context), name).path)?.also { open.put(name, it) }
    }

    /** Copies a picture in the background and says, on the main thread, what to call it; null if it is unreadable. */
    fun import(context: Context, from: Uri, done: (String?) -> Unit) {
        val app = context.applicationContext
        worker.execute {
            val name = try {
                val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, from)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val by = SIZE.toFloat() / maxOf(info.size.width, info.size.height)
                    if (by < 1) decoder.setTargetSize((info.size.width * by).toInt().coerceAtLeast(1), (info.size.height * by).toInt().coerceAtLeast(1))
                }
                val file = File(folder(app).apply { mkdirs() }, "${UUID.randomUUID()}.webp")
                file.outputStream().use { picture.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, it) }
                file.name
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
            ContextCompat.getMainExecutor(app).execute {
                done(name)
                clean(app)
            }
        }
    }

    /** Deletes the copies no widget shows any more. */
    fun clean(context: Context) {
        val used = WidgetStore.photos(context)
        val folder = folder(context)
        worker.execute { folder.listFiles().orEmpty().filter { it.name !in used }.forEach(File::delete) }
    }
}
