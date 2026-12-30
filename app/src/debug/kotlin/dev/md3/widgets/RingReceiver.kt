package dev.md3.widgets

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.Log
import dev.md3.widgets.widget.Switcher

/** Presses a sound key and says what the phone made of it: adb shell am broadcast -n …/dev.md3.widgets.RingReceiver --es do silent */
class RingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val audio = context.getSystemService(AudioManager::class.java)
        val policy = context.getSystemService(NotificationManager::class.java)
        intent.getStringExtra("do").orEmpty().split(',').forEach { step ->
            when (step) {
                "all" -> policy.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                "raw_silent" -> audio.ringerMode = AudioManager.RINGER_MODE_SILENT
                "mute" -> audio.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
                "zero" -> audio.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
                "notes" -> audio.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_MUTE, 0)
                else -> Switcher.flip(context, step)
            }
            Thread.sleep(400)
            Log.i("Ring", "$step: shows ${Switcher.ringer(audio)} ringer ${audio.ringerMode} filter ${policy.currentInterruptionFilter} ring ${audio.getStreamVolume(AudioManager.STREAM_RING)} access ${policy.isNotificationPolicyAccessGranted}")
        }
    }
}
