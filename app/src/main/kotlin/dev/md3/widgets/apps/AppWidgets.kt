package dev.md3.widgets.apps

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import dev.md3.widgets.engine.*

/* Buttons for installed apps. */

private val PLATES = arrayOf(
    "Cookie9Sided" to "9-sided cookie", "Cookie12Sided" to "12-sided cookie", "Cookie6Sided" to "6-sided cookie", "Cookie4Sided" to "4-sided cookie",
    "Clover4Leaf" to "4-leaf clover", "Clover8Leaf" to "8-leaf clover", "Flower" to "Flower", "Sunny" to "Sunny", "Puffy" to "Puffy", "Gem" to "Gem",
    "Pentagon" to "Pentagon", "Square" to "Square", "Circle" to "Circle",
)

private fun plate(default: String, label: String = "Shape") = choice("plate", label, default, *PLATES)
private val LOOK = choice("look", "Icons", "themed", "themed" to "One colour", "original" to "Original")

/** What stands for apps in the gallery, where none is chosen yet. */
private val EXAMPLES = listOf(Sym.photo_camera, Sym.music_note, Sym.map, Sym.mail, Sym.call, Sym.folder, Sym.calculate, Sym.settings)

private fun Pen.app(key: String) = Apps.load(context, set.text(key))

/** Opens the app of [key]; without one, or if a tap shall do that, the widget's page. */
private fun Pen.opening(key: String, x: Float, y: Float, w: Float, h: Float) {
    val app = app(key)
    when {
        set.choice("tap") == "none" -> Unit
        app == null || set.choice("tap") == Action.SETTINGS -> zone(x, y, w, h, Action(Action.SETTINGS), "Choose an app")
        else -> zone(x, y, w, h, Action(Action.APP, set.text(key)), app.name)
    }
}

/** The icon of an app cut into a shape; [i] picks an example. */
private fun Pen.appIcon(key: String, i: Int, shape: String, x: Float, y: Float, size: Float, fill: Int, content: Int) = still(x + size / 2, y + size / 2) {
    val app = app(key)
    val mono = app?.mono
    val outline = placed(Shapes.unit(shape), x, y, size)
    when {
        app == null && placed -> {
            path(outline, colors.pillBg)
            icon(Sym.add, size * 0.4f, colors.onPillBg, x + size / 2, y + size / 2)
        }
        app == null -> {
            path(outline, fill)
            icon(EXAMPLES[i % EXAMPLES.size], size * 0.46f, content, x + size / 2, y + size / 2, 1)
        }
        mono != null && set.choice("look") == "themed" -> {
            path(outline, fill)
            filtered(PorterDuffColorFilter(content, PorterDuff.Mode.SRC_IN)) { image(mono, x, y, size, size) }
        }
        else -> masked(outline) { image(app.picture, x, y, size, size) }
    }
}

private fun apps(
    id: String, name: String, width: Float, height: Float, own: List<Setting>, flow: Flow = Flow.SPREAD, draw: Pen.() -> Unit,
) = WidgetSpec(id, name, width = width, height = height, own = own, pace = Pace.DAY, opens = Opens.APP, flow = flow, draw = draw)

/** The side of a square that fits into this box as the tile stretches or squeezes it. */
private fun Pen.room(w: Float, h: Float) = minOf(w * ease.kx, h * ease.ky)

private fun slots(count: Int) = List(count) { Setting.App("app$it", "App ${it + 1}") }

/** One app on a shape. */
val AppShape = apps("app_shape", "App", 240f, 240f, own = listOf(Setting.App("app0", "App"), plate("Cookie9Sided"), LOOK), flow = Flow.WHOLE) {
    appIcon("app0", 0, set.choice("plate"), 0f, 0f, 240f, colors.accent, colors.onAccent)
    opening("app0", 0f, 0f, 240f, 240f)
}

/** One app with its name, or any other text. */
val AppPill = apps("app_pill", "App with name", 240f, 120f, own = listOf(Setting.App("app0", "App"), Setting.Input("name", "Name to show", "This widget"), plate("Cookie12Sided"), LOOK)) {
    card(60f)
    val size = minOf(88f, room(88f, 88f))
    appIcon("app0", 1, set.choice("plate"), 60 - size / 2, 60 - size / 2, size, colors.accent, colors.onAccent)
    val name = set.text("name").ifBlank { app("app0")?.name ?: if (placed) "Choose" else "Music" }
    val style = fit(name, Type(26f, 650, 100, 100), 110f, 60f, 15f)
    text(elide(name, style, 112f), style, colors.text, 116f, 60f, 0f, 0.5f)
    opening("app0", 0f, 0f, 240f, 120f)
}

/** Four apps on a card, with a name if it has one. */
val Folder = apps("app_folder", "Folder", 240f, 240f, own = slots(4) + listOf(Setting.Input("name", "Name of the folder", "This widget"), plate("Square"), LOOK)) {
    card(Rounding.VERY_LARGE)
    val name = set.text("name").trim()
    val head = if (name.isEmpty()) 0f else 34f
    if (head > 0) {
        val style = Type(20f, 650, 100, 100)
        text(elide(name, style, 200f), style, colors.text, 22f, 16f)
    }
    val cell = (240 - 32 - head) / 2
    val size = room(92f, cell - 10)
    repeat(4) { i ->
        val x = 16 + 104f * (i % 2)
        val y = 16 + head + cell * (i / 2)
        appIcon("app$i", i, set.choice("plate"), x + (104 - size) / 2, y + (cell - size) / 2, size, if (i == 0 || i == 3) colors.accent else colors.pillFill, if (i == 0 || i == 3) colors.onAccent else colors.onPillFill)
        opening("app$i", x, y, 104f, cell)
    }
}

/** Four apps on a large shape. */
val FolderShape = apps("app_folder_shape", "Folder on a shape", 240f, 240f, own = slots(4) + listOf(plate("Clover4Leaf", "Shape of the folder"), LOOK), flow = Flow.WHOLE) {
    shape(set.choice("plate"), 0f, 0f, 240f, tint(colors.card))
    // Shapes with narrow corners leave less room.
    val far = if (set.choice("plate") in listOf("Clover4Leaf", "Square", "Cookie4Sided")) 48f else 41f
    val size = far * 1.62f
    repeat(4) { i ->
        val x = cx + if (i % 2 == 0) -far else far
        val y = cy + if (i / 2 == 0) -far else far
        appIcon("app$i", i, "Circle", x - size / 2, y - size / 2, size, if (i % 3 == 0) colors.accent else colors.pillFill, if (i % 3 == 0) colors.onAccent else colors.onPillFill)
        opening("app$i", x - far, y - far, far * 2, far * 2)
    }
}

private fun Pen.row(from: Int, count: Int, y: Float, h: Float) {
    val step = 460f / count
    val size = room(step - 8, h - 8)
    repeat(count) { at ->
        val i = from + at
        val x = 16 + step * at
        val strong = (at + from / count) % 2 == 0
        appIcon("app$i", i, set.choice("plate"), x + (step - size) / 2, y + (h - size) / 2, size, if (strong) colors.accent else colors.pillFill, if (strong) colors.onAccent else colors.onPillFill)
        opening("app$i", x, y, step, h)
    }
}

/** Five apps in a row. */
val AppRow = apps("app_row", "App row", 492f, 120f, own = slots(5) + listOf(plate("Cookie12Sided"), LOOK)) {
    card(60f)
    row(0, 5, 12f, 96f)
}

/** Eight apps in two rows. */
val AppGrid = apps("app_grid", "App grid", 492f, 240f, own = slots(8) + listOf(plate("Cookie4Sided"), LOOK)) {
    card(Rounding.VERY_LARGE)
    row(0, 4, 14f, 106f)
    row(4, 4, 120f, 106f)
}
