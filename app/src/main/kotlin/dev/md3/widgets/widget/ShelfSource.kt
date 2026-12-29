package dev.md3.widgets.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Size
import androidx.core.net.toUri
import dev.md3.widgets.engine.Item
import dev.md3.widgets.engine.Need
import org.json.JSONObject

/** Files at hand. The shelf keeps only where they are, never a copy, so taking one off deletes nothing. */
object ShelfSource : Source<List<Item>>(Need.SHELF) {
    private const val MOST = 12
    private val thumbs = HashMap<String, Bitmap?>()

    private class Entry(val address: String, val name: String)

    private fun entries(context: Context) = Desk.list(context, "shelf") { Entry(it.getString("address"), it.getString("name")) }

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = entries(context).map { file ->
        Item(file.address, file.name, thumbs.getOrPut(file.address) { thumb(context, file.address.toUri()) })
    }

    private fun thumb(context: Context, uri: Uri): Bitmap? = try {
        if (context.contentResolver.getType(uri).orEmpty().substringBefore('/') in setOf("image", "video")) context.contentResolver.loadThumbnail(uri, Size(256, 256), null) else null
    } catch (_: Exception) {
        null // Gone, or without a picture.
    }

    fun add(context: Context, files: List<Uri>) {
        val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
        files.forEach { context.contentResolver.takePersistableUriPermission(it, flag) }
        val new = files.map { Entry(it.toString(), name(context, it)) }
        store(context, (new + entries(context)).distinctBy { it.address }.take(MOST))
    }

    fun clear(context: Context) = store(context, emptyList())

    private fun store(context: Context, all: List<Entry>) {
        val kept = all.mapTo(HashSet()) { it.address }
        context.contentResolver.persistedUriPermissions.filter { it.uri.toString() !in kept }
            .forEach { context.contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        thumbs.keys.retainAll(kept)
        Desk.save(context, "shelf", all) { JSONObject().put("address", it.address).put("name", it.name) }
        Updater.news(context, Need.SHELF)
    }

    private fun name(context: Context, uri: Uri) = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment.orEmpty()

    fun addresses(context: Context) = entries(context).map { it.address.toUri() }
}
