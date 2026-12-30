package dev.md3.widgets.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.md3.widgets.engine.Tint

/** The palettes as discs in their own colours: the accent on top, its two companions below. */
@Composable
fun PalettePicker(selected: String, hue: Int, auto: String = Tint.options.first().second, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    FlowRow(Modifier.padding(top = 12.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((key, name) in Tint.options) {
            val colors = Tint.scheme(context, key, hue, dark)
            val chosen = key == selected
            val inset by animateFloatAsState(if (chosen) 6f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "disc")
            Column(
                Modifier.width(64.dp).clip(RoundedCornerShape(16.dp)).selectable(chosen, role = Role.RadioButton) { onSelect(key) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Canvas(Modifier.size(48.dp)) {
                    val edge = inset.dp.toPx()
                    val at = Offset(edge, edge)
                    val box = Size(size.width - 2 * edge, size.height - 2 * edge)
                    drawArc(colors.primary, 180f, 180f, true, at, box)
                    drawArc(colors.tertiary, 0f, 90f, true, at, box)
                    drawArc(colors.primaryContainer, 90f, 90f, true, at, box)
                    if (chosen) drawCircle(colors.primary, size.width / 2 - 1.5.dp.toPx(), style = Stroke(3.dp.toPx()))
                }
                Text(if (key == Tint.AUTO) auto else name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
