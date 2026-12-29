package dev.md3.widgets

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import dev.md3.widgets.widget.HealthSource

/** Asks for permissions on behalf of [activity], which has to make this while it is being created. Then calls [changed]. */
class Granter(private val activity: ComponentActivity, private val changed: () -> Unit) {
    private var asked = emptyList<String>()
    private var then: () -> Unit = {}
    private val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        // After two refusals Android no longer asks; the app's system page is the only way left.
        val only = asked.singleOrNull()
        if (only != null && answers[only] == false && !activity.shouldShowRequestPermissionRationale(only)) {
            open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
        }
        // So it is with health data, which has a page of its own.
        if (asked == HealthSource.PERMISSIONS && !HealthSource.granted(activity) && asked.none { activity.shouldShowRequestPermissionRationale(it) }) {
            open(HealthSource.page(activity))
        }
        then()
        changed()
    }

    fun ask(permissions: List<String>, then: () -> Unit = {}) {
        asked = permissions
        this.then = then
        if (permissions.isNotEmpty()) launcher.launch(permissions.toTypedArray())
    }

    /** What can only be allowed on a page of the system's settings. */
    fun open(screen: Intent) {
        try {
            activity.startActivity(screen)
        } catch (_: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
