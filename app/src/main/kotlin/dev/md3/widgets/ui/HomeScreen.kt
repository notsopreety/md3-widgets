@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.md3.widgets.R
import dev.md3.widgets.Category
import dev.md3.widgets.Library
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.widget.WidgetStore

/** The gallery. [placed] are the widgets on the home screen, [version] changes with any setting. */
@Composable
fun HomeScreen(placed: List<WidgetStore.Scope>, version: Int, onOpen: (WidgetStore.Scope) -> Unit, onOpenSettings: () -> Unit) {
    var category by rememberSaveable { mutableStateOf(Category.CLOCKS) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = remember(category, group) { category.widgets.filter { group == null || it.group == group } }
    val minute by rememberMinute()
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(
                start = insets.calculateStartPadding(direction) + 16.dp,
                end = insets.calculateEndPadding(direction) + 16.dp,
                top = insets.calculateTopPadding() + 16.dp,
                bottom = insets.calculateBottomPadding() + 24.dp,
            ),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = StaggeredGridItemSpan.FullLine) { HomeHeader(onOpenSettings) }
            if (placed.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Column {
                        SectionHeader(stringResource(R.string.on_home))
                        PlacedRow(placed, version, minute, onOpen)
                    }
                }
            }
            item(span = StaggeredGridItemSpan.FullLine) {
                Column {
                    SectionHeader(stringResource(R.string.library, Library.size))
                    CategoryFilter(category) { category = it; group = null }
                    val groups = remember(category) { category.widgets.map { it.group }.distinct() }
                    if (groups.size > 1) GroupFilter(groups, group) { group = it }
                }
            }
            items(
                shown, key = { it.id },
                span = { if (it.width > 400) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane },
            ) { spec -> WidgetCard(spec, version, minute, Modifier.animateItem()) { onOpen(WidgetStore.Scope(spec)) } }
        }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.home_title),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        HeaderButton(R.drawable.rounded_settings, stringResource(R.string.settings), onOpenSettings)
    }
}

/** One connected row; the chosen category takes the colour and the shape of a pressed button. */
@Composable
private fun CategoryFilter(selected: Category, onSelect: (Category) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        Category.entries.forEachIndexed { i, category ->
            ToggleButton(
                checked = category == selected,
                onCheckedChange = { onSelect(category) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    Category.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
            ) { Text(category.label, maxLines = 1) }
        }
    }
}

@Composable
private fun GroupFilter(groups: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected == null, { onSelect(null) }, { Text(stringResource(R.string.all)) })
        groups.forEach { name -> FilterChip(selected == name, { onSelect(name) }, { Text(name) }) }
    }
}

@Composable
private fun PlacedRow(placed: List<WidgetStore.Scope>, version: Int, minute: Long, onOpen: (WidgetStore.Scope) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(placed, key = { it.widgetId!! }) { scope ->
            Surface({ onOpen(scope) }, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    WidgetPreview(scope, version, minute, Modifier.size(96.dp))
                    Text(scope.spec.name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(spec: WidgetSpec, version: Int, minute: Long, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick, modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp)) {
            val scope = remember(spec) { WidgetStore.Scope(spec) }
            WidgetPreview(scope, version, minute, Modifier.fillMaxWidth().aspectRatio(spec.width / spec.height))
            Text(
                spec.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
            )
        }
    }
}
