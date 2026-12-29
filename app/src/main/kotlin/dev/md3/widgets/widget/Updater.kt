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
import android.view.Gravity
import android.os.SystemClock
import android.graphics.Bitmap
import android.os.PowerManager
import android.util.LruCache
import android.util.Log
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import dev.md3.widgets.R
import dev.md3.widgets.forTile
import dev.md3.widgets.spoken
import dev.md3.widgets.ThemeMode
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Live
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.engine.Status
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.Zone
import java.time.LocalDateTime
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlinx.coroutines.asCoroutineDispatcher

/**
 * Keeps the placed widgets current. One alarm serves them all, as often as the busiest of them
 * needs it, only while at least one is placed, and it never wakes a sleeping phone. Everything else
 * happens on one background thread, so the app's and the launcher's main threads stay free.
 */
object Updater {
    private const val TAG = "Updater"
    private const val DAY = 24 * 60L

    /** The largest picture that is kept to fade it away, in bytes. */
    private const val FADE = 2_000_000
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

    /** The local minute each widget was last drawn in, and what it showed. */
    private val drawn = ConcurrentHashMap<Int, Long>()
    private val shown = ConcurrentHashMap<Int, Status>()

    /** The music widgets that move by themselves. */
    private val beats = ConcurrentHashMap<Int, Beat>()

    /** What each widget looked like last, to fade it into its new look. */
    private val looks = object : LruCache<Int, Bitmap>(16_000_000) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    private fun localMinute() = System.currentTimeMillis().let { (it + TimeZone.getDefault().getOffset(it)) / 60_000 }

    /** Redraws the widgets whose time has come. */
    fun tick(context: Context, done: () -> Unit) {
        val now = localMinute()
        refresh(context, { id, spec -> drawn[id]?.let { it / spec.pace.minutes != now / spec.pace.minutes } ?: true }, true, done)
    }

    /** Draws the widgets that show any of [needs] again, if something about it did change. */
    fun news(context: Context, vararg needs: Need<*>, done: () -> Unit = {}) =
        refresh(context, { _, spec -> needs.any { it in spec.needs } }, true, done)

    /** Redraws all placed widgets, or those [which] picks, then runs [done]. [lazy] leaves out those that would look the same. */
    fun refresh(context: Context, which: (Int, WidgetSpec) -> Boolean = { _, _ -> true }, lazy: Boolean = false, done: () -> Unit = {}) {
        val app = context.applicationContext
        worker.execute {
            try {
                val widgets = placed(app)
                schedule(app, widgets.values.minOfOrNull { it.pace.minutes })
                val chosen = widgets.filter { which(it.key, it.value) }
                if (chosen.isNotEmpty()) {
                    val manager = AppWidgetManager.getInstance(app)
                    val at = moment(app, chosen.map { (id, spec) -> WidgetStore.Scope(spec, id) })
                    val dark = isNight(app)
                    val minute = localMinute()
                    val lively = Config.lively(app)
                    val watched = app.getSystemService(PowerManager::class.java).isInteractive
                    for ((id, spec) in chosen) {
                        val facts = at.status.only(spec.needs).still()
                        val same = lazy && spec.pace == Pace.NEWS && shown[id] == facts && drawn[id]?.div(DAY) == minute / DAY
                        val beat = beats[id]
                        if (same && beat == null) continue
                        if (same && beat != null && beat.lively == lively) {
                            // Nothing but the position can be new. Most reports only confirm it.
                            val track = at.status[Need.TRACK] ?: continue
                            if (abs(track.millis - beat.expected) < 700) continue
                            beats[id] = Beat(beat, track)
                            step(app, manager, id, beats.getValue(id), track.millis)
                            at.status[Need.LYRICS]?.let { sing(app, manager, id, beats.getValue(id), it.now, track.millis) }
                            continue
                        }
                        try {
                            manager.updateAppWidget(id, views(app, spec, id, at, dark, manager.getAppWidgetOptions(id), lively, lively && watched))
                            drawn[id] = minute
                            shown[id] = facts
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

    /** Milliseconds until the first of the moving widgets wants a [beat], or null if none moves. */
    fun nextBeat() = beats.values.minOfOrNull { it.due }?.let { it - SystemClock.elapsedRealtime() }

    val sings get() = beats.values.any { it.sings }

    /** Tells the moving widgets that wait for it, or [all], where the song is. The launcher does the rest until the next time. */
    fun beat(context: Context, all: Boolean, position: () -> Long, done: () -> Unit) = eachBeat(context, done) { app, manager, id, beat ->
        val millis = position()
        val second = (millis + 500) / 1000 * 1000
        if (all || beat.due - SystemClock.elapsedRealtime() < 50) step(app, manager, id, beat, if (abs(second - millis) < 150) second else millis)
    }

    /** Moves the lyrics on to line [now]. */
    fun sing(context: Context, now: Int, millis: Long, done: () -> Unit) = eachBeat(context, done) { app, manager, id, beat -> sing(app, manager, id, beat, now, millis) }

    private fun eachBeat(context: Context, done: () -> Unit, what: (Context, AppWidgetManager, Int, Beat) -> Unit) {
        val app = context.applicationContext
        worker.execute {
            val manager = AppWidgetManager.getInstance(app)
            for ((id, beat) in beats) try {
                if (id in placed(app)) what(app, manager, id, beat) else beats.remove(id)
            } catch (e: RuntimeException) {
                Log.w(TAG, "Could not move $id", e)
            }
            done()
        }
    }

    private fun step(context: Context, manager: AppWidgetManager, id: Int, beat: Beat, millis: Long) =
        manager.partiallyUpdateAppWidget(id, RemoteViews(context.packageName, beat.layout).also { beat.step(it.still(), millis) })

    /** A look that has faded away is not to do so again. */
    private fun RemoteViews.still() = apply { setImageViewBitmap(R.id.ghost_picture, Beat.NOTHING) }

    private fun sing(context: Context, manager: AppWidgetManager, id: Int, beat: Beat, now: Int, millis: Long) {
        val views = RemoteViews(context.packageName, beat.layout).still()
        if (beat.sing(views, now, millis)) manager.partiallyUpdateAppWidget(id, views)
    }

    fun moment(context: Context, scopes: List<WidgetStore.Scope>, status: Status = Sources.read(context, scopes)) =
        Moment(LocalDateTime.now(), Config.is24h(context), context.resources.configuration.locales[0], status)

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

    private fun views(context: Context, spec: WidgetSpec, id: Int, at: Moment, dark: Boolean, options: Bundle, lively: Boolean, fade: Boolean): RemoteViews {
        val values = WidgetStore.values(context, WidgetStore.Scope(spec, id))
        val media = Need.TRACK in spec.needs
        // Only a widget with a single layout can be corrected later, so a player gets that of the way the phone is held.
        val sizes = sizes(options, spec).let { all ->
            val upright = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
            if (media && all.size > 1) listOf(if (upright) all.maxBy { it.height } else all.minBy { it.height }) else all
        }
        beats.remove(id)
        val before = looks.remove(id).takeIf { fade }
        var exact = spec.second != null
        fun build(size: SizeF): RemoteViews {
            val density = context.resources.displayMetrics.density
            val width = (size.width * density).toInt().coerceAtLeast(1)
            val height = (size.height * density).toInt().coerceAtLeast(1)
            val picture = Renderer.draw(context, spec.forTile(width, height, values), values, at, dark, width, height, placed = true, lively)
            return RemoteViews(context.packageName, if (media) Beat.layout(lively) else R.layout.widget).apply {
                setImageViewBitmap(R.id.picture, picture.bitmap)
                if (lively && size == sizes.first()) looks.put(id, picture.bitmap)
                // Both pictures must fit into what the system allows a widget.
                if (before != null && before.width == picture.bitmap.width && before.height == picture.bitmap.height && before.byteCount < FADE) {
                    setImageViewBitmap(R.id.ghost_picture, before)
                    setDisplayedChild(R.id.ghost, 0)
                } else {
                    setImageViewBitmap(R.id.ghost_picture, Beat.NOTHING)
                }
                if (media) {
                    val beat = at.status[Need.TRACK]?.let { Beat(picture, it, lively) }
                    if (beat?.moves == true) {
                        beat.fill(this)
                        beats[id] = beat
                    } else {
                        Beat.clear(this)
                    }
                }
                setContentDescription(R.id.picture, spec.spoken(at))
                if (!media) if (picture.second == null) {
                    setViewVisibility(R.id.second_box, View.GONE)
                } else {
                    setViewVisibility(R.id.second_box, View.VISIBLE)
                    setIcon(R.id.second, "setSecondHand", Icon.createWithBitmap(picture.second))
                    // The hand turns around the middle of its view; padding moves that onto the dial's.
                    val dx = (2 * picture.cx - picture.bitmap.width).toInt()
                    val dy = (2 * picture.cy - picture.bitmap.height).toInt()
                    setViewPadding(R.id.second_box, maxOf(dx, 0), maxOf(dy, 0), maxOf(-dx, 0), maxOf(-dy, 0))
                }
                // A widget that lacks something leads to where the user can supply it.
                val tap = at.status.missing[spec.requires]?.action ?: values.choice("tap")
                Taps.of(context, spec, id, Action(tap))?.let { setOnClickPendingIntent(R.id.widget, it) }
                setViewLayoutWidth(R.id.zones, picture.bitmap.width.toFloat(), TypedValue.COMPLEX_UNIT_PX)
                setViewLayoutHeight(R.id.zones, picture.bitmap.height.toFloat(), TypedValue.COMPLEX_UNIT_PX)
                if (!media) picture.live?.let { count(this, it, picture.bitmap); exact = true } ?: setViewVisibility(R.id.live_box, View.GONE)
                removeAllViews(R.id.zones)
                picture.zones.forEachIndexed { i, zone ->
                    val tap = Taps.of(context, spec, id, zone.action) ?: return@forEachIndexed
                    // With a number of its own the launcher keeps the button, so an update cannot swallow a tap.
                    addStableView(R.id.zones, zone(context, zone, tap), i + 1)
                    exact = true
                }
            }
        }
        // Only what lies on top of the picture, a second hand or buttons, needs the exact size of
        // each orientation; other pictures are drawn once and shrunk by the launcher.
        val largest = build(sizes.first())
        return if (exact && sizes.size > 1) RemoteViews(mapOf(sizes[0] to largest, sizes[1] to build(sizes[1]))) else largest
    }

    /** Puts a counter where the drawing left room for it. */
    private fun count(views: RemoteViews, live: Live, picture: Bitmap) = views.run {
        setViewVisibility(R.id.live_box, View.VISIBLE)
        setViewLayoutWidth(R.id.live_box, picture.width.toFloat(), TypedValue.COMPLEX_UNIT_PX)
        setViewLayoutHeight(R.id.live_box, picture.height.toFloat(), TypedValue.COMPLEX_UNIT_PX)
        // The distance from the top of a line of Roboto to its baseline.
        setViewLayoutMargin(R.id.live_line, RemoteViews.MARGIN_TOP, live.baseline - live.size * 0.927f, TypedValue.COMPLEX_UNIT_PX)
        setViewLayoutMargin(R.id.live_line, RemoteViews.MARGIN_LEFT, if (live.centred) 2 * live.x - picture.width else live.x, TypedValue.COMPLEX_UNIT_PX)
        setInt(R.id.live_line, "setGravity", if (live.centred) Gravity.CENTER_HORIZONTAL else Gravity.START)
        setTextViewTextSize(R.id.live, TypedValue.COMPLEX_UNIT_PX, live.size)
        setTextColor(R.id.live, live.color)
        setChronometerCountDown(R.id.live, live.down)
        setChronometer(R.id.live, SystemClock.elapsedRealtime() + live.end - System.currentTimeMillis(), null, true)
    }

    private fun zone(context: Context, zone: Zone, tap: PendingIntent) =
        RemoteViews(context.packageName, R.layout.widget_zone).apply {
            setViewLayoutWidth(R.id.zone, zone.width, TypedValue.COMPLEX_UNIT_PX)
            setViewLayoutHeight(R.id.zone, zone.height, TypedValue.COMPLEX_UNIT_PX)
            setViewLayoutMargin(R.id.zone, RemoteViews.MARGIN_LEFT, zone.x, TypedValue.COMPLEX_UNIT_PX)
            setViewLayoutMargin(R.id.zone, RemoteViews.MARGIN_TOP, zone.y, TypedValue.COMPLEX_UNIT_PX)
            setContentDescription(R.id.zone, zone.label)
            setOnClickPendingIntent(R.id.zone, tap)
        }

    /** The size of a placed widget's tile the way the phone is held, or null while the launcher has not told it. */
    fun tile(context: Context, spec: WidgetSpec, id: Int): SizeF? {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(id)
        if (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) <= 0) return null
        val upright = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        return sizes(options, spec).run { if (upright) maxBy { it.height } else minBy { it.height } }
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

    /** [every] is in minutes, null when nothing is placed. */
    private fun schedule(context: Context, every: Int?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val tick = PendingIntent.getBroadcast(
            context, 0, Intent(context, TickReceiver::class.java).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (every == null) return alarms.cancel(tick)
        // Quarters and days begin by the local clock.
        val now = localMinute()
        val next = (System.currentTimeMillis() / 60_000 + (now / every + 1) * every - now) * 60_000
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
        // Without an action it is the alarm; everything else may have changed any widget.
        if (intent.action != null) TimerStore.restore(context)
        if (intent.action == null) Updater.tick(context, pending::finish) else Updater.refresh(context, done = pending::finish)
        Sources.plan(context)
    }
}
