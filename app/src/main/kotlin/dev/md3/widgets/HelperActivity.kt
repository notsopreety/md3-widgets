package dev.md3.widgets

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import dev.md3.widgets.engine.Action
import dev.md3.widgets.widget.Switcher
import dev.md3.widgets.widget.RecordService
import dev.md3.widgets.widget.ShelfSource

/** An invisible stop on the way from a tap to a system dialog, for what needs an answer from it. */
class HelperActivity : ComponentActivity() {
    private val shelf = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (picked.isNotEmpty()) ShelfSource.add(this, picked)
        finish()
    }

    private val record = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val consent = result.data
        if (result.resultCode == Activity.RESULT_OK && consent != null) RecordService.start(this, consent)
        finish()
    }

    /** What is left to try, and when the last one was started. */
    private var rest = emptyList<Intent>()
    private var since = 0L

    /** Lens only opens for someone who waits for its answer. If that comes at once, it did not open. */
    private val answered = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (BuildConfig.DEBUG) Log.i("Helper", "answer ${result.resultCode} after ${SystemClock.elapsedRealtime() - since} ms")
        if (result.resultCode != Activity.RESULT_OK && SystemClock.elapsedRealtime() - since < BLINK && rest.isNotEmpty()) open(rest) else finish()
    }

    private val name get() = intent.getStringExtra(NAME)
    private val value get() = intent.getStringExtra(VALUE).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        when (name) {
            // The way to a switch the user has not allowed yet, or has meanwhile.
            Action.SWITCH if value != "record" -> {
                val page = Switcher.permit(this, value)
                if (page == null) { Switcher.flip(this, value); finish() } else open(listOf(page))
            }
            Action.SWITCH -> record.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
            Action.LAUNCH -> open(Launches.intents(this, value))
            Action.WEB -> open(listOf(Intent(Intent.ACTION_VIEW, (if ("://" in value) value else "https://$value").toUri())))
            Action.SHELF -> shelf()
            else -> finish()
        }
    }

    /** The first of [intents] that some app answers. */
    private fun open(intents: List<Intent>) {
        val started = intents.withIndex().any { (i, it) ->
            try {
                if (it.data?.scheme == "google") {
                    rest = intents.drop(i + 1)
                    since = SystemClock.elapsedRealtime()
                    answered.launch(it)
                    return
                }
                startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: ActivityNotFoundException) {
                false
            } catch (_: SecurityException) {
                false // An app that answers but lets nobody in.
            }
        }
        if (!started) Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun shelf() = when (value) {
        "add" -> shelf.launch(arrayOf("*/*"))
        "clear" -> { ShelfSource.clear(this); finish() }
        "share" -> {
            val files = ShelfSource.addresses(this)
            if (files.isNotEmpty()) startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(files))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(null, files[0]).also { clip -> files.drop(1).forEach { clip.addItem(ClipData.Item(it)) } } },
                null,
            ))
            finish()
        }
        else -> {
            val uri = value.toUri()
            open(listOf(Intent(Intent.ACTION_VIEW).setDataAndType(uri, contentResolver.getType(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
        }
    }

    companion object {
        private const val NAME = "name"
        private const val VALUE = "value"

        /** Milliseconds in which nobody has seen anything yet. */
        private const val BLINK = 900L

        fun intent(context: Context, action: Action): Intent = Intent(context, HelperActivity::class.java)
            .setAction("${action.name}/${action.value}").putExtra(NAME, action.name).putExtra(VALUE, action.value)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
