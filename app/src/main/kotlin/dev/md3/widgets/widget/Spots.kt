package dev.md3.widgets.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.SizeF
import androidx.core.content.edit
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.engine.Spot
import kotlin.math.abs

/**
 * Where each widget lies on the screen. No launcher says so, but with every tap Android passes on the
 * place of what was tapped; what is known about the tapped button gives the place of the whole tile.
 */
object Spots {
    private const val WIDGET = "spot_widget"
    private const val LEFT = "spot_left"
    private const val TOP = "spot_top"
    private const val WIDE = "spot_wide"

    private fun prefs(context: Context) = context.getSharedPreferences("spots", Context.MODE_PRIVATE)

    /** Notes on a tap that it is on widget [id], at ([left], [top]) in its tile and [wide] pixels wide, -1 for all of it. */
    fun note(intent: Intent, id: Int, left: Float, top: Float, wide: Float): Intent = intent.putExtra(WIDGET, id).putExtra(LEFT, left).putExtra(TOP, top).putExtra(WIDE, wide)

    /** Learns from a tap that just came in. */
    fun learn(context: Context, intent: Intent?) {
        val at = intent?.sourceBounds ?: return
        val id = intent.getIntExtra(WIDGET, 0)
        val spec = Updater.placed(context)[id] ?: return
        val wide = intent.getFloatExtra(WIDE, -1f)
        // Two buttons that do the same share one intent, and only the last one's place is in it.
        if (wide > 0 && abs(at.width() - wide) > 4) return
        val scale = Updater.shrinks(context, spec, id)
        val left = at.left - intent.getFloatExtra(LEFT, 0f) * scale
        val top = at.top - intent.getFloatExtra(TOP, 0f) * scale
        val old = prefs(context).getString("$id", null)?.split(' ')?.map { it.toFloat() }
        if (old != null && abs(old[0] - left) < 3 && abs(old[1] - top) < 3) return
        prefs(context).edit { putString("$id", "$left $top") }
        if (Backdrop.ready && WidgetStore.values(context, WidgetStore.Scope(spec, id)).bool("glass")) Updater.refresh(context, { other, _ -> other == id }, moving = false)
    }

    fun known(context: Context, id: Int) = prefs(context).contains("$id")

    /** Its place, or the middle of the screen until the first tap. [size] is that of the picture, in pixels. */
    fun of(context: Context, id: Int?, width: Float, height: Float, scale: Float): Spot {
        val at = id?.let { prefs(context).getString("$it", null) }?.split(' ')?.map { it.toFloat() }
        val screen = Backdrop.screen(context)
        return if (at != null) Spot(at[0], at[1], width * scale, height * scale, scale)
        else Spot((screen.width() - width * scale) / 2, (screen.height() - height * scale) / 2, width * scale, height * scale, scale)
    }

    fun forget(context: Context, ids: IntArray) = prefs(context).edit { ids.forEach { remove("$it") } }
}
