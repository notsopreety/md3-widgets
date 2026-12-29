package dev.md3.widgets

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import dev.md3.widgets.ui.MainScreen
import dev.md3.widgets.ui.WelcomeScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.update.AppUpdate
import dev.md3.widgets.widget.Config
import dev.md3.widgets.widget.Removal
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WebJob
import dev.md3.widgets.widget.WidgetStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var placed by mutableStateOf(emptyList<WidgetStore.Scope>())
    private var removing by mutableStateOf(emptySet<Int>())
    private var welcomed by mutableStateOf(true)
    private val host = WidgetHost(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Restarts the minute alarm if the system dropped it, for example after a force stop.
        if (savedInstanceState == null) Updater.refresh(this, moving = false)
        welcomed = Config.welcomed(this)
        AppUpdate.start(this)
        // A widget may be placed or removed while this is open.
        lifecycleScope.launch { Updater.changes.collect { load() } }
        setContent {
            Md3WidgetsTheme {
                Crossfade(welcomed, label = "welcome") { known ->
                    if (!known) WelcomeScreen(host.granter, host.version) {
                        Config.putWelcomed(this)
                        welcomed = true
                        Updater.refresh(this, moving = false)
                    } else MainScreen(
                        host, placed, host.version, removing, ::remove,
                        onOpenSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                        onOpenUpdates = { startActivity(Intent(this, UpdateActivity::class.java)) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        host.resume()
        Sources.plan(this)
        WebJob.catchUp(this)
        lifecycleScope.launch { load() }
    }

    override fun onStop() {
        host.push()
        super.onStop()
    }

    private suspend fun load() {
        placed = withContext(Updater.dispatcher) {
            Updater.placed(this@MainActivity).map { (id, spec) -> WidgetStore.Scope(spec, id) }.sortedByDescending { it.widgetId }
        }
    }

    private fun remove(scope: WidgetStore.Scope) {
        val ids = placed.filter { it.spec === scope.spec }.mapNotNull { it.widgetId }.toSet()
        removing += ids
        lifecycleScope.launch {
            val gone = Removal.remove(this@MainActivity, scope.spec)
            load()
            removing -= ids
            Toast.makeText(this@MainActivity, if (gone) getString(R.string.removed, scope.spec.name) else getString(R.string.remove_failed), Toast.LENGTH_SHORT).show()
        }
    }
}
