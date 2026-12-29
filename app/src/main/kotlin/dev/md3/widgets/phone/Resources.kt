package dev.md3.widgets.phone

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Amount
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Resources
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.Values
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.wavyBar
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Ports of the shell's resource widgets (ii-p3drovfx, GPL-3.0). Android does not tell apps how busy
 * the processor is, so its bars show how fast it runs instead.
 */

private fun resources(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(),
    extent: (Pen.() -> Extent)? = null, flow: Flow = Flow.SPREAD, draw: Pen.(Resources) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, needs = setOf(Need.RESOURCES), requires = Need.RESOURCES,
    pace = Pace.NEWS, opens = Opens.STORAGE, extent = extent, flow = flow,
) { draw(at.status[Need.RESOURCES] ?: Need.RESOURCES.sample(at.now)) }

/** One value of the phone, as text and as a share of its limit. */
private class Metric(
    val key: String, val label: String, val symbol: Char, val shape: String, val value: Float, val figure: String, val unit: String,
    val detail: String, val hot: Boolean = value >= 0.85f,
)

private fun gb(amount: Amount, digits: Int) =
    "%.${digits}f / %.${digits}f GB".format(Locale.ROOT, amount.used / GB, amount.total / GB)

private const val GB = 1024f * 1024 * 1024

private fun percent(value: Float) = "${(value * 100).roundToInt()}"

private fun Resources.metric(key: String): Metric? = when (key) {
    "cpu" -> Metric(key, "CPU", Sym.memory, "Cookie9Sided", cpu ?: 0f, cpu?.let(::percent) ?: "–", "%", if (cpu == null) "Not shared by this phone" else "$megahertz MHz", false)
    "ram" -> Metric(key, "RAM", Sym.memory_alt, "Clover4Leaf", memory.share, percent(memory.share), "%", gb(memory, 1), memory.share >= 0.92f)
    "swap" -> swap?.let { Metric(key, "Swap", Sym.swap_horiz, "Pill", it.share, percent(it.share), "%", gb(it, 1)) }
    "disk" -> Metric(key, "Disk", Sym.hard_drive, "Cookie6Sided", disk.share, percent(disk.share), "%", gb(disk, 0))
    "battery" -> Metric(
        key, "Battery", if (plugged) Sym.battery_charging_full else Sym.battery_full, "Gem", battery / 100f, "$battery", "%",
        if (plugged) "Plugged in" else "On battery", !plugged && battery <= 15,
    )
    else -> heat?.let { Metric(key, "Heat", Sym.device_thermostat, "Sunny", it / 60, "${it.roundToInt()}", "°", "Battery temperature", it >= 45) }
}

private val ITEMS = listOf("cpu" to "CPU speed", "ram" to "Memory", "swap" to "Swap", "disk" to "Storage", "battery" to "Battery", "heat" to "Temperature")

private val PICK = ITEMS.map { (key, label) -> toggle("show_$key", label, key in setOf("cpu", "ram", "disk"), "Shown") }

private val DIRECTION = choice("orientation", "Direction", "horizontal", "horizontal" to "Row", "vertical" to "Column")

private fun picked(set: Values) = ITEMS.map { it.first }.filter { set.bool("show_$it") }.ifEmpty { listOf("ram") }

private fun Pen.metrics() = (at.status[Need.RESOURCES] ?: Need.RESOURCES.sample(at.now)).let { all -> picked(set).mapNotNull(all::metric) }

private fun Pen.sideways() = set.choice("orientation") == "horizontal"

private fun Pen.along(length: Float) = if (sideways()) Extent(length, 240f) else Extent(240f, length)

// CpuPillWidget, RamPillWidget, DiskPillWidget
private val PILL = listOf(choice("aspectRatio", "Width", "2x0.5", "2x0.5" to "Wide", "1x0.5" to "Short"), toggle("showDetails", "Details") { it.choice("aspectRatio") == "2x0.5" })

private val pillExtent: Pen.() -> Extent = { if (set.choice("aspectRatio") == "2x0.5") Extent(480f, 60f) else Extent(240f, 60f) }

private fun Pen.pill(metric: Metric, long: String) {
    card(Rounding.WINDOW)
    val wide = width > 240
    val title = if (!wide) metric.label else if (set.bool("showDetails")) "$long · ${metric.detail}" else long
    val room = width - 8
    fun row(color: Int) {
        val style = plain(13f, bold = true)
        val end = text(metric.figure + metric.unit, style, color, width - 20, 30f, 1f, 0.5f)
        icon(metric.symbol, 18f, color, 29f, 30f)
        text(elide(title, style, width - 48 - 30 - end), style, color, 48f, 30f, 0f, 0.5f)
    }
    val radius = Rounding.WINDOW - 4
    rect(4f, 4f, room, 52f, radius, colors.pillBg)
    row(colors.onPillBg)
    clipped(android.graphics.Path().apply { addRect(4f, 4f, 4 + room * metric.value, 56f, android.graphics.Path.Direction.CW) }) {
        rect(4f, 4f, room, 52f, radius, colors.pillFill)
        row(colors.onPillFill)
    }
}

val CpuPill = resources("resource_cpu_pill", "CPU bar", 480f, 60f, own = PILL, extent = pillExtent) { pill(it.metric("cpu")!!, "CPU speed") }
val RamPill = resources("resource_ram_pill", "Memory bar", 480f, 60f, own = PILL, extent = pillExtent) { pill(it.metric("ram")!!, "RAM") }
val DiskPill = resources("resource_disk_pill", "Storage bar", 480f, 60f, own = PILL, extent = pillExtent) { pill(it.metric("disk")!!, "Disk") }

// ResourceColumnsWidget
val ResourceColumns = resources(
    "resource_columns", "Columns", own = listOf(DIRECTION, toggle("showLabels", "Labels")) + PICK,
    extent = { along(maxOf(240f, 24 + metrics().size.let { it * BAR + (it - 1) * 8 })) },
) {
    card()
    val up = sideways()
    val all = metrics()
    val start = ((if (up) width else height) - all.size * BAR - (all.size - 1) * 8) / 2
    all.forEachIndexed { i, metric ->
        val offset = start + i * (BAR + 8)
        val x = if (up) offset else 12f
        val y = if (up) 12f else offset
        val length = 216f
        val fill = if (metric.hot) colors.warning else colors.accent
        val reach = BAR + (length - BAR) * metric.value
        rect(x, y, if (up) BAR else length, if (up) length else BAR, BAR / 2, colors.pillBg)
        val big = Type(40f, 760, 30, 100)
        val small = Type(15f, 600, 70, 100)
        val name = mono(10f, 1f)
        val label = if (set.bool("showLabels")) metric.label.uppercase(Locale.ROOT) else ""
        val shown = if (label.isEmpty()) "" else elide(label, name, if (up) BAR - 8 else length / 2)
        val figure = measure(metric.figure, big) + measure(metric.unit, small)
        val tall = big.height + if (shown.isEmpty()) 0f else name.height
        val block = if (up) tall + 18 else maxOf(figure, measure(shown, name)) + 22
        val badge = minOf(BAR - 16, 52f)
        val inset = (BAR - badge) / 2
        val along = maxOf(inset, minOf(reach - inset - badge, length - block - badge - 6))
        val top = if (up) y + 14 else y + (BAR - tall) / 2
        val left = if (up) x + (BAR - figure) / 2 else x + length - 18 - figure
        fun words(strong: Int, faint: Int) {
            val next = left + text(metric.figure, big, strong, left, top)
            baseline(metric.unit, small, faint, next, top + big.ascent)
            if (shown.isNotEmpty()) text(shown, name, faint, if (up) x + BAR / 2 else x + length - 18, top + big.height, if (up) 0.5f else 1f)
        }
        // Written twice, so that every part of a letter stands out from what is behind it.
        words(colors.text, colors.subtext)
        val filled = if (up) rounded(x, y + length - reach, BAR, reach, BAR / 2) else rounded(x, y, reach, BAR, BAR / 2)
        clipped(filled) {
            path(filled, fill)
            words(colors.onAccent, colors.onAccent)
        }
        badge(
            if (metric.hot) "SoftBurst" else metric.shape, if (up) x + inset else x + along, if (up) y + length - badge - along else y + inset,
            badge, colors.onAccent, metric.symbol, (badge * 0.48f).roundToInt().toFloat(), fill,
        )
    }
}

private const val BAR = (240f - 24 - 16) / 3

// ResourceTilesWidget
val ResourceTiles = resources(
    "resource_tiles", "Tiles", 744f, 240f,
    own = listOf(DIRECTION, toggle("showOrnament", "Shape in the corner"), toggle("showDetail", "Details")) + PICK,
    extent = { along(metrics().size * 252f - 12) },
) {
    metrics().forEachIndexed { i, metric ->
        val x = if (sideways()) i * 252f else 0f
        val y = if (sideways()) 0f else i * 252f
        val accent = if (metric.hot) colors.warning else colors.accent
        masked(rounded(x, y, 240f, 240f, Rounding.LARGE)) {
            rect(x, y, 240f, 240f, 0f, tint(colors.card))
            if (set.bool("showOrnament")) shape(metric.shape, x + 54, y + 42, 300f, accent.alpha(0.1f))
        }
        badge(
            if (metric.hot) "SoftBurst" else if (metric.value >= 0.5f) "Cookie9Sided" else "Circle", x + 18, y + 18, 46f,
            if (metric.hot) colors.warning else colors.pillFill, metric.symbol, 22f, if (metric.hot) colors.card else colors.onPillFill,
        )
        text(metric.label.uppercase(Locale.ROOT), mono(12f, 1.5f), colors.subtext, x + 220, y + 41, 1f, 0.5f)
        wavyBar(x + 18, y + 218, 204f, metric.value, accent, colors.pillBg)
        val detail = plain(15f)
        var bottom = y + 208f
        if (set.bool("showDetail")) {
            text(elide(metric.detail, detail, 204f), detail, colors.subtext, x + 18, bottom, 0f, 1f)
            bottom -= detail.height
        }
        val big = Type(108f, 760, 32, 100)
        val top = bottom + 6 - big.height
        val next = x + 14 + text(metric.figure, big, if (metric.hot) colors.warning else colors.text, x + 14, top)
        baseline(metric.unit, Type(30f, 600, 60, 100), colors.subtext, next, top + big.ascent)
    }
}

// ResourceFillCardsWidget
val ResourceFillCards = resources(
    "resource_fill_cards", "Filling cards", 720f, 240f, own = listOf(DIRECTION) + PICK, extent = { along(metrics().size * 240f) },
) {
    card(Rounding.WINDOW)
    val all = metrics()
    val m = colors.m3
    val tones = listOf(m.primary to m.primaryContainer, m.secondary to m.secondaryContainer, m.tertiary to m.tertiaryContainer)
    val step = ((if (sideways()) width else height) - 20 - (all.size - 1) * 10) / all.size
    all.forEachIndexed { i, metric ->
        val offset = 10 + i * (step + 10)
        val (accent, container) = tones[i % 3]
        val title = when (metric.key) {
            "cpu" -> "CPU speed"
            "ram" -> "RAM memory"
            "disk" -> "Disk storage"
            else -> metric.label
        }
        fillCard(
            if (sideways()) offset else 10f, if (sideways()) 10f else offset, if (sideways()) step else 220f, if (sideways()) 220f else step,
            metric.value, metric.symbol, title, metric.detail, metric.figure + metric.unit, accent.argb, container.argb, 42f,
        )
    }
}

/** A card that fills like a glass; the Bluetooth cards use it too. */
internal fun Pen.fillCard(
    x: Float, y: Float, w: Float, h: Float, value: Float, symbol: Char, title: String, detail: String, figure: String,
    accent: Int, container: Int, size: Float,
) {
    masked(rounded(x, y, w, h, Rounding.WINDOW - 4)) {
        rect(x, y, w, h, 0f, tint(container))
        val level = h * value.coerceIn(0f, 1f)
        rect(x, y + h - level, w, level, 0f, accent.alpha(0.3f))
    }
    circle(x + 43, y + 43, 27f, colors.m3.surfaceContainerHighest.argb.fade(0.95f))
    icon(symbol, 28f, colors.m3.onSurfaceVariant.argb, x + 43, y + 43)
    val big = Type(size, 900, bold = true, rond = if (size == 46f) 100 else 0)
    val name = plain(17f)
    val small = plain(15f)
    val room = w - 32
    val bottom = y + h - 16
    text(figure, big, accent, x + 16, bottom, 0f, 1f)
    text(elide(detail, small, room), small, accent.fade(0.8f), x + 16, bottom - big.height - 4, 0f, 1f)
    text(elide(title, name, room), name, accent, x + 16, bottom - big.height - 4 - small.height, 0f, 1f)
}

// NothingCpuWidget, NothingRamWidget, NothingDiskWidget
private val DOTTED = listOf(toggle("useAccentColor", "Accent colour", false))

private fun Pen.dotted(metric: Metric, title: String, detail: String) {
    card(Rounding.WINDOW)
    val strong = if (set.bool("useAccentColor")) colors.accent else colors.text
    fun ndot(size: Float) = Type(size, family = Family.NDOT)
    val row = ndot(18f).height
    text(metric.figure + metric.unit, ndot(18f), strong, 224f, 16f, 1f)
    text(title, ndot(13f), colors.subtext, 16f, 16 + row / 2, 0f, 0.5f)
    val low = 104 - ndot(13f).height
    text(elide(detail, ndot(13f), 208f), ndot(13f), colors.subtext, 16f, low)
    val top = (16 + row + low) / 2 - 12
    val wide = (208f - 23 * 3) / 24
    val lit = (metric.value * 24).roundToInt()
    repeat(24) { rect(16 + it * (wide + 3), top, wide, 24f, 4f, if (it < lit) strong else colors.subtext.alpha(0.18f)) }
}

val DottedCpu = resources("resource_nothing_cpu", "Dotted CPU", 240f, 120f, own = DOTTED) { r -> r.metric("cpu")!!.let { dotted(it, "CPU", "${it.detail} · SPEED") } }
val DottedRam = resources("resource_nothing_ram", "Dotted memory", 240f, 120f, own = DOTTED) { r -> r.metric("ram")!!.let { dotted(it, "MEMORY", it.detail) } }
val DottedDisk = resources("resource_nothing_disk", "Dotted storage", 240f, 120f, own = DOTTED) { r -> r.metric("disk")!!.let { dotted(it, "STORAGE", it.detail) } }
