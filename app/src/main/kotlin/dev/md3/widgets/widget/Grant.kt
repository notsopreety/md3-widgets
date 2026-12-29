package dev.md3.widgets.widget

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import dev.md3.widgets.Granter
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym

/** Everything the user can allow, each for some of the widgets. The app works without any of it. */
enum class Grant(
    val symbol: Char, val title: Int, val hint: Int,
    /** Asked for in a dialog; the others are switches in the system's settings. */
    val permission: String? = null, private val page: ((Context) -> Intent?)? = null,
) {
    LOCATION(Sym.location_on, R.string.grant_location, R.string.grant_location_hint, Place.PERMISSION),
    NOTIFICATIONS(
        Sym.notifications, R.string.grant_notifications, R.string.grant_notifications_hint,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null,
    ),
    CALENDAR(Sym.calendar_month, R.string.grant_calendar, R.string.need_calendar_hint, Manifest.permission.READ_CALENDAR),
    CONTACTS(Sym.contacts, R.string.grant_contacts, R.string.need_contacts_hint, Manifest.permission.READ_CONTACTS),
    BLUETOOTH(Sym.bluetooth, R.string.grant_bluetooth, R.string.need_bluetooth_hint, Manifest.permission.BLUETOOTH_CONNECT),
    STEPS(Sym.directions_walk, R.string.grant_steps, R.string.need_steps_hint, Manifest.permission.ACTIVITY_RECOGNITION),
    HEALTH(Sym.monitor_heart, R.string.grant_health, R.string.need_health_hint),
    MEDIA(Sym.music_note, R.string.grant_media, R.string.grant_media_hint, page = { TrackSource.setup(it)?.screen }),
    USAGE(Sym.hourglass_top, R.string.grant_usage, R.string.need_usage_hint, page = { ScreenSource.setup(it)?.screen }),
    QUIET(Sym.do_not_disturb_on, R.string.grant_quiet, R.string.grant_quiet_hint, page = { Switcher.permit(it, "dnd") }),
    ROTATION(Sym.screen_rotation, R.string.grant_rotation, R.string.grant_rotation_hint, page = { Switcher.permit(it, "rotation") });

    private val permissions get() = if (this == HEALTH) HealthSource.PERMISSIONS else listOfNotNull(permission)

    /** Whether this phone knows it at all. */
    fun exists(context: Context) = when (this) {
        NOTIFICATIONS -> permission != null
        HEALTH -> HealthSource.exists(context)
        else -> true
    }

    fun granted(context: Context) = when {
        this == HEALTH -> !exists(context) || HealthSource.granted(context)
        permission != null -> context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        page != null -> page(context) == null
        else -> true
    }

    private fun screen(context: Context): Intent? = page?.invoke(context)

    fun ask(context: Context, granter: Granter) {
        if (permissions.isNotEmpty()) granter.ask(permissions) { settle(context) } else screen(context)?.let(granter::open)
    }

    companion object {
        /** All that Android asks for in dialogs, one after the other. */
        fun askAll(context: Context, granter: Granter) =
            granter.ask(entries.filter { !it.granted(context) }.mapNotNull { it.permission }) {
                settle(context)
                // Health data has a dialog of its own, which does not mix with the others.
                if (!HEALTH.granted(context)) HEALTH.ask(context, granter)
            }

        /** Without a city of the user's, being allowed to know the place means to use it. */
        private fun settle(context: Context) {
            if (Place.allowed(context) && WeatherStore.city(context).isEmpty() && !WeatherStore.follows(context)) {
                WeatherStore.follow(context, true)
                WebJob.Feed.WEATHER.now(context)
            }
            HealthSource.wake(context, now = true)
            Sources.plan(context)
        }
    }
}
