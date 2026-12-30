package dev.md3.widgets

import android.app.Activity
import android.app.Application
import android.content.res.Configuration
import android.os.Bundle
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.engine.Lens
import dev.md3.widgets.engine.Wallpaper
import dev.md3.widgets.ui.trimPreviews
import dev.md3.widgets.widget.Live
import dev.md3.widgets.widget.Removal
import dev.md3.widgets.widget.Spots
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
        Backdrop.start(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, state: Bundle?) { if (state == null) Spots.learn(activity, activity.intent) }
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        Live.start(this)
        Removal.repair(this)
    }

    /** A new wallpaper or dark mode shows at once instead of with the next minute. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Updater.refresh(this, moving = false)
    }

    private fun repaint() {
        Backdrop.check(this)
        trimPreviews()
        Updater.refresh(this, moving = false)
    }

    /** Out of sight, the app keeps none of the gallery's pictures. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimPreviews()
        CoroutineScope(Updater.dispatcher).launch { Lens.trim() }
    }
}
