package dev.md3.widgets.media

import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Path
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.engine.contrast
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.TURNS
import dev.md3.widgets.engine.Track
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.bars
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.dial
import dev.md3.widgets.engine.disc
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.lines
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.soften
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.turning
import kotlin.math.cos
import kotlin.math.sin

/* Ports of the shell's first music players (ii-p3drovfx, GPL-3.0). */

private val SHAPES = arrayOf(
    "Cookie12Sided" to "12-sided cookie", "Cookie9Sided" to "9-sided cookie", "Cookie7Sided" to "7-sided cookie", "Cookie4Sided" to "4-sided cookie",
    "Circle" to "Circle", "Square" to "Square", "Clover8Leaf" to "8-leaf clover", "Clover4Leaf" to "4-leaf clover", "Sunny" to "Sunny",
    "SoftBurst" to "Soft burst", "Puffy" to "Puffy", "Arch" to "Arch", "Pentagon" to "Pentagon", "Gem" to "Gem", "Ghostish" to "Ghost", "Heart" to "Heart",
)

private fun Pen.appIcon(track: Track, x: Float, y: Float, size: Float, color: Int) {
    if (track.icon != null) bitmap(track.icon, x, y, size, size) else icon(Sym.music_note, size * 0.8f, color, x + size / 2, y + size / 2)
}

// CircularMediaWidget
val WatchPlayer = media(
    "circular_media", "Watch face", flow = Flow.WHOLE, own = listOf(albumColors(true), TURNS, toggle("enableGlassReflection", "Glass reflection")), without = setOf("scheme"),
) { track ->
    val m = colors.m3
    // The shell first brings the cover's colour to a fixed middle brightness.
    val tone = track.tone?.takeIf { set.bool("dynamicAlbumColors") }?.let { raw ->
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(raw, it) }
        ColorUtils.HSLToColor(floatArrayOf(hsl[0], maxOf(0.45f, hsl[1]), hsl[2].coerceIn(0.58f, 0.65f)))
    }
    val album = tone?.let { Album(colors, it) }
    val accent = album?.primary ?: m.primary.argb
    val onAccent = album?.onPrimary ?: m.onPrimary.argb
    // On the black face, the texts of a light palette would vanish.
    val text = tone?.let { mix(Color.WHITE, it, 0.9f) } ?: if (colors.dark) m.onSurface.argb else m.inverseOnSurface.argb
    val sub = tone?.let { mix(Color.WHITE, it, 0.8f) } ?: text.fade(0.8f)

    circle(cx, cy, 120f, tint(Color.BLACK))
    masked(disk(cx, cy, 100.8f)) {
        rect(19.2f, 19.2f, 201.6f, 201.6f, 0f, tint(Color.BLACK))
        image(track.art, 19.2f, 19.2f, 201.6f, 201.6f)
        glow(
            cx, cy, 100.8f, 100.8f, 0.25f to 0, 0.62f to Color.BLACK.alpha(0.6f), 0.75f to Color.BLACK.alpha(0.8f), 1f to Color.BLACK,
        )
    }
    val style = Type(16.8f, 450, 100, 100, bold = true)
    val title = elide(if (track.known) track.title else "No media", style, 110.4f)
    val left = cx - (18 + 6 + measure(title, style)) / 2
    appIcon(track, left, 43f, 18f, text)
    text(title, style, text, left + 24, 52f, 0f, 0.5f)
    text(elide(track.artist, plain(9.12f), 173f), plain(9.12f), sub, cx, 62.6f, 0.5f)

    val y = 112.6f
    fun side(x: Float, symbol: Char, action: Action, label: String) {
        circle(x, y, 24f, accent)
        icon(symbol, 28.8f, onAccent, x, y)
        zone(x - 24, y - 24, 48f, 48f, action, label)
    }
    side(52.8f, Sym.skip_previous, PREVIOUS, "Previous")
    side(187.2f, Sym.skip_next, NEXT, "Next")
    val size = 62.4f
    val line = 0.055f * size
    val edge = placed(Shapes.unit("Cookie9Sided"), cx - size / 2 + line / 2, y - size / 2 + line / 2, size - line)
    if (placed && set.bool(TURNS.key)) {
        // The edge turns, so the progress goes round on the key.
        turning(track, "Cookie9Sided", cx - size / 2, y - size / 2, size) { stroke(edge, line, accent) }
        circle(cx, y, size * 0.42f, accent)
        ring(cx, y, size * 0.36f, 2.6f, onAccent.fade(0.25f))
        dial(track, cx - size / 2, y - size / 2, size, size) { share -> if (share > 0) arc(cx, y, size * 0.36f, -90f, 360 * share, 2.6f, onAccent) }
    } else {
        stroke(edge, line, mix(Color.BLACK, accent, 0.7f))
        dial(track, cx - size / 2, y - size / 2, size, size) { share -> if (share > 0) clipped(wedge(cx, y, size, share)) { stroke(edge, line, accent) } }
        circle(cx, y, size * 0.42f, accent)
    }
    icon(track.symbol, if (placed && set.bool(TURNS.key)) 22f else 26.2f, onAccent, cx, y, 1)
    zone(cx - size / 2, y - size / 2, size, size, TOGGLE, track.verb)

    if (track.output.isNotEmpty()) {
        val small = plain(10f, bold = true)
        val name = elide(track.output, small, 76.8f)
        val wide = 19.2f + 10.8f + 4 + measure(name, small)
        rect(cx - wide / 2, 171f, wide, 21.6f, 10.8f, m.surfaceContainerHigh.argb.alpha(0.25f))
        icon(if (track.outputSymbol == Sym.headphones) Sym.headphones else Sym.volume_up, 10.8f, text, cx - wide / 2 + 15, 181.8f)
        text(name, small, text, cx - wide / 2 + 24.4f, 181.8f, 0f, 0.5f)
    }
    if (set.bool("enableGlassReflection")) glass(disk(cx, cy, 120f), 240f)
}

/** A slice of a circle from its top, clockwise. */
private fun wedge(x: Float, y: Float, radius: Float, share: Float) = Path().apply {
    if (share >= 1) return@apply addRect(x - radius, y - radius, x + radius, y + radius, Path.Direction.CW)
    moveTo(x, y)
    arcTo(x - radius, y - radius, x + radius, y + radius, -90f, 360 * share, false)
    close()
}

// MediaWidget
val ShapePlayer = media(
    "media_circular", "Cover in a shape", flow = Flow.WHOLE, bleed = 38.4f, without = setOf("scheme"),
    own = listOf(
        choice("backgroundShape", "Shape", "Cookie12Sided", *SHAPES), albumColors(true), TURNS, toggle("buttons", "Buttons"),
        toggle("showPreviousToggle", "Previous button") { it.bool("buttons") }, toggle("tintArtCover", "Tinted cover", false),
        toggle("glow", "Glow"), range("glowBrightness", "Brightness of the glow", 10, 2, 16, 2) { it.bool("glow") },
    ),
) { track ->
    val m = colors.m3
    val tone = mix(track.tone ?: m.primary.argb, m.primaryContainer.argb, 0.8f)
    val album = Album(colors, tone).takeIf { set.bool("dynamicAlbumColors") && track.known }
    val name = set.choice("backgroundShape")
    if (set.bool("glow")) faded(minOf(0.6f, 0.035f * set.int("glowBrightness"))) {
        listOf(1f to 0.055f, 0.82f to 0.07f, 0.64f to 0.09f, 0.46f to 0.12f, 0.28f to 0.16f, 0.12f to 0.21f).forEach { (spread, alpha) ->
            val out = 38.4f * spread
            shape(name, -out, -out, 240 + 2 * out, tone.alpha(alpha))
        }
    }
    val outline = placed(Shapes.unit(name), 0f, 0f, 240f)
    // The buttons lie on the cover and do not turn with it.
    fun buttons() {
        if (!set.bool("buttons")) return
        button(
            0f, 185f, 55f, 55f, track.symbol, "", album?.secondaryContainer ?: m.secondaryContainer.argb, album?.tertiary?.let { readableOn(it, album.secondaryContainer) } ?: m.tertiary.argb,
            TOGGLE, track.verb, 30f, left = if (track.playing) Rounding.NORMAL else 27.5f,
        )
        val back = set.bool("showPreviousToggle")
        val fill = album?.tertiaryContainer ?: m.tertiaryContainer.argb
        val ink = album?.secondary?.let { readableOn(it, fill) } ?: m.secondary.argb
        val left = if (back) 130f else 185f
        rect(left, 0f, 240 - left, 55f, 27.5f, fill)
        if (back) button(130f, 0f, 55f, 55f, Sym.skip_previous, "", 0, ink, PREVIOUS, "Previous", 30f)
        button(185f, 0f, 55f, 55f, Sym.skip_next, "", 0, ink, NEXT, "Next", 30f)
    }
    turning(track, name, 0f, 0f, 240f, ::buttons) {
        masked(outline) {
            path(outline, tint(m.primaryContainer.argb))
            if (track.art != null) {
                if (set.bool("tintArtCover")) {
                    filtered(ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.2f) })) { image(track.art, 0f, 0f, 240f, 240f) }
                    rect(0f, 0f, 240f, 240f, 0f, m.onPrimary.argb.alpha(0.1f))
                } else image(track.art, 0f, 0f, 240f, 240f)
            }
        }
        if (track.art == null) badge(
            "Cookie12Sided", 70f, 70f, 100f, album?.onSecondaryContainer ?: m.onSecondaryContainer.argb, if (track.known) Sym.music_note else Sym.music_off, 60f, m.primaryContainer.argb,
        )
    }
}

private fun readableOn(color: Int, fill: Int): Int {
    if (contrast(color, fill) >= 3.0) return color
    return mix(if (ColorUtils.calculateLuminance(fill) > 0.18) Color.BLACK else Color.WHITE, color, 0.7f)
}

// ExpressiveMediaWidget
val VinylPlayer = media(
    "media_expressive", "Vinyl", 532f, 240f,
    own = listOf(albumColors(), TURNS, toggle("showTimeInfo", "Times"), toggle("showArtist", "Artist"), toggle("showProgressSlider", "Progress")),
) { track ->
    val album = Look(this, track).album
    val controls = album?.secondaryContainer ?: colors.pillFill
    val main = album?.onSecondaryContainer ?: colors.onPillFill
    val sub = main.fade(0.6f)
    val edge = colors.m3.outlineVariant.argb
    rect(8f, 8f, 516f, 224f, Rounding.LARGE, tint(album?.primaryContainer ?: colors.card))
    border(8f, 8f, 516f, 224f, Rounding.LARGE, 1f, edge)
    val led = Type(28f, family = Family.NDOT)
    text(elide(track.title.uppercase(), led, 492f), led, album?.onPrimaryContainer ?: colors.text, 20f, 17f)

    rect(20f, 50f, 170f, 170f, Rounding.LARGE, tint(album?.secondaryContainer ?: colors.inner))
    disc(track, 30f, 60f, 150f) {
        if (track.art != null) masked(disk(105f, 135f, 74f)) { image(track.art, 31f, 61f, 148f, 148f) }
        else icon(Sym.music_note, 48f, colors.subtext, 105f, 135f)
        ring(105f, 135f, 71f, 8f, album?.onSecondaryContainer?.fade(0.5f) ?: edge)
        circle(105f, 135f, 16f, colors.highlight)
    }

    rect(200f, 50f, 312f, 170f, Rounding.LARGE, tint(controls))
    var x = 216f
    val big = Type(22f, 800, family = Family.SANS)
    val small = Type(15f, family = Family.SANS)
    if (set.bool("showTimeInfo") && track.known) {
        x += elapsed(track, big, main, x, 66f) + 6
        x += text("/ ${track.lengthText}", small, sub, x, 70f) + 6
    }
    if (set.bool("showArtist")) text(elide(track.artist, plain(15f), minOf(496 - x, if (x > 216) 150f else 280f)), plain(15f), sub, x, 70f)
    if (set.bool("showProgressSlider")) seek(track, 216f, 126f, 280f, album?.primary ?: colors.accent, main.fade(0.4f))
    val key = album?.tertiaryContainer ?: colors.pillBg
    val ink = album?.let { readableOn(it.onSecondaryContainer, key) } ?: colors.onPillBg
    button(216f, 160f, 110f, 44f, Sym.skip_previous, "", key, ink, PREVIOUS, "Previous", 22f, on = track.previous)
    button(
        334f, 160f, 44f, 44f, track.symbol, "", album?.primary ?: colors.accent, album?.onPrimary ?: colors.onAccent, TOGGLE, track.verb, 22f,
        on = track.known, left = if (track.playing) Rounding.SMALL else 22f,
    )
    button(386f, 160f, 110f, 44f, Sym.skip_next, "", key, ink, NEXT, "Next", 22f, on = track.next)
}

/** Fetching lyrics tells a server what the user listens to, so it is theirs to turn on. */
private val LYRICS = toggle("lyrics", "Look up lyrics at lrclib.net", false)

// AndroidMediaWidget
val AndroidPlayer = media("media_android", "Android", 492f, own = listOf(albumColors(), LYRICS), needs = setOf(Need.LYRICS)) { track ->
    val look = Look(this, track)
    val pill = look.album?.primaryContainer ?: colors.pillFill
    val onPill = look.album?.onPrimaryContainer ?: colors.onPillFill
    if (shadows) card(34f, look.card)
    val outline = rounded(0f, 0f, width, height, 34f)
    masked(outline) {
        path(outline, tint(look.card))
        if (track.art != null) {
            // Sharp in the middle, more and more blurred towards the edges.
            image(soften(track.art, 0.7f), 0f, 0f, width, height)
            val saved = canvas.saveLayer(null, null)
            image(track.art, 0f, 0f, width, height)
            keep(cx, cy, 246f, 120f, 0.30f to 1f, 1f to 0f)
            canvas.restoreToCount(saved)
            val dim = if (track.playing) 0.55f else 0.75f
            gradient(
                0f, 0f, width, height, 0f, 0f, 0f, height, 0f to 0, 0.5f to Color.BLACK.alpha(0.05f * dim), 0.8f to Color.BLACK.alpha(0.25f * dim),
                1f to Color.BLACK.alpha(0.45f * dim),
            )
            if (!track.playing) path(outline, Color.BLACK.alpha(0.11f))
            glow(cx, cy, width * 0.7f, height * 0.7f, 0f to 0, 1f to Color.BLACK.alpha(0.27f))
            // The shell writes the card's text colour straight on the cover, which many covers swallow.
            path(outline, look.card.alpha(0.5f))
        }
    }
    if (track.known) appIcon(track, 25f, 21f, 26f, look.text)
    val small = plain(13f, bold = true)
    val output = elide(track.output.ifEmpty { "Audio" }, small, 160f)
    val wide = 24 + 14 + 6 + measure(output, small)
    rect(472 - wide, 16f, wide, 32f, 16f, pill)
    icon(if (track.outputSymbol == Sym.headphones) Sym.headphones else Sym.volume_up, 14f, onPill, 472 - wide + 19, 32f)
    text(output, small, onPill, 472 - wide + 32, 32f, 0f, 0.5f)
    zone(472 - wide, 16f, wide, 32f, Action(Action.SWITCH, "output"), "Sound output")
    if (!track.known) {
        badge("Cookie9Sided", 26f, 72f, 116f, pill, Sym.graphic_eq, 60f, onPill)
        val left = 26 + 58 + 58 / ease.kx + 18
        val bold = fitted("No media playing", plain(30f, bold = true), 472 - left, 84f, 18f, most = 2)
        val small = fitted("Play music or video to start", plain(18f), 472 - left, 60f, 13f, most = 2)
        val high = bold.first.height * bold.second.size + 4 + small.first.height * small.second.size
        val next = 130 - high / 2
        lines(small, look.subtext.fade(0.85f), left, next + lines(bold, look.text, left, next) + 4)
        return@media
    }
    val room = 452f - 84
    val artist = plain(16f)
    val lyrics = at.status[Need.LYRICS]?.takeIf { set.bool("lyrics") && it.lines.isNotEmpty() }
    val high = 120 - artist.height - 4
    if (lyrics == null) {
        val title = fitted(track.title, Type(24f, 900, 100, 100), room, high, 18f, most = 3)
        val used = title.first.height * title.second.size
        lines(title, look.text, 20f, 62 + (high - used) / 2)
    } else {
        val row = high / 2.5f
        sung(track, lyrics, 20f, 62f, room, high, row) { now ->
            for (step in -1..1) {
                val line = lyrics.lines.getOrNull(now + step) ?: continue
                // All alike but for their brightness, so the pictures before and after a step lie exactly on each other.
                val style = Type(21f, 800, 100, 100)
                val fitted = fitted(line, style, room, row, 13f, most = 2)
                lines(fitted, look.text.fade(if (step == 0) 1f else 0.35f), 20f, 62 + high / 2 + row * step - fitted.first.height * fitted.second.size / 2)
            }
        }
    }
    text(elide(track.artist, artist, room), artist, look.text.fade(0.8f), 20f, 182f, 0f, 1f)
    button(408f, 90f, 64f, 64f, track.symbol, "", pill, onPill, TOGGLE, track.verb, 36f, left = 22f)
    fun side(x: Float, symbol: Char, action: Action, label: String, on: Boolean) {
        icon(symbol, 20f, look.text, x, 208f, 1, if (on) 1f else 0.4f)
        if (on) zone(x - 24, 186f, 48f, 46f, action, label)
    }
    side(36f, Sym.skip_previous, PREVIOUS, "Previous", track.previous)
    side(456f, Sym.skip_next, NEXT, "Next", track.next)
    seek(track, 68f, 208f, 356f, look.accent, Color.WHITE.alpha(0.2f))
}

// CdMediaWidget
val CdPlayer = media("media_cd", "CD", own = listOf(albumColors(), TURNS)) { track ->
    val look = Look(this, track)
    card(Rounding.WINDOW, tint(look.card))
    clipped(rounded(0f, 0f, 240f, 240f, Rounding.WINDOW)) {
        if (track.art != null) disc(track, 32f, -86f, 176f) { masked(disk(cx, 2f, 88f)) { image(track.art, 32f, -86f, 176f, 176f) } }
        else {
            circle(cx, 2f, 88f, look.inner)
            icon(Sym.music_note, 36f, look.text, cx, 46f, 1)
        }
    }
    val title = Type(17f, 600, 100, 100)
    text(elide(track.artist, plain(16f), 216f), plain(16f), look.subtext, cx, 104f, 0.5f)
    text(elide(track.title, title, 216f), title, look.text, cx, 129f, 0.5f)
    rect(90f, 166f, 60f, 3f, 1.5f, look.subtext.alpha(0.2f))
    dial(track, 90f, 166f, 60f, 3f) { share -> if (share > 0) rect(90f, 166f, 60 * share, 3f, 1.5f, look.accent) }
    val bold = plain(16f, bold = true)
    val rest = "/ ${track.lengthText}"
    val left = cx - (measure(track.positionText, bold) + 4 + measure(rest, plain(16f))) / 2
    val next = left + elapsed(track, bold, look.text, left, 184f) + 4
    text(rest, plain(16f), look.subtext, next, 184f)
}

// NothingRingMediaWidget
val RingPlayer = media("nothing_ring_media", "Ring", flow = Flow.CENTRE) { track ->
    card()
    val radius = 79f
    ring(cx, cy, radius, 14f, colors.text.alpha(0.18f))
    val style = if (track.known) plain(22f) else plain(14f)
    val top = cy - (42 * 1.2f + 6 + style.height) / 2
    val color = if (track.known) colors.text else colors.subtext
    icon(if (track.known) Sym.music_note else Sym.music_off, 42f, color, cx, top + 25.2f)
    if (!track.known) text("No media", style, color, cx, top + 56.4f, 0.5f)
    else dial(track, cx - 90, cy - 90, 180f, 180f) { share ->
        text("${(share * 100).toInt()}%", style, color, cx, top + 56.4f, 0.5f)
        if (share == 0f) return@dial
        arc(cx, cy, radius, -90f, 360 * share, 14f, colors.text)
        val end = Math.toRadians(-90.0 + 360 * share)
        val x = cx + radius * cos(end).toFloat()
        val y = cy + radius * sin(end).toFloat()
        circle(x, y, 9.75f, colors.text)
        circle(x, y, 7.25f, colors.card)
    }
}

// CompactMediaWidget
val CompactPlayer = media("compact_media", "Three blocks", 492f, own = listOf(albumColors()), without = setOf("shadow")) { track ->
    val look = Look(this, track)
    val unit = (476f - 12) / 12
    rect(8f, 8f, unit * 6, 224f, Rounding.LARGE, tint(look.card))
    val title = fitted(track.title, Type(34f, 900, 145), unit * 6 - 28, 140f, 22f, most = 3)
    val used = lines(title, look.text, 22f, 56f)
    text(elide(track.artist, Type(14f, 300), unit * 6 - 28), Type(14f, 300), look.subtext, 22f, 60 + used)
    bars(track, 22f, 190f, 33f, 26f, look.accent)
    val second = 14 + unit * 6
    rect(second, 8f, unit * 4, 224f, Rounding.LARGE, tint(look.inner))
    icon(track.symbol, 32f, look.album?.onSecondaryContainer ?: look.text, second + unit * 2, cy, 1)
    zone(second, 8f, unit * 4, 224f, TOGGLE, track.verb)
    val third = second + unit * 4 + 6
    rect(third, 8f, unit * 2, 224f, Rounding.LARGE, tint(look.accent))
    icon(Sym.skip_next, 22f, look.onAccent, third + unit, cy, 1)
    zone(third, 8f, unit * 2, 224f, NEXT, "Next")
}
