package dev.md3.widgets

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeMode.apply(this, ThemeMode.saved(this))
    }
}
