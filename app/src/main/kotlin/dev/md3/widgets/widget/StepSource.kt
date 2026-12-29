package dev.md3.widgets.widget

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import androidx.core.content.edit
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Steps
import dev.md3.widgets.engine.Sym
import java.time.LocalDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Steps from the phone's own counter. It counts from the last restart, all by itself; the app only
 * remembers where each day began, so counting costs no battery.
 */
object StepSource : Source<Steps>(Need.STEPS) {
    private const val PERMISSION = Manifest.permission.ACTIVITY_RECOGNITION
    private val thread by lazy { Handler(HandlerThread("steps").apply { start() }.looper) }

    private fun manager(context: Context) = context.getSystemService(SensorManager::class.java)

    private fun sensor(context: Context): Sensor? = manager(context).getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    /** Either the phone or Health Connect is enough. */
    override fun setup(context: Context) =
        if (sensor(context) == null || allowed(context, PERMISSION) || HealthSource.counts(context)) null
        else Setup(Sym.directions_walk, R.string.need_steps, R.string.need_steps_hint, PERMISSION)

    override fun missing(context: Context) =
        Missing(Sym.directions_walk, context.getString(if (sensor(context) == null) R.string.no_step_sensor else R.string.no_steps), Action.OPEN)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Steps? {
        val own = own(context)
        val health = if (HealthSource.counts(context)) HealthSource.latest(context) else null
        if (health == null || health.days.all { it.steps == null }) return own
        // Both count the same steps, so the one that missed fewer is right. They must not be added up.
        val week = List(7) { i -> listOfNotNull(own?.week?.get(i), health.days[i].steps).maxOrNull() }
        val hours = if (own == null || health.hours.sum() >= own.hours.sum()) health.hours else own.hours
        return Steps(week.last() ?: 0, week, hours)
    }

    /** What the phone's own counter says. The days before are kept for a week. */
    private fun own(context: Context): Steps? {
        if (!allowed(context, PERMISSION)) return null
        val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)
        val now = LocalDateTime.now()
        val today = now.toLocalDate().toEpochDay()
        val day = prefs.getLong("day", 0)
        val last = prefs.getInt("last", -1)
        val kept = prefs.getInt("today", 0)
        fun numbers(key: String) = prefs.getString(key, null)?.split(',')?.mapNotNull { it.toIntOrNull() }.orEmpty()
        val old = numbers("week").chunked(2).filter { it.size == 2 }.associate { (ago, steps) -> ago.toLong() to steps }
        val past = if (day in 1 until today) (old + (day to kept)).filterKeys { it > today - 7 } else old
        val before = if (day == today) kept else 0
        val hours = numbers("hours").takeIf { day == today && it.size == 24 } ?: List(24) { 0 }
        fun result(steps: Int, hours: List<Int>) = Steps(steps, List(7) { if (it == 6) steps else past[today - 6 + it] }, hours)
        val count = count(context) ?: return if (last >= 0) result(before, hours) else null
        // After a restart the counter begins again at zero.
        val new = if (last < 0) 0 else if (count >= last) count - last else count
        val steps = before + new
        val spread = hours.mapIndexed { hour, n -> if (hour == now.hour) n + new else n }
        if (day != today || new > 0 || last < 0) prefs.edit {
            putLong("day", today).putInt("last", count).putInt("today", steps)
            putString("hours", spread.joinToString(",")).putString("week", past.entries.joinToString(",") { "${it.key},${it.value}" })
        }
        return result(steps, spread)
    }

    /** The counter tells its value to whoever begins to listen. */
    private fun count(context: Context): Int? {
        val sensor = sensor(context) ?: return null
        val told = CountDownLatch(1)
        var value: Int? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                value = event.values[0].toInt()
                told.countDown()
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        if (!manager(context).registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, thread)) return null
        told.await(300, TimeUnit.MILLISECONDS)
        manager(context).unregisterListener(listener)
        return value
    }
}
