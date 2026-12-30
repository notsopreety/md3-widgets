package dev.md3.widgets.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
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
    internal const val WIDGET = "widget"

    /** Where the button that is being made lies in its tile, and how wide it is; see [Spots]. */
    private var place = floatArrayOf(0f, 0f, -1f)

    /**
     * Whether the buttons are for the other way to hold the phone. Those need taps of their own, since equal ones are the
     * same to Android and would bring along the wrong place; and glass only follows a screen held upright.
     */
    var turned = false

    private fun code(id: Int) = if (turned) id or (1 shl 28) else id

    /** The same for a button at ([left], [top]) of the tile. Only the thread that draws makes any. */
    fun of(context: Context, spec: WidgetSpec, widgetId: Int, action: Action, left: Float, top: Float, wide: Float): PendingIntent? {
        place = floatArrayOf(left, top, wide)
        return try { of(context, spec, widgetId, action) } finally { place = floatArrayOf(0f, 0f, -1f) }
    }

    /** Our own pages and receivers are told where the tap was. Only those: a changeable intent must not be able to lead elsewhere. */
    private fun told(context: Context, id: Int, intent: Intent): Int {
        if (intent.component?.packageName != context.packageName) return PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        Spots.note(intent, if (turned) 0 else id, place[0], place[1], place[2])
        return PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    }

    fun of(context: Context, spec: WidgetSpec, widgetId: Int, action: Action): PendingIntent? = when (action.name) {
        "none" -> null
        Action.SETTINGS -> activity(context, widgetId, WidgetActivity.intent(context, widgetId))
        Action.OPEN -> when (spec.opens) {
            Opens.APP, Opens.SWITCH, Opens.NOTHING -> null // So are its buttons, or the whole widget is one.
            Opens.COMPASS -> of(context, spec, widgetId, Action(Action.COMPASS))
            Opens.PLAYER -> TrackSource.open(context) ?: launch(context, widgetId, spec.opens.launch)
            Opens.DATES -> of(context, spec, widgetId, Action(Action.EDIT, "dates"))
            Opens.TASKS -> of(context, spec, widgetId, Action(Action.EDIT, "tasks"))
            Opens.GITHUB -> of(context, spec, widgetId, Action(Action.WEB, "github.com/${GithubSource.login(context)}"))
            // Until there is a picture, a tap is for choosing one.
            Opens.PHOTOS -> if (empty(context, spec, widgetId)) of(context, spec, widgetId, Action(Action.SETTINGS)) else launch(context, widgetId, spec.opens.launch)
            else -> launch(context, widgetId, spec.opens.launch)
        }
        Action.OTHER -> of(context, spec, widgetId, WidgetStore.values(context, WidgetStore.Scope(spec, widgetId)).text(Action.OTHER_APP).let { if (it.isEmpty()) Action(Action.SETTINGS) else Action(Action.APP, it) })
        Action.NEW_EVENT -> activity(context, widgetId, Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI))
        Action.DIAL -> activity(context, widgetId, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", action.value, null)))
        Action.MESSAGE -> activity(context, widgetId, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", action.value, null)))
        Action.APP -> ComponentName.unflattenFromString(action.value)?.let { activity(context, widgetId, Intent.makeMainActivity(it)) }
        Action.EDIT -> if (action.value == "note:0") launch(context, widgetId, "note_new") else activity(context, widgetId, DeskActivity.intent(context, action.value))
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

    /** What to open is only looked up at the tap: apps come and go, and what one phone has is missing on the next. */
    private fun launch(context: Context, id: Int, key: String) = activity(context, id, HelperActivity.intent(context, Action(Action.LAUNCH, key)))

    private fun empty(context: Context, spec: WidgetSpec, id: Int) = WidgetStore.values(context, WidgetStore.Scope(spec, id)).let { values ->
        spec.settings.filterIsInstance<Setting.Photo>().all { values.text(it.key).isEmpty() }
    }

    /** A page of this app starts anew: one left open for another widget would only come to the front. */
    private fun activity(context: Context, id: Int, intent: Intent) = PendingIntent.getActivity(
        context, code(id),
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or if (intent.component?.packageName == context.packageName) Intent.FLAG_ACTIVITY_CLEAR_TASK else 0),
        told(context, id, intent),
    )

    /** The action is part of the intent's identity, so two buttons of a widget never get mixed up. */
    internal fun broadcast(context: Context, id: Int, action: Action): PendingIntent {
        val intent = Intent(context, TapReceiver::class.java).setAction("${action.name}/${action.value}")
            .putExtra(NAME, action.name).putExtra(VALUE, action.value).putExtra(WIDGET, id).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        return PendingIntent.getBroadcast(context, code(id), intent, told(context, id, intent))
    }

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
        Spots.learn(context, intent)
        Updater.ripple(context, intent.getIntExtra(Taps.WIDGET, 0), intent.sourceBounds)
        Taps.run(context, intent, pending::finish)
    }
}
