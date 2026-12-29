package dev.md3.widgets.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Values
import dev.md3.widgets.engine.WidgetSpec

/**
 * What the user changed. A setting is looked up on the placed widget first, then on its kind,
 * then among those for all widgets, and otherwise has the default from its schema; only differences are stored.
 */
object WidgetStore {
    /** Whose settings are read or written: a kind of widget, or one placed on the home screen. */
    class Scope(val spec: WidgetSpec, val widgetId: Int? = null) {
        internal val prefix get() = if (widgetId == null) "${spec.id}/" else "#$widgetId/"
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun values(context: Context, scope: Scope): Values {
        val all = prefs(context).all
        return Values(scope.spec.settings) { key ->
            (if (scope.widgetId != null) all[scope.prefix + key] else null) ?: all["${scope.spec.id}/$key"]
                ?: all[EVERY + key]
        }
    }

    /** The colour scheme of every widget that has none of its own. */
    fun scheme(context: Context): String = prefs(context).getString(EVERY + SCHEME, null) ?: "default"

    fun putScheme(context: Context, scheme: String) = prefs(context).edit { putString(EVERY + SCHEME, scheme) }

    /** What widgets have for the setting [key] unless the user chose otherwise for them; null for the widget's own default. */
    fun common(context: Context, key: String): Any? = prefs(context).all[EVERY + key]

    fun putCommon(context: Context, key: String, value: Any?) = prefs(context).edit {
        when (value) {
            null -> remove(EVERY + key)
            is Boolean -> putBoolean(EVERY + key, value)
            is Int -> putInt(EVERY + key, value)
            else -> putString(EVERY + key, value.toString())
        }
    }

    const val SCHEME = "scheme"
    private const val EVERY = "*/"

    fun put(context: Context, scope: Scope, setting: Setting, value: Any) = prefs(context).edit {
        val key = scope.prefix + setting.key
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            else -> putString(key, value.toString())
        }
    }

    fun reset(context: Context, scope: Scope) {
        val prefs = prefs(context)
        val keys = prefs.all.keys.filter { it.startsWith(scope.prefix) }
        prefs.edit { keys.forEach(::remove) }
    }

    /** The names of all photos any widget uses. */
    fun photos(context: Context): Set<String> = prefs(context).all.entries.flatMapTo(mutableSetOf()) { (key, value) ->
        // A widget may have several photos, and a contact brings its own along.
        val name = key.substringAfter('/')
        if (name.startsWith("photo") || name.startsWith("contact")) value.toString().split('\n') else emptyList()
    }

    fun isChanged(context: Context, scope: Scope) = prefs(context).all.keys.any { it.startsWith(scope.prefix) }

    fun delete(context: Context, widgetIds: IntArray) {
        val prefs = prefs(context)
        val gone = widgetIds.map { "#$it/" }
        val keys = prefs.all.keys.filter { key -> gone.any(key::startsWith) }
        prefs.edit { keys.forEach(::remove) }
    }

    /** After a restore from a backup the launcher hands out new ids. */
    fun move(context: Context, from: IntArray, to: IntArray) {
        val prefs = prefs(context)
        val all = prefs.all
        prefs.edit {
            from.zip(to).forEach { (old, new) ->
                all.filterKeys { it.startsWith("#$old/") }.forEach { (key, value) ->
                    val target = "#$new/" + key.substringAfter('/')
                    when (value) {
                        is Boolean -> putBoolean(target, value)
                        is Int -> putInt(target, value)
                        is String -> putString(target, value)
                    }
                }
            }
        }
    }
}
