package dev.md3.widgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.md3.widgets.ui.HomeScreen
import dev.md3.widgets.ui.theme.Md3WidgetsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Md3WidgetsTheme {
                HomeScreen(onOpenSettings = { startActivity(Intent(this, SettingsActivity::class.java)) })
            }
        }
    }
}
