package dev.md3.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.md3.widgets.ui.SettingsScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Md3WidgetsTheme { SettingsScreen(onBack = ::finish) }
        }
    }
}
