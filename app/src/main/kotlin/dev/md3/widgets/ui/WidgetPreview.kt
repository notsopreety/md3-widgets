package dev.md3.widgets.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.md3.widgets.engine.Picture
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WidgetStore
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The current minute, counted only while the screen is visible. */
@Composable
fun rememberMinute(): State<Long> {
    val minute = remember { mutableLongStateOf(System.currentTimeMillis() / 60_000) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                minute.longValue = now / 60_000
                delay(60_000 - now % 60_000)
            }
        }
    }
    return minute
}

/**
 * The widget exactly as the home screen shows it, from the same renderer, on the same background
 * thread. [version] changes whenever its settings do.
 */
@Composable
fun WidgetPreview(scope: WidgetStore.Scope, version: Int, minute: Long, modifier: Modifier = Modifier, seconds: Boolean = false) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val configuration = LocalConfiguration.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // The old picture stays until the new one is ready, so nothing flickers.
        var picture by remember(scope.spec.id) { mutableStateOf<Picture?>(null) }
        LaunchedEffect(scope.spec.id, scope.widgetId, version, minute, dark, configuration, width, height) {
            picture = withContext(Updater.dispatcher) {
                val at = Updater.moment(context, listOf(scope))
                Renderer.draw(context, scope.spec, WidgetStore.values(context, scope), at, dark, width, height)
            }
        }
        val shown = picture ?: return@BoxWithConstraints
        val density = LocalDensity.current
        val size = with(density) { Modifier.size(shown.bitmap.width.toDp(), shown.bitmap.height.toDp()) }
        Box(size) {
            Image(remember(shown) { shown.bitmap.asImageBitmap() }, null, size, contentScale = ContentScale.Fit)
            val strip = shown.second
            if (seconds && strip != null) {
                val second = rememberSecond()
                Image(
                    remember(shown) { strip.asImageBitmap() }, null,
                    with(density) {
                        Modifier
                            .offset { IntOffset((shown.cx - strip.width / 2f).roundToInt(), (shown.cy - strip.height / 2f).roundToInt()) }
                            .requiredSize(strip.width.toDp(), strip.height.toDp())
                            // Read here, a tick only turns the layer; nothing is laid out or drawn again.
                            .graphicsLayer { rotationZ = second.value * 6f }
                    },
                )
            }
        }
    }
}

@Composable
private fun rememberSecond(): State<Int> {
    val second = remember { mutableIntStateOf((System.currentTimeMillis() / 1000 % 60).toInt()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                second.intValue = (now / 1000 % 60).toInt()
                delay(1000 - now % 1000)
            }
        }
    }
    return second
}
