package dev.md3.widgets.utility

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Launch
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.plain

/* Ports of the shell's search and shortcut widgets (ii-p3drovfx, GPL-3.0). The original's name is given above each one. */

/** A bar as wide as its setting says. */
private fun bar(id: String, name: String, width: Float, height: Float, own: List<Setting>, flow: Flow = Flow.SPREAD, draw: Pen.() -> Unit) = WidgetSpec(
    id, name, width = width, height = height,
    own = own + choice("aspectRatio", "Length", "0.5x2", "0.5x2" to "Short", "2x1" to "Medium", "3x1" to "Long", "4x1" to "Full"),
    pace = Pace.DAY, opens = Opens.SEARCH,
    extent = { Extent(mapOf("2x1" to 480f, "3x1" to 720f, "4x1" to 960f)[set.choice("aspectRatio")] ?: 340f, 60f) }, flow = flow, draw = draw,
)

internal fun Pen.pick(key: String) = Launch.of(set.choice(key))

private fun Pen.symbol(launch: Launch, size: Float, color: Int, x: Float, y: Float) =
    if (launch.thinks) logo(Logos.spark, size, color, x, y) else icon(launch.symbol, size, color, x, y, 1)

// AndroidSearchBarWidget
val AndroidSearchBar = bar(
    "android_search_bar", "Search bar", 340f, 60f,
    own = listOf(Launch.setting("action1", "First button", Launch.SONG), Launch.setting("action2", "Second button", Launch.ASSISTANT), Launch.setting("action3", "Round button", Launch.LENS)),
    flow = Flow.OWN,
) {
    // The bar and its button are as high as the tile; the button is at most so wide.
    val high = height - 8
    val key = minOf(high, 96f)
    val big = (height / 60).coerceAtMost(1.5f)
    card(minOf(height / 2, 48f))
    val end = width - 4 - key - 6
    rect(4f, 4f, end - 4, high, minOf(high / 2, 44f), colors.inner)
    logo(Logos.google, 24f * big, colors.onPillBg, 4 + 26 * big, height / 2)
    listOf("action1" to end - 74 * big, "action2" to end - 26 * big).forEach { (key, x) ->
        symbol(pick(key), 28f * big, colors.onPillBg, x, height / 2)
        launch(pick(key), x - 23 * big, 4f, 46f * big, high)
    }
    rect(width - 4 - key, 4f, key, high, key / 2, colors.inner)
    symbol(pick("action3"), 28f * big, colors.onPillBg, width - 4 - key / 2, height / 2)
    launch(pick("action3"), width - 4 - key, 4f, key, high)
}

// SearchPillWidget
val SearchPill = bar(
    "search_pill", "Search pill", 340f, 60f,
    own = listOf(Launch.setting("action1", "First button", Launch.ASSISTANT), Launch.setting("action2", "Second button", Launch.SONG), Launch.setting("action3", "Third button", Launch.SEARCH)),
) {
    card(30f)
    logo(Logos.spark, 29.8f, colors.text, 28f, 30f)
    val left = width - 168
    rect(left, 4f, 164f, 52f, 26f, colors.pillBg)
    listOf("action1", "action2", "action3").forEachIndexed { i, key ->
        val x = left + 164 / 3f * (i + 0.5f)
        symbol(pick(key), 25.5f, colors.onPillBg, x, 30f)
        launch(pick(key), x - 26, 4f, 52f, 52f)
    }
}

// PixelSearchBarWidget
val PixelSearchBar = tool(
    "search_pixel", "Pixel search", 492f, 76f,
    own = listOf(
        choice("logo", "Logo", "google", "google" to "Google", "search" to "Magnifier"),
        Launch.setting("action1", "First button", Launch.LENS), Launch.setting("action2", "Second button", Launch.SONG), Launch.setting("action3", "Round button", Launch.ASSISTANT),
        Setting.Input("hint", "Text in the bar", "This widget"),
    ),
    opens = Opens.SEARCH,
    flow = Flow.OWN,
) {
    val fill = tint(colors.card)
    // In a high tile the button gets a row of its own.
    val stacked = height > 240
    val high = if (stacked) (height - 8) / 2 else height
    val key = if (stacked) width else minOf(high, 112f)
    val bar = if (stacked) width else width - key - 8
    val left = width - key
    val top = height - high
    val big = (high / 76).coerceAtMost(1.25f)
    val middle = high / 2
    shadowed(shadows) {
        rect(0f, 0f, bar, high, minOf(high / 2, 64f), fill)
        rect(left, top, key, high, minOf(key / 2, high / 2, 65f), colors.accent)
    }
    if (set.choice("logo") == "google") logo(Logos.google, 30f * big, colors.accent, 38f * big, middle) else icon(Sym.search, 30f * big, colors.accent, 38f * big, middle)
    val style = Type(19f * big, 500, 100, 100)
    val first = bar - 94 * big
    text(elide(set.text("hint").ifEmpty { "Search" }, style, first - 26 * big - 66 * big), style, colors.subtext, 66f * big, middle, 0f, 0.5f)
    listOf("action1" to first, "action2" to bar - 38 * big).forEach { (key, x) ->
        symbol(pick(key), 26f * big, colors.text, x, middle)
        launch(pick(key), x - 27 * big, 0f, 54f * big, high)
    }
    symbol(pick("action3"), 30f * big, colors.onAccent, left + key / 2, top + middle)
    launch(pick("action3"), left, top, key, high)
}

// SearchShortcutsWidget
val SearchShortcuts = tool(
    "search_shortcuts", "Search with shortcuts", 492f, 124f,
    own = listOf(
        Launch.setting("barAction", "Button in the bar", Launch.ASSISTANT), Launch.setting("shortcut1", "First shortcut", Launch.TRANSLATOR),
        Launch.setting("shortcut2", "Second shortcut", Launch.NOTES), Launch.setting("shortcut3", "Third shortcut", Launch.FILES),
        Launch.setting("shortcut4", "Fourth shortcut", Launch.LENS), Setting.Input("hint", "Text in the bar", "This widget"),
    ),
    opens = Opens.SEARCH,
) {
    card(Rounding.VERY_LARGE)
    rect(10f, 10f, 472f, 56f, 28f, colors.pillBg)
    icon(Sym.search, 26f, colors.text, 41f, 38f)
    val main = pick("barAction")
    val label = Type(15f, 650, 95, 100)
    val wide = measure(main.label, label) + 60
    val style = Type(17f, 500, 100, 100)
    text(elide(set.text("hint").ifEmpty { "Search apps and the web" }, style, 472 - wide - 6 - 8 - 56), style, colors.subtext, 66f, 38f, 0f, 0.5f)
    button(476 - wide, 16f, wide, 44f, main.symbol, main.label, colors.accent, colors.onAccent, main.action, symbolSize = 20f, style = label)
    val each = (472 - 9) / 4f
    repeat(4) { i ->
        val one = pick("shortcut${i + 1}")
        button(
            10 + i * (each + 3), 74f, each, 40f, one.symbol, one.label, if (i % 2 == 0) colors.pillBg else mix(colors.accent, colors.pillBg, 0.14f), colors.text, one.action,
            symbolSize = 18f, style = Type(12f, 620, 92, 100), left = if (i == 0) 20f else JOINED, right = if (i == 3) 20f else JOINED,
        )
    }
}

// QuickActionsWidget
val QuickActions = tool(
    "quick_actions", "Quick actions",
    own = listOf(Launch.mind("mind"), Launch.setting("bottomButton1", "Left button", Launch.TRANSLATOR), Launch.setting("bottomButton2", "Right button", Launch.PHONE)),
    opens = Opens.ASSISTANT,
) {
    shadowed(shadows) { corners(0f, 0f, 240f, 240f, 48f, 48f, Rounding.WINDOW, Rounding.WINDOW, tint(colors.card)) }
    rect(16f, 16f, 208f, 64f, 32f, colors.accent)
    val style = Type(17f, 500, 100, 100)
    val mind = pick("mind")
    val name = if (mind == Launch.ASSISTANT) "Assistant" else mind.label
    val left = 120 - (22 + 10 + measure(name, style)) / 2
    logo(Logos.spark, 22f, colors.onAccent, left + 11, 48f)
    text(name, style, colors.onAccent, left + 32, 48f, 0f, 0.5f)
    launch(mind, 16f, 16f, 208f, 64f)
    listOf("bottomButton1" to 16f, "bottomButton2" to 126f).forEach { (key, x) ->
        val one = pick(key)
        rect(x, 96f, 98f, 128f, Rounding.NORMAL, colors.inner)
        icon(one.symbol, 22f, colors.text, x + 49, 148f, 1)
        center(one.label, fit(one.label, plain(15f), 90f, 100f, 10f), colors.subtext, x + 49, 174f)
        launch(one, x, 96f, 98f, 128f)
    }
}

// AiChatWidget
val AiChat = tool("ai_chat", "Assistant", own = listOf(Launch.mind("mind")), opens = Opens.ASSISTANT) {
    val mind = pick("mind")
    zone(0f, 0f, width, height, mind.action, mind.label)
    card(Rounding.WINDOW)
    logo(Logos.spark, 56f, colors.accent, 120f, 48f)
    val style = plain(17f, bold = true)
    center("How can I help you", style, colors.text, 120f, 130 - style.height * 0.55f)
    center("with today?", style, colors.text, 120f, 130 + style.height * 0.55f)
    button(16f, 180f, 208f, 44f, Sym.edit, if (mind == Launch.ASSISTANT) "Ask something" else "Ask ${mind.label}", colors.inner, colors.subtext, mind.action, symbolSize = 18f, style = plain(16f), left = Rounding.NORMAL)
}
