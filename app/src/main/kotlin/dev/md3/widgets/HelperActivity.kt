package dev.md3.widgets

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import dev.md3.widgets.engine.Action
import dev.md3.widgets.widget.RecordService
import dev.md3.widgets.widget.ShelfSource

/** An invisible stop on the way from a tap to a system dialog, for what needs an answer from it. */
class HelperActivity : ComponentActivity() {
    private val files = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (picked.isNotEmpty()) {
            val many = picked.size > 1
            send(Intent(if (many) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (many) putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(picked)) else putExtra(Intent.EXTRA_STREAM, picked[0])
            })
        }
        finish()
    }

    private val shelf = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (picked.isNotEmpty()) ShelfSource.add(this, picked)
        finish()
    }

    private val record = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val consent = result.data
        if (result.resultCode == Activity.RESULT_OK && consent != null) RecordService.start(this, consent)
        finish()
    }

    private val name get() = intent.getStringExtra(NAME)
    private val value get() = intent.getStringExtra(VALUE).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        when (name) {
            Action.SEND_FILES -> files.launch(arrayOf("*/*"))
            Action.SWITCH -> record.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
            Action.LAUNCH -> open(Launches.intents(this, value))
            Action.WEB -> open(listOf(Intent(Intent.ACTION_VIEW, (if ("://" in value) value else "https://$value").toUri())))
            Action.SHELF -> shelf()
            Action.SEND_CLIP -> Unit // Only the focused window may read the clipboard.
            else -> finish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || name != Action.SEND_CLIP || isFinishing) return
        val text = getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)
        if (text.isNullOrEmpty()) Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
        else send(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.toString()))
        finish()
    }

    /** The first of [intents] that some app answers. */
    private fun open(intents: List<Intent>) {
        val started = intents.any {
            try {
                startActivity(it)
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
            if (files.isNotEmpty()) send(
                Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(files))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(null, files[0]).also { clip -> files.drop(1).forEach { clip.addItem(ClipData.Item(it)) } } },
                "",
            )
            finish()
        }
        else -> {
            val uri = value.toUri()
            open(listOf(Intent(Intent.ACTION_VIEW).setDataAndType(uri, contentResolver.getType(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
        }
    }

    /** To the app the widget names, or to whichever the user picks. */
    private fun send(what: Intent, to: String = value) {
        try {
            if (to.isNotEmpty()) return startActivity(Intent(what).setPackage(to))
        } catch (_: ActivityNotFoundException) {
            // Not installed: let the user pick.
        }
        startActivity(Intent.createChooser(what, null))
    }

    companion object {
        private const val NAME = "name"
        private const val VALUE = "value"

        fun intent(context: Context, action: Action): Intent = Intent(context, HelperActivity::class.java)
            .setAction("${action.name}/${action.value}").putExtra(NAME, action.name).putExtra(VALUE, action.value)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
