@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Category
import dev.md3.widgets.Library
import dev.md3.widgets.R
import dev.md3.widgets.Release
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.isNew
import dev.md3.widgets.isUpdated
import dev.md3.widgets.widget.WidgetStore

/** The tile a widget is made for. */
enum class Format(val label: Int, val fits: (Float) -> Boolean) {
    SQUARE(R.string.format_square, { it in 0.8f..1.25f }), WIDE(R.string.format_wide, { it > 1.25f && it < 3f }),
    BAR(R.string.format_bar, { it >= 3f }), TALL(R.string.format_tall, { it < 0.8f }),
}

enum class Sort(val label: Int) { CATEGORY(R.string.sort_category), LATEST(R.string.sort_latest), UPDATED(R.string.sort_updated), NAME(R.string.sort_name) }

/** What the library shows. It outlives the visit to a widget's page. */
class LibraryState(saved: List<Any?> = emptyList()) {
    /** Keeps what is typed by itself, so that no letter is lost while the list below is made anew. */
    val field = TextFieldState(saved.getOrNull(0) as? String ?: "")
    val query get() = field.text.toString()
    var category by mutableStateOf((saved.getOrNull(1) as? String)?.let(Category::valueOf))
    var format by mutableStateOf((saved.getOrNull(2) as? String)?.let(Format::valueOf))
    var group by mutableStateOf(saved.getOrNull(3) as? String)
    var sort by mutableStateOf((saved.getOrNull(4) as? String)?.let(Sort::valueOf) ?: Sort.CATEGORY)
    var typing by mutableStateOf(false)
    val grid = LazyStaggeredGridState(saved.getOrNull(5) as? Int ?: 0)

    /** Opens on [to], or on the latest widgets; with [search] ready to type. */
    fun show(to: Category?, search: Boolean) {
        field.clearText()
        format = null
        group = null
        category = to
        sort = if (to == null && !search) Sort.LATEST else Sort.CATEGORY
        typing = search
        grid.requestScrollToItem(0)
    }

    /** What is found, under headings. */
    fun sections(): List<Pair<Heading, List<WidgetSpec>>> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        val found = Category.entries.filter { category == null || it == category }.map { category ->
            category to category.widgets.filter { spec ->
                val text = "${spec.name} ${category.label} ${category.noun} ${spec.group} ${spec.id}".lowercase()
                words.all { it in text } && (format?.fits?.invoke(spec.width / spec.height) != false) && (group == null || spec.group == group)
            }
        }
        val all = found.flatMap { it.second }
        return when (sort) {
            Sort.CATEGORY -> found.map { (category, specs) -> Heading(category.label) to specs }
            Sort.LATEST -> Release.entries.map { release -> Heading(release.label, R.string.new_in) to all.filter { Release.of(it) == release } }
            Sort.UPDATED -> listOf(Heading(null, R.string.updated) to all.filter { it.isUpdated }, Heading(null, R.string.others) to all.filter { !it.isUpdated })
            Sort.NAME -> all.sortedBy { it.name.lowercase() }.groupBy { it.name.first().uppercaseChar() }.map { Heading("${it.key}") to it.value }
        }.filter { it.second.isNotEmpty() }
    }

    companion object {
        val Saver = listSaver<LibraryState, Any?>(
            { listOf(it.query, it.category?.name, it.format?.name, it.group, it.sort.name, it.grid.firstVisibleItemIndex) }, { LibraryState(it) },
        )
    }
}

/** [text] by itself, or put into the string [frame]. */
data class Heading(val text: String?, val frame: Int? = null)

@Composable
fun rememberLibraryState() = rememberSaveable(saver = LibraryState.Saver) { LibraryState() }

@Composable
fun LibraryScreen(main: Main, state: LibraryState) {
    val sections = remember(state.query, state.category, state.format, state.group, state.sort) { state.sections() }
    LazyVerticalStaggeredGrid(
        StaggeredGridCells.Adaptive(150.dp), Modifier.fillMaxSize(), state.grid, tabPadding(),
        verticalItemSpacing = 12.dp, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item("filters", span = StaggeredGridItemSpan.FullLine) { Filters(state, sections.sumOf { it.second.size }) }
        if (sections.isEmpty()) item("empty", span = StaggeredGridItemSpan.FullLine) {
            Nothing(Sym.search_off, stringResource(R.string.nothing_found), stringResource(R.string.nothing_found_hint), stringResource(R.string.show_all), Modifier.animateItem()) { state.show(null, true) }
        }
        sections.forEach { (heading, specs) ->
            if (sections.size > 1 || state.sort != Sort.CATEGORY) item("heading/$heading", span = StaggeredGridItemSpan.FullLine) {
                Box(Modifier.animateItem()) { SectionHeader(if (heading.frame == null) heading.text!! else stringResource(heading.frame, heading.text.orEmpty())) }
            }
            items(
                specs, { it.id }, contentType = { "widget" },
                span = { if (it.width > 400) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane },
            ) { spec -> WidgetCard(spec, main, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Filters(state: LibraryState, count: Int) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.library_tab), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.displaySmall)
        Tag(pluralStringResource(R.plurals.widgets, count, count), color = MaterialTheme.colorScheme.secondaryContainer)
    }
    SearchField(state)
    Row(
        Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        val options = listOf<Category?>(null) + Category.entries
        options.forEachIndexed { i, category ->
            ToggleButton(
                state.category == category, { state.category = category; state.group = null },
                Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(category?.label ?: stringResource(R.string.all), maxLines = 1) }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        var open by remember { mutableStateOf(false) }
        Box {
            FilterChip(state.sort != Sort.CATEGORY, { open = true }, { Text(stringResource(state.sort.label)) }, leadingIcon = { Symbol(Sym.sort, size = 18) })
            DropdownMenu(open, { open = false }, shape = MaterialTheme.shapes.large) {
                Sort.entries.forEach { sort ->
                    DropdownMenuItem({ Text(stringResource(sort.label)) }, { state.sort = sort; open = false }, trailingIcon = { if (sort == state.sort) Symbol(Sym.check) })
                }
            }
        }
        Format.entries.forEach { format ->
            FilterChip(state.format == format, { state.format = format.takeIf { it != state.format } }, { Text(stringResource(format.label)) })
        }
        val groups = remember(state.category) { state.category?.widgets.orEmpty().map { it.group }.filter { it.isNotEmpty() }.distinct() }
        if (groups.size > 1) groups.forEach { name ->
            FilterChip(state.group == name, { state.group = name.takeIf { it != state.group } }, { Text(name) })
        }
    }
}

@Composable
private fun SearchField(state: LibraryState) {
    val focus = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    LaunchedEffect(state.typing) {
        if (state.typing) {
            state.typing = false
            focus.requestFocus()
        }
    }
    val clear = stringResource(R.string.clear)
    TextField(
        state.field, Modifier.fillMaxWidth().focusRequester(focus), lineLimits = TextFieldLineLimits.SingleLine, shape = CircleShape,
        placeholder = { Text(stringResource(R.string.search_widgets, Library.size)) },
        leadingIcon = { Symbol(Sym.search) },
        trailingIcon = { if (state.query.isNotEmpty()) IconButton({ state.field.clearText() }, Modifier.semantics { contentDescription = clear }) { Symbol(Sym.close) } },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), onKeyboardAction = { manager.clearFocus() },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun WidgetCard(spec: WidgetSpec, main: Main, modifier: Modifier) {
    val scope = remember(spec) { WidgetStore.Scope(spec) }
    PressCard({ main.open(scope, "library") }, modifier.fillMaxWidth().shared(Opened(spec.id, null, "library").key, 28.dp)) {
        Column(Modifier.padding(12.dp)) {
            WidgetPreview(scope, main.version, main.minute, Modifier.fillMaxWidth().aspectRatio(spec.width / spec.height))
            Row(Modifier.padding(start = 4.dp, top = 10.dp).heightIn(min = 26.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Text(spec.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (spec.isUpdated) Tag(stringResource(R.string.tag_updated), color = MaterialTheme.colorScheme.secondaryContainer)
                else if (spec.isNew) Tag(stringResource(R.string.tag_new))
            }
        }
    }
}

/** For a page with nothing on it: why, and what to do. */
@Composable
fun Nothing(symbol: Char, title: String, hint: String, button: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Column(
    modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
) {
    MorphBadge(remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny) }, MaterialTheme.colorScheme.secondaryContainer, Modifier.size(128.dp)) {
        Symbol(symbol, size = 48)
    }
    Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    androidx.compose.material3.Button(onClick, modifier = Modifier.heightIn(min = 48.dp), shapes = androidx.compose.material3.ButtonDefaults.shapes()) { Text(button) }
}
