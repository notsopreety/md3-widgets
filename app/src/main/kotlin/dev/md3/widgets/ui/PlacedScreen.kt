@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Category
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WidgetStore

/** The widgets on the home screen, the latest first. */
@Composable
fun PlacedScreen(main: Main, browse: () -> Unit) {
    val context = LocalContext.current
    LazyVerticalStaggeredGrid(
        StaggeredGridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = tabPadding(),
        verticalItemSpacing = 12.dp, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item("header", span = StaggeredGridItemSpan.FullLine) {
            Column(Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                Text(stringResource(R.string.placed_tab), Modifier.semantics { heading() }, style = MaterialTheme.typography.displaySmall)
                if (main.placed.isNotEmpty()) Text(
                    stringResource(R.string.on_home_hint), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (main.placed.isEmpty()) item("empty", span = StaggeredGridItemSpan.FullLine) {
            Nothing(Sym.widgets, stringResource(R.string.none_placed), stringResource(R.string.none_placed_hint), stringResource(R.string.browse_widgets), Modifier.animateItem(), browse)
        }
        items(
            main.placed, { it.widgetId!! },
            span = { if (it.spec.width > 400) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane },
        ) { scope ->
            val busy = scope.widgetId in main.removing
            // In the shape it has there.
            val shape = remember(scope.widgetId, main.version) {
                (Updater.tile(context, scope.spec, scope.widgetId!!)?.let { it.width / it.height } ?: (scope.spec.width / scope.spec.height)).coerceIn(0.5f, 4f)
            }
            PressCard({ if (!busy) main.open(scope, "placed") }, Modifier.animateItem().fillMaxWidth().shared(Opened(scope.spec.id, scope.widgetId, "placed").key, 28.dp)) {
                Column(Modifier.padding(12.dp)) {
                    WidgetPreview(scope, main.version, main.minute, Modifier.fillMaxWidth().aspectRatio(shape).alpha(if (busy) 0.4f else 1f), tile = true)
                    Row(Modifier.padding(start = 4.dp, top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(scope.spec.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                remember(scope.spec) { Category.entries.first { scope.spec in it.widgets }.label },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AnimatedContent(busy, label = "busy") { removing ->
                            Box(Modifier.size(48.dp), Alignment.Center) {
                                val label = stringResource(R.string.remove_widget, scope.spec.name)
                                if (removing) LoadingIndicator(Modifier.size(36.dp)) else FilledTonalIconButton(
                                    { main.remove(scope) }, IconButtonDefaults.shapes(), Modifier.semantics { contentDescription = label },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
                                ) { Symbol(Sym.delete, size = 22) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Asks before [count] widgets of one kind go; Android cannot take away just one of several. */
@Composable
fun RemoveDialog(scope: WidgetStore.Scope, count: Int, dismiss: () -> Unit, remove: () -> Unit) = AlertDialog(
    dismiss,
    confirmButton = {
        Button(
            remove, shapes = ButtonDefaults.shapes(), colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError),
        ) { Text(if (count > 1) stringResource(R.string.remove_all, count) else stringResource(R.string.remove)) }
    },
    dismissButton = { TextButton(dismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) } },
    icon = { SymbolBadge(Sym.delete, MaterialShapes.Cookie9Sided, MaterialTheme.colorScheme.errorContainer, size = 64.dp) },
    title = { Text(stringResource(R.string.remove_title, scope.spec.name)) },
    text = {
        Text(if (count > 1) pluralStringResource(R.plurals.remove_many, count, count) else stringResource(R.string.remove_hint))
    },
)
