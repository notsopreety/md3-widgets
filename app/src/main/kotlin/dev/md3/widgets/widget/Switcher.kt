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

/** The switches an app may flip itself. The others open the system's own panel, see [Taps]. */
object Switcher {
    /** Where the user has to allow the switch [name] first; null once they have. */
    fun permit(context: Context, name: String): Intent? = when (name) {
        "dnd", "silent", "vibrate", "ring" ->
            if (context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted) null
            // Without it only a phone that is not silent can be told to ring or vibrate.
            else if (name in listOf("ring", "vibrate") && context.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_SILENT) null
            else Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        "rotation" -> if (Settings.System.canWrite(context)) null
        else Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null))
        else -> null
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
            "ring" -> audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
            "vibrate" -> audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            "silent" -> audio.ringerMode = AudioManager.RINGER_MODE_SILENT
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
