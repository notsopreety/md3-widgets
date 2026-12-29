@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import dev.md3.widgets.Category
import dev.md3.widgets.Library
import dev.md3.widgets.R
import dev.md3.widgets.Release
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.isNew
import dev.md3.widgets.isUpdated
import dev.md3.widgets.update.AppUpdate
import dev.md3.widgets.widget.WidgetStore
import java.time.LocalDate

val Category.symbol: Char get() = when (this) {
    Category.CLOCKS -> Sym.schedule
    Category.WEATHER -> Sym.partly_cloudy_day
    Category.DATES -> Sym.calendar_month
    Category.MEDIA -> Sym.music_note
    Category.PHOTO -> Sym.photo_library
    Category.DEVICES -> Sym.headphones
    Category.RESOURCES -> Sym.memory
    Category.SYSTEM -> Sym.toggle_on
    Category.APPS -> Sym.apps
    Category.UTILITY -> Sym.handyman
    Category.GAMES -> Sym.sports_esports
    Category.WELLBEING -> Sym.self_improvement
    Category.PEOPLE -> Sym.cake
}

val Category.shape: RoundedPolygon get() = when (this) {
    Category.CLOCKS -> MaterialShapes.Cookie12Sided
    Category.WEATHER -> MaterialShapes.Sunny
    Category.DATES -> MaterialShapes.Cookie4Sided
    Category.MEDIA -> MaterialShapes.Cookie9Sided
    Category.PHOTO -> MaterialShapes.Clover4Leaf
    Category.DEVICES -> MaterialShapes.Pill
    Category.RESOURCES -> MaterialShapes.Gem
    Category.SYSTEM -> MaterialShapes.Cookie6Sided
    Category.APPS -> MaterialShapes.Cookie4Sided
    Category.UTILITY -> MaterialShapes.Pentagon
    Category.GAMES -> MaterialShapes.Clover8Leaf
    Category.WELLBEING -> MaterialShapes.Flower
    Category.PEOPLE -> MaterialShapes.Cookie7Sided
}

/** The first page: what is new, something to try, and the way into every category. */
@Composable
fun DiscoverScreen(main: Main, browse: (Category?, Boolean) -> Unit) {
    val fresh = remember { Library.filter { it.isNew } }
    val updated = remember { Library.filter { it.isUpdated } }
    // Another one each day, the same all day long.
    val pick = remember(LocalDate.now()) { Library[(LocalDate.now().toEpochDay() * 97 % Library.size).toInt()] }
    LazyVerticalGrid(
        GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = tabPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        fun line(key: String, content: @Composable LazyGridItemScope.() -> Unit) = item(key, { GridItemSpan(maxLineSpan) }) { content() }
        line("header") {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_title), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.displaySmall)
                HeaderButton(R.drawable.rounded_settings, stringResource(R.string.settings), main.settings)
            }
        }
        line("search") {
            PressCard({ browse(null, true) }, Modifier.fillMaxWidth(), MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Symbol(Sym.search)
                    Text(stringResource(R.string.search_widgets, Library.size), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (AppUpdate.news != null) line("update") { UpdateCard(main.updates, Modifier.animateItem()) }
        line("fresh") {
            Column {
                Heading(stringResource(R.string.new_in, Release.fresh.label)) { browse(null, false) }
                Strip(fresh, "new", main, 168.dp)
            }
        }
        line("pick") {
            Column {
                SectionHeader(stringResource(R.string.pick))
                PickCard(pick, main)
            }
        }
        line("browse") { SectionHeader(stringResource(R.string.browse)) }
        items(Category.entries, { it.name }) { category -> CategoryCard(category) { browse(category, false) } }
        line("updated") {
            Column {
                SectionHeader(stringResource(R.string.updated))
                Text(
                    stringResource(R.string.updated_hint), Modifier.padding(start = 8.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Strip(updated, "updated", main, 132.dp)
            }
        }
    }
}

@Composable
private fun Heading(text: String, more: () -> Unit) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) { SectionHeader(text) }
    TextButton(more, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.see_all)) }
}

/** A row that runs to both edges of the screen. */
@Composable
private fun Strip(specs: List<WidgetSpec>, from: String, main: Main, height: androidx.compose.ui.unit.Dp) = LazyRow(
    Modifier.layout { measurable, constraints ->
        val out = 16.dp.roundToPx()
        val row = measurable.measure(constraints.offset(horizontal = 2 * out))
        layout(constraints.maxWidth, row.height) { row.place(-out, 0) }
    },
    contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(specs, { it.id }) { spec ->
        val scope = remember(spec) { WidgetStore.Scope(spec) }
        PressCard({ main.open(scope, from) }, Modifier.shared(Opened(spec.id, null, from).key, 28.dp)) {
            Column(Modifier.padding(12.dp)) {
                WidgetPreview(scope, main.version, main.minute, Modifier.height(height).aspectRatio((spec.width / spec.height).coerceIn(0.5f, 2.2f)))
                Text(
                    spec.name, Modifier.padding(start = 4.dp, top = 10.dp).width(IntrinsicName), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val IntrinsicName = 112.dp

@Composable
private fun PickCard(spec: WidgetSpec, main: Main) {
    val scope = remember(spec) { WidgetStore.Scope(spec) }
    PressCard({ main.open(scope, "pick") }, Modifier.fillMaxWidth().shared(Opened(spec.id, null, "pick").key, 32.dp), MaterialTheme.colorScheme.primaryContainer, 32.dp) {
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
            WidgetPreview(scope, main.version, main.minute, Modifier.weight(1f).height(132.dp))
            Column(Modifier.weight(1f)) {
                Text(spec.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(remember(spec) { Category.entries.first { spec in it.widgets }.label }, style = MaterialTheme.typography.bodyMedium)
                Button({ main.add(scope) }, modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp), shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.add)) }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val color: Color = when (category.ordinal % 3) { 0 -> colors.primaryContainer; 1 -> colors.secondaryContainer; else -> colors.tertiaryContainer }
    PressCard(onClick, Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 76.dp).padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            SymbolBadge(category.symbol, category.shape, color, size = 44.dp)
            Column {
                Text(category.label, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    pluralStringResource(R.plurals.widgets, category.widgets.size, category.widgets.size),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun Symbol(symbol: Char, modifier: Modifier = Modifier, size: Int = 24, filled: Boolean = false) =
    Text(symbol.toString(), modifier, fontFamily = symbolFont(filled), fontSize = size.sp)
