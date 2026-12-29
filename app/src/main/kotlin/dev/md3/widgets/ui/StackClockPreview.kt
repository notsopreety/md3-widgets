package dev.md3.widgets.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.md3.widgets.ui.theme.WidgetFontFamily
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/** What res/layout/widget_stack_clock.xml shows on the home screen, drawn in the app. */
@Composable
fun StackClockPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = LocalDateTime.now()
        }
    }
    // Sized in dp: the preview is a picture of the widget, so font scale must not reflow it.
    val density = LocalDensity.current
    fun style(size: Dp, weight: FontWeight) =
        TextStyle(fontFamily = WidgetFontFamily, fontWeight = weight, fontSize = with(density) { size.toSp() })
    val digits = style(60.dp, FontWeight.ExtraBold)
    Surface(
        modifier.clearAndSetSemantics {},
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        // The same 5:5:2 rows as the widget's layout.
        Column(Modifier.size(184.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val row = Modifier.wrapContentHeight(unbounded = true)
            Text(
                now.format(DateTimeFormatter.ofPattern(hourPattern(context))),
                Modifier.weight(5f).then(row),
                style = digits,
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("mm")),
                Modifier.weight(5f).then(row),
                color = MaterialTheme.colorScheme.primary,
                style = digits,
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("EEE d MMM")),
                Modifier.weight(2f).then(row),
                style = style(16.dp, FontWeight.SemiBold),
            )
        }
    }
}

private fun hourPattern(context: Context) = if (DateFormat.is24HourFormat(context)) "HH" else "hh"
