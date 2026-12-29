package dev.md3.widgets.ui

import android.util.LruCache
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
import dev.md3.widgets.forTile
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.engine.Samples
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WidgetStore
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** At most this much memory for pictures of the gallery. */
private const val CACHE = 24 * 1024 * 1024

private val pictures = object : LruCache<List<Any?>, Picture>(CACHE) {
    override fun sizeOf(key: List<Any?>, value: Picture) = value.bitmap.byteCount + (value.second?.byteCount ?: 0)
}

/** Frees what can be drawn again. */
fun trimPreviews() = pictures.evictAll()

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
 * thread. What is not set up yet is shown with made-up contents. [version] changes whenever its
 * settings do. Pictures are kept, so scrolling back through the gallery draws nothing twice.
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
                val values = WidgetStore.values(context, scope)
                val status = Samples.fill(Sources.read(context, listOf(scope)), scope.spec)
                val at = Updater.moment(context, listOf(scope), status)
                // One on the home screen is shown in the shape of its tile.
                val tile = scope.widgetId?.takeIf { seconds }?.let { Updater.tile(context, scope.spec, it) }
                val fit = tile?.let { minOf(width / it.width, height / it.height) } ?: 0f
                val wide = if (tile == null) width else (tile.width * fit).toInt()
                val tall = if (tile == null) height else (tile.height * fit).toInt()
                val key = listOf(
                    scope.spec.id, values.signature(), status, at.now.toLocalDate(),
                    (at.hour24 * 60 + at.minute) / scope.spec.pace.minutes, dark, configuration.hashCode(), wide, tall, tile != null,
                )
                pictures[key] ?: Renderer.draw(context, if (tile == null) scope.spec else scope.spec.forTile(wide, tall, values), values, at, dark, wide, tall, fill = tile != null).also { pictures.put(key, it) }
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
