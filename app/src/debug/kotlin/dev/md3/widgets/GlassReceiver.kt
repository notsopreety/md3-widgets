package dev.md3.widgets

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.widget.Updater
import java.io.File
import kotlin.concurrent.thread

/** Makes files/wall.png the wallpaper and what glass bends, on an emulator. */
class GlassReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        thread {
            val file = File(context.filesDir, "wall.png")
            WallpaperManager.getInstance(context).setBitmap(BitmapFactory.decodeFile(file.path))
            Thread.sleep(3000) // Until its colours are known.
            Backdrop.put(context, file.toUri())
            Updater.refresh(context, moving = false, done = pending::finish)
        }
    }
}
