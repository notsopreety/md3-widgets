package dev.md3.widgets.widget

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import dev.md3.widgets.engine.Need

/** The switches an app may flip itself. The others open the system's own panel, see [Taps]. */
object Switcher {
    fun flip(context: Context, name: String) {
        val audio = context.getSystemService(AudioManager::class.java)
        when (name) {
            "sound" -> {
                val mute = !audio.isStreamMute(AudioManager.STREAM_MUSIC)
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0)
            }
            "mic" -> audio.isMicrophoneMute = !audio.isMicrophoneMute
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
