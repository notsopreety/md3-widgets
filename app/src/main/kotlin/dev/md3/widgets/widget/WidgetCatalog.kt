package dev.md3.widgets.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.md3.widgets.R
import dev.md3.widgets.ui.StackClockPreview

/** A widget as the gallery shows it. Its receiver is declared in the manifest. */
class WidgetEntry(
    @StringRes val name: Int,
    @StringRes val label: Int,
    @StringRes val description: Int,
    val provider: Class<out AppWidgetProvider>,
    val preview: @Composable (Modifier) -> Unit,
)

/** Every widget the app ships; the home screen lists them in this order. */
val WidgetCatalog = listOf(
    WidgetEntry(
        name = R.string.stack_clock,
        label = R.string.stack_clock_label,
        description = R.string.stack_clock_description,
        provider = StackClockWidget::class.java,
        preview = { StackClockPreview(it) },
    ),
)

/** Asks the launcher to place [entry]; false when it doesn't support that. */
fun requestPin(context: Context, entry: WidgetEntry): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    return manager.isRequestPinAppWidgetSupported &&
        manager.requestPinAppWidget(ComponentName(context, entry.provider), null, null)
}
