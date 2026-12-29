package dev.md3.widgets.widget

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Bundle
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import dev.md3.widgets.R
import dev.md3.widgets.ThemeMode
import dev.md3.widgets.WidgetActivity
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.engine.WidgetSpec
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher

/**
 * Keeps the placed widgets current. There is one alarm a minute for all of them together,
 * only while at least one is placed, and it never wakes a sleeping phone. Everything else
 * happens on one background thread, so the app's and the launcher's main threads stay free.
 */
object Updater {
    private const val TAG = "Updater"
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "widgets").apply { priority = Thread.NORM_PRIORITY - 1 } }

    /** The one thread that draws widgets, for previews too: fonts and shapes are cached without locks. */
    val dispatcher = worker.asCoroutineDispatcher()

    /** Placed widgets and their kind. Asked for once per process, then kept up by the providers. */
    private var placed: ConcurrentHashMap<Int, WidgetSpec>? = null

    @Synchronized
    fun placed(context: Context): MutableMap<Int, WidgetSpec> = placed ?: ConcurrentHashMap<Int, WidgetSpec>().also { map ->
        val manager = AppWidgetManager.getInstance(context)
        for ((spec, provider) in Providers.all) {
            for (id in manager.getAppWidgetIds(ComponentName(context, provider))) map[id] = spec
        }
        placed = map
    }

    /** Redraws all placed widgets, or those [which] picks, then runs [done]. */
    fun refresh(context: Context, which: (Int, WidgetSpec) -> Boolean = { _, _ -> true }, done: () -> Unit = {}) {
        val app = context.applicationContext
        worker.execute {
            try {
                val widgets = placed(app)
                schedule(app, widgets.isNotEmpty())
                val chosen = widgets.filter { which(it.key, it.value) }
                if (chosen.isNotEmpty()) {
                    val manager = AppWidgetManager.getInstance(app)
                    val at = moment(app, chosen.map { (id, spec) -> WidgetStore.Scope(spec, id) })
                    val dark = isNight(app)
                    for ((id, spec) in chosen) {
                        try {
                            manager.updateAppWidget(id, views(app, spec, id, at, dark, manager.getAppWidgetOptions(id)))
                        } catch (e: RuntimeException) {
                            // One widget the launcher rejects must not stop the clocks after it.
                            Log.w(TAG, "Could not update ${spec.id}", e)
                        }
                    }
                }
            } finally {
                done()
            }
        }
    }

    fun moment(context: Context, scopes: List<WidgetStore.Scope>) = Moment(
        LocalDateTime.now(), DateFormat.is24HourFormat(context), context.resources.configuration.locales[0],
        StatusSource.read(context, scopes),
    )

    /** The system's mode, even while the app itself is set to light or dark. */
    fun isNight(context: Context): Boolean {
        val shown = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        if (ThemeMode.saved(context) == ThemeMode.SYSTEM) return shown
        return when (context.getSystemService(UiModeManager::class.java).nightMode) {
            UiModeManager.MODE_NIGHT_YES -> true
            UiModeManager.MODE_NIGHT_NO -> false
            else -> shown
        }
    }

    private fun views(context: Context, spec: WidgetSpec, id: Int, at: Moment, dark: Boolean, options: Bundle): RemoteViews {
        val values = WidgetStore.values(context, WidgetStore.Scope(spec, id))
        val sizes = sizes(options, spec)
        fun build(size: SizeF): RemoteViews {
            val density = context.resources.displayMetrics.density
            val width = (size.width * density).toInt().coerceAtLeast(1)
            val height = (size.height * density).toInt().coerceAtLeast(1)
            val picture = Renderer.draw(context, spec, values, at, dark, width, height)
            return RemoteViews(context.packageName, R.layout.widget_clock).apply {
                setImageViewBitmap(R.id.picture, picture.bitmap)
                setContentDescription(R.id.picture, context.getString(R.string.widget_reads, "${at.hours}:${at.minutes}", spec.name))
                if (picture.second == null) {
                    setViewVisibility(R.id.second_box, View.GONE)
                } else {
                    setViewVisibility(R.id.second_box, View.VISIBLE)
                    setIcon(R.id.second, "setSecondHand", Icon.createWithBitmap(picture.second))
                    // The hand turns around the middle of its view; padding moves that onto the dial's.
                    val dx = (2 * picture.cx - picture.bitmap.width).toInt()
                    val dy = (2 * picture.cy - picture.bitmap.height).toInt()
                    setViewPadding(R.id.second_box, maxOf(dx, 0), maxOf(dy, 0), maxOf(-dx, 0), maxOf(-dy, 0))
                }
                tap(context, id, values.choice("tap"))?.let { setOnClickPendingIntent(R.id.widget, it) }
            }
        }
        // Only a dial with a second hand needs its exact size for each orientation; other
        // pictures are drawn once and shrunk by the launcher.
        val second = sizes.size > 1 && spec.second != null
        return if (second) RemoteViews(sizes.associateWith(::build)) else build(sizes.first())
    }

    /** The sizes the launcher shows the widget at, largest first. */
    @Suppress("DEPRECATION")
    private fun sizes(options: Bundle, spec: WidgetSpec): List<SizeF> {
        val told = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty()
            .filter { it.width > 0 && it.height > 0 }.distinct()
        if (told.isNotEmpty()) {
            return told.sortedByDescending { minOf(it.width / spec.width, it.height / spec.height) }.take(2)
        }
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return listOf(if (width > 0 && height > 0) SizeF(width.toFloat(), height.toFloat()) else SizeF(spec.width * 0.7f, spec.height * 0.7f))
    }

    private fun tap(context: Context, id: Int, action: String): PendingIntent? {
        val intent = when (action) {
            "clock" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
            "settings" -> WidgetActivity.intent(context, id)
            else -> return null
        }
        return PendingIntent.getActivity(
            context, id, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun schedule(context: Context, on: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val tick = PendingIntent.getBroadcast(
            context, 0, Intent(context, TickReceiver::class.java).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!on) return alarms.cancel(tick)
        val next = (System.currentTimeMillis() / 60_000 + 1) * 60_000
        // RTC, not RTC_WAKEUP: with the screen off and the phone asleep, nothing runs.
        if (alarms.canScheduleExactAlarms()) alarms.setExact(AlarmManager.RTC, next, tick)
        else alarms.setWindow(AlarmManager.RTC, next, 60_000, tick)
    }
}

/** The minute, and everything else that makes the shown time wrong. */
@SuppressLint("UnsafeProtectedBroadcastReceiver") // Not exported, and every action means the same: draw again.
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Updater.refresh(context, done = pending::finish)
        WeatherJob.plan(context)
    }
}
