package dev.md3.widgets.media

import android.graphics.Color
import android.graphics.Path
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.eased
import dev.md3.widgets.engine.Lyrics
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Track
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetColors
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.Words
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.count
import dev.md3.widgets.engine.moves
import dev.md3.widgets.engine.slide
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.wavyBar

/*
 * What the players share, after the shell's MediaPlayerSource, MediaControlButton, MediaSeekBar and
 * MediaShapedArt (ii-p3drovfx, GPL-3.0).
 */

internal fun media(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), bleed: Float = 0f,
    without: Set<String> = emptySet(), needs: Set<Need<*>> = emptySet(), extent: (Pen.() -> Extent)? = null, flow: Flow = Flow.SPREAD, draw: Pen.(Track) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, bleed = bleed, without = without, needs = setOf<Need<*>>(Need.TRACK) + needs,
    requires = Need.TRACK, pace = Pace.NEWS, opens = Opens.PLAYER, extent = extent, flow = flow,
) { draw(at.status[Need.TRACK] ?: Track.NONE) }

internal fun albumColors(on: Boolean = false) = toggle("dynamicAlbumColors", "Colours of the cover", on)
internal val CHIP = toggle("showPlayerChip", "Name of the player")
internal val TIMES = toggle("showTimes", "Times")

internal val TOGGLE = Action(Action.MEDIA, "toggle")
internal val PREVIOUS = Action(Action.MEDIA, "previous")
internal val NEXT = Action(Action.MEDIA, "next")

internal val Track.symbol get() = if (playing) Sym.pause else Sym.play_arrow
internal val Track.verb get() = if (playing) "Pause" else "Play"
internal val Track.known get() = this != Track.NONE

internal fun clock(seconds: Int) =
    if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60) else "%d:%02d".format(seconds / 60, seconds % 60)

internal val Track.positionText get() = clock(position)

/** The position as a text that counts. Like [Pen.text], it returns the width. */
internal fun Pen.elapsed(track: Track, style: Type, color: Int, x: Float, y: Float, ax: Float = 0f, ay: Float = 0f, alpha: Float = 1f): Float {
    if (!moves(track)) return text(track.positionText, style, color, x, y, ax, ay, alpha)
    val w = measure(track.positionText, style)
    val left = x - w * ax
    val top = y - style.height * ay
    count(track, left, top, w + style.size / 2 / ease.kx, style.height) { text(clock(it), style, color, left, top, alpha = alpha) }
    return w
}
internal val Track.lengthText get() = if (length > 0) clock(length) else "–:––"

/** The phone's palette pulled towards the colour of a cover (the shell's AdaptedMaterialScheme). */
internal class Album(colors: WidgetColors, val tone: Int) {
    private val m = colors.m3

    /** [color] with the hue and strength of the cover, then half way to it. */
    private fun adapt(color: Int): Int {
        val from = FloatArray(3).also { ColorUtils.colorToHSL(color, it) }
        val to = FloatArray(3).also { ColorUtils.colorToHSL(tone, it) }
        return mix(ColorUtils.HSLToColor(floatArrayOf(to[0], to[1], from[2])), tone, 0.5f)
    }

    val primary = adapt(m.primary.argb)
    val onPrimary = readable(adapt(m.onPrimary.argb), primary)
    val primaryContainer = mix(m.primaryContainer.argb, tone, 0.15f)
    val onPrimaryContainer = readable(mix(m.onPrimaryContainer.argb, tone, 0.5f), primaryContainer)
    val secondary = adapt(m.secondary.argb)
    val secondaryContainer = mix(m.secondaryContainer.argb, tone, 0.15f)
    val onSecondaryContainer = readable(mix(m.onSecondaryContainer.argb, tone, 0.5f), secondaryContainer)
    val tertiary = adapt(m.tertiary.argb)
    val tertiaryContainer = mix(m.tertiaryContainer.argb, tone, 0.5f)

    /** The shell's mixing can put grey on grey; a cover never makes a text unreadable here. */
    private fun readable(color: Int, on: Int): Int {
        if (ColorUtils.calculateContrast(color, on) >= 4.0) return color
        val end = if (ColorUtils.calculateLuminance(on) > 0.18) Color.BLACK else Color.WHITE
        return (1..10).map { mix(end, color, it / 10f) }.first { ColorUtils.calculateContrast(it, on) >= 4.0 || it == end }
    }
}

/** The colours of a player: of the widget's scheme, or of the cover. */
internal class Look(pen: Pen, track: Track, on: Boolean = pen.set.bool("dynamicAlbumColors")) {
    private val c = pen.colors
    val album = track.tone?.takeIf { on }?.let { Album(c, mix(it, c.primaryContainer, 0.8f)) }
    val card = album?.primaryContainer ?: c.card
    val text = album?.onPrimaryContainer ?: c.text
    val subtext = album?.onPrimaryContainer?.fade(0.7f) ?: c.subtext
    val accent = album?.primary ?: c.accent
    val onAccent = album?.onPrimary ?: c.onAccent
    val tonal = album?.secondaryContainer ?: c.pillFill
    val onTonal = album?.onSecondaryContainer ?: c.onPillFill
    val track = album?.onPrimaryContainer?.fade(0.25f) ?: c.pillBg
    val inner = album?.secondaryContainer ?: c.inner
    val chip = album?.onPrimaryContainer ?: c.highlight
    val onChip = album?.primaryContainer ?: c.onHighlight
}

/** The cover in a shape, or a note while there is none. */
internal fun Pen.art(track: Track, shape: String, x: Float, y: Float, size: Float, fill: Int, content: Int) {
    val outline = placed(Shapes.unit(shape), x, y, size)
    if (track.art == null) {
        path(outline, fill)
        icon(Sym.music_note, size * 0.34f, content, x + size / 2, y + size / 2, 1)
    } else masked(outline) { image(track.art, x, y, size, size) }
}

private const val STOPS = 10

/** The lines of a song around the one that is sung; [draw] draws them for any line. */
internal fun Pen.sung(track: Track, lyrics: Lyrics, x: Float, y: Float, w: Float, h: Float, row: Float, draw: (Int) -> Unit) {
    if (moves(track)) parts.words = Words(ease.x(x), ease.y(y), w * ease.kx, h * ease.ky, row * ease.ky, lyrics.now, eased { now -> layer(x, y, w, h) { draw(now) } })
    else clipped(Path().apply { addRect(x, y, x + w, y + h, Path.Direction.CW) }) { draw(lyrics.now) }
}

/** Progress in the song, [y] being the middle: a wave while it plays, and Material's round handle. */
internal fun Pen.seek(track: Track, x: Float, y: Float, w: Float, color: Int, rest: Int) {
    if (!track.known || track.length <= 0) return wavyBar(x, y, w, 0f, color, rest)
    val handle = 12f
    val room = w - handle - 8
    // Tapping the bar goes to that part of the song.
    if (placed) for (i in 0 until STOPS) zone(x + i * w / STOPS, y - 14, w / STOPS, 28f, Action(Action.MEDIA, "seek:${(100 * i + 50) / STOPS}"), "Go to ${(100 * i + 50) / STOPS}%")
    if (moves(track)) return slide(x, y, w, 4 + handle / 2, room, color, rest)
    val at = x + 4 + handle / 2 + room * track.progress
    val done = at - handle / 2 - 4 - x
    if (done > 6) wavyBar(x, y, done + 4, done / (done + 4), color, 0, 6f, 6f * done / w, track.playing)
    val from = at + handle / 2 + 4
    if (x + w - from > 4) {
        rect(from, y - 2, x + w - from, 4f, 2f, rest)
        circle(x + w - 4, y, 2f, color)
    }
    circle(at, y, handle / 2, color)
}

internal fun Pen.playKey(track: Track, look: Look, x: Float, y: Float, w: Float, h: Float, size: Float = 26f, label: String = "") = button(
    x, y, w, h, track.symbol, label, look.accent, look.onAccent, TOGGLE, track.verb, size, Type(22f, 560, 110, 100, spacing = 1f), track.known,
    if (track.playing) Rounding.NORMAL else minOf(w, h) / 2,
)

internal fun Pen.previousKey(track: Track, look: Look, x: Float, y: Float, w: Float, h: Float, size: Float = 26f) =
    button(x, y, w, h, Sym.skip_previous, "", look.tonal, look.onTonal, PREVIOUS, "Previous", size, on = track.previous)

internal fun Pen.nextKey(track: Track, look: Look, x: Float, y: Float, w: Float, h: Float, size: Float = 26f) =
    button(x, y, w, h, Sym.skip_next, "", look.tonal, look.onTonal, NEXT, "Next", size, on = track.next)
