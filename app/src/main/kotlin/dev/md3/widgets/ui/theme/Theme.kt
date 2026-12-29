@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.md3.widgets.engine.Wallpaper

/** Material 3 Expressive on the wallpaper's colours. */
@Composable
fun Md3WidgetsTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    MaterialExpressiveTheme(
        colorScheme = Wallpaper.scheme(context, isSystemInDarkTheme()),
        typography = AppTypography,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
