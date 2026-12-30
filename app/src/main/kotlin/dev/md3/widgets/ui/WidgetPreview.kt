package dev.md3.widgets.ui

import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.Wallpaper
import dev.md3.widgets.engine.Tween
import dev.md3.widgets.engine.Film
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.withFrameMillis
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import android.graphics.Bitmap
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
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.engine.Picture
import dev.md3.widgets.forTile
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.engine.Samples
import dev.md3.widgets.widget.Sources
import dev.md3.widgets.widget.Spots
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
fun trimPreviews() {
    pictures.evictAll()
    latest.evictAll()
}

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

/** The last picture of each widget, at whatever size: a page opens with the one its card had. */
private val latest = LruCache<String, Picture>(60)

/** What a picture on a widget's page was drawn from, to move it into the next one. */
private class Before(val film: Film, val design: WidgetSpec, val width: Int, val height: Int)

/**
 * The widget exactly as the home screen shows it, from the same renderer, on the same background
 * thread. What is not set up yet is shown with made-up contents. [version] changes whenever its
 * settings do. Pictures are kept, so scrolling back through the gallery draws nothing twice.
 * With [tile] one on the home screen has the shape it has there. On its page, with [seconds],
 * every change is a movement.
 */
@Composable
fun WidgetPreview(scope: WidgetStore.Scope, version: Int, minute: Long, modifier: Modifier = Modifier, tile: Boolean = false, seconds: Boolean = false) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val configuration = LocalConfiguration.current
    val colours = Wallpaper.own(context)
    val name = "${scope.spec.id}/${scope.widgetId}"
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // The old picture stays until the new one is ready, so nothing flickers.
        var picture by remember(name) { mutableStateOf(latest[name]) }
        val moment = remember(name) { mutableStateOf<ImageBitmap?>(null) }
        val before = remember(name) { arrayOfNulls<Before>(1) }
        val appear = remember(name) { Animatable(if (picture == null) 0f else 1f) }
        LaunchedEffect(name, version, minute, dark, colours, configuration, width, height, Backdrop.version) {
            var move: ((Long, Bitmap?) -> Bitmap)? = null
            val next = withContext(Updater.dispatcher) {
                val values = WidgetStore.values(context, scope)
                val status = Samples.fill(Sources.read(context, listOf(scope)), scope.spec)
                val at = Updater.moment(context, listOf(scope), status)
                val box = scope.widgetId?.takeIf { tile }?.let { Updater.tile(context, scope.spec, it) }
                val fit = box?.let { minOf(width / it.width, height / it.height) } ?: 0f
                val wide = if (box == null) width else (box.width * fit).toInt()
                val tall = if (box == null) height else (box.height * fit).toInt()
                val design = if (box == null) scope.spec else scope.spec.forTile(wide, tall, values)
                fun draw(film: Film?, tween: Tween?, into: Bitmap?) =
                    Renderer.draw(context, design, values, at, dark, wide, tall, fill = box != null, film = film, tween = tween, into = into, spot = if (seconds) Spots.of(context, null, wide.toFloat(), tall.toFloat(), 1f) else null)
                if (seconds) {
                    val film = Film()
                    val drawn = draw(film, null, null)
                    val old = before[0]
                    before[0] = Before(film, design, drawn.bitmap.width, drawn.bitmap.height)
                    if (old != null && old.design === design && old.width == drawn.bitmap.width && old.height == drawn.bitmap.height) {
                        val tween = Tween(old.film, film)
                        if (tween.possible && tween.moves) move = { millis, into -> tween.seek(millis); draw(null, tween, into).bitmap }
                    }
                    drawn
                } else {
                    val key = listOf(
                        scope.spec.id, values.signature(), status, at.now.toLocalDate(),
                        (at.hour24 * 60 + at.minute) / scope.spec.pace.minutes, dark, colours, configuration.hashCode(), wide, tall, box != null,
                    )
                    pictures[key] ?: draw(null, null, null).also { pictures.put(key, it) }
                }
            }
            latest.put(name, next)
            move?.let { draw ->
                // The screen still shows one while the next is drawn, and may be reading the one before.
                val buffers = arrayOfNulls<Bitmap>(3)
                var turn = 0
                val start = withFrameMillis { it }
                try {
                    while (true) {
                        val past = withFrameMillis { it } - start
                        if (past >= Tween.MILLIS) break
                        val drawn = withContext(Updater.dispatcher) { draw(past, buffers[turn % 3]) }
                        buffers[turn++ % 3] = drawn
                        moment.value = drawn.asImageBitmap()
                    }
                } finally {
                    moment.value = null
                    picture = next
                }
            }
            picture = next
            if (appear.value < 1f) appear.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 380f))
        }
        val shown = picture ?: return@BoxWithConstraints
        val density = LocalDensity.current
        // One drawn for another place is scaled until its own is there.
        val fit = minOf(width.toFloat() / shown.bitmap.width, height.toFloat() / shown.bitmap.height).let { if (it in 0.98f..1.02f || shown.bitmap.width < width && shown.bitmap.height < height && latest[name] === shown && it < 1.05f) 1f else it }
        Box(
            with(density) { Modifier.size((shown.bitmap.width * fit).toDp(), (shown.bitmap.height * fit).toDp()) }.graphicsLayer {
                alpha = appear.value.coerceIn(0f, 1f)
                (0.9f + 0.1f * appear.value).let { scaleX = it; scaleY = it }
            },
        ) {
            Image(moment.value ?: remember(shown) { shown.bitmap.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            val strip = shown.second
            if (seconds && strip != null && fit == 1f) {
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
