package dev.md3.widgets.widget

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Process
import android.provider.Settings
import androidx.core.graphics.drawable.toBitmap
import dev.md3.widgets.R
import dev.md3.widgets.engine.AppUse
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.ScreenUse
import dev.md3.widgets.engine.Sym
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * How the phone was used, from Android's own log. The log of a day can be long, so each event is
 * read once: every reading goes on where the last one stopped.
 */
object ScreenSource : Source<ScreenUse>(Need.SCREEN) {
    private const val DAYS = 7L
    private const val PAUSE = 5 * 60_000L
    private const val HOUR = 3_600_000L

    override fun setup(context: Context) = if (allowed(context)) null else Setup(
        Sym.hourglass_top, R.string.need_usage, R.string.need_usage_hint, screen = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
    )

    private fun allowed(context: Context) = context.getSystemService(AppOpsManager::class.java)
        .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): ScreenUse? {
        if (!allowed(context)) return null
        val now = System.currentTimeMillis()
        val log = log?.takeIf { it.until <= now && it.zone == ZoneId.systemDefault() } ?: Log(context).also { log = it }
        log.follow(context, now)
        return log.sum(context, now)
    }

    private var log: Log? = null

    private class Day(val apps: HashMap<String, Long> = HashMap(), val hours: LongArray = LongArray(24)) {
        var unlocks = 0

        /** For phones without a lock. */
        var wakes = 0
    }

    private class Log(context: Context) {
        val zone: ZoneId = ZoneId.systemDefault()
        var until = LocalDate.now(zone).minusDays(DAYS).atStartOfDay(zone).toInstant().toEpochMilli()
        private val days = HashMap<LocalDate, Day>()

        /** The last use of each night, under the morning after it. */
        private val nights = HashMap<LocalDate, Long>()
        private val home = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        private var app: String? = null
        private var page: String? = null
        private var from = 0L
        private var off = 0L
        private var since = 0L

        fun follow(context: Context, now: Long) {
            val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(until, now) ?: return
            until = now
            val event = Event()
            while (events.getNextEvent(event)) see(event)
        }

        private fun see(event: UsageEvents.Event) = when (event.eventType) {
            Event.ACTIVITY_RESUMED -> {
                stop(event.timeStamp)
                app = event.packageName
                page = event.className
                from = event.timeStamp
            }
            // The page an app has just left may say so after the next one has begun.
            Event.ACTIVITY_PAUSED -> if (event.packageName == app && event.className == page) stop(event.timeStamp) else Unit
            Event.SCREEN_NON_INTERACTIVE, Event.DEVICE_SHUTDOWN -> {
                stop(event.timeStamp)
                off = event.timeStamp
                night(event.timeStamp)
            }
            Event.SCREEN_INTERACTIVE -> {
                day(event.timeStamp).wakes++
                if (event.timeStamp - off >= PAUSE) since = event.timeStamp else Unit
            }
            Event.KEYGUARD_HIDDEN -> {
                day(event.timeStamp).unlocks++
                Unit
            }
            else -> Unit
        }

        private fun day(at: Long) = days.getOrPut(time(at).toLocalDate(), ::Day)

        private fun stop(at: Long) {
            val name = app ?: return
            app = null
            add(days, name, from, at)
        }

        private fun add(days: HashMap<LocalDate, Day>, name: String, from: Long, to: Long) {
            if (name == home) return
            var start = from
            while (start < to) {
                val time = time(start)
                val end = minOf(to, start + HOUR - (time.minute * 60 + time.second) * 1000L - time.nano / 1_000_000)
                val day = days.getOrPut(time.toLocalDate(), ::Day)
                day.apps.merge(name, end - start, Long::plus)
                day.hours[time.hour] += end - start
                start = end
            }
        }

        /** A night lasts from eight to five. */
        private fun night(at: Long) {
            val time = time(at)
            if (time.hour >= 20) nights[time.toLocalDate().plusDays(1)] = at else if (time.hour < 5) nights[time.toLocalDate()] = at
        }

        private fun time(at: Long) = LocalDateTime.ofInstant(Instant.ofEpochMilli(at), zone)

        fun sum(context: Context, now: Long): ScreenUse {
            val today = time(now).toLocalDate()
            days.keys.removeAll { it < today.minusDays(DAYS) }
            nights.keys.removeAll { it < today.minusDays(DAYS) }
            // What is open now is counted up to now, but not yet written down.
            val shown = HashMap<LocalDate, Day>()
            days[today]?.let { shown[today] = Day(HashMap(it.apps), it.hours.copyOf()) }
            app?.let { add(shown, it, maxOf(from, today.atStartOfDay(zone).toInstant().toEpochMilli()), now) }
            val day = shown[today] ?: Day()
            val counted = days[today]
            val before = days.filterKeys { it < today }.values.map { it.hours.sum() }.filter { it > 0 }
            return ScreenUse(
                day.apps.entries.filter { it.value >= 60_000 }.sortedByDescending { it.value }.map { (key, spent) ->
                    val (name, icon) = Apps.of(context, key)
                    AppUse(key, name, icon, (spent / 60_000).toInt() * 60)
                },
                day.hours.map { (it / 60_000).toInt() * 60 },
                if (before.isEmpty()) 0 else (before.average() / 60_000).toInt() * 60,
                List(DAYS.toInt()) { i -> nights[today.minusDays(DAYS - 1 - i)]?.let { time(it) } },
                listOfNotNull(time(if (since > 0) since else now), Desk.pause(context)).max(),
                List(DAYS.toInt()) { i -> today.minusDays(DAYS - 1 - i).let { if (it == today) day else days[it] }?.hours?.sum()?.let { (it / 60_000).toInt() * 60 } ?: 0 },
                counted?.run { if (unlocks > 0) unlocks else wakes } ?: 0,
            )
        }
    }
}

/** Names and icons of other apps, each looked up once. */
object Apps {
    private const val SIZE = 96
    private val known = HashMap<String, Pair<String, Bitmap?>>()

    fun of(context: Context, name: String): Pair<String, Bitmap?> = known.getOrPut(name) {
        try {
            val app = context.packageManager.getApplicationInfo(name, 0)
            app.loadLabel(context.packageManager).toString() to app.loadIcon(context.packageManager).toBitmap(SIZE, SIZE)
        } catch (_: PackageManager.NameNotFoundException) {
            name.substringAfterLast('.').replaceFirstChar(Char::uppercase) to null
        }
    }
}
