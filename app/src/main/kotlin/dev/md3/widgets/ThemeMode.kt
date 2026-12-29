package dev.md3.widgets

import android.app.UiModeManager
import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit

/** The app's light/dark choice. The system applies it, so resources and Compose always agree. */
enum class ThemeMode(@StringRes val label: Int, private val nightMode: Int) {
    SYSTEM(R.string.theme_system, UiModeManager.MODE_NIGHT_AUTO),
    LIGHT(R.string.theme_light, UiModeManager.MODE_NIGHT_NO),
    DARK(R.string.theme_dark, UiModeManager.MODE_NIGHT_YES);

    companion object {
        private const val KEY = "theme_mode"

        private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        fun saved(context: Context): ThemeMode {
            val name = prefs(context).getString(KEY, null)
            return entries.firstOrNull { it.name == name } ?: SYSTEM
        }

        fun save(context: Context, mode: ThemeMode) {
            prefs(context).edit { putString(KEY, mode.name) }
            apply(context, mode)
        }

        fun apply(context: Context, mode: ThemeMode) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode.nightMode)
        }
    }
}
