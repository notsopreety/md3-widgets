package dev.md3.widgets

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import dev.md3.widgets.engine.Contact
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.photo.Photos
import dev.md3.widgets.ui.WidgetActions
import dev.md3.widgets.ui.WidgetScreen
import dev.md3.widgets.widget.Providers
import dev.md3.widgets.widget.HealthSource
import dev.md3.widgets.widget.Setup
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WidgetStore
import kotlinx.coroutines.delay

/** What a widget's page needs from the activity it is shown in: pickers, permissions, and saving. */
class WidgetHost(private val activity: ComponentActivity, private val changedElsewhere: () -> Unit = {}) {
    var version by mutableIntStateOf(0)
        private set
    private var dirty = false
    private var scope: WidgetStore.Scope? = null

    val granter = Granter(activity, ::changed)

    private var picking: Setting? = null
    private val picker = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val setting = picking ?: return@registerForActivityResult
        if (uri != null) Photos.import(activity, uri) { name ->
            if (name == null) Toast.makeText(activity, R.string.photo_failed, Toast.LENGTH_LONG).show() else put(setting, name)
        }
    }

    /** Android's own list of contacts hands over the chosen number, so no permission is needed; the photo may be missing without. */
    private val contacts = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val setting = picking ?: return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        val columns = arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER, Phone.PHOTO_URI)
        val (name, number, photo) = activity.contentResolver.query(uri, columns, null, null, null)?.use { row ->
            if (row.moveToFirst()) List(3) { row.getString(it).orEmpty() } else null
        } ?: return@registerForActivityResult
        put(setting, Contact(name, number, "").store())
        if (photo.isNotEmpty()) Photos.import(activity, photo.toUri()) { file -> if (file != null) put(setting, Contact(name, number, file).store()) }
    }

    private fun pick(setting: Setting) {
        picking = setting
        if (setting is Setting.Contact) try {
            contacts.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, R.string.no_app, Toast.LENGTH_SHORT).show()
        } else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun put(setting: Setting, value: Any) {
        WidgetStore.put(activity, scope ?: return, setting, value)
        changed()
    }

    /** Leads the user to what [setup] asks for. */
    private fun grant(setup: Setup) {
        dirty = true
        if (setup.permissions.isNotEmpty()) granter.ask(setup.permissions) { HealthSource.wake(activity, now = true) } else setup.screen?.let(granter::open)
    }

    fun changed() {
        dirty = true
        version++
        changedElsewhere()
    }

    /** The user is back; a permission or the city may have changed meanwhile. */
    fun resume() {
        version++
    }

    /** Draws the home screen's widgets with the new settings. */
    fun push() {
        val scope = scope ?: return
        if (!dirty) return
        dirty = false
        Updater.refresh(activity, { id, spec -> if (scope.widgetId == null) spec == scope.spec else id == scope.widgetId }, moving = false)
        Sources.plan(activity)
    }

    fun add(scope: WidgetStore.Scope) {
        if (!Providers.requestPin(activity, scope.spec)) Toast.makeText(activity, R.string.pin_unsupported, Toast.LENGTH_LONG).show()
    }

    /** The page of [scope]. [remove] takes it off the home screen. */
    @Composable
    fun Page(scope: WidgetStore.Scope, back: () -> Unit, remove: () -> Unit, modifier: Modifier = Modifier) {
        val current = version
        if (this.scope !== scope) {
            push()
            this.scope = scope
        }
        val values = remember(scope, current) { WidgetStore.values(activity, scope) }
        val calendar = scope.spec.id == "wearos_arc_clock" && values.choice("bottomComplication") == "calendar"
        val needs = if (calendar) scope.spec.needs + Need.AGENDA else scope.spec.needs
        WidgetScreen(
            scope, values, current, remember(scope, current) { WidgetStore.isChanged(activity, scope) },
            WidgetActions(
                back = back,
                add = { add(scope) },
                remove = remove,
                reset = { WidgetStore.reset(activity, scope); changed() },
                put = ::put,
                pick = ::pick,
                setups = remember(scope, current) { Sources.of(needs).mapNotNull { it.setup(activity) } },
                grant = ::grant,
            ),
            modifier,
        )
        // The home screen follows once the user pauses, not at every step of a slider.
        LaunchedEffect(current) {
            delay(300)
            push()
        }
    }
}
