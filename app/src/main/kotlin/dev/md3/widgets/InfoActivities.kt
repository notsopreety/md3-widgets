package dev.md3.widgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.md3.widgets.ui.AboutScreen
import dev.md3.widgets.ui.UpdateScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme
import dev.md3.widgets.update.AppUpdate

class AboutActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { Md3WidgetsTheme { AboutScreen(::finish) { startActivity(Intent(this, UpdateActivity::class.java)) } } }
    }
}

class UpdateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppUpdate.start(this)
        setContent { Md3WidgetsTheme { UpdateScreen(::finish) } }
    }
}
