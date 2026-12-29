package dev.md3.widgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import dev.md3.widgets.ui.HomeScreen
import dev.md3.widgets.ui.WelcomeScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.widget.Config
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WebJob
import dev.md3.widgets.widget.WidgetStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var placed by mutableStateOf(emptyList<WidgetStore.Scope>())
    private var version by mutableIntStateOf(0)
    private var welcomed by mutableStateOf(true)
    private val granter = Granter(this) { version++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Restarts the minute alarm if the system dropped it, for example after a force stop.
        if (savedInstanceState == null) Updater.refresh(this)
        welcomed = Config.welcomed(this)
        setContent {
            Md3WidgetsTheme {
                if (!welcomed) WelcomeScreen(granter, version) {
                    Config.putWelcomed(this)
                    welcomed = true
                    Updater.refresh(this)
                } else HomeScreen(
                    placed, version,
                    onOpen = { startActivity(WidgetActivity.intent(this, it)) },
                    onOpenSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        version++
        Sources.plan(this)
        WebJob.catchUp(this)
        lifecycleScope.launch {
            placed = withContext(Updater.dispatcher) {
                Updater.placed(this@MainActivity).map { (id, spec) -> WidgetStore.Scope(spec, id) }.sortedBy { it.widgetId }
            }
        }
    }
}
