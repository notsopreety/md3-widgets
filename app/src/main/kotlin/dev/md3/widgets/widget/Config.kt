package dev.md3.widgets.widget

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.core.content.edit
import dev.md3.widgets.R

/** Choices that hold for the whole app rather than for a widget. */
object Config {
    internal fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    enum class Motion(@param:StringRes val label: Int) { AUTO(R.string.motion_auto), ON(R.string.motion_on), OFF(R.string.motion_off) }

    enum class Hours(@param:StringRes val label: Int) { AUTO(R.string.hours_auto), H12(R.string.hours_12), H24(R.string.hours_24) }

    enum class Units(@param:StringRes val label: Int) { AUTO(R.string.units_auto), CELSIUS(R.string.units_celsius), FAHRENHEIT(R.string.units_fahrenheit) }

    /** Whose colours the app and its widgets take. */
    enum class Colours(@param:StringRes val label: Int) { AUTO(R.string.colours_auto), WALLPAPER(R.string.colours_wallpaper), PHONE(R.string.colours_phone) }

    private inline fun <reified T : Enum<T>> read(context: Context, key: String, or: T): T =
        prefs(context).getString(key, null)?.let { saved -> enumValues<T>().firstOrNull { it.name == saved } } ?: or

    fun motion(context: Context) = read(context, "motion", Motion.AUTO)

    fun hours(context: Context) = read(context, "hours", Hours.AUTO)

    fun units(context: Context) = read(context, "units", Units.AUTO)

    fun colours(context: Context) = read(context, "colours", Colours.AUTO)

    fun put(context: Context, value: Enum<*>) = prefs(context).edit {
        val key = when (value) {
            is Motion -> "motion"
            is Hours -> "hours"
            is Colours -> "colours"
            else -> "units"
        }
        putString(key, value.name)
        // The clocks with a switch of their own for it start from this choice.
        if (value is Hours) WidgetStore.putCommon(context, "use24h", if (value == Hours.AUTO) null else value == Hours.H24)
    }

    /** What the widgets call the user; empty if they have not said. */
    fun name(context: Context) = prefs(context).getString("name", "")!!

    fun putName(context: Context, name: String) = prefs(context).edit { putString("name", name.trim()) }

    fun welcomed(context: Context) = prefs(context).getBoolean("welcomed", false)

    fun putWelcomed(context: Context) = prefs(context).edit { putBoolean("welcomed", true) }

    /**
     * Whether widgets may be animated. Left to itself the app spares weak phones and low batteries,
     * and follows the system's switch for removing animations.
     */
    fun lively(context: Context) = when (motion(context)) {
        Motion.ON -> true
        Motion.OFF -> false
        Motion.AUTO -> !context.getSystemService(ActivityManager::class.java).isLowRamDevice &&
            !context.getSystemService(PowerManager::class.java).isPowerSaveMode &&
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0
    }

    fun is24h(context: Context) = when (hours(context)) {
        Hours.AUTO -> DateFormat.is24HourFormat(context)
        Hours.H12 -> false
        Hours.H24 -> true
    }
}
