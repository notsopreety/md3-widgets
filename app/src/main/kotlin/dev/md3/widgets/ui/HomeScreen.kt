@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.md3.widgets.R
import dev.md3.widgets.ui.theme.CaptionStyle
import dev.md3.widgets.widget.WidgetCatalog
import dev.md3.widgets.widget.WidgetEntry
import dev.md3.widgets.widget.requestPin

@Composable
fun HomeScreen(onOpenSettings: () -> Unit) {
    Screen {
        item { HomeHeader(onOpenSettings) }
        items(WidgetCatalog) { WidgetCard(it) }
        item { SectionHeader(stringResource(R.string.palette)) }
        item { PaletteCard() }
        item { SectionHeader(stringResource(R.string.planned)) }
        item { PlannedCard() }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.home_title),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        HeaderButton(R.drawable.rounded_settings, stringResource(R.string.settings), onOpenSettings)
    }
}

@Composable
private fun WidgetCard(entry: WidgetEntry) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.fillMaxWidth().height(232.dp), contentAlignment = Alignment.Center) {
                ShapeBadge(
                    MaterialShapes.Cookie12Sided,
                    colors.primary.copy(alpha = 0.14f),
                    Modifier.size(232.dp),
                )
                ShapeBadge(
                    MaterialShapes.Flower,
                    colors.tertiary,
                    Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 8.dp).size(48.dp),
                )
                entry.preview(Modifier)
            }
            Spacer(Modifier.height(20.dp))
            Text(stringResource(entry.label), style = CaptionStyle)
            Text(
                stringResource(entry.name),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(vertical = 4.dp).semantics { heading() },
            )
            Text(stringResource(entry.description), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (!requestPin(context, entry)) {
                        Toast.makeText(context, R.string.pin_unsupported, Toast.LENGTH_LONG).show()
                    }
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Icon(painterResource(R.drawable.rounded_add_to_home_screen), null, Modifier.size(24.dp))
                Text(
                    stringResource(R.string.add_to_home),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun PaletteCard() {
    val colors = MaterialTheme.colorScheme
    val swatches = listOf(
        MaterialShapes.Cookie9Sided to colors.primary,
        MaterialShapes.Clover4Leaf to colors.secondary,
        MaterialShapes.Sunny to colors.tertiary,
        MaterialShapes.Pill to colors.primaryContainer,
        MaterialShapes.Gem to colors.tertiaryContainer,
    )
    ExpressiveCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { (shape, color) -> ShapeBadge(shape, color, Modifier.weight(1f).aspectRatio(1f)) }
        }
        Text(
            stringResource(R.string.palette_description),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun PlannedCard() {
    val planned = listOf(
        Triple(MaterialShapes.Cookie7Sided, R.drawable.rounded_battery_full, R.string.battery),
        Triple(MaterialShapes.SoftBurst, R.drawable.rounded_partly_cloudy_day_fill1, R.string.weather),
        Triple(MaterialShapes.Clover4Leaf, R.drawable.rounded_calendar_month, R.string.calendar),
        Triple(MaterialShapes.Cookie12Sided, R.drawable.rounded_play_arrow_fill1, R.string.media),
    )
    ExpressiveCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            planned.forEach { (shape, icon, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    ShapeBadge(
                        shape,
                        MaterialTheme.colorScheme.secondaryContainer,
                        Modifier.fillMaxWidth().aspectRatio(1f),
                        icon,
                    )
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}
