package dev.md3.widgets

import android.app.Application
import android.content.res.Configuration
import dev.md3.widgets.widget.Updater

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeMode.apply(this, ThemeMode.saved(this))
    }

    /** A new wallpaper or dark mode shows at once instead of with the next minute. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Updater.refresh(this)
    }
}
