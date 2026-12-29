package dev.md3.widgets.media

import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.TURNS
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.bars
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.dial
import dev.md3.widgets.engine.disc
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.lines
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.soften
import dev.md3.widgets.engine.snug
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.turning
import kotlin.math.abs

/* Ports of the shell's expressive music players (ii-p3drovfx, GPL-3.0). */

// PosterMediaWidget
val PosterPlayer = media(
    "media_poster", "Poster", 240f, 492f,
    own = listOf(
        choice(
            "artShape", "Shape", "Puffy", "Puffy" to "Puffy", "Cookie12Sided" to "12-sided cookie", "Cookie9Sided" to "9-sided cookie", "Cookie4Sided" to "4-sided cookie",
            "Clover8Leaf" to "8-leaf clover", "SoftBurst" to "Soft burst", "Arch" to "Arch", "Circle" to "Circle", "Square" to "Square",
        ),
        albumColors(), TURNS, toggle("accentTitle", "Coloured title"), toggle("showPlayLabel", "Text on the play button"),
    ),
) { track ->
    val look = Look(this, track)
    card(color = tint(look.card))
    val shape = set.choice("artShape")
    val cover = 212 * within(120f, 120f, 106f)
    turning(track, shape, 120 - cover / 2, 120 - cover / 2, cover) { art(track, shape, 120 - cover / 2, 120 - cover / 2, cover, look.inner, look.text) }
    val transport = 478f - 124
    val title = fitted(track.title, Type(64f, 820, 52, 0, 144, -10), 212f, 84f, 22f, 0.9f)
    val high = title.first.height * 0.9f * title.second.size
    val small = mono(13f)
    val top = maxOf(234f, 226 + (transport - 226 - high - 4 - small.height) / 2)
    lines(title, if (set.bool("accentTitle")) look.accent else look.text, 14f, top, 0.9f)
    text(elide(track.artist, small, 212f), small, look.subtext, 14f, top + high + 4)

    playKey(track, look, 14f, transport, 146f, 58f, label = if (set.bool("showPlayLabel")) track.verb.uppercase() else "")
    previousKey(track, look, 168f, transport, 58f, 58f)
    nextKey(track, look, 14f, 420f, 58f, 58f)
    val times = mono(12f)
    seek(track, 82f, 440f, 144f, look.accent, look.track)
    elapsed(track, times, look.text, 82f, 454f)
    text(track.lengthText, times, look.subtext, 226f, 454f, 1f)
}

// DeckMediaWidget
val DeckPlayer = media("media_deck", "Deck", 492f, own = listOf(albumColors(), CHIP, TIMES)) { track ->
    val look = Look(this, track)
    card(color = tint(look.card))
    masked(rounded(14f, 14f, 212f, 212f, Rounding.SMALL)) {
        rect(14f, 14f, 212f, 212f, 0f, look.inner)
        if (track.art == null) icon(Sym.album, 76f, look.text, 120f, 120f, 1) else image(track.art, 14f, 14f, 212f, 212f)
    }
    if (set.bool("showPlayerChip") && track.player.isNotEmpty()) {
        val name = elide(track.player, plain(12f), 146f)
        rect(24f, 186f, 41 + measure(name, plain(12f)), 30f, 15f, look.chip)
        icon(Sym.graphic_eq, 16f, look.onChip, 42f, 201f)
        text(name, plain(12f), look.onChip, 55f, 201f, 0f, 0.5f)
    }
    val caption = mono(11f, 1.5f)
    text(if (track.playing) "NOW PLAYING" else if (track.known) "PAUSED" else "IDLE", caption, look.subtext, 242f, 14f)
    val top = 18 + caption.height
    val used = lines(fitted(track.title, Type(32f, 680, 88, 100), 236f, 66f, 18f, 0.95f), look.text, 242f, top, 0.95f)
    text(elide(track.artist, plain(15f), 236f), plain(15f), look.subtext, 242f, top + used + 2)
    var left = 242f
    var right = 478f
    if (set.bool("showTimes")) {
        left += elapsed(track, mono(12f), look.text, 242f, 148f, 0f, 0.5f) + 8
        right -= text(track.lengthText, mono(12f), look.subtext, 478f, 148f, 1f, 0.5f) + 8
    }
    seek(track, left, 148f, right - left, look.accent, look.track)
    previousKey(track, look, 242f, 170f, 56f, 56f)
    playKey(track, look, 306f, 170f, 108f, 56f, 30f)
    nextKey(track, look, 422f, 170f, 56f, 56f)
}

// HaloMediaWidget
val HaloPlayer = media("media_halo", "Halo", own = listOf(albumColors(), toggle("morphArt", "Shape while playing"), toggle("wavyRing", "Wavy ring"), TURNS)) { track ->
    val look = Look(this, track)
    card(color = tint(look.card))
    dial(track, 10f, 10f, 164f, 164f) { progressRing(92f, 92f, snug(156f), it, 8f, 12, set.bool("wavyRing") && track.playing, look.accent, look.track) }
    val cover = snug(116f)
    val left = 92 - cover / 2
    disc(track, left, left, cover) { art(track, if (set.bool("morphArt") && track.playing) "Cookie12Sided" else "Circle", left, left, cover, look.inner, look.text) }
    playKey(track, look, 180f, 14f, 46f, 96f, 28f)
    nextKey(track, look, 180f, 120f, 46f, 50f, 22f)
    val title = Type(19f, 740, 75, 100)
    text(elide(track.title, title, 208f), title, look.text, 16f, 180f)
    text(elide(track.artist, plain(13f), 208f), plain(13f), look.subtext, 16f, 180 + title.height)
}

// CoverMediaWidget
val CoverPlayer = media(
    "media_cover", "Cover", 240f, 492f, own = listOf(albumColors(), range("blurStrength", "Blur", 70, 0, 100, 10, "%"), toggle("artistChip", "Artist on a pill")),
) { track ->
    val look = Look(this, track)
    if (shadows) card(color = look.inner)
    masked(rounded(0f, 0f, width, height, Rounding.LARGE)) {
        rect(0f, 0f, width, height, 0f, tint(look.inner))
        if (track.art == null) icon(Sym.music_note, 120f, look.text.fade(0.4f), cx, cy - 20, 1)
        else {
            image(track.art, -40f, -40f, width + 80, height + 80)
            val blur = set.int("blurStrength") / 100f
            if (blur > 0) veiled(0f, 0f, 0f, height, 0.6f to 0f, 0.8f to 1f) { image(soften(track.art, blur), -40f, -40f, width + 80, height + 80) }
        }
        val veil = look.card
        gradient(0f, 0f, width, height / 2, 0f, 0f, 0f, height / 2, 0f to veil.alpha(0.88f), 0.55f to veil.alpha(0.4f), 1f to veil.alpha(0f))
        gradient(0f, height * 0.6f, width, height * 0.4f, 0f, height * 0.6f, 0f, height, 0f to veil.alpha(0f), 1f to veil.alpha(0.55f))
    }
    val used = lines(fitted(track.title, Type(46f, 880, 118, 100, 144), 208f, 150f, 20f, 0.88f), look.text, 16f, 18f, 0.88f)
    val chip = set.bool("artistChip")
    val style = Type(15f, 600, 100, 100)
    val name = elide(track.artist, style, 184f)
    if (chip) rect(16f, 28 + used, measure(name, style) + 24, 30f, 15f, look.chip)
    text(name, style, if (chip) look.onChip else look.text, if (chip) 28f else 16f, 43 + used, 0f, 0.5f)
    bars(track, 16f, 380f, 30f, 24f, look.text)
    button(16f, 416f, 62f, 60f, Sym.skip_previous, "", look.tonal, look.onTonal, PREVIOUS, "Previous", 26f, on = track.previous, left = 30f, right = JOINED)
    playKey(track, look, 81f, 416f, 78f, 60f, 32f)
    button(162f, 416f, 62f, 60f, Sym.skip_next, "", look.tonal, look.onTonal, NEXT, "Next", 26f, on = track.next, left = JOINED, right = 30f)
}

// LyricsMediaWidget
val LyricsPlayer = media(
    "media_lyrics", "Lyrics", 492f, without = setOf("tint", "tintOpacity", "shadow"), needs = setOf(Need.LYRICS),
    own = listOf(
        toggle("lyrics", "Look up lyrics at lrclib.net", false),
        choice("colorVariant", "Text colour", "onSurface", "onSurface" to "Text", "surface" to "Surface", "primary" to "Accent"),
    ),
) { track ->
    val color = when (set.choice("colorVariant")) {
        "surface" -> colors.card
        "primary" -> colors.accent
        else -> colors.text
    }
    val lyrics = at.status[Need.LYRICS]
    if (lyrics == null || lyrics.lines.isEmpty()) {
        icon(Sym.lyrics, 28f, color.fade(0.52f), cx, cy - 20)
        val text = if (lyrics == null) "Turn on lyrics in this widget's settings" else if (track.known) "No lyrics found" else "Nothing playing"
        paragraph(text, Type(18f, 650, 100, 100), color.fade(0.84f), cx, cy + 4, 360f, 2, ax = 0.5f)
        return@media
    }
    val row = 62f
    sung(track, lyrics, 0f, 0f, width, height, row) { now -> veiled(0f, 0f, 0f, height, 0f to 0f, 0.22f to 1f, 0.78f to 1f, 1f to 0f) {
        for (step in -2..2) {
            val index = now + step
            val line = lyrics.lines.getOrNull(index) ?: continue
            val current = index == now
            val fitted = fitted(line, Type(23f, 700, 100, 100), 440f, row, 16f, 0.95f, 2)
            val step2 = fitted.first.height * 0.95f
            // Evenly spaced and all of one size: when the lines move on, the old picture lies exactly on the new one.
            val y = cy + step * row - step2 * fitted.second.size / 2
            val tone = color.fade((if (current) 1f else 0.52f) * maxOf(0.24f, 1 - abs(step) * 0.34f))
            fitted.second.forEachIndexed { i, words -> text(words, fitted.first, tone, cx, y + i * step2, 0.5f) }
        }
    } }
}
