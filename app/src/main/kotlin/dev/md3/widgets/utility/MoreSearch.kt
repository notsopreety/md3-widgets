package dev.md3.widgets.utility

import dev.md3.widgets.engine.*

/* More ways to search. Not from the shell; every button can be given another job. */

private fun one(default: Launch, label: String = "First button") = Launch.setting("action1", label, default)
private fun two(default: Launch, label: String = "Second button") = Launch.setting("action2", label, default)
private fun three(default: Launch, label: String = "Third button") = Launch.setting("action3", label, default)

private fun search(id: String, name: String, width: Float, height: Float, own: List<Setting>, draw: Pen.() -> Unit) =
    WidgetSpec(id, name, width = width, height = height, own = own, pace = Pace.DAY, opens = Opens.SEARCH, draw = draw)

private fun Pen.job(key: String) = Launch.of(set.choice(key))

private fun Pen.sign(launch: Launch, size: Float, color: Int, x: Float, y: Float) =
    if (launch == Launch.ASSISTANT) logo(Logos.spark, size, color, x, y) else icon(launch.symbol, size, color, x, y, 1)

/** The button [key] on a shape of [size] around a point. */
private fun Pen.key(key: String, plate: String, x: Float, y: Float, wide: Float, fill: Int, content: Int) {
    val size = snug(wide)
    shape(plate, x - size / 2, y - size / 2, size, fill)
    sign(job(key), size * 0.44f, content, x, y)
    launch(job(key), x - wide / 2, y - wide / 2, wide, wide)
}

private fun Pen.tertiary() = colors.m3.tertiaryContainer.argb
private fun Pen.onTertiary() = colors.m3.onTertiaryContainer.argb

/** A magnifier on a ribbon. */
val SearchRibbon = search("search_ribbon", "Search ribbon", 240f, 240f, emptyList()) {
    card(Rounding.VERY_LARGE)
    corners(26f, 0f, 84f, 132f, 0f, 0f, 42f, 42f, colors.pillFill)
    circle(68f, 90f, snug(32f), colors.accent)
    icon(Sym.search, 38f, colors.onAccent, 68f, 90f)
    text("Search", Type(38f, 720, 95, 100), colors.text, 24f, 196f, 0f, 1f)
    text("Looking for something?", fit("Looking for something?", Type(18f, 500, 95, 100), 200f, 1000f, 11f), colors.subtext, 25f, 220f, 0f, 1f)
}

/** The word as six tiles; two of them are buttons. */
val SearchTiles = search("search_tiles", "Search tiles", 240f, 240f, listOf(one(Launch.ASSISTANT, "Instead of the A"), two(Launch.LENS, "Instead of the C"))) {
    val style = Type(62f, 850, 95, 100)
    listOf("S", "E", "action1", "R", "action2", "H").forEachIndexed { i, sign ->
        val x = 81f * (i % 3)
        val y = 122f * (i / 3)
        val (fill, content) = when (i) {
            0, 5 -> colors.accent to colors.onAccent
            1, 3 -> tint(colors.card) to colors.text
            else -> tertiary() to onTertiary()
        }
        rect(x, y, 78f, 118f, if (sign.length > 1) 39f else 24f, fill)
        if (sign.length > 1) {
            sign(job(sign), 42f, content, x + 39, y + 59)
            launch(job(sign), x, y, 78f, 118f)
        } else center(sign, style, content, x + 39, y + 59)
    }
}

/** Two cookies over a pill. */
val SearchTrio = search("search_trio", "Search trio", 240f, 240f, listOf(one(Launch.ASSISTANT), two(Launch.VOICE))) {
    key("action1", "Cookie9Sided", 58f, 58f, 116f, tertiary(), onTertiary())
    key("action2", "Cookie9Sided", 182f, 58f, 116f, colors.accent, colors.onAccent)
    rect(0f, 126f, 240f, 114f, 57f, tint(colors.card))
    icon(Sym.search, 38f, colors.accent, 58f, 183f)
    text("Search", Type(32f, 700, 100, 100), colors.text, 88f, 183f, 0f, 0.5f)
}

/** A pill with two halves over two cookies. */
val SearchFour = search("search_four", "Search four", 240f, 240f, listOf(one(Launch.ASSISTANT), two(Launch.SONG), three(Launch.LENS))) {
    rect(0f, 0f, 240f, 114f, 57f, tint(colors.card))
    logo(Logos.google, 46f, colors.text, 62f, 57f)
    key("action1", "Circle", 182f, 57f, 114f, colors.accent, colors.onAccent)
    key("action2", "Cookie12Sided", 58f, 182f, 116f, colors.pillFill, colors.onPillFill)
    key("action3", "Cookie12Sided", 182f, 182f, 116f, tertiary(), onTertiary())
}

/** A search field over four keys. */
val SearchPanel = search(
    "search_panel", "Search panel", 240f, 240f,
    listOf(one(Launch.LENS), two(Launch.ASSISTANT), three(Launch.TRANSLATOR), Launch.setting("action4", "Fourth button", Launch.CAMERA)),
) {
    rect(0f, 0f, 240f, 76f, 38f, tint(colors.card))
    rect(8f, 8f, 224f, 60f, 30f, colors.pillBg)
    icon(Sym.search, 28f, colors.accent, 38f, 38f)
    text("Search", Type(21f, 600, 100, 100), colors.text, 60f, 38f, 0f, 0.5f)
    icon(Sym.mic, 28f, colors.accent, 204f, 38f, 1)
    launch(Launch.VOICE, 176f, 0f, 64f, 76f)
    rect(0f, 84f, 240f, 156f, Rounding.VERY_LARGE, tint(colors.card))
    repeat(4) { i ->
        val x = 10 + 112f * (i % 2)
        val y = 94 + 70f * (i / 2)
        fun corner(at: Int) = if (i == at) 22f else JOINED
        corners(x, y, 108f, 66f, corner(0), corner(1), corner(3), corner(2), if (i == 0) colors.accent else colors.pillFill)
        sign(job("action${i + 1}"), 32f, if (i == 0) colors.onAccent else colors.onPillFill, x + 54, y + 33)
        launch(job("action${i + 1}"), x, y, 108f, 66f)
    }
}

/** A round start and one button at the end. */
val SearchRound = search("search_round", "Search bar, round start", 492f, 120f, listOf(one(Launch.ASSISTANT, "Button"))) {
    card(60f)
    circle(60f, 60f, snug(60f), tertiary())
    logo(Logos.google, 48f, onTertiary(), 60f, 60f)
    text("Search", Type(28f, 550, 100, 100), colors.subtext, 142f, 60f, 0f, 0.5f)
    sign(job("action1"), 46f, colors.accent, 434f, 60f)
    launch(job("action1"), 376f, 0f, 116f, 120f)
}

/** A field and three round buttons. */
val SearchDots = search("search_dots", "Search bar, three buttons", 492f, 120f, listOf(one(Launch.ASSISTANT), two(Launch.VOICE), three(Launch.LENS))) {
    card(60f)
    rect(16f, 22f, 206f, 76f, 38f, colors.pillBg)
    icon(Sym.search, 32f, colors.accent, 52f, 60f)
    text("Search", Type(24f, 600, 100, 100), colors.text, 78f, 60f, 0f, 0.5f)
    key("action1", "Circle", 272f, 60f, 74f, colors.accent, colors.onAccent)
    key("action2", "Circle", 354f, 60f, 74f, colors.pillFill, colors.onPillFill)
    key("action3", "Circle", 436f, 60f, 74f, tertiary(), onTertiary())
}

/** Three buttons in a tray. */
val SearchTray = search("search_tray", "Search bar with a tray", 492f, 120f, listOf(one(Launch.VOICE), two(Launch.ASSISTANT), three(Launch.LENS))) {
    card(60f)
    logo(Logos.google, 48f, colors.accent, 62f, 60f)
    rect(238f, 16f, 238f, 88f, 44f, colors.accent)
    listOf("action1", "action2", "action3").forEachIndexed { i, key ->
        val x = 284f + 73 * i
        sign(job(key), 38f, colors.onAccent, x, 60f)
        launch(job(key), x - 36, 16f, 72f, 88f)
    }
}

/** A cookie in the middle of two pills. */
val SearchCentre = search("search_centre", "Search bar, cookie", 492f, 120f, listOf(one(Launch.ASSISTANT, "Left"), two(Launch.LENS, "Right"))) {
    card(60f)
    rect(96f, 24f, 300f, 72f, 36f, colors.pillFill)
    sign(job("action1"), 34f, colors.onPillFill, 146f, 60f)
    launch(job("action1"), 96f, 0f, 92f, 120f)
    sign(job("action2"), 34f, colors.onPillFill, 346f, 60f)
    launch(job("action2"), 304f, 0f, 92f, 120f)
    snug(114f).let { shape("Cookie9Sided", 246 - it / 2, 60 - it / 2, it, tertiary()) }
    logo(Logos.google, 48f, onTertiary(), 246f, 60f)
}

/** A clover in the middle, a button at each end. */
val SearchSides = search("search_sides", "Search bar, wide", 492f, 120f, listOf(one(Launch.ASSISTANT, "Left"), two(Launch.LENS, "Right"))) {
    card(60f)
    sign(job("action1"), 46f, colors.text, 60f, 60f)
    launch(job("action1"), 0f, 0f, 120f, 120f)
    snug(104f).let { shape("Clover8Leaf", 246 - it / 2, 60 - it / 2, it, colors.accent) }
    icon(Sym.search, 48f, colors.onAccent, 246f, 60f)
    sign(job("action2"), 46f, colors.text, 432f, 60f)
    launch(job("action2"), 372f, 0f, 120f, 120f)
}
