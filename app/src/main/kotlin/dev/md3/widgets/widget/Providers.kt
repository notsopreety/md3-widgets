package dev.md3.widgets.widget

import dev.md3.widgets.photo.Photos
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import dev.md3.widgets.engine.WidgetSpec

/** Tells the [Updater] what is placed. A kind of widget only needs an empty subclass. */
abstract class WidgetProvider(private val spec: WidgetSpec) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Updater.placed(context).putAll(ids.associateWith { spec })
        draw(context, ids)
        Sources.plan(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        draw(context, intArrayOf(id))

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach(Updater.placed(context)::remove)
        WidgetStore.delete(context, ids)
        Photos.clean(context)
        draw(context, IntArray(0))
        Sources.plan(context)
    }

    override fun onRestored(context: Context, oldIds: IntArray, newIds: IntArray) = WidgetStore.move(context, oldIds, newIds)

    private fun draw(context: Context, ids: IntArray) {
        val pending = goAsync()
        Updater.refresh(context, { id, _ -> id in ids }) { pending?.finish() }
    }
}

object Providers {
    val all: Map<WidgetSpec, Class<out WidgetProvider>> get() = Kinds

    /** Asks the launcher to place [spec]. False if this launcher cannot do that. */
    fun requestPin(context: Context, spec: WidgetSpec): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(context, all.getValue(spec)), null, null)
    }
}
