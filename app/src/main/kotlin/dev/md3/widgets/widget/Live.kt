package dev.md3.widgets.widget

import android.app.AlarmManager
import android.app.NotificationManager
import android.location.LocationManager
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import dev.md3.widgets.engine.Need

/**
 * Listens to what Android only tells running apps: battery, volume, Wi-Fi and the like. It costs
 * nothing while nothing changes, and does not keep the app running; the alarm catches the rest.
 */
object Live {
    private val main = Handler(Looper.getMainLooper())
    private val waiting = mutableSetOf<Need<*>>()
    private var level = -1

    fun start(context: Context) {
        val app = context.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = heard(app, intent)
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        listOf(
            Intent.ACTION_USER_PRESENT, AudioManager.RINGER_MODE_CHANGED_ACTION, VOLUME, WifiManager.WIFI_STATE_CHANGED_ACTION,
            BluetoothAdapter.ACTION_STATE_CHANGED, AudioManager.ACTION_HEADSET_PLUG,
            Intent.ACTION_AIRPLANE_MODE_CHANGED, LocationManager.MODE_CHANGED_ACTION, NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED,
            NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED,
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
        ).forEach(filter::addAction)
        app.registerReceiver(receiver, filter)
        Torch.start(app)
        val changes = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) = soon(app, Need.SWITCHES)
        }
        app.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, changes)
        app.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, changes)
    }

    @SuppressLint("UnsafeProtectedBroadcastReceiver") // Every action only means: look again.
    private fun heard(context: Context, intent: Intent) = when (intent.action) {
        Intent.ACTION_BATTERY_CHANGED -> {
            // It also comes for every change of the voltage.
            val now = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 10 + intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            if (now != level && level >= 0) soon(context, Need.BATTERY, Need.STATUS, Need.RESOURCES)
            level = now
        }
        // The user looks at the home screen again: whatever is not true any more is put right.
        Intent.ACTION_USER_PRESENT -> {
            Updater.tick(context) {}
            soon(context, Need.BATTERY, Need.STATUS, Need.RESOURCES, Need.SWITCHES, Need.BLUETOOTH, Need.SCREEN, Need.STEPS)
            HealthSource.wake(context)
            WebJob.catchUp(context)
        }
        // What is seen stays the same, but the buttons now do something else.
        NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED -> Updater.refresh(context, { _, spec -> Need.SWITCHES in spec.needs })
        AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> soon(context, Need.ALARM, Need.STATUS)
        else -> soon(context, Need.SWITCHES, Need.BLUETOOTH, Need.TRACK)
    }

    /** Such news come in bursts, a volume slider sends dozens. */
    private fun soon(context: Context, vararg needs: Need<*>) {
        if (waiting.isEmpty()) main.postDelayed({
            val all = waiting.toTypedArray()
            waiting.clear()
            Updater.news(context, *all)
        }, 400)
        waiting += needs
    }

    /** Not public, but sent by every version of Android. */
    private const val VOLUME = "android.media.VOLUME_CHANGED_ACTION"
}
