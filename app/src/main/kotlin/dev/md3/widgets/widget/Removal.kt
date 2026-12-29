package dev.md3.widgets.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.core.content.edit
import dev.md3.widgets.engine.WidgetSpec
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Takes widgets off the home screen. Android lets only the launcher do that, but it deletes the
 * widgets of a provider that is gone: so the kind is switched off until they are, and on again.
 * That is also why it is always all widgets of a kind.
 */
object Removal {
    private const val PENDING = "removing"

    /** Android tells the launcher after one to ten seconds. */
    private const val PATIENCE = 20_000L

    private fun switch(context: Context, provider: ComponentName, on: Boolean) = context.packageManager.setComponentEnabledSetting(
        provider, if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
    )

    /** Removes all widgets of the kind [spec]. False if they are still there. */
    suspend fun remove(context: Context, spec: WidgetSpec): Boolean = withContext(NonCancellable) {
        val app = context.applicationContext
        val provider = ComponentName(app, Providers.all.getValue(spec))
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(provider)
        if (ids.isEmpty()) return@withContext true
        Config.prefs(app).edit(commit = true) { putString(PENDING, provider.className) }
        switch(app, provider, false)
        val end = SystemClock.elapsedRealtime() + PATIENCE
        while (manager.getAppWidgetIds(provider).isNotEmpty() && SystemClock.elapsedRealtime() < end) delay(150)
        val gone = manager.getAppWidgetIds(provider).isEmpty()
        // The launcher hears of it at the same time; it needs a moment to clear the place.
        delay(1500)
        switch(app, provider, true)
        Config.prefs(app).edit { remove(PENDING) }
        if (gone) Updater.forget(app, ids)
        gone
    }

    /** Switches a kind on again whose removal was cut short, for example by a restart. */
    fun repair(context: Context) {
        val left = Config.prefs(context).getString(PENDING, null) ?: return
        switch(context, ComponentName(context.packageName, left), true)
        Config.prefs(context).edit { remove(PENDING) }
    }
}
