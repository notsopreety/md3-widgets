@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)

package dev.md3.widgets.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.md3.widgets.R
import dev.md3.widgets.WidgetHost
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.widget.WidgetStore
import dev.md3.widgets.widgetSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab(val label: Int, val symbol: Char) {
    DISCOVER(R.string.discover, Sym.explore), LIBRARY(R.string.library_tab, Sym.grid_view), PLACED(R.string.placed_tab, Sym.home),
}

/** A widget's page, and [from] which card it was opened. */
data class Opened(val spec: String, val widgetId: Int?, val from: String) {
    val scope = WidgetStore.Scope(widgetSpec(spec)!!, widgetId)
    val key get() = "$from/$spec/$widgetId"

    fun save() = "$spec|${widgetId ?: ""}|$from"

    companion object {
        fun of(saved: String) = saved.split('|').let { (spec, id, from) -> if (widgetSpec(spec) == null) null else Opened(spec, id.toIntOrNull(), from) }
    }
}

/** What the cards of the main screen can do. */
class Main(
    val placed: List<WidgetStore.Scope>, val version: Int, val minute: Long, val removing: Set<Int>,
    val open: (WidgetStore.Scope, String) -> Unit, val remove: (WidgetStore.Scope) -> Unit, val add: (WidgetStore.Scope) -> Unit,
    val settings: () -> Unit, val updates: () -> Unit,
)

@Composable
fun MainScreen(
    host: WidgetHost, placed: List<WidgetStore.Scope>, version: Int, removing: Set<Int>,
    onRemove: (WidgetStore.Scope) -> Unit, onOpenSettings: () -> Unit, onOpenUpdates: () -> Unit,
) {
    val run = rememberCoroutineScope()
    var saved by rememberSaveable { mutableStateOf("") }
    val page = remember { SeekableTransitionState(saved.takeIf { it.isNotEmpty() }?.let(Opened::of)) }
    var tab by rememberSaveable { mutableStateOf(Tab.DISCOVER) }
    val library = rememberLibraryState()
    var asking by remember { mutableStateOf<WidgetStore.Scope?>(null) }
    val minute by rememberMinute()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    fun show(target: Opened?) {
        saved = target?.save().orEmpty()
        run.launch { page.animateTo(target) }
    }

    PredictiveBackHandler(page.targetState != null) { progress ->
        val here = page.currentState
        try {
            progress.collect { page.seekTo(it.progress * 0.6f, null) }
            saved = ""
            page.animateTo(null)
        } catch (e: CancellationException) {
            withContext(NonCancellable) { page.animateTo(here) }
            throw e
        }
    }

    val main = Main(
        placed, version, minute, removing,
        open = { scope, from -> show(Opened(scope.spec.id, scope.widgetId, from)) },
        remove = { asking = it }, add = host::add, settings = onOpenSettings, updates = onOpenUpdates,
    )
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        SharedTransitionLayout {
            rememberTransition(page, label = "page").AnimatedContent(
                transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
            ) { opened ->
                CompositionLocalProvider(LocalShared provides Shared(this@SharedTransitionLayout, this)) {
                    Box {
                        if (opened == null) Tabs(tab, main, library) { tab = it }
                        else host.Page(opened.scope, { show(null) }, { asking = opened.scope }, Modifier.shared(opened.key, 32.dp))
                        StatusShade()
                    }
                }
            }
        }
    }
    asking?.let { scope ->
        RemoveDialog(scope, placed.count { it.spec === scope.spec }, { asking = null }) {
            asking = null
            if (page.targetState != null) show(null)
            tab = Tab.PLACED
            onRemove(scope)
        }
    }
    // From another tab, back leads to the first one.
    BackHandler(page.targetState == null && tab != Tab.DISCOVER) { tab = Tab.DISCOVER }
}

/** The three tabs, with the bar at the bottom or, on a wide window, at the side. */
@Composable
private fun Tabs(tab: Tab, main: Main, library: LibraryState, select: (Tab) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 600.dp
    val haptics = LocalHapticFeedback.current
    val kept = rememberSaveableStateHolder()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    fun go(to: Tab) {
        if (to != tab) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        select(to)
    }
    val content = @Composable { modifier: Modifier ->
        AnimatedContent(
            tab, modifier, transitionSpec = { (fadeIn(effects) + scaleIn(spatial, 0.94f)) togetherWith fadeOut(effects) }, label = "tab",
        ) { shown ->
            kept.SaveableStateProvider(shown) {
                when (shown) {
                    Tab.DISCOVER -> DiscoverScreen(main) { category, search ->
                        library.show(category, search)
                        go(Tab.LIBRARY)
                    }
                    Tab.LIBRARY -> LibraryScreen(main, library)
                    Tab.PLACED -> PlacedScreen(main) { go(Tab.LIBRARY) }
                }
            }
        }
    }
    val icon = @Composable { item: Tab ->
        BadgedBox({ if (item == Tab.PLACED && main.placed.isNotEmpty()) Badge(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary) { Text("${main.placed.size}") } }) {
            Text(item.symbol.toString(), fontFamily = symbolFont(item == tab), fontSize = 24.sp)
        }
    }
    if (wide) Row {
        NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Tab.entries.forEach { item -> NavigationRailItem(item == tab, { go(item) }, { icon(item) }, label = { Text(stringResource(item.label)) }) }
        }
        content(Modifier.weight(1f))
    } else Column {
        content(Modifier.weight(1f))
        ShortNavigationBar {
            Tab.entries.forEach { item -> ShortNavigationBarItem(item == tab, { go(item) }, { icon(item) }, { Text(stringResource(item.label)) }) }
        }
    }
}

/** Room for the system's bars around a tab. The bottom belongs to the navigation bar. */
@Composable
internal fun tabPadding(): PaddingValues {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = insets.calculateStartPadding(direction) + 16.dp, end = insets.calculateEndPadding(direction) + 16.dp,
        top = insets.calculateTopPadding() + 16.dp, bottom = 24.dp,
    )
}

/** Keeps the clock and the icons at the top readable while a page scrolls beneath them. */
@Composable
internal fun StatusShade() {
    val surface = MaterialTheme.colorScheme.surface
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Brush.verticalGradient(0.6f to surface.copy(alpha = 0.92f), 1f to surface.copy(alpha = 0f))))
}
