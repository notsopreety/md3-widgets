package dev.md3.widgets.widget

import android.app.NotificationManager
import android.net.Uri
import android.widget.Toast
import dev.md3.widgets.R
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Ringer

/** The switches an app may flip itself. The others open the system's own panel, see [Taps]. */
object Switcher {
    /** Where the user has to allow the switch [name] first; null once they have. */
    fun permit(context: Context, name: String): Intent? = when (name) {
        "dnd" -> if (quietAllowed(context)) null else Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        // Only the phone's own silent mode is tied to do not disturb, and may not be left without this.
        "silent", "vibrate", "ring" ->
            if (quietAllowed(context) || context.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_SILENT) null
            else Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        "rotation" -> if (Settings.System.canWrite(context)) null
        else Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null))
        else -> null
    }

    private fun quietAllowed(context: Context) = context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    /** Rings and notifications without a sound. Android's own silent mode would turn on do not disturb as well. */
    private fun hush(audio: AudioManager, on: Boolean) = listOf(AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION).forEach {
        audio.adjustStreamVolume(it, if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0)
    }

    fun ringer(audio: AudioManager) = when (audio.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
        else -> if (audio.isStreamMute(AudioManager.STREAM_RING) || audio.getStreamVolume(AudioManager.STREAM_RING) == 0) Ringer.SILENT else Ringer.RING
    }

    fun flip(context: Context, name: String) {
        // Taken back since the widget was drawn. Drawn again, the button leads to the system's page.
        if (permit(context, name) != null) return Updater.refresh(context, { _, spec -> Need.SWITCHES in spec.needs })
        val audio = context.getSystemService(AudioManager::class.java)
        when (name) {
            "sound" -> {
                val mute = !audio.isStreamMute(AudioManager.STREAM_MUSIC)
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0)
            }
            "mic" -> audio.isMicrophoneMute = !audio.isMicrophoneMute
            "torch" -> if (!Torch.flip(context)) Toast.makeText(context, R.string.no_torch, Toast.LENGTH_SHORT).show()
            // The torch and the ringer tell when they changed; the rest is read again below.
            "dnd" -> context.getSystemService(NotificationManager::class.java).run {
                setInterruptionFilter(
                    if (currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) NotificationManager.INTERRUPTION_FILTER_ALL
                    else NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                )
            }
            "rotation" -> context.contentResolver.let {
                Settings.System.putInt(it, Settings.System.ACCELEROMETER_ROTATION, 1 - Settings.System.getInt(it, Settings.System.ACCELEROMETER_ROTATION, 0))
            }
            "ring" -> {
                audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
                hush(audio, false)
                // Turned down to nothing before, it would stay silent.
                if (audio.getStreamVolume(AudioManager.STREAM_RING) == 0) audio.setStreamVolume(AudioManager.STREAM_RING, audio.getStreamMaxVolume(AudioManager.STREAM_RING) / 2, 0)
            }
            "vibrate" -> audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            "silent" -> {
                if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
                hush(audio, true)
            }
            "record_stop" -> context.stopService(Intent(context, RecordService::class.java))
        }
        Updater.news(context, Need.SWITCHES)
    }
}

/**
 * Locks the screen and opens the power menu for the session widget; Android lets nothing else do
 * that. It listens to no events and reads no screens, and does not run until the user turns it on.
 */
class ScreenService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onInterrupt() = Unit

    companion object {
        private var instance: ScreenService? = null

        /** Opens the system's page to turn the service on if it is off. */
        fun perform(context: Context, name: String) {
            val service = instance ?: return context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            service.performGlobalAction(
                when (name) {
                    "lock" -> GLOBAL_ACTION_LOCK_SCREEN
                    "power" -> GLOBAL_ACTION_POWER_DIALOG
                    "screenshot" -> GLOBAL_ACTION_TAKE_SCREENSHOT
                    else -> GLOBAL_ACTION_QUICK_SETTINGS
                },
            )
        }
    }
}
