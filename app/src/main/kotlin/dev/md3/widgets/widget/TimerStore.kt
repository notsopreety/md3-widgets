package dev.md3.widgets.widget

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.content.edit
import dev.md3.widgets.MainActivity
import dev.md3.widgets.R
import dev.md3.widgets.engine.Countdown
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pomodoro
import dev.md3.widgets.engine.Stopwatch
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Timers
import org.json.JSONArray
import org.json.JSONObject

/**
 * Timers, stopwatch and pomodoro. Nothing runs while they do: the launcher counts the seconds on
 * the widget by itself, and one alarm rings when the first of them is over.
 */
object TimerStore {
    private const val CHANNEL = "timers"
    private val PLAN = listOf(25, 5, 15, 4)

    private fun prefs(context: Context) = context.getSharedPreferences("timers", Context.MODE_PRIVATE)

    fun read(context: Context): Timers {
        val prefs = prefs(context)
        val countdowns = JSONArray(prefs.getString("countdowns", "[]")).let { all ->
            List(all.length()) { i ->
                all.getJSONObject(i).run { Countdown(getLong("id"), getInt("seconds"), getLong("end"), getLong("left"), getBoolean("paused"), getBoolean("finished")) }
            }
        }
        val plan = prefs.getString("plan", null)?.split(':')?.map(String::toInt) ?: PLAN
        return Timers(
            countdowns, Stopwatch(prefs.getLong("start", 0), prefs.getLong("kept", 0), prefs.getInt("laps", 0)),
            Pomodoro(prefs.getLong("work_end", 0), prefs.getLong("work_left", Long.MAX_VALUE), prefs.getInt("round", 0), prefs.getBoolean("rest", false), plan),
        )
    }

    private fun save(context: Context, timers: Timers) {
        prefs(context).edit {
            putString("countdowns", JSONArray(timers.countdowns.map {
                JSONObject().put("id", it.id).put("seconds", it.seconds).put("end", it.end).put("left", it.left).put("paused", it.paused).put("finished", it.finished)
            }).toString())
            putLong("start", timers.stopwatch.start).putLong("kept", timers.stopwatch.kept).putInt("laps", timers.stopwatch.laps)
            putLong("work_end", timers.pomodoro.end).putLong("work_left", timers.pomodoro.left)
            putInt("round", timers.pomodoro.round).putBoolean("rest", timers.pomodoro.rest).putString("plan", timers.pomodoro.plan.joinToString(":"))
        }
        schedule(context, timers)
        Updater.news(context, Need.TIMERS)
    }

    private fun ends(timers: Timers) = timers.countdowns.filter { !it.paused && !it.finished }.map { it.end } +
        listOfNotNull(timers.pomodoro.end.takeIf { timers.pomodoro.running })

    private fun schedule(context: Context, timers: Timers) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val ring = PendingIntent.getBroadcast(
            context, 1, Intent(context, TimerReceiver::class.java).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = ends(timers).minOrNull() ?: return alarms.cancel(ring)
        if (alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, ring)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, ring)
    }

    /** Alarms are lost with a restart. */
    fun restore(context: Context) = read(context).let { if (ends(it).isNotEmpty()) schedule(context, it) }

    @Synchronized
    fun run(context: Context, which: String, order: List<String>) {
        val now = System.currentTimeMillis()
        val timers = read(context)
        save(
            context,
            when (which) {
                "countdown" -> timers.copy(countdowns = countdown(timers.countdowns, order, now))
                "stopwatch" -> timers.copy(stopwatch = stopwatch(timers.stopwatch, order[0], now))
                else -> timers.copy(pomodoro = pomodoro(timers.pomodoro, order, now))
            },
        )
    }

    /** "start:seconds", or "toggle:id", "add:id", "restart:id", "delete:id". */
    internal fun countdown(all: List<Countdown>, order: List<String>, now: Long): List<Countdown> {
        val (what, value) = order
        if (what == "start") return all + Countdown(now, value.toInt(), now + value.toInt() * 1000L, 0, paused = false, finished = false)
        return all.mapNotNull { one ->
            if (one.id != value.toLong()) one else when (what) {
                "toggle" -> if (one.paused) one.copy(paused = false, end = now + one.left) else one.copy(paused = true, left = one.left(now))
                "add" -> one.copy(seconds = one.seconds + 60, end = one.end + 60_000, left = one.left + 60_000)
                "restart" -> one.copy(end = now + one.seconds * 1000L, paused = false, finished = false)
                else -> null
            }
        }
    }

    internal fun stopwatch(watch: Stopwatch, what: String, now: Long) = when (what) {
        "toggle" -> if (watch.running) watch.copy(start = 0, kept = watch.time(now)) else watch.copy(start = now)
        "lap" -> watch.copy(laps = watch.laps + 1)
        else -> Stopwatch(0, 0, 0)
    }

    /** "toggle", "reset" or "skip", then the four numbers of the plan, which the widget's settings hold. */
    internal fun pomodoro(old: Pomodoro, order: List<String>, now: Long): Pomodoro {
        val one = old.copy(plan = order.drop(1).map(String::toInt).takeIf { it.size == 4 } ?: old.plan)
        return when (order[0]) {
            "toggle" -> if (one.running) one.copy(end = 0, left = one.left(now)) else one.copy(end = now + one.left(now), left = 0)
            "skip" -> next(one, now)
            else -> Pomodoro(0, Long.MAX_VALUE, 0, false, one.plan)
        }
    }

    private fun next(one: Pomodoro, now: Long): Pomodoro {
        val new = if (one.rest) one.copy(rest = false, round = (one.round + 1) % one.plan[3]) else one.copy(rest = true)
        return if (one.running) new.copy(end = now + new.length) else new.copy(left = new.length)
    }

    /** What is over by now is finished, and the user is told. */
    @Synchronized
    fun ring(context: Context) {
        val now = System.currentTimeMillis()
        val timers = read(context)
        val over = timers.countdowns.filter { !it.paused && !it.finished && it.end <= now }
        val turn = timers.pomodoro.running && timers.pomodoro.end <= now
        if (over.isNotEmpty()) tell(context, R.string.times_up, R.string.timer_over)
        val pomodoro = if (turn) next(timers.pomodoro, now) else timers.pomodoro
        if (turn) tell(context, R.string.pomodoro, if (pomodoro.long) R.string.long_break else if (pomodoro.rest) R.string.take_break else R.string.back_to_work)
        save(context, timers.copy(countdowns = timers.countdowns.map { if (it in over) it.copy(finished = true) else it }, pomodoro = pomodoro))
    }

    private fun tell(context: Context, title: Int, text: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.timers), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                enableVibration(true)
            },
        )
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(
            title,
            Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.rounded_info).setContentTitle(context.getString(title))
                .setContentText(context.getString(text)).setCategory(Notification.CATEGORY_ALARM).setContentIntent(open).setAutoCancel(true)
                .setTimeoutAfter(60_000).build(),
        )
    }
}

object TimerSource : Source<Timers>(Need.TIMERS) {
    @SuppressLint("InlinedApi")
    private const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS

    /** The timers work without it, but could not say when they are over. */
    override fun setup(context: Context) =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || allowed(context, PERMISSION)) null
        else Setup(Sym.notifications, R.string.need_notifications, R.string.need_notifications_hint, PERMISSION)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = TimerStore.read(context)
}

/** The alarm of the timer that ends next. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = TimerStore.ring(context)
}
