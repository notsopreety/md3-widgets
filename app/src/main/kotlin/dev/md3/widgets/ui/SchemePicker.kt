package dev.md3.widgets.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.md3.widgets.engine.Palettes
import dev.md3.widgets.engine.WidgetColors

/** Every colour scheme as a tiny widget in its own colours, made from the current wallpaper. */
@Composable
fun SchemePicker(selected: String, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val wallpaper = MaterialTheme.colorScheme
    val schemes = remember(dark, wallpaper) { Palettes.schemes.map { (id, name) -> Triple(id, name, Palettes.of(context, id, dark)) } }
    Row(
        Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((id, name, colors) in schemes) {
            Column(
                Modifier.width(80.dp).clip(RoundedCornerShape(16.dp))
                    .selectable(id == selected, role = Role.RadioButton) { onSelect(id) }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Swatch(colors, id == selected)
                Text(name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, minLines = 2, maxLines = 2)
            }
        }
    }
}

@Composable
private fun Swatch(colors: WidgetColors, chosen: Boolean) {
    val outline = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val shape = RoundedCornerShape(20.dp)
    Canvas(Modifier.size(64.dp).border(if (chosen) 3.dp else 1.dp, outline, shape).padding(5.dp).clip(RoundedCornerShape(15.dp))) {
        val u = size.width / 54
        drawRect(Color(colors.card))
        drawCircle(Color(colors.accent), 10 * u, Offset(18 * u, 18 * u))
        drawRoundRect(Color(colors.text), Offset(33 * u, 12 * u), Size(14 * u, 5 * u), CornerRadius(3 * u))
        drawRoundRect(Color(colors.subtext), Offset(33 * u, 20 * u), Size(10 * u, 4 * u), CornerRadius(2 * u))
        drawRoundRect(Color(colors.pillBg), Offset(7 * u, 34 * u), Size(40 * u, 13 * u), CornerRadius(7 * u))
        drawRoundRect(Color(colors.pillFill), Offset(7 * u, 34 * u), Size(24 * u, 13 * u), CornerRadius(7 * u))
    }
}
