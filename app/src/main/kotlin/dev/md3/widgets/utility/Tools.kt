package dev.md3.widgets.utility

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Item
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Languages
import dev.md3.widgets.engine.Light
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.Units
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.fitted
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.lines
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.rounded
import dev.md3.widgets.engine.toggle
import kotlin.math.abs
import kotlin.math.roundToInt

/* Ports of the shell's converter, shelf, favourites, translator and home widgets (ii-p3drovfx, GPL-3.0). */

// ConverterWidget
val Converter = tool(
    "converter_2x1", "Unit converter", 492f, 240f,
    own = listOf(
        Setting.Input("value", "Value to convert", "This widget"),
        choice("category", "Kind", "length", *Units.all.map { it.key to it.label }.toTypedArray()), hidden("from"), hidden("to"), hidden("picking"),
    ),
) {
    card()
    val kind = Units.of(set.choice("category"))
    fun unit(side: String, default: String) = set.text(side).takeIf { id -> kind.units.any { it.first == id } } ?: default
    val from = unit("from", kind.from)
    val to = unit("to", kind.to)
    val input = Units.parse(set.text("value")) ?: 1.0
    val output = kind.convert(input, from, to)
    val picking = set.text("picking")
    val each = (464 - 21) / 10f
    var x = 14f
    Units.all.forEachIndexed { i, one ->
        val chosen = one == kind
        val w = if (chosen) each * 3 else each
        button(
            x, 14f, w, 40f, one.symbol, if (chosen) one.label else "", if (chosen) colors.accent else colors.pillBg, if (chosen) colors.onAccent else colors.text,
            put("category=${one.key};from=;to=;picking="), one.label, 18f, Type(12f, 650, 90, 100),
            left = if (chosen || i == 0) 20f else JOINED, right = if (chosen || i == Units.all.lastIndex) 20f else JOINED,
        )
        x += w + 3
    }
    fun pane(side: String, left: Float, id: String, fill: Int, content: Int, chip: Int, onChip: Int) {
        rect(left, 64f, 226f, 162f, Rounding.LARGE, fill)
        val open = picking == side
        val style = Type(15f, 700, 100, 100)
        val wide = maxOf(72f, measure(id, style) + 50)
        button(
            left + 12, 76f, wide, 34f, if (open) Sym.close else Sym.unfold_more, id, chip, onChip, put("picking=${if (open) "" else side}"), "Change unit $id", 16f, style,
            left = if (open) Rounding.SMALL else 17f,
        )
        if (!open) return
        var px = left + 12
        var py = 120f
        val small = Type(12f, 650, 100, 100)
        for ((other, _) in kind.units) {
            val w = measure(other, small) + 22
            if (px + w > left + 214) { px = left + 12; py += 35 }
            val chosen = other == id
            button(px, py, w, 30f, null, other, if (chosen) content else chip, if (chosen) fill else onChip, put("$side=$other;picking="), other, style = small, left = if (chosen) Rounding.SMALL else 15f)
            px += w + 5
        }
    }
    pane("from", 14f, from, colors.pillBg, colors.text, colors.card, colors.text)
    pane("to", 252f, to, colors.accent, colors.onAccent, mix(colors.onAccent, colors.accent, 0.16f), colors.onAccent)
    if (picking != "from") {
        text("Tap to type", Type(12f, 500, 100, 100), colors.subtext, 226f, 85f, 1f)
        val shown = Units.format(input)
        val style = fit(shown, Type(64f, 500, 75, 100), 172f, 100f, 24f)
        text(shown, style, colors.text, 28f, 218f, 0f, 1f)
        zone(14f, 116f, 180f, 110f, Action(Action.SETTINGS), "Type a value")
    }
    if (picking != "to") {
        val shown = Units.format(output)
        icon(Sym.content_copy, 14f, colors.onAccent, 464 - measure("Copy", Type(12f, 600, 100, 100)) - 11, 92f, alpha = 0.7f)
        text("Copy", Type(12f, 600, 100, 100), colors.onAccent, 464f, 92f, 1f, 0.5f, 0.7f)
        val style = fit(shown, Type(64f, 750, 75, 100), 172f, 100f, 20f)
        text(shown, style, colors.onAccent, 464f, 218f, 1f, 1f)
        zone(298f, 76f, 180f, 150f, Action(Action.COPY, shown), "Copy $shown $to")
    }
    if (picking.isEmpty()) {
        circle(246f, 145f, 32f, colors.card)
        circle(246f, 145f, 24f, colors.pillFill)
        icon(Sym.swap_horiz, 24f, colors.onPillFill, 246f, 145f, 1)
        zone(214f, 113f, 64f, 64f, put("value=${Units.format(output)};from=$to;to=$from"), "Swap units")
    }
}

private val PICTURES = setOf("png", "jpg", "jpeg", "webp", "gif", "heic", "avif", "svg")

// FileThumb
private fun Pen.thumb(item: Item, x: Float, y: Float, size: Float, radius: Float, plate: Int, content: Int) {
    if (item.thumb != null) return clipped(rounded(x, y, size, size, radius)) { image(item.thumb, x, y, size, size) }
    rect(x, y, size, size, radius, plate)
    val symbol = when (item.name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> Sym.picture_as_pdf
        "mp3", "flac", "ogg", "opus", "wav", "m4a", "m3u" -> Sym.music_note
        "mp4", "mkv", "webm", "mov" -> Sym.movie
        "zip", "gz", "xz", "7z", "rar", "tar" -> Sym.folder_zip
        "apk" -> Sym.android
        in PICTURES -> Sym.image
        else -> Sym.description
    }
    icon(symbol, size * 0.45f, content, x + size / 2, y + size / 2, 1)
}

// ShelfWidget in its three sizes
private fun Pen.shelf(all: List<Item>) {
    card()
    val wide = width > 300 && all.isNotEmpty()
    val tall = height > 300 && all.isNotEmpty()
    val hx = if (wide) 226f else 14f
    badge("Cookie7Sided", hx, 16f, 36f, colors.pillFill, Sym.shelves, 20f, colors.onPillFill)
    val title = Type(19f, 700, 100, 100)
    val end = hx + 44 + text("Shelf", title, colors.text, hx + 44, 34f, 0f, 0.5f)
    if (all.isNotEmpty()) {
        val style = Type(12f, 750, 100, 100)
        val w = maxOf(22f, measure("${all.size}", style) + 14)
        rect(end + 6, 23f, w, 22f, 11f, colors.accent)
        center("${all.size}", style, colors.onAccent, end + 6 + w / 2, 34f)
        button(width - 50, 16f, 36f, 36f, Sym.clear_all, "", colors.pillBg, colors.text, Action(Action.SHELF, "clear"), "Clear the shelf", 20f)
    }
    val plus = width - if (all.isEmpty()) 50 else 92
    if (width - end > 110 || all.isEmpty()) button(plus, 16f, 36f, 36f, Sym.add, "", colors.pillBg, colors.text, Action(Action.SHELF, "add"), "Add files", 20f)

    val dy = if (wide) 14f else 62f
    val dw = if (wide) 200f else width - 28
    val dh = if (wide) 212f else if (tall) 190f else height - dy - 14
    rect(14f, dy, dw, dh, Rounding.LARGE, colors.pillBg)
    val style = Type(15f, 620, 92, 100)
    val card = minOf(dw * 0.62f, (dh - style.height - 24) * 0.86f).roundToInt().toFloat()
    val step = maxOf(4f, (card * 0.09f).roundToInt().toFloat())
    val x = 14 + (dw - card) / 2 - step / 2
    val y = dy + (dh - style.height - 10 - card) / 2 + step / 2
    val round = (card * 0.24f).roundToInt().toFloat()
    if (all.isEmpty()) badge("Square", x, y, card, colors.card, Sym.move_to_inbox, card * 0.4f, colors.subtext, 0) else {
        for (depth in minOf(2, all.size - 1) downTo 1) rect(x + step * depth, y - step * depth, card, card, round, colors.accent.alpha(0.5f - depth * 0.18f))
        thumb(all[0], x, y, card, round, colors.pillFill, colors.onPillFill)
    }
    val caption = if (all.isEmpty()) "Tap to add files" else if (all.size == 1) all[0].name else "Share all ${all.size}"
    text(elide(caption, style, dw - 24), style, if (all.isEmpty()) colors.subtext else colors.text, 14 + dw / 2, dy + dh - 12, 0.5f, 1f)
    zone(14f, dy, dw, dh, Action(Action.SHELF, if (all.isEmpty()) "add" else "share"), caption)

    if (wide) all.take(6).forEachIndexed { i, item ->
        val cell = (252 - 16) / 3f
        val cx = 226 + i % 3 * (cell + 8)
        val cy = 62 + i / 3 * (cell + 8)
        rect(cx, cy, cell, cell, Rounding.NORMAL, colors.pillBg)
        thumb(item, cx + 6, cy + 6, cell - 12, Rounding.SMALL, colors.card, colors.text)
        zone(cx, cy, cell, cell, Action(Action.SHELF, item.address), item.name)
    }
    if (tall) all.take(3).forEachIndexed { i, item ->
        val top = 262f + i * 60
        rect(14f, top, 212f, 52f, Rounding.NORMAL, colors.pillBg)
        thumb(item, 20f, top + 6, 40f, Rounding.SMALL, colors.card, colors.text)
        val name = Type(15f, 560, 95, 100)
        text(elide(item.name, name, 144f), name, colors.text, 70f, top + 26, 0f, 0.5f)
        zone(14f, top, 212f, 52f, Action(Action.SHELF, item.address), item.name)
    }
    if (tall && all.size > 3) center("and ${all.size - 3} more", plain(12f), colors.subtext, 120f, 460f)
}

val Shelf = about("shelf_1x1", "Shelf", Need.SHELF) { shelf(it) }
val ShelfWide = about("shelf_2x1", "Shelf, wide", Need.SHELF, 492f) { shelf(it) }
val ShelfTall = about("shelf_1x2", "Shelf, tall", Need.SHELF, 240f, 492f) { shelf(it) }

private val sites = List(4) { Setting.Input("site${it + 1}", "Website ${it + 1}", "This widget") } + toggle("showLabels", "Names")

// FavoritesWidget; the plates carry the first letter, as the original's do until it has fetched an icon
private fun Pen.favourites(row: Boolean) {
    card(if (row) Rounding.VERY_LARGE else Rounding.LARGE)
    val pad = if (row) 12f else 14f
    val gap = if (row) 8f else 10f
    val columns = if (row) 4 else 2
    val w = (240 - 2 * pad - gap * (columns - 1)) / columns
    val h = if (row) 96f else (212 - gap) / 2
    val labels = set.bool("showLabels")
    val style = Type(if (row) 10f else 12f, 600, 90, 100)
    val size = if (labels) minOf(w, h - style.height - 4) else minOf(w, h)
    repeat(4) { i ->
        val x = pad + i % columns * (w + gap)
        val y = pad + i / columns * (h + gap)
        val site = set.text("site${i + 1}").trim()
        val host = site.substringAfter("://").removePrefix("www.").substringBefore('/')
        val top = if (labels) y + if (row) (h - size - 4 - style.height) / 2 else 0f else y + (h - size) / 2
        val left = x + (w - size) / 2
        if (host.isEmpty()) {
            rect(left, top, size, size, size * 0.3f, colors.pillBg)
            icon(Sym.add, size * 0.42f, colors.subtext, left + size / 2, top + size / 2)
        } else {
            val hue = abs(host.fold(0) { hash, letter -> hash * 31 + letter.code } % 360).toFloat()
            val tint = mix(ColorUtils.HSLToColor(floatArrayOf(hue, 0.6f, 0.5f)), colors.primaryContainer, 0.45f)
            rect(left, top, size, size, size * 0.3f, tint)
            center(host.take(1).uppercase(), Type(size * 0.5f, 700, 100, 100), if (ColorUtils.calculateLuminance(tint) > 0.35) Color.BLACK.alpha(0.8f) else Color.WHITE, left + size / 2, top + size / 2)
        }
        if (labels) text(if (host.isEmpty()) "Add" else elide(host, style, w), style, if (host.isEmpty()) colors.subtext else colors.text, x + w / 2, top + size + 4, 0.5f)
        zone(x, y, w, h, if (host.isEmpty()) Action(Action.SETTINGS) else Action(Action.WEB, site), host.ifEmpty { "Add a website" })
    }
}

val FavoritesGrid = tool("favorites_1x1", "Favourites", own = sites) { favourites(false) }
val FavoritesRow = tool("favorites_row", "Favourites, row", 240f, 120f, own = sites) { favourites(true) }

/** The languages a tap goes through; the translator's page has them all. */
private const val QUICK = "en+pt+es+fr+de+ja"

// TranslatorWidget
val Translator = about("translator_widget", "Translator", Need.TRANSLATION, 240f, 492f, opens = Opens.TRANSLATE) { now ->
    card()
    val known = now.from != "auto" || now.found.isNotEmpty()
    listOf(true, false).forEach { source ->
        val x = if (source) 12f else 126f
        val outer = Rounding.NORMAL
        corners(x, 12f, 102f, 58f, if (source) outer else JOINED, if (source) JOINED else outer, if (source) JOINED else outer, if (source) outer else JOINED, colors.pillBg)
        val left = x + if (source) 12f else 26f
        val small = Type(10f, 650, 100, 100)
        val name = if (!source) Languages.name(now.to) else Languages.name(if (now.from == "auto" && now.found.isNotEmpty()) now.found else now.from)
        val style = fit(name, Type(16f, 640, 88, 100), 64f, 100f, 12f)
        val top = 41 - (small.height + style.height) / 2
        text(if (!source) "To" else if (now.from == "auto" && now.found.isNotEmpty()) "Detected" else "From", small, colors.subtext, left, top)
        text(elide(name, style, 64f), style, colors.text, left, top + small.height)
        zone(x, 12f, 102f, 58f, Action(Action.TRANSLATE, (if (source) "from:" else "to:") + QUICK), "Change language, now $name")
    }
    shape("Cookie9Sided", 100f, 21f, 40f, colors.accent)
    icon(Sym.swap_horiz, 20f, colors.onAccent, 120f, 41f, alpha = if (known) 1f else 0.45f)
    if (known) zone(98f, 17f, 44f, 48f, Action(Action.TRANSLATE, "swap:"), "Swap languages")

    rect(12f, 78f, 216f, 150f, Rounding.NORMAL, colors.pillBg)
    val empty = now.text.isBlank()
    val style = Type(if (now.text.length > 60) 16f else 19f, 500, 100, 100)
    paragraph(if (empty) "Tap to type, or paste" else now.text, style, if (empty) colors.subtext else colors.text, 26f, 90f, 188f, (94 / style.height).toInt())
    zone(12f, 78f, 216f, 150f, edit("translate"), "Type a text to translate")
    button(20f, 188f, 88f, 32f, Sym.edit, "Type", colors.card, colors.text, null, symbolSize = 16f, style = Type(12f, 600, 100, 100))
    if (!empty) button(188f, 188f, 32f, 32f, Sym.close, "", colors.card, colors.text, Action(Action.TRANSLATE, "clear:"), "Clear", 16f)

    val failed = now.failed && !empty
    val fill = if (failed) colors.warning else colors.pillFill
    val content = if (failed) colors.contentOn(colors.warning) else colors.onPillFill
    rect(12f, 236f, 216f, 244f, Rounding.LARGE, fill)
    text(Languages.name(now.to), Type(12f, 450, 100, 100, spacing = 1f), content, 28f, 250f, alpha = 0.75f)
    if (!empty && !failed) {
        lines(fitted(now.result, Type(30f, 620, 92, 100, 32), 184f, 152f, 13f), content, 28f, 272f)
        if (now.result.isNotEmpty()) {
            button(132f, 430f, 40f, 40f, Sym.volume_up, "", content.alpha(0.14f), content, Action(Action.TRANSLATE, "speak:"), "Read aloud", 20f)
            button(178f, 430f, 40f, 40f, Sym.content_copy, "", content, fill, Action(Action.COPY, now.result), "Copy", 20f)
        }
    } else paragraph(
        if (failed) "Couldn't translate. Check the connection." else "The translation shows here", Type(19f, 480, 92, 100, 32), content, 28f, 272f, 184f, 5, alpha = 0.7f,
    )
}

// HomeDevicesWidget, for the lamps of a Home Assistant
val HomeDevices = about("home_devices", "Home", Need.LIGHTS, 240f, 492f) { all: List<Light> ->
    card()
    val on = all.count { it.on }
    val small = Type(12f, 500, 100, 100, slnt = -10)
    val top = 37 - (TITLE.height - 2 + small.height) / 2
    text("Home", TITLE, colors.text, 14f, top)
    text(if (all.isEmpty()) "No devices" else "$on of ${all.size} on", small, colors.subtext, 14f, top + TITLE.height - 2)
    if (all.isEmpty()) {
        icon(Sym.home_iot_device, 44f, colors.subtext, 120f, 230f)
        center("No lamps found", plain(15f), colors.subtext, 120f, 270f)
        return@about
    }
    button(
        182f, 15f, 44f, 44f, Sym.power_settings_new, "", if (on > 0) colors.accent else colors.pillBg, if (on > 0) colors.onAccent else colors.text,
        Action(Action.LIGHT, "all"), if (on > 0) "All off" else "All on", left = if (on > 0) Rounding.NORMAL else 22f,
    )
    val shown = all.take(4)
    val h = (406 - 8f * (shown.size - 1)) / shown.size
    shown.forEachIndexed { i, lamp -> faded(if (lamp.online) 1f else 0.5f) { lamp(lamp, 72 + i * (h + 8), h) } }
}

private fun Pen.lamp(lamp: Light, y: Float, h: Float) {
    val column = h > 212 * 1.1f
    val lit = colors.contentOn(lamp.color)
    rect(14f, y, 212f, h, Rounding.LARGE, colors.pillBg)
    if (lamp.on) clipped(rounded(14f, y, 212f, h, Rounding.LARGE)) {
        if (column) maxOf(48f, h * lamp.level).let { rect(14f, y + h - it, 212f, it, Rounding.LARGE, lamp.color) }
        else rect(14f, y, maxOf(48f, 212 * lamp.level), h, Rounding.LARGE, lamp.color)
    }
    zone(14f, y, 212f, h, Action(Action.LIGHT, "toggle:${lamp.id}"), "${lamp.name}, ${if (lamp.on) "on" else "off"}")
    badge(if (lamp.on) "Sunny" else "Circle", 28f, y + 14, 40f, if (lamp.on) lit else colors.card, if (lamp.on) Sym.lightbulb else Sym.light_off, 20f, if (lamp.on) lamp.color else colors.subtext, if (lamp.on) 1 else 0)
    val name = Type(14f, 700, 90, 100)
    val label = elide(lamp.name, name, 136f)
    text(label, name, colors.text, 78f, y + 34, 0f, 0.5f)
    // The light may end in the middle of the name, which has to be readable on both sides.
    if (lamp.on) clipped(if (column) rounded(14f, y + h * (1 - lamp.level), 212f, h * lamp.level, 0f) else rounded(14f, y, maxOf(48f, 212 * lamp.level), h, 0f)) {
        rect(76f, y + 24, 142f, 20f, 0f, lamp.color)
        text(label, name, lit, 78f, y + 34, 0f, 0.5f)
    }
    val percent = (lamp.level * 100).roundToInt()
    val state = if (lamp.on) Type(if (column) 64f else 30f, 780, 60, 100) else Type(16f, 450, 100, 100, slnt = -10)
    text(if (!lamp.online) "Offline" else if (lamp.on) "$percent%" else "Off", state, if (lamp.on && lamp.level > 0.25f) lit else colors.subtext, 28f, y + h - 8, 0f, 1f)
    if (lamp.on) listOf(-10 to Sym.remove, 10 to Sym.add).forEachIndexed { i, (by, symbol) ->
        button(148f + i * 36, y + h - 42, 32f, 32f, symbol, "", colors.card, colors.text, Action(Action.LIGHT, "level:${lamp.id}:${(percent + by).coerceIn(1, 100)}"), if (by > 0) "Brighter" else "Darker", 16f)
    }
}
