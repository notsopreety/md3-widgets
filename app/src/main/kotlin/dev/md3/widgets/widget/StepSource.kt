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
import java.time.LocalDate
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

    override fun setup(context: Context) =
        if (sensor(context) == null || allowed(context, PERMISSION)) null
        else Setup(Sym.directions_walk, R.string.need_steps, R.string.need_steps_hint, PERMISSION)

    override fun missing(context: Context) =
        Missing(Sym.directions_walk, context.getString(if (sensor(context) == null) R.string.no_step_sensor else R.string.no_steps), Action.OPEN)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Steps? {
        if (!allowed(context, PERMISSION)) return null
        val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)
        val today = LocalDate.now().toEpochDay()
        val same = prefs.getLong("day", 0) == today
        val last = prefs.getInt("last", -1)
        val before = if (same) prefs.getInt("today", 0) else 0
        val count = count(context) ?: return if (last >= 0) Steps(before) else null
        // After a restart the counter begins again at zero.
        val new = if (last < 0) 0 else if (count >= last) count - last else count
        val steps = before + new
        if (!same || new > 0 || last < 0) prefs.edit { putLong("day", today).putInt("last", count).putInt("today", steps) }
        return Steps(steps)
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
