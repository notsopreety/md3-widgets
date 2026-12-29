package dev.md3.widgets.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import dev.md3.widgets.DeskActivity
import dev.md3.widgets.HelperActivity
import dev.md3.widgets.WidgetActivity
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.WidgetSpec

/** Turns the [Action]s the widgets name into something the launcher can send. */
object Taps {
    private const val NAME = "name"
    private const val VALUE = "value"
    private const val WIDGET = "widget"

    /** Digital Wellbeing, where the phone has it. */
    private const val WELLBEING = "android.settings.ACTION_DIGITAL_WELLBEING_SETTINGS"

    fun of(context: Context, spec: WidgetSpec, widgetId: Int, action: Action): PendingIntent? = when (action.name) {
        "none" -> null
        Action.SETTINGS -> activity(context, widgetId, WidgetActivity.intent(context, widgetId))
        Action.OPEN -> when (spec.opens) {
            Opens.CLOCK -> activity(context, widgetId, Intent(AlarmClock.ACTION_SHOW_ALARMS))
            Opens.WEATHER -> of(context, spec, widgetId, Action(Action.REFRESH))
            Opens.BATTERY -> activity(context, widgetId, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
            Opens.STORAGE -> activity(context, widgetId, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
            Opens.BLUETOOTH -> activity(context, widgetId, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            Opens.APP -> null // So are its buttons.
            Opens.DATA -> activity(context, widgetId, Intent(Settings.ACTION_DATA_USAGE_SETTINGS))
            Opens.COMPASS -> of(context, spec, widgetId, Action(Action.COMPASS))
            Opens.SWITCH -> null // The whole widget is a zone.
            Opens.PLAYER -> TrackSource.open(context) ?: activity(context, widgetId, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))
            Opens.SCREEN -> activity(context, widgetId, Intent(WELLBEING).takeIf { it.resolveActivity(context.packageManager) != null } ?: Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            Opens.HEALTH -> activity(
                context, widgetId,
                Intent("android.health.connect.action.HEALTH_HOME_SETTINGS").takeIf { it.resolveActivity(context.packageManager) != null } ?: WidgetActivity.intent(context, widgetId),
            )
            Opens.CONTACTS -> activity(context, widgetId, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
            Opens.DATES -> of(context, spec, widgetId, Action(Action.EDIT, "dates"))
            Opens.TASKS -> of(context, spec, widgetId, Action(Action.EDIT, "tasks"))
            Opens.NOTES -> of(context, spec, widgetId, Action(Action.EDIT, "notes"))
            Opens.TRANSLATE -> of(context, spec, widgetId, Action(Action.EDIT, "translate"))
            Opens.MAIL -> of(context, spec, widgetId, Action(Action.LAUNCH, "mail"))
            Opens.SEARCH -> of(context, spec, widgetId, Action(Action.LAUNCH, "search"))
            Opens.ASSISTANT -> of(context, spec, widgetId, Action(Action.LAUNCH, "assistant"))
            Opens.GITHUB -> of(context, spec, widgetId, Action(Action.WEB, "github.com/${GithubSource.login(context)}"))
            Opens.NOTHING -> null
            Opens.CALENDAR -> activity(context, widgetId, Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()))
        }
        Action.NEW_EVENT -> activity(context, widgetId, Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI))
        Action.DIAL -> activity(context, widgetId, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", action.value, null)))
        Action.MESSAGE -> activity(context, widgetId, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", action.value, null)))
        Action.APP -> ComponentName.unflattenFromString(action.value)?.let { activity(context, widgetId, Intent.makeMainActivity(it)) }
        Action.EDIT -> activity(context, widgetId, DeskActivity.intent(context, action.value))
        Action.LAUNCH, Action.WEB, Action.SHELF -> activity(context, widgetId, HelperActivity.intent(context, action))
        Action.SWITCH -> when (action.value) {
            "output" -> activity(context, widgetId, Intent(Settings.Panel.ACTION_VOLUME))
            "wifi" -> activity(context, widgetId, Intent(Settings.Panel.ACTION_WIFI))
            "bluetooth" -> activity(context, widgetId, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            "dark" -> activity(context, widgetId, Intent(Settings.ACTION_DISPLAY_SETTINGS))
            "airplane" -> activity(context, widgetId, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            "location" -> activity(context, widgetId, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            "data" -> activity(context, widgetId, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            "hotspot" -> of(context, spec, widgetId, Action(Action.LAUNCH, "hotspot"))
            "dnd", "ring", "vibrate", "silent", "rotation" ->
                if (Switcher.permit(context, action.value) == null) broadcast(context, widgetId, action)
                else activity(context, widgetId, HelperActivity.intent(context, action))
            "record" -> if (RecordService.running) broadcast(context, widgetId, Action(Action.SWITCH, "record_stop"))
            else activity(context, widgetId, HelperActivity.intent(context, action))
            else -> broadcast(context, widgetId, action)
        }
        else -> broadcast(context, widgetId, action)
    }

    /** A page of this app starts anew: one left open for another widget would only come to the front. */
    private fun activity(context: Context, id: Int, intent: Intent) = PendingIntent.getActivity(
        context, id,
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or if (intent.component?.packageName == context.packageName) Intent.FLAG_ACTIVITY_CLEAR_TASK else 0),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** The action is part of the intent's identity, so two buttons of a widget never get mixed up. */
    internal fun broadcast(context: Context, id: Int, action: Action) = PendingIntent.getBroadcast(
        context, id,
        Intent(context, TapReceiver::class.java).setAction("${action.name}/${action.value}")
            .putExtra(NAME, action.name).putExtra(VALUE, action.value).putExtra(WIDGET, id).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun run(context: Context, intent: Intent, done: () -> Unit) {
        val value = intent.getStringExtra(VALUE).orEmpty()
        when (intent.getStringExtra(NAME)) {
            Action.SWITCH -> Switcher.flip(context, value)
            Action.COMPASS -> return HeadingSource.run(context, done)
            Action.LIGHT -> return LightSource.run(context, value, done)
            Action.TRANSLATE -> return TranslationSource.run(context, value, done)
            Action.DESK -> Desk.run(context, value)
            Action.COPY -> context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, value))
            Action.MEDIA -> TrackSource.command(context, value)
            Action.GLOBAL -> ScreenService.perform(context, value)
            Action.SET -> {
                val id = intent.getIntExtra(WIDGET, 0)
                val spec = Updater.placed(context)[id] ?: return done()
                value.split(';').forEach { change ->
                    val setting = spec.settings.firstOrNull { it.key == change.substringBefore('=') } ?: return@forEach
                    val new = change.substringAfter('=')
                    WidgetStore.put(context, WidgetStore.Scope(spec, id), setting, if (setting is Setting.Range) new.toInt() else new)
                }
                Updater.refresh(context, { other, _ -> other == id })
            }
            Action.REFRESH -> Updater.placed(context)[intent.getIntExtra(WIDGET, 0)]?.let { spec ->
                WebJob.Feed.entries.filter { it.need in spec.needs && Sources.of(setOf(it.need)).all { source -> source.setup(context) == null } }.forEach { it.now(context) }
            }
        }
        done()
    }
}

/** Runs the taps that need no screen. */
class TapReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Taps.run(context, intent, pending::finish)
    }
}
