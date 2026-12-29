package dev.md3.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.md3.widgets.ui.RemoveDialog
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.widget.Providers
import dev.md3.widgets.widget.Removal
import dev.md3.widgets.widget.WidgetStore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** One widget's settings when they are opened from the launcher. In the app they are a part of the main screen. */
class WidgetActivity : ComponentActivity() {
    private val host = WidgetHost(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val scope = scope() ?: return finish()
        // Every widget works as it is, so leaving this page always keeps it.
        scope.widgetId?.let { setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, it)) }
        setContent {
            Md3WidgetsTheme {
                var asking by remember { mutableStateOf(false) }
                host.Page(scope, ::finish, { asking = true })
                if (asking) RemoveDialog(scope, remember { Providers.count(this, scope.spec) }, { asking = false }) {
                    val app = applicationContext
                    // Goes on after this page is closed.
                    MainScope().launch { if (!Removal.remove(app, scope.spec)) Toast.makeText(app, R.string.remove_failed, Toast.LENGTH_LONG).show() }
                    finish()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        host.resume()
    }

    override fun onStop() {
        host.push()
        super.onStop()
    }

    /** Anyone may start this activity, so an id only counts if it is one of our widgets. */
    private fun scope(): WidgetStore.Scope? {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider ?: return null
            if (provider.packageName != packageName) return null
            val spec = Providers.all.entries.firstOrNull { it.value.name == provider.className }?.key ?: return null
            return WidgetStore.Scope(spec, id)
        }
        return widgetSpec(intent.getStringExtra(KIND))?.let { WidgetStore.Scope(it) }
    }

    companion object {
        private const val KIND = "kind"

        fun intent(context: Context, widgetId: Int): Intent =
            Intent(context, WidgetActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }
}
