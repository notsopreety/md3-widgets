package dev.md3.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import dev.md3.widgets.ui.SettingsScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Updater

class SettingsActivity : ComponentActivity() {
    private var version by mutableIntStateOf(0)
    private val granter = Granter(this) { version++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Md3WidgetsTheme { SettingsScreen(granter, version, onBack = ::finish) }
        }
    }

    override fun onResume() {
        super.onResume()
        version++ // A permission may have been given or taken in the system's settings.
        Sources.plan(this)
    }

    /** The home screen follows once the user leaves, not with every step of a slider. */
    override fun onStop() {
        super.onStop()
        Updater.refresh(this, moving = false)
    }
}
