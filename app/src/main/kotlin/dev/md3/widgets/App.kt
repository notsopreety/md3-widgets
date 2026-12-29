package dev.md3.widgets

import android.app.Application
import android.content.res.Configuration
import dev.md3.widgets.engine.Wallpaper
import dev.md3.widgets.ui.trimPreviews
import dev.md3.widgets.widget.Live
import dev.md3.widgets.widget.Removal
import dev.md3.widgets.widget.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeMode.apply(this, ThemeMode.saved(this))
        Wallpaper.start(this, ::repaint)
        // It may have changed while the app was not running.
        CoroutineScope(Updater.dispatcher).launch { Wallpaper.read(this@App, ::repaint) }
        Live.start(this)
        Removal.repair(this)
    }

    /** A new wallpaper or dark mode shows at once instead of with the next minute. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Updater.refresh(this, moving = false)
    }

    private fun repaint() {
        trimPreviews()
        Updater.refresh(this, moving = false)
    }

    /** Out of sight, the app keeps none of the gallery's pictures. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimPreviews()
    }
}
