package dev.md3.widgets

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import dev.md3.widgets.widget.Desk

/**
 * Takes a note that is shared with this app, above all from Google Keep: Google lets no other app read
 * the notes of a private account, but the user can hand them over one by one.
 */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val title = (intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: intent.getStringExtra(Intent.EXTRA_TITLE)).orEmpty().trim()
        if (savedInstanceState == null && intent.action == Intent.ACTION_SEND && (text.isNotEmpty() || title.isNotEmpty())) {
            Desk.take(this, title, text, referrer?.host == Launches.KEEP)
            Toast.makeText(this, R.string.note_taken, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
