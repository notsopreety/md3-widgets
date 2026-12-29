@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.md3.widgets.Granter
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.widget.Config
import dev.md3.widgets.widget.Grant

private const val PAGES = 4

/** What a new user sees first: what this is, what it may see, and the few things worth telling it. All of it can be skipped. */
@Composable
fun WelcomeScreen(granter: Granter, version: Int, done: () -> Unit) {
    val context = LocalContext.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(page > 0) { page-- }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing), horizontalAlignment = Alignment.CenterHorizontally) {
            val progress by animateFloatAsState((page + 1f) / PAGES, MaterialTheme.motionScheme.slowSpatialSpec(), label = "progress")
            LinearWavyProgressIndicator({ progress.coerceIn(0f, 1f) }, Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(24.dp))
            AnimatedContent(
                page, Modifier.weight(1f).widthIn(max = 600.dp).fillMaxWidth(), label = "page",
                transitionSpec = {
                    val way = if (targetState > initialState) 1 else -1
                    slideInHorizontally(spatial) { it / 3 * way } + fadeIn(effects) togetherWith slideOutHorizontally(spatial) { -it / 3 * way } + fadeOut(effects)
                },
            ) { shown ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                    when (shown) {
                        0 -> Hero(Sym.widgets, R.string.welcome, R.string.welcome_hint)
                        1 -> {
                            Headline(R.string.welcome_permissions, R.string.welcome_permissions_hint)
                            val open = remember(version) { Grant.entries.any { it.permission != null && !it.granted(context) } }
                            if (open) Button({ Grant.askAll(context, granter) }, ButtonDefaults.shapes(), Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                Text(stringResource(R.string.allow_all), style = MaterialTheme.typography.titleMedium)
                            }
                            GrantRows(granter, version)
                        }
                        2 -> {
                            Headline(R.string.welcome_you, R.string.welcome_you_hint)
                            YouCard()
                            PlaceCard(granter, version)
                            LyricsCard()
                        }
                        else -> Hero(Sym.check, R.string.welcome_done, R.string.welcome_done_hint)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            Row(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                if (page == 0) TextButton(done, ButtonDefaults.shapes(), Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.skip)) }
                else FilledTonalButton({ page-- }, ButtonDefaults.shapes(), Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.back)) }
                Button({ if (page < PAGES - 1) page++ else done() }, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(stringResource(if (page == 0) R.string.start else if (page < PAGES - 1) R.string.next else R.string.finish), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun Headline(title: Int, hint: Int) = Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
    Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(hint), Modifier.padding(top = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
}

/** A large symbol on slowly turning shapes, and what it means. */
@Composable
private fun Hero(symbol: Char, title: Int, hint: Int) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    val context = LocalContext.current
    val lively = remember { Config.lively(context) }
    val angle = if (lively) rememberInfiniteTransition(label = "turn").animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), label = "turn") else null
    Box(Modifier.padding(vertical = 32.dp).size(280.dp), Alignment.Center) {
        // Turned as finished layers, so nothing is drawn again for a frame.
        Box(Modifier.size(280.dp).graphicsLayer { rotationZ = angle?.value ?: 0f }.clip(MaterialShapes.Cookie12Sided.toShape()).background(MaterialTheme.colorScheme.primaryContainer))
        Box(Modifier.size(180.dp).graphicsLayer { rotationZ = -2 * (angle?.value ?: 0f) }.clip(MaterialShapes.Cookie7Sided.toShape()).background(MaterialTheme.colorScheme.primary))
        Text(symbol.toString(), color = MaterialTheme.colorScheme.onPrimary, fontSize = 80.sp, lineHeight = 80.sp, fontFamily = symbolFont())
    }
    Text(stringResource(title), Modifier.semantics { heading() }, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(hint), Modifier.padding(horizontal = 16.dp, vertical = 12.dp), MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
    )
}
