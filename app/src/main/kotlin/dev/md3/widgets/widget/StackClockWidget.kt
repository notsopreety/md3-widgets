package dev.md3.widgets.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import dev.md3.widgets.MainActivity
import dev.md3.widgets.R

/** Hours over minutes. The layout's TextClocks keep the time; this only wires the tap. */
class StackClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val views = RemoteViews(context.packageName, R.layout.widget_stack_clock)
        views.setOnClickPendingIntent(android.R.id.background, open)
        manager.updateAppWidget(ids, views)
    }
}
