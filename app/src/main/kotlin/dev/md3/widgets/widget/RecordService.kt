package dev.md3.widgets.widget

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.view.WindowManager
import androidx.core.content.IntentCompat
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Need
import java.io.IOException

/** Records the screen, without sound, into Movies. Started by [dev.md3.widgets.HelperActivity] once the user has agreed. */
class RecordService : Service() {
    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var file: Uri? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val consent = intent?.let { IntentCompat.getParcelableExtra(it, CONSENT, Intent::class.java) }
        if (consent == null || running) return START_NOT_STICKY.also { if (!running) stopSelf() }
        startForeground(ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        try {
            begin(consent)
            running = true
        } catch (e: IOException) {
            Log.w(TAG, "Could not record", e)
            stopSelf()
        } catch (e: RuntimeException) {
            // MediaRecorder reports what the phone cannot do this way.
            Log.w(TAG, "Could not record", e)
            stopSelf()
        }
        Updater.news(this, Need.SWITCHES)
        return START_NOT_STICKY
    }

    private fun begin(consent: Intent) {
        val screen = getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        // At most Full HD, in even numbers: encoders refuse anything odd.
        val by = minOf(1f, 1920f / maxOf(screen.width(), screen.height()))
        val width = (screen.width() * by).toInt() / 2 * 2
        val height = (screen.height() * by).toInt() / 2 * 2
        val target = contentResolver.insert(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "Screen ${System.currentTimeMillis()}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            },
        ) ?: throw IOException("No place for the recording")
        file = target
        val out = contentResolver.openFileDescriptor(target, "w") ?: throw IOException("Cannot write the recording")
        val recorder = MediaRecorder(this).also { recorder = it }
        out.use {
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoSize(width, height)
            recorder.setVideoFrameRate(30)
            recorder.setVideoEncodingBitRate(8_000_000)
            recorder.setOutputFile(it.fileDescriptor)
            recorder.prepare()
        }
        val shared = getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK, consent)
            ?: throw IOException("Android did not share the screen")
        projection = shared
        shared.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, Handler(Looper.getMainLooper()))
        display = shared.createVirtualDisplay(
            TAG, width, height, resources.displayMetrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, recorder.surface, null, null,
        )
        recorder.start()
    }

    override fun onDestroy() {
        val whole = try {
            if (running) recorder?.stop()
            running
        } catch (_: RuntimeException) {
            false // Stopped before the first picture.
        }
        running = false
        recorder?.release()
        display?.release()
        projection?.stop()
        file?.let {
            if (whole) contentResolver.update(it, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            else contentResolver.delete(it, null, null)
        }
        Updater.news(this, Need.SWITCHES)
        super.onDestroy()
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(TAG, getString(R.string.recording), NotificationManager.IMPORTANCE_LOW))
        val stop = Taps.broadcast(this, 0, Action(Action.SWITCH, "record_stop"))
        return Notification.Builder(this, TAG).setSmallIcon(R.drawable.rounded_phone_android).setContentTitle(getString(R.string.recording))
            .addAction(Notification.Action.Builder(null, getString(R.string.stop), stop).build()).setOngoing(true).build()
    }

    companion object {
        private const val TAG = "record"
        private const val ID = 1
        private const val CONSENT = "consent"

        @Volatile
        var running = false
            private set

        fun start(context: Context, consent: Intent) {
            context.startForegroundService(Intent(context, RecordService::class.java).putExtra(CONSENT, consent))
        }
    }
}
