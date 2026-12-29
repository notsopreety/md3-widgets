package dev.md3.widgets.widget

import android.app.AlarmManager
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.DataUse
import dev.md3.widgets.engine.Heading
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.NextAlarm
import dev.md3.widgets.engine.Sym
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

/** How much data went over the mobile network and Wi-Fi, from Android's own count. */
object DataSource : Source<DataUse>(Need.DATA) {
    private var last: Pair<Long, DataUse>? = null

    override fun setup(context: Context) =
        ScreenSource.setup(context)?.let { Setup(Sym.data_usage, it.title, R.string.need_data_hint, screen = it.screen) }

    @Suppress("DEPRECATION") // The network types are deprecated everywhere but here.
    override fun read(context: Context, scopes: List<WidgetStore.Scope>): DataUse? {
        if (setup(context) != null) return null
        val stats = context.getSystemService(NetworkStatsManager::class.java) ?: return null
        val now = System.currentTimeMillis()
        // Counting takes a while and nobody needs it to the minute.
        last?.let { (time, use) -> if (now - time in 0 until 5 * 60_000 && now.day() == time.day()) return use }
        fun used(type: Int, from: LocalDate): Long = try {
            val sum = stats.querySummaryForDevice(type, null, from.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), now)
            sum.rxBytes + sum.txBytes
        } catch (_: Exception) {
            0 // No such network in this device; what is thrown differs between versions.
        }
        val today = LocalDate.now()
        val month = today.withDayOfMonth(1)
        return DataUse(
            used(ConnectivityManager.TYPE_MOBILE, today), used(ConnectivityManager.TYPE_MOBILE, month),
            used(ConnectivityManager.TYPE_WIFI, today), used(ConnectivityManager.TYPE_WIFI, month),
        ).also { last = now to it }
    }

    private fun Long.day() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
}

object AlarmSource : Source<NextAlarm>(Need.ALARM) {
    override fun missing(context: Context) = Missing(Sym.alarm, context.getString(R.string.no_alarm_set), Action.OPEN)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = context.getSystemService(AlarmManager::class.java).nextAlarmClock
        ?.let { NextAlarm(LocalDateTime.ofInstant(Instant.ofEpochMilli(it.triggerTime), ZoneId.systemDefault())) }
}

/**
 * The compass. A widget cannot follow the phone all day without draining it, so the sensor runs
 * only for the few seconds after a tap; then the last direction stays.
 */
object HeadingSource : Source<Heading>(Need.HEADING) {
    /** A tap gives the app ten seconds. */
    private const val SECONDS = 8
    private const val PAUSE = 180L

    private val handler by lazy { Handler(HandlerThread("compass").apply { start() }.looper) }

    @Volatile
    private var heading = Heading(null, false)

    private fun sensor(context: Context) = context.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    override fun missing(context: Context) = Missing(Sym.explore, context.getString(R.string.no_compass), "none")

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = if (sensor(context) == null) null else heading

    fun run(context: Context, done: () -> Unit) {
        val app = context.applicationContext
        val sensor = sensor(app)
        if (sensor == null || heading.live) return done()
        val manager = app.getSystemService(SensorManager::class.java)
        heading = Heading(heading.degrees, true)
        val listener = object : SensorEventListener {
            private val matrix = FloatArray(9)
            private val angles = FloatArray(3)
            private var last = 0L

            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val degrees = Math.toDegrees(SensorManager.getOrientation(matrix, angles)[0].toDouble()).toInt().mod(360)
                val now = SystemClock.elapsedRealtime()
                val turned = heading.degrees?.let { abs((degrees - it + 540).mod(360) - 180) } ?: 360
                if (turned < 3 || now - last < PAUSE) return
                last = now
                heading = Heading(degrees, true)
                Updater.news(app, Need.HEADING)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI, handler)
        Updater.news(app, Need.HEADING)
        handler.postDelayed({
            manager.unregisterListener(listener)
            heading = Heading(heading.degrees, false)
            Updater.news(app, Need.HEADING, done = done)
        }, SECONDS * 1000L)
    }
}
