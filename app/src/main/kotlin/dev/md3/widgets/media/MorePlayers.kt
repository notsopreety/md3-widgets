package dev.md3.widgets.media

import dev.md3.widgets.engine.*

/* Players that are a handful of keys. Not from the shell. */

/** A round key on a shape; grey when the player cannot do it. */
private fun Pen.disc(track: Track, plate: String, x: Float, y: Float, wide: Float, symbol: Char, fill: Int, content: Int, action: Action, label: String, on: Boolean) {
    val size = snug(wide)
    val sign = { icon(symbol, size * 0.42f, content, x, y, 1, if (on) 1f else 0.4f); Unit }
    turning(track, plate, x - size / 2, y - size / 2, size, sign) { shape(plate, x - size / 2, y - size / 2, size, fill) }
    if (on) zone(x - wide / 2, y - wide / 2, wide, wide, action, label)
}

private fun Pen.skips(track: Track, look: Look, y: Float, size: Float, plate: String) {
    disc(track, plate, 58f, y, size, Sym.skip_previous, look.tonal, look.onTonal, PREVIOUS, "Previous", track.previous)
    disc(track, plate, 182f, y, size, Sym.skip_next, look.tonal, look.onTonal, NEXT, "Next", track.next)
}

/** The cover as a pill, wide enough for any tile. */
private fun Pen.stage(track: Track, look: Look, x: Float, y: Float, w: Float, h: Float, radius: Float, veil: Float) = masked(rounded(x, y, w, h, radius)) {
    rect(x, y, w, h, 0f, look.inner)
    if (track.art != null) {
        image(track.art, x, y, w, h)
        rect(x, y, w, h, 0f, look.card.alpha(veil))
    }
}

/** The cover is the play key. */
val PillKeysPlayer = media("media_pill_keys", "Cover over two keys", own = listOf(albumColors(), TURNS)) { track ->
    val look = Look(this, track)
    stage(track, look, 0f, 0f, 240f, 114f, 57f, 0.12f)
    disc(track, "Circle", 120f, 57f, 74f, track.symbol, look.accent, look.onAccent, TOGGLE, track.verb, track.known)
    skips(track, look, 182f, 116f, "Cookie9Sided")
}

/** Cover, play, back and on. */
val FourPlayer = media("media_four", "Four keys", own = listOf(albumColors(), TURNS)) { track ->
    val look = Look(this, track)
    snug(114f).let { still(58f, 58f) { art(track, "Circle", 58 - it / 2, 58 - it / 2, it, look.inner, look.text) } }
    disc(track, if (track.playing) "Cookie12Sided" else "Circle", 182f, 58f, 116f, track.symbol, look.accent, look.onAccent, TOGGLE, track.verb, track.known)
    skips(track, look, 182f, 116f, "Clover4Leaf")
}

/** The title on the cover, keys and progress below. */
val StagePlayer = media("media_stage", "Stage", own = listOf(albumColors(), TURNS, TIMES)) { track ->
    val look = Look(this, track)
    card(Rounding.VERY_LARGE, tint(look.card))
    stage(track, look, 12f, 12f, 216f, 86f, 43f, 0.62f)
    val title = fit(track.title, Type(23f, 750, 100, 100), 176f, 1000f, 14f)
    val artist = Type(15f, 500, 100, 100)
    center(elide(track.title, title, 180f), title, look.text, 120f, 45f)
    center(elide(track.artist, artist, 170f), artist, look.text, 120f, 71f, 0.85f)
    disc(track, "Circle", 54f, 138f, 56f, Sym.skip_previous, look.tonal, look.onTonal, PREVIOUS, "Previous", track.previous)
    disc(track, "Cookie9Sided", 120f, 138f, 68f, track.symbol, look.accent, look.onAccent, TOGGLE, track.verb, track.known)
    disc(track, "Circle", 186f, 138f, 56f, Sym.skip_next, look.tonal, look.onTonal, NEXT, "Next", track.next)
    val times = set.bool("showTimes")
    seek(track, 20f, if (times) 192f else 202f, 200f, look.accent, look.track)
    if (times) {
        val style = Type(15f, 550, 100, 100)
        elapsed(track, style, look.text, 20f, 218f, 0f, 0.5f)
        text(track.lengthText, style, look.subtext, 220f, 218f, 1f, 0.5f)
    }
}

/** One row: cover, title and keys. */
val BarPlayer = media("media_bar", "Bar", 492f, 120f, own = listOf(albumColors(), TURNS)) { track ->
    val look = Look(this, track)
    val cover = snug(92f)
    card(60f, tint(look.card))
    still(60f, 60f) { cover.let { art(track, "Circle", 60 - it / 2, 60 - it / 2, it, look.inner, look.text) } }
    val title = fit(track.title, Type(25f, 700, 100, 100), 168f, 1000f, 17f)
    val artist = Type(17f, 500, 100, 100)
    val top = 60 - (title.height + artist.height) / 2
    text(elide(track.title, title, 172f), title, look.text, 122f, top)
    text(elide(track.artist, artist, 172f), artist, look.subtext, 122f, top + title.height)
    rect(306f, 26f, 170f, 68f, 34f, look.tonal)
    icon(Sym.skip_previous, 32f, look.onTonal, 332f, 60f, 1, if (track.previous) 1f else 0.4f)
    icon(Sym.skip_next, 32f, look.onTonal, 450f, 60f, 1, if (track.next) 1f else 0.4f)
    if (track.previous) zone(300f, 0f, 52f, 120f, PREVIOUS, "Previous")
    if (track.next) zone(430f, 0f, 62f, 120f, NEXT, "Next")
    disc(track, "Cookie9Sided", 391f, 60f, 88f, track.symbol, look.accent, look.onAccent, TOGGLE, track.verb, track.known)
}
