package dev.md3.widgets.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import dev.md3.widgets.WidgetActivity
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.WidgetSpec

/** Turns the [Action]s the widgets name into something the launcher can send. */
object Taps {
    private const val NAME = "name"
    private const val VALUE = "value"

    fun of(context: Context, spec: WidgetSpec, widgetId: Int, action: Action): PendingIntent? = when (action.name) {
        "none" -> null
        Action.SETTINGS -> activity(context, widgetId, WidgetActivity.intent(context, widgetId))
        Action.OPEN -> when (spec.opens) {
            Opens.CLOCK -> activity(context, widgetId, Intent(AlarmClock.ACTION_SHOW_ALARMS))
            Opens.WEATHER -> of(context, spec, widgetId, Action(Action.REFRESH))
            Opens.CALENDAR -> activity(context, widgetId, Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()))
        }
        Action.NEW_EVENT -> activity(context, widgetId, Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI))
        else -> broadcast(context, widgetId, action)
    }

    private fun activity(context: Context, id: Int, intent: Intent) = PendingIntent.getActivity(
        context, id, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** The action is part of the intent's identity, so two buttons of a widget never get mixed up. */
    private fun broadcast(context: Context, id: Int, action: Action) = PendingIntent.getBroadcast(
        context, id,
        Intent(context, TapReceiver::class.java).setAction("${action.name}/${action.value}")
            .putExtra(NAME, action.name).putExtra(VALUE, action.value).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun run(context: Context, intent: Intent) {
        when (intent.getStringExtra(NAME)) {
            Action.REFRESH -> WeatherJob.now(context)
        }
    }
}

/** Runs the taps that need no screen. */
class TapReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Taps.run(context, intent)
}
