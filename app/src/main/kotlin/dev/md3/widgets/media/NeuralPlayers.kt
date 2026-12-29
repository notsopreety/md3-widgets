package dev.md3.widgets.media

import android.graphics.Path
import dev.md3.widgets.engine.count
import dev.md3.widgets.engine.Neural
import dev.md3.widgets.engine.NeuralKit
import dev.md3.widgets.engine.NeuralKit.Companion.title
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Track
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.lines
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.rounded

/* Ports of the shell's neural music players (ii-p3drovfx, GPL-3.0). */

/** The neural card and buttons in the colours of a player. */
private class Player(val pen: Pen, val track: Track) {
    val look = Look(pen, track)
    val kit = NeuralKit(pen)
    private val plain = look.album == null && kit.standard
    val text = if (plain) kit.text else look.text
    val subtext = if (plain) pen.colors.text else look.subtext

    fun card() {
        if (look.album == null) return kit.card()
        val dark = pen.colors.dark
        Neural.card(
            pen, pen.width, pen.height, Rounding.VERY_LARGE, pen.tint(look.card), if (dark) mix(look.onAccent, look.accent, 0.78f) else look.accent,
            if (dark) look.accent else look.onAccent,
        )
    }

    fun pill(label: String, x: Float, y: Float, room: Float, alpha: Float = 1f) =
        kit.pill(label, if (track.playing) Sym.graphic_eq else Sym.music_note, x, y, look.onTonal, look.tonal.fade(alpha), room)

    fun pillWidth(label: String) = 42 + pen.measure(label, Type(13f, 550, 100, 100))

    fun play(x: Float, y: Float, w: Float, h: Float, size: Float, radius: Float = minOf(h / 2, 24f)) {
        kit.tile(x, y, w, h, radius, true)
        pen.icon(track.symbol, size, kit.onPrimaryTile, x + w / 2, y + h / 2, 1, if (track.known) 1f else 0.38f)
        if (track.known) pen.zone(x, y, w, h, TOGGLE, track.verb)
    }

    fun skip(forward: Boolean, x: Float, y: Float, w: Float, h: Float, size: Float, radius: Float) {
        val on = if (forward) track.next else track.previous
        Neural.tile(pen, x, y, w, h, radius, look.tonal, look.accent, look.onTonal, if (forward) RIGHT else LEFT, 0.15f)
        pen.icon(if (forward) Sym.skip_next else Sym.skip_previous, size, look.onTonal, x + w / 2, y + h / 2, 1, if (on) 1f else 0.38f)
        if (on) pen.zone(x, y, w, h, if (forward) NEXT else PREVIOUS, if (forward) "Next" else "Previous")
    }

    /** Title and artist, centred together in a box [h] tall. */
    fun words(x: Float, y: Float, w: Float, h: Float, style: Type, min: Float, artist: Type, most: Int, leading: Float = 1f, color: Int = subtext) {
        val box = h - artist.height - 4
        val fitted = pen.fitted(track.title, style, w, box, min, leading, most)
        val high = fitted.first.height * leading * fitted.second.size
        val top = y + maxOf(0f, (box - high) / 2)
        pen.lines(fitted, text, x, top, leading)
        pen.text(pen.elide(track.artist, artist, w), artist, color, x, top + high + 4)
    }

    private companion object {
        val LEFT = listOf(0.06f, 0.20f, 0.35f, 1f)
        val RIGHT = listOf(0.94f, 0.80f, 0.98f, 0.57f)
    }
}

/** The shell's smoothstep, as stops of a gradient. */
private fun smooth(from: Float, to: Float, down: Boolean = false) = Array(9) { i ->
    val t = i / 8f
    val value = t * t * (3 - 2 * t)
    from + (to - from) * t to if (down) 1 - value else value
}

// NeuralMediaWidget
val NeuralPlayer = media("media_neural", "Neural", 492f, own = listOf(albumColors(), NeuralKit.PLAIN, CHIP, TIMES), bleed = 12f, without = setOf("shadow")) { track ->
    val player = Player(this, track)
    player.card()
    player.words(24f, 18f, 268f, 100f, title(36f, 880, 112), 22f, plain(16f), 2)
    var left = 24f
    var right = 292f
    if (set.bool("showTimes") && track.length > 0) {
        left += elapsed(track, mono(13f), player.text, left, 145f, 0f, 0.5f) + 8
        right -= text(track.lengthText, mono(13f), player.text, right, 145f, 1f, 0.5f) + 8
    }
    seek(track, left, 145f, right - left, player.look.accent, player.text.alpha(0.19f))
    player.skip(false, 24f, 172f, 56f, 50f, 26f, 24f)
    player.play(88f, 172f, 140f, 50f, 32f)
    player.skip(true, 236f, 172f, 56f, 50f, 26f, 24f)
    val chip = set.bool("showPlayerChip") && track.player.isNotEmpty()
    val top = if (chip) 22f else 42f
    art(track, "Circle", 312f, top, 156f, player.look.tonal, player.look.onTonal)
    if (chip) minOf(156f, player.pillWidth(track.player)).let { player.pill(track.player, 390 - it / 2, 190f, 156f) }
}

// NeuralFadeMediaWidget
val NeuralFadePlayer = media("media_neural_fade", "Neural fade", 492f, own = listOf(albumColors(), NeuralKit.PLAIN), bleed = 12f, without = setOf("shadow")) { track ->
    val player = Player(this, track)
    player.card()
    if (track.art == null) icon(Sym.album, 136f, player.look.accent.fade(0.3f), 392f, cy, 1)
    else masked(rounded(0f, 0f, width, height, Rounding.VERY_LARGE)) {
        veiled(204f, 0f, 492f, 0f, *smooth(0.12f, 0.74f)) {
            clipped(Path().apply { addRect(204f, 0f, 492f, 240f, Path.Direction.CW) }) {
                image(track.art, 204f, 0f, 288f, 240f)
                // Makes way in the corner, where the card glows.
                keep(492f, 240f, 212f, 180f, 0f to 0.28f, 0.35f to 0.56f, 0.6f to 0.84f, 1f to 1f)
            }
        }
    }
    player.words(26f, 18f, 272f, 126f, title(48f, 930, 108), 24f, Type(19f, 590, 98, 100), 9, color = player.text)
    player.play(26f, 154f, 116f, 62f, 38f)
    player.skip(false, 150f, 158f, 54f, 54f, 28f, 27f)
    player.skip(true, 212f, 158f, 54f, 54f, 28f, 27f)
}

// NeuralTallMediaWidget
val NeuralTallPlayer = media("media_neural_tall", "Neural tall", 240f, 492f, own = listOf(albumColors(), NeuralKit.PLAIN, CHIP, TIMES), bleed = 12f, without = setOf("shadow")) { track ->
    val player = Player(this, track)
    player.card()
    if (track.art == null) icon(Sym.album, 112f, player.look.accent.fade(0.3f), cx, 122f, 1)
    else masked(rounded(0f, 0f, width, height, Rounding.VERY_LARGE)) {
        veiled(0f, 0f, 0f, 256f, *smooth(0.42f, 0.96f, true)) { image(track.art, 0f, 0f, 240f, 256f) }
    }
    if (set.bool("showPlayerChip") && track.player.isNotEmpty()) player.pill(track.player, 16f, 16f, 208f, if (track.art == null) 1f else 0.86f)
    player.words(18f, 234f, 204f, 92f, title(34f, 900, 110), 19f, plain(16f), 2, 0.96f)
    seek(track, 18f, 346f, 204f, player.look.accent, player.text.alpha(0.19f))
    if (set.bool("showTimes") && track.length > 0) {
        elapsed(track, mono(12f), player.text, 18f, 362f, alpha = 0.86f)
        text(track.lengthText, mono(12f), player.text, 222f, 362f, 1f, alpha = 0.86f)
    }
    player.skip(false, 18f, 416f, 48f, 54f, 24f, 24f)
    player.play(74f, 416f, 92f, 54f, 30f)
    player.skip(true, 174f, 416f, 48f, 54f, 24f, 24f)
}

// NeuralSquareMediaWidget
val NeuralSquarePlayer = media("media_neural_square", "Neural square", own = listOf(albumColors(), NeuralKit.PLAIN, CHIP, TIMES), bleed = 12f, without = setOf("shadow")) { track ->
    val player = Player(this, track)
    val look = player.look
    player.card()
    masked(rounded(16f, 16f, 96f, 96f, 20f)) {
        rect(16f, 16f, 96f, 96f, 0f, look.tonal)
        if (track.art == null) icon(Sym.album, 44f, look.onTonal.fade(0.72f), 64f, 64f, 1) else image(track.art, 16f, 16f, 96f, 96f)
    }
    val label = if (set.bool("showPlayerChip")) track.player else ""
    if (set.bool("showTimes") && track.length > 0) {
        val wide = minOf(102f, player.pillWidth(track.positionText))
        count(track, 224 - wide, 14f, wide, 40f) { player.pill(clock(it), 224 - wide, 16f, wide) }
    } else if (label.isNotEmpty()) player.pill(label, 224 - minOf(102f, player.pillWidth(label)), 16f, 102f)
    player.skip(false, 122f, 64f, 47f, 48f, 22f, 16f)
    player.skip(true, 177f, 64f, 47f, 48f, 22f, 16f)
    val style = fit(track.title, title(19f, 900, 106), 208f, 100f, 18f)
    text(elide(track.title, style, 208f), style, player.text, 16f, 120f)
    text(elide(track.artist, plain(15f), 208f), plain(15f), player.text, 16f, 122 + style.height, alpha = 0.78f)
    seek(track, 16f, 200f, 112f, look.accent, player.text.alpha(0.19f))
    player.play(138f, 176f, 86f, 48f, 28f, 24f)
}
