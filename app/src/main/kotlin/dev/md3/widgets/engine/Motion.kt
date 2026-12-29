package dev.md3.widgets.engine

import android.graphics.Bitmap
import kotlin.math.PI
import kotlin.math.sin

/*
 * What moves on a music widget. The launcher does the moving: it is handed a few small pictures and
 * told how to slide and turn them, so everything runs at the screen's own rate while the app
 * sleeps. Every few seconds the app only corrects the position (see widget/Beat.kt). All numbers
 * are design units, as in [Pen].
 */

/** The moving parts of one widget; what is null does not move there. */
class Parts {
    var bar: Bar? = null
    val discs = mutableListOf<Disc>()
    var dial: Dial? = null
    var count: Count? = null
    var words: Words? = null
    var bars: Bars? = null

    val none get() = bar == null && discs.isEmpty() && dial == null && count == null && words == null && bars == null
}

/**
 * Progress in a song. [wave] and [rest] hang on the handle, [grip] units from the left of the
 * strip they make; the strip slides through a window at [x], [w] wide.
 */
class Bar(
    val x: Float, val y: Float, val w: Float, val h: Float, val wave: Bitmap, val rest: Bitmap, val grip: Float, val length: Float,
    /** Where the middle of the handle is at the start, and how far it goes. */
    val start: Float, val room: Float,
)

/** A round picture that turns; it is cut off above [y] = 0. [frame] draws it at an angle, [top] lies still on it. */
class Disc(val x: Float, val y: Float, val size: Float, val top: Bitmap?, val frame: (Float) -> Bitmap)

/** Progress that cannot slide, such as a ring: drawn anew for each [frame], at a share of the song. */
class Dial(val x: Float, val y: Float, val w: Float, val h: Float, val frame: (Float) -> Bitmap)

/** The position as a text: [frame] draws it for a number of seconds. */
class Count(val x: Float, val y: Float, val w: Float, val h: Float, val frame: (Int) -> Bitmap)

/** Lines of a song in a window; a new line pushes them up by [row]. */
class Words(val x: Float, val y: Float, val w: Float, val h: Float, val row: Float, val now: Int, val frame: (Int) -> Bitmap)

/** Four bars that dance while music plays. */
class Bars(val x: Float, val y: Float, val w: Float, val h: Float, val color: Int)

/** One turn of a disc, in milliseconds. The animation in res/anim/turn.xml takes as long. */
const val TURN = 14_000L

/** The time a wave takes to flow by its own length; see res/anim/flow.xml. */
const val FLOW = 2_200L

/** Whether [track] moves by itself in this drawing. */
fun Pen.moves(track: Track) = placed && track.playing && track.length > 0

/** [draw] for later, on the same part of the tile. */
fun <T> Pen.eased(draw: (T) -> Bitmap): (T) -> Bitmap {
    val here = ease
    return { value ->
        val now = ease
        ease = here
        draw(value).also { ease = now }
    }
}

/** The seek bar of [track] as a [Bar], with the look of [wavyBar]. */
fun Pen.slide(x: Float, y: Float, w: Float, start: Float, room: Float, color: Int, rest: Int) {
    val high = 16f
    val whole = ease
    val (left, middle) = whole.x(x) to whole.y(y)
    val (w, start, room) = listOf(w * whole.kx, start * whole.kx, room * whole.kx)
    // These pictures are as high as they are drawn, whatever the tile does to the rest.
    ease = Ease.NONE
    val length = w / 6
    val grip = w + length
    parts.bar = Bar(
        left, middle - high / 2, w, high,
        // Longer than the window by two waves: it flows by one, and starts anywhere in another.
        wave = layer(0f, 0f, grip + 2 * length, high) {
            val points = (grip + 2 * length).toInt()
            stroke(Shapes.polyline(points) { i -> i.toFloat() to high / 2 + 1.8f * sin(2 * PI * (i - grip) / length).toFloat() }, 5f, color, round = false)
        },
        rest = layer(0f, 0f, w + 24, high) {
            circle(8f, high / 2, 6f, color)
            rect(18f, high / 2 - 2, w + 6, 4f, 2f, rest)
        },
        grip, length, start, room,
    )
    ease = whole
}

/**
 * Draws a round thing with [draw] that turns like a record while [track] plays. Where it is follows
 * from the position in the song, so it stops and goes on without a jump. What [top] draws stays
 * upright. A layout has room for two; [on] says whether this one turns at all.
 */
fun Pen.disc(track: Track, x: Float, y: Float, size: Float, on: Boolean = true, top: (() -> Unit)? = null, draw: () -> Unit) {
    val turns = on && placed && set.bool(TURNS.key)
    val angle = if (turns) track.millis % TURN * 360f / TURN else 0f
    fun turned(angle: Float) = turned(angle, x + size / 2, y + size / 2) { draw() }
    if (turns && lively && moves(track)) still(x + size / 2, y + size / 2) {
        val still = top?.let { calmly { layer(x, y, size, size, it) } }
        parts.discs += Disc(ease.x(x), ease.y(y), size, still, eased { layer(x, y, size, size) { turned(it) } })
    } else {
        turned(angle)
        top?.invoke()
    }
}

/** A cookie or the like called [name] that turns, whatever [draw] fills it with. Its corners need more room than it has upright. */
fun Pen.turning(track: Track, name: String, x: Float, y: Float, size: Float, top: (() -> Unit)? = null, draw: () -> Unit) {
    val more = size * (Shapes.reach(name) - 0.5f).coerceAtLeast(0f)
    disc(track, x - more, y - more, size + 2 * more, name in ROUND, top, draw)
}

/** The shapes that look right at any angle. */
private val ROUND = setOf("Cookie12Sided", "Cookie9Sided", "Cookie7Sided", "Cookie6Sided", "Cookie4Sided", "Clover8Leaf", "Clover4Leaf", "Sunny", "VerySunny", "SoftBurst", "Puffy")

val TURNS: Setting.Toggle = toggle("turns", "Turns with the music")

/** Draws [frame] for the progress of [track] and lets it follow the song. */
fun Pen.dial(track: Track, x: Float, y: Float, w: Float, h: Float, frame: (Float) -> Unit) {
    if (moves(track)) parts.dial = Dial(ease.x(x), ease.y(y), w * ease.kx, h * ease.ky, eased { share -> layer(x, y, w, h) { frame(share) } }) else frame(track.progress)
}

/** Draws [frame] for the seconds of [track] that have passed and lets it count on. */
fun Pen.count(track: Track, x: Float, y: Float, w: Float, h: Float, frame: (Int) -> Unit) {
    if (moves(track)) parts.count = Count(ease.x(x), ease.y(y), w * ease.kx, h * ease.ky, eased { seconds -> layer(x, y, w, h) { frame(minOf(seconds, track.length)) } }) else frame(track.position)
}

/** Dancing bars while [track] plays; they lie still where nothing may move, and are gone in a pause. */
fun Pen.bars(track: Track, x: Float, y: Float, w: Float, h: Float, color: Int) {
    if (!track.playing) return
    if (placed && lively) {
        parts.bars = Bars(ease.x(x), ease.y(y + h / 2) - h / 2, w, h, color)
        return
    }
    val wide = w / 5.5f
    still(x, y + h / 2) {
        listOf(0.55f, 1f, 0.7f, 0.4f).forEachIndexed { i, high -> rect(x + i * wide * 1.5f, y + h * (1 - high), wide, h * high, wide / 2, color) }
    }
}
