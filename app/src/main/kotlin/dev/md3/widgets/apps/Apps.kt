package dev.md3.widgets.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.createBitmap

/** An installed app as the widgets show it. */
class App(
    val name: String,
    /** Its icon without the mask of the launcher, to be cut into any shape. */
    val picture: Bitmap,
    /** Its one-coloured icon, white; null when the app has none. */
    val mono: Bitmap?,
)

/** The installed apps, each known by its launcher activity as "package/class". */
object Apps {
    private const val SIZE = 216
    private val known = LruCache<String, App>(40)

    fun load(context: Context, id: String): App? {
        if (id.isEmpty()) return null
        known[id]?.let { return it }
        val component = ComponentName.unflattenFromString(id) ?: return null
        return try {
            val packages = context.packageManager
            val info = packages.getActivityInfo(component, 0)
            val icon = info.loadIcon(packages)
            App(info.loadLabel(packages).toString(), picture(icon), mono(icon)).also { known.put(id, it) }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    /** All apps by name. Slow with many of them; call off the main thread. */
    fun list(context: Context): List<Pair<String, String>> = context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name).flattenToShortString() to it.loadLabel(context.packageManager).toString() }
        .distinctBy { it.first }.sortedBy { it.second.lowercase() }

    private fun picture(icon: Drawable) = createBitmap(SIZE, SIZE).also { bitmap ->
        val canvas = Canvas(bitmap)
        if (icon is AdaptiveIconDrawable) {
            listOfNotNull(icon.background, icon.foreground).forEach { layer(it, canvas) }
        } else {
            // An old icon has a shape of its own; on a white plate it fits into any other.
            canvas.drawColor(Color.WHITE)
            val edge = SIZE / 6
            icon.setBounds(edge, edge, SIZE - edge, SIZE - edge)
            icon.draw(canvas)
        }
    }

    private fun mono(icon: Drawable): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val drawing = (icon as? AdaptiveIconDrawable)?.monochrome ?: return null
        return createBitmap(SIZE, SIZE).also { layer(drawing.mutate().apply { setTint(Color.WHITE) }, Canvas(it)) }
    }

    /** Of the 108 units of a layer the middle 72 are seen. */
    private fun layer(drawable: Drawable, canvas: Canvas) {
        drawable.setBounds(-SIZE / 4, -SIZE / 4, SIZE * 5 / 4, SIZE * 5 / 4)
        drawable.draw(canvas)
    }
}
