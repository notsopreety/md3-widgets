package dev.md3.widgets.widget

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract.Instances
import android.text.format.DateFormat
import dev.md3.widgets.R
import dev.md3.widgets.engine.Status
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

/** Reads battery, memory and so on, and only when a widget that shows them is drawn. */
object StatusSource {
    fun read(context: Context, scopes: List<WidgetStore.Scope>): Status {
        val weather = if (scopes.any { it.spec.usesWeather }) WeatherStore.latest(context) else null
        val full = scopes.filter { it.spec.usesStatus }
        if (full.isEmpty()) return Status(weather = weather)

        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val top = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val state = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
        val memory = ActivityManager.MemoryInfo().also(context.getSystemService(ActivityManager::class.java)::getMemoryInfo)
        val disk = StatFs(Environment.getDataDirectory().path)
        val bottoms = full.filter { it.spec.id == "wearos_arc_clock" }
            .map { WidgetStore.values(context, it).choice("bottomComplication") }
        return Status(
            battery = if (level >= 0) level * 100 / top else null,
            charging = state == BatteryManager.BATTERY_STATUS_CHARGING || state == BatteryManager.BATTERY_STATUS_FULL,
            memory = (100 - memory.availMem * 100 / memory.totalMem).toInt(),
            storage = (100 - disk.availableBytes * 100 / disk.totalBytes).toInt(),
            online = context.getSystemService(ConnectivityManager::class.java).activeNetwork != null,
            event = if ("calendar" in bottoms) event(context) else "" to "",
            alarm = if ("alarm" in bottoms) alarm(context) else "" to "",
            weather = weather,
        )
    }

    fun canReadCalendar(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Today's next event, or the first one if all are over, as in the shell. */
    private fun event(context: Context): Pair<String, String> {
        if (!canReadCalendar(context)) return context.getString(R.string.calendar_off) to ""
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val from = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
        }.build()
        val columns = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
        var chosen: Pair<String, String>? = null
        context.contentResolver.query(uri, columns, "${Instances.VISIBLE} = 1", null, Instances.BEGIN)?.use { rows ->
            val now = System.currentTimeMillis()
            while (rows.moveToNext()) {
                val over = rows.getLong(2) <= now
                if (over && chosen != null) continue
                // All-day events are stored in UTC and can belong to a neighbouring day here.
                val allDay = rows.getInt(3) == 1
                if (allDay && Instant.ofEpochMilli(rows.getLong(1)).atZone(ZoneId.of("UTC")).toLocalDate() != today) continue
                val time = if (allDay) "" else "${time(context, rows.getLong(1))} - ${time(context, rows.getLong(2))}"
                chosen = rows.getString(0).orEmpty().ifEmpty { context.getString(R.string.event) } to time
                if (!over) break
            }
        }
        return chosen ?: (context.getString(R.string.no_events) to "")
    }

    private fun alarm(context: Context): Pair<String, String> {
        val next = context.getSystemService(AlarmManager::class.java).nextAlarmClock
            ?: return context.getString(R.string.no_alarm) to ""
        val day = DateFormat.format(DateFormat.getBestDateTimePattern(context.resources.configuration.locales[0], "EEE"), next.triggerTime)
        return context.getString(R.string.next_alarm) to "$day ${time(context, next.triggerTime)}"
    }

    private fun time(context: Context, millis: Long) = DateFormat.getTimeFormat(context).format(Date(millis))
}
