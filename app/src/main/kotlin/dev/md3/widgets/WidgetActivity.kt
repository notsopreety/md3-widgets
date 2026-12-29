package dev.md3.widgets

import android.content.ActivityNotFoundException
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.photo.Photos
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.md3.widgets.ui.WidgetActions
import dev.md3.widgets.ui.WidgetScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.engine.Need
import dev.md3.widgets.widget.Providers
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Setup
import dev.md3.widgets.widget.WidgetStore
import kotlinx.coroutines.delay

/** One widget's settings: of its kind, from the gallery, or of a placed one, from the launcher too. */
class WidgetActivity : ComponentActivity() {
    private var version by mutableIntStateOf(0)
    private var dirty = false
    private lateinit var scope: WidgetStore.Scope

    private var asked = ""
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // After two refusals Android no longer asks; the app's system page is the only way left.
        if (!granted && !shouldShowRequestPermissionRationale(asked)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
        changed()
    }

    private var picking: Setting? = null
    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val setting = picking ?: return@registerForActivityResult
        if (uri != null) Photos.import(this, uri) { name ->
            if (name == null) Toast.makeText(this, R.string.photo_failed, Toast.LENGTH_LONG).show()
            else { WidgetStore.put(this, scope, setting, name); changed() }
        }
    }

    /** Leads the user to what [setup] asks for. */
    private fun grant(setup: Setup) {
        val name = setup.permission
        if (name != null) {
            asked = name
            permission.launch(name)
        } else {
            dirty = true
            try {
                startActivity(setup.screen)
            } catch (_: ActivityNotFoundException) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        scope = scope() ?: return finish()
        // Every widget works as it is, so leaving this page always keeps it.
        scope.widgetId?.let { setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, it)) }
        setContent {
            Md3WidgetsTheme {
                val current = version
                val values = remember(current) { WidgetStore.values(this, scope) }
                val calendar = scope.spec.id == "wearos_arc_clock" && values.choice("bottomComplication") == "calendar"
                val needs = if (calendar) scope.spec.needs + Need.AGENDA else scope.spec.needs
                WidgetScreen(
                    scope, values, current, remember(current) { WidgetStore.isChanged(this, scope) },
                    WidgetActions(
                        back = ::finish,
                        add = ::add,
                        reset = { WidgetStore.reset(this, scope); changed() },
                        put = { setting, value -> WidgetStore.put(this, scope, setting, value); changed() },
                        pick = { picking = it; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        setups = remember(current) { Sources.of(needs).mapNotNull { it.setup(this) } },
                        grant = ::grant,
                    ),
                )
                // The home screen follows once the user pauses, not at every step of a slider.
                LaunchedEffect(current) {
                    delay(300)
                    push()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        version++ // The city or a permission may have changed meanwhile.
    }

    override fun onStop() {
        push()
        super.onStop()
    }

    private fun changed() {
        dirty = true
        version++
    }

    private fun push() {
        if (!dirty) return
        dirty = false
        Updater.refresh(this, { id, spec -> if (scope.widgetId == null) spec == scope.spec else id == scope.widgetId })
        Sources.plan(this)
    }

    private fun add() {
        if (!Providers.requestPin(this, scope.spec)) Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show()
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
        val kind = intent.getStringExtra(KIND)
        return widgetSpec(kind)?.let { WidgetStore.Scope(it) }
    }

    companion object {
        private const val KIND = "kind"

        fun intent(context: Context, widgetId: Int): Intent =
            Intent(context, WidgetActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)

        fun intent(context: Context, scope: WidgetStore.Scope): Intent =
            scope.widgetId?.let { intent(context, it) } ?: Intent(context, WidgetActivity::class.java).putExtra(KIND, scope.spec.id)
    }
}
