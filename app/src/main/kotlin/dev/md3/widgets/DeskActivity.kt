package dev.md3.widgets

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.md3.widgets.ui.DeskScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.widget.Sources

/** Where the contents of the widgets are written: tasks, notes, dates, a text to translate, or an address. */
class DeskActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val page = intent.getStringExtra(PAGE) ?: return finish()
        setContent { Md3WidgetsTheme { DeskScreen(page, ::finish) } }
    }

    override fun onStop() {
        super.onStop()
        Sources.plan(this) // A user name or an address may have come or gone.
    }

    companion object {
        private const val PAGE = "page"

        /** [page] is tasks, notes, note:id, dates, translate, github or home. */
        fun intent(context: Context, page: String): Intent =
            Intent(context, DeskActivity::class.java).setAction(page).putExtra(PAGE, page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
