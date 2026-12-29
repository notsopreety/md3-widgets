package dev.md3.widgets.widget

import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.text.format.DateFormat
import dev.md3.widgets.R
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Phone
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date

/** Battery, memory and so on for the clocks. */
object PhoneSource : Source<Phone>(Need.STATUS) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Phone {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val top = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val state = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
        val memory = ActivityManager.MemoryInfo().also(context.getSystemService(ActivityManager::class.java)::getMemoryInfo)
        val disk = StatFs(Environment.getDataDirectory().path)
        val bottoms = scopes.filter { it.spec.id == "wearos_arc_clock" }
            .map { WidgetStore.values(context, it).choice("bottomComplication") }
        return Phone(
            battery = if (level >= 0) level * 100 / top else null,
            charging = state == BatteryManager.BATTERY_STATUS_CHARGING || state == BatteryManager.BATTERY_STATUS_FULL,
            memory = (100 - memory.availMem * 100 / memory.totalMem).toInt(),
            storage = (100 - disk.availableBytes * 100 / disk.totalBytes).toInt(),
            online = context.getSystemService(ConnectivityManager::class.java).activeNetwork != null,
            event = if ("calendar" in bottoms) event(context) else "" to "",
            alarm = if ("alarm" in bottoms) alarm(context) else "" to "",
        )
    }

    /** Today's next event, or the first one if all are over, as in the shell. */
    private fun event(context: Context): Pair<String, String> {
        val now = LocalDateTime.now()
        val today = CalendarSource.read(context)?.filter { it.isOn(now.toLocalDate()) }
            ?: return context.getString(R.string.calendar_off) to ""
        val event = today.firstOrNull { it.over > now } ?: today.firstOrNull() ?: return context.getString(R.string.no_events) to ""
        fun time(at: LocalDateTime) = time(context, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        return event.title to if (event.allDay) "" else "${time(event.start)} - ${time(event.end)}"
    }

    private fun alarm(context: Context): Pair<String, String> {
        val next = context.getSystemService(AlarmManager::class.java).nextAlarmClock
            ?: return context.getString(R.string.no_alarm) to ""
        val day = DateFormat.format(DateFormat.getBestDateTimePattern(context.resources.configuration.locales[0], "EEE"), next.triggerTime)
        return context.getString(R.string.next_alarm) to "$day ${time(context, next.triggerTime)}"
    }

    private fun time(context: Context, millis: Long) = DateFormat.getTimeFormat(context).format(Date(millis))
}
