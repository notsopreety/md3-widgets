package dev.md3.widgets.phone

import android.graphics.Matrix
import android.graphics.Path
import androidx.core.graphics.PathParser
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Battery
import dev.md3.widgets.engine.Device
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.mono
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.rounded
import dev.md3.widgets.engine.toggle
import kotlin.math.roundToInt

/*
 * Ports of the shell's device widgets (ii-p3drovfx, GPL-3.0). What the shell shows about the
 * computer and the phone linked to it is, on a phone, about the phone itself.
 */

private fun battery(id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), opens: Opens = Opens.BATTERY, draw: Pen.(Battery) -> Unit) =
    WidgetSpec(id, name, width = width, height = height, own = own, needs = setOf(Need.BATTERY), requires = Need.BATTERY, pace = Pace.NEWS, opens = opens) {
        draw(at.status[Need.BATTERY] ?: Need.BATTERY.sample(at.now))
    }

private fun bluetooth(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), extent: (Pen.() -> Extent)? = null,
    draw: Pen.(Device) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, needs = setOf(Need.BLUETOOTH), requires = Need.BLUETOOTH, pace = Pace.NEWS,
    opens = Opens.BLUETOOTH, extent = extent,
) { draw((at.status[Need.BLUETOOTH] ?: Need.BLUETOOTH.sample(at.now)).first()) }

/** Not every device says how full it is. */
private fun Device.percent() = battery?.let { "$it%" } ?: "–"

private val HEAVY = Type(100f, 900, 100, 100, bold = true)

// BluetoothBatteryWidget
val EarbudsDevice = bluetooth("bluetooth_battery", "Earbuds") { device ->
    masked(rounded(0f, 0f, width, height, Rounding.WINDOW)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        center(device.percent(), HEAVY, colors.text, cx, 219.5f)
        val buds = asset("devices/pixel_buds.webp")
        turned(-170f, 148f, 82f) { image(buds, 92f, 26f, 112f, 112f, whole = true) }
        image(buds, 38f, 81f, 112f, 112f, whole = true)
    }
}

// BluetoothHeadphoneWidget
val HeadphoneDevice = bluetooth(
    "bluetooth_headphone", "Headphones", 120f, 240f, own = listOf(toggle("halfSize", "Half size")),
    extent = { if (set.bool("halfSize")) Extent(120f, 240f) else Extent(240f, 492f) },
) { device ->
    val half = set.bool("halfSize")
    masked(rounded(0f, 0f, width, height, Rounding.WINDOW)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        image(asset("devices/headphone_side.webp"), 0f, 0f, width, height)
        gradient(0f, 0f, width, height, 0f, 0f, 0f, height, 0.35f to colors.card.alpha(0f), 0.7f to colors.card.alpha(0.45f), 1f to colors.card.alpha(0.9f))
        center(device.percent(), HEAVY.copy(size = if (half) 50f else 100f), colors.text, cx, height - if (half) 14 else 28)
        val band = if (half) 44f else 88f
        gradient(0f, height - band, width, band, 0f, height - band, 0f, height, 0.4f to colors.card.alpha(0f), 1f to colors.card.alpha(0.4f))
    }
}

// MobileBatteryWidget
val PhoneBattery = battery("mobile_battery", "Phone") { battery ->
    masked(rounded(0f, 0f, width, height, Rounding.WINDOW)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        center("${battery.level}%", HEAVY.copy(size = 96f), colors.text, 140f, 42f)
        image(asset("devices/pixel_3d.webp"), -10f, 48.4f, 206.4f, 201.6f, whole = true, ax = 0f, ay = 1f)
    }
}

// BluetoothHeadphoneCookieWidget
val HeadphoneCookieDevice = bluetooth(
    "bluetooth_headphone_cookie", "Headphones on a cookie",
    own = listOf(
        choice(
            "materialShape", "Shape", "Cookie12Sided", "Cookie12Sided" to "12-sided cookie", "Cookie9Sided" to "9-sided cookie",
            "Cookie7Sided" to "7-sided cookie", "Clover8Leaf" to "8-leaf clover", "Sunny" to "Sunny", "Circle" to "Circle",
        ),
        toggle("innerShadow", "Inner shadow"),
    ),
) { device ->
    circle(cx, cy, 120f, tint(colors.pillBg))
    val size = 230.4f
    val left = cx - size / 2
    val outline = placed(Shapes.unit(set.choice("materialShape")), left, left, size)
    masked(outline) {
        path(outline, tint(colors.card))
        image(asset("devices/headphone_complete.webp"), left, left, size, size, whole = true)
        gradient(
            left, left, size, size, left, 0f, left + size, 0f,
            0f to colors.card.alpha(0f), 0.4f to colors.card.alpha(0.3f), 0.75f to colors.card.alpha(0.85f), 1f to colors.card,
        )
        center(device.percent(), HEAVY.copy(size = 52f), colors.text, cx + 26, cy - 44)
        image(asset("devices/headphone_front.webp"), left, left, size, size, whole = true)
    }
    if (set.bool("innerShadow")) innerShadow(outline, 20f, 0.35f)
}

/** A battery in one of the lists. */
private class Row(val name: String, val level: Int?, val charging: Boolean, val symbol: Char, val fill: Int, val onFill: Int, val track: Int, val onTrack: Int)

/** This phone first, then what is connected to it. */
private fun Pen.rows(): List<Row> {
    val m = colors.m3
    val phone = at.status[Need.BATTERY]?.let {
        Row(it.name, it.level, it.charging, Sym.smartphone, m.primary.argb, m.onPrimary.argb, m.primaryContainer.argb, m.onPrimaryContainer.argb)
    }
    val others = at.status[Need.BLUETOOTH].orEmpty().mapIndexed { i, it ->
        if (i == 0) Row(it.name, it.battery, false, it.symbol, m.tertiary.argb, m.onTertiary.argb, m.tertiaryContainer.argb, m.onTertiaryContainer.argb)
        else Row(it.name, it.battery, false, it.symbol, m.secondaryContainer.argb, m.onSecondaryContainer.argb, mix(m.secondary.argb, m.secondaryContainer.argb, 0.5f), m.onSecondary.argb)
    }
    return listOfNotNull(phone) + others
}

/** These work without the Bluetooth permission and then show the phone alone. */
private fun list(id: String, name: String, width: Float = 240f, extent: (Pen.() -> Extent)? = null, draw: Pen.() -> Unit) = WidgetSpec(
    id, name, width = width, needs = setOf(Need.BATTERY, Need.BLUETOOTH), requires = Need.BATTERY, pace = Pace.NEWS, opens = Opens.BLUETOOTH,
    extent = extent, draw = draw,
)

// BluetoothFillCardsWidget
val DeviceFillCards = list("bluetooth_fill_cards", "Filling cards", extent = { Extent(rows().size.coerceIn(1, 4) * 240f, 240f) }) {
    card(Rounding.WINDOW, tint(colors.m3.surfaceContainerLow.argb))
    val rows = rows().take(4)
    val wide = (width - 20 - (rows.size - 1) * 10) / rows.size
    val m = colors.m3
    rows.forEachIndexed { i, row ->
        val (accent, container) = listOf(m.tertiary to m.tertiaryContainer, m.primary to m.primaryContainer, m.secondary to m.secondaryContainer)[minOf(i, 2)]
        fillCard(
            10 + i * (wide + 10), 10f, wide, 220f, (row.level ?: 0) / 100f, row.symbol, row.name, if (row.charging) "Charging" else "Connected",
            row.level?.let { "$it%" } ?: "–", accent.argb, container.argb, 46f,
        )
    }
}

// PcBatteryBarsWidget
val BarsBattery = battery("pc_battery_bars", "Battery bars") { battery ->
    val green = 0xFFC4F3A6.toInt()
    // On the light green, the accent of a dark palette would vanish.
    val accent = if (!battery.charging) colors.accent else if (colors.dark) colors.m3.onPrimary.argb else colors.primary
    card(Rounding.WINDOW, tint(if (battery.charging) green else colors.card))
    val big = Type(34f, 600, 100, 100)
    val figure = "${battery.level}%"
    val bolt = if (battery.charging) 32f else 0f
    val left = cx - (measure(figure, big) + bolt) / 2
    if (battery.charging) icon(Sym.bolt, 26f, accent, left + 13, 20 + big.height / 2)
    text(figure, big, accent, left + bolt, 20f)
    val low = Type(17f)
    val hours = battery.minutes?.let { if (it >= 60) "~ ${it / 60} ${if (it < 120) "hour" else "hours"}" else "~ $it minutes" } ?: if (battery.charging) "Charging" else "On battery"
    text(hours, low, accent.fade(0.7f), cx, 220f, 0.5f, 1f)
    val top = (20 + big.height + 220 - low.height) / 2 - 38
    rect(35f, top, 170f, 76f, 18f, accent.alpha(0.12f))
    val wide = (150f - 24) / 5
    repeat(5) {
        val x = 45 + it * (wide + 6)
        rect(x, top + 10, wide, 56f, 8f, accent.alpha(0.15f))
        val share = ((battery.level - it * 20) / 20f).coerceIn(0f, 1f)
        if (share > 0) rect(x, top + 66 - 56 * share, wide, 56 * share, 8f, accent)
    }
}

// PcBatteryCableWidget
val CableBattery = battery("pc_battery_cable", "Charging cable") { battery ->
    card(Rounding.WINDOW)
    rect(0f, 41.5f, 40f, 5f, 0f, colors.text)
    rect(38f, 28f, 48f, 32f, 6f, colors.text)
    border(80f, 33f, 22f, 22f, 6f, 1f, colors.text)
    if (battery.charging) icon(Sym.bolt, 20f, colors.text, 124f, 44f)
    text("${battery.level}%", Type(42f, 600), colors.text, 222f, 224f, 1f, 1f)
}

// DevicesBatteryListWidget, DevicesBatteryList1x1Widget
private fun Pen.batteryList(margin: Float, gap: Float, pad: Float, icon: Float, size: Float, space: Float, bolt: Float) {
    card(Rounding.WINDOW)
    val rows = rows()
    val tall = (height - 2 * margin - 3 * gap) / 4
    val wide = width - 2 * margin
    repeat(4) { i ->
        val y = margin + i * (tall + gap)
        val row = rows.getOrNull(i) ?: return@repeat rect(margin, y, wide, tall, tall / 2, colors.pillBg.fade(0.3f))
        val outline = rounded(margin, y, wide, tall, tall / 2)
        fun content(color: Int) {
            val middle = y + tall / 2
            icon(row.symbol, icon, color, margin + pad + icon / 2, middle, 1)
            var end = margin + wide - pad
            if (row.charging) {
                circle(end - bolt / 2, middle, bolt / 2, row.fill)
                icon(Sym.bolt, bolt * 0.62f, row.onFill, end - bolt / 2, middle, 1)
                end -= bolt + space
            }
            end -= text(row.level?.let { "$it%" } ?: "–", Type(size), color, end, middle, 1f, 0.5f) + space
            val start = margin + pad + icon + space
            text(elide(row.name, plain(size), end - start), plain(size), color, start, middle, 0f, 0.5f)
        }
        masked(outline) {
            path(outline, row.track)
            content(row.onTrack)
            clipped(rounded(margin, y, wide * (row.level ?: 0) / 100f, tall, tall / 2)) {
                path(outline, row.fill)
                content(row.onFill)
            }
        }
    }
}

val DeviceList = list("devices_battery_list", "Batteries", 492f) { batteryList(14f, 8f, 16f, 22f, 15f, 10f, 26f) }
val SmallDeviceList = list("devices_battery_list_1x1", "Batteries, small") { batteryList(12f, 6f, 10f, 17f, 12f, 6f, 20f) }

// BluetoothEarbudsStemWidget
val StemDevice = bluetooth("bluetooth_earbuds_stem", "Drawn earbuds") { device ->
    card(Rounding.WINDOW)
    val words = device.name.split(' ')
    val style = plain(22f)
    text(elide(words[0], style, 130f), style, colors.text, 24f, 24f)
    text(elide(words.drop(1).joinToString(" ").ifEmpty { "Connected" }, plain(22f, bold = true), 130f), plain(22f, bold = true), colors.text, 24f, 26 + style.height)
    fun bud(x: Float, y: Float, turned: Boolean) = turned(if (turned) 180f else 0f, x + 30, y + 47) {
        // The drawings are 68 × 117 in a box of 60 × 94.
        val by = 94f / 117
        val place = Matrix().apply { setScale(by, by); postTranslate(x + (60 - 68 * by) / 2, y) }
        path(Path(CUSHION).apply { transform(place) }, colors.inner)
        path(Path(STEM).apply { transform(place) }, colors.text)
    }
    bud(28f, 118f, false)
    bud(152f, 28f, true)
    text(device.percent(), Type(44f, 800, bold = true), colors.text, 216f, 216f, 1f, 1f)
}

private val CUSHION by lazy {
    PathParser.createPathFromPathData("M20.0967 0.766266C40.5965 -4.23344 64.8108 16.2664 67.0967 32.2663C69.093 46.2413 60.5966 56.2662 50.0967 58.7663C48.3457 59.1832 45.61 59.3955 42.2998 59.3122V27.6276C42.2996 17.4106 34.0168 9.12773 23.7998 9.12759C13.5827 9.12759 5.30003 17.4105 5.2998 27.6276V45.2223C2.35481 41.7268 0.42087 37.4538 0.0966797 32.2663C-1.40303 8.26651 15.082 1.98935 20.0967 0.766266Z")
}
private val STEM by lazy {
    PathParser.createPathFromPathData("M23.7996 12.128C32.36 12.128 39.2996 19.0676 39.2996 27.628V104.128C39.2996 110.755 33.927 116.128 27.2996 116.128H20.2996C13.6721 116.128 8.29956 110.755 8.29956 104.128V27.628C8.29956 19.0676 15.2391 12.128 23.7996 12.128ZM21.2996 92.628C20.195 92.628 19.2996 93.5235 19.2996 94.628C19.2996 95.7326 20.195 96.628 21.2996 96.628H26.2996C27.4041 96.628 28.2996 95.7326 28.2996 94.628C28.2996 93.5235 27.4041 92.628 26.2996 92.628H21.2996ZM23.7996 31.628C22.695 31.628 21.7996 32.5235 21.7996 33.628V78.628C21.7996 79.7326 22.695 80.628 23.7996 80.628C24.9041 80.628 25.7996 79.7326 25.7996 78.628V33.628C25.7996 32.5235 24.9041 31.628 23.7996 31.628Z")
}

private val TITLE = Type(19f, 550, 100, 100)
private val CAST = Action(Action.CAST)
private val FILES = Action(Action.SEND_FILES)
private val CLIP = Action(Action.SEND_CLIP)

private fun Battery.state() = if (charging) minutes?.let { "Full in ${span(it)}" } ?: "Charging" else minutes?.let { "${span(it)} left" } ?: "On battery"

private fun span(minutes: Int) = if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"

private fun Pen.batteryColor(battery: Battery) = if (battery.level <= 15 && !battery.charging) colors.warning else colors.accent

// PhoneKeyWidget
val PhoneKey = battery("phone_key", "Cast key", opens = Opens.CAST) { battery ->
    card()
    val figure = "${battery.level}%"
    val end = text(figure, mono(12f), colors.text, 224f, 24f, 1f, 0.5f)
    icon(if (battery.charging) Sym.battery_charging_full else Sym.battery_full, 16f, batteryColor(battery), 224 - end - 10, 24f, 1)
    text(elide(battery.name, TITLE, 190 - end - 18), TITLE, colors.text, 18f, 14f)
    text(battery.state(), plain(12f), colors.subtext, 18f, 38f)
    badge("Cookie9Sided", 68f, 62f, 104f, colors.pillFill, Sym.cast, 40f, colors.onPillFill)
    zone(68f, 62f, 104f, 104f, CAST, "Cast screen")
    button(16f, 184f, 100f, 40f, Sym.upload_file, "File", colors.pillBg, colors.text, FILES, "Send a file", 18f)
    button(124f, 184f, 100f, 40f, Sym.content_paste_go, "Clipboard", colors.pillBg, colors.text, CLIP, "Send the clipboard", 18f)
}

// PhoneDeckWidget
val PhoneDeck = battery("phone_deck", "Phone deck", 492f, opens = Opens.CAST) { battery ->
    card()
    rect(14f, 14f, 150f, 212f, Rounding.NORMAL, colors.pillBg)
    clipped(rounded(14f, 14f, 150f, 212f, Rounding.NORMAL)) { image(asset("devices/pixel_3d.webp"), 24f, 40f, 130f, 186f, whole = true, ay = 1f) }
    val name = Type(34f, 700, 80, 100, 36)
    text(elide(battery.name, name, 298f), name, colors.text, 180f, 18f)
    text(battery.state(), Type(16f, 520, 100, 100), colors.subtext, 180f, 20 + name.height)
    val lit = (battery.level / 10f).roundToInt()
    repeat(10) { rect(180f + it * 15, 134f, 12f, 18f, 3f, if (it < lit) batteryColor(battery) else colors.pillBg) }
    var x = 339f
    if (battery.charging) {
        icon(Sym.bolt, 18f, batteryColor(battery), x + 9, 143f, 1)
        x += 21
    }
    text("${battery.level}%", mono(15f), colors.text, x, 143f, 0f, 0.5f)
    button(180f, 170f, 164f, 56f, Sym.cast, "Cast", colors.pillFill, colors.onPillFill, CAST, "Cast screen", left = 28f, right = JOINED)
    button(347f, 170f, 64f, 56f, Sym.upload_file, "", colors.pillBg, colors.text, FILES, "Send a file", left = JOINED)
    button(414f, 170f, 64f, 56f, Sym.content_paste_go, "", colors.pillBg, colors.text, CLIP, "Send the clipboard", left = JOINED, right = 28f)
}

// PhoneTowerWidget
val PhoneTower = battery("phone_tower", "Phone tower", 240f, 492f, opens = Opens.CAST) { battery ->
    card()
    veiled(0f, 20f, 0f, 230f, 0f to 1f, 0.72f to 1f, 1f to 0f) { image(asset("devices/pixel_3d.webp"), 35f, 20f, 170f, 210f, whole = true, ay = 1f) }
    shape(if (battery.charging) "SoftBurst" else "Sunny", 156f, 172f, 64f, batteryColor(battery))
    val figure = Type(26f, 780, 50, 100, 36)
    val tall = figure.height - 6 + 15.6f
    text("${battery.level}", figure, colors.onAccent, 188f, 204 - tall / 2, 0.5f)
    icon(if (battery.charging) Sym.bolt else Sym.percent, 13f, colors.onAccent, 188f, 204 + tall / 2 - 7.8f, 1)
    val name = TITLE.copy(size = 24f)
    text(elide(battery.name, name, 204f), name, colors.text, cx, 244f, 0.5f)
    text(battery.state(), mono(12f), colors.subtext, cx, 244 + name.height, 0.5f)
    val actions = listOf(
        listOf(Sym.cast, "Cookie9Sided", "Cast screen", CAST), listOf(Sym.upload_file, "Clover4Leaf", "Send file", FILES),
        listOf(Sym.content_paste_go, "Cookie6Sided", "Send clipboard", CLIP),
    )
    actions.forEachIndexed { i, (symbol, shape, label, action) ->
        val y = 304f + i * 59
        val top = if (i == 0) Rounding.LARGE else JOINED
        val bottom = if (i == 2) Rounding.LARGE else JOINED
        corners(14f, y, 212f, 56f, top, top, bottom, bottom, colors.pillBg)
        badge(shape as String, 23f, y + 9, 38f, colors.pillFill, symbol as Char, 20f, colors.onPillFill)
        text(label as String, Type(16f, 580, 96, 100), colors.text, 73f, y + 28, 0f, 0.5f)
        zone(14f, y, 212f, 56f, action as Action, label)
    }
}

/** Nothing but buttons: only its settings change how it looks. */
internal fun still(id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), draw: Pen.() -> Unit) =
    WidgetSpec(id, name, width = width, height = height, own = own, pace = Pace.DAY, opens = Opens.NOTHING, draw = draw)

/** The apps the shell can send with, as they are called on Android. */
private val SENDERS = listOf("" to "Any app", "org.kde.kdeconnect_tp" to "KDE Connect", "org.localsend.localsend_app" to "LocalSend")

// SendDropWidget
val SendDrop = still(
    "send_drop", "Send files", 492f, own = listOf(choice("backend", "Send with", "", *SENDERS.toTypedArray())),
) {
    card()
    val app = set.choice("backend")
    val name = SENDERS.first { it.first == app }.second
    rect(14f, 14f, 176f, 212f, Rounding.NORMAL, colors.pillBg)
    badge("Cookie12Sided", 48f, 42f, 108f, colors.pillFill, if (app.isEmpty()) Sym.share else if (app == SENDERS[1].first) Sym.smartphone else Sym.near_me, 44f, colors.onPillFill)
    val style = Type(16f, 620, 92, 100)
    text("Tap to pick files", style, colors.text, 102f, 208f, 0.5f, 1f)
    val send = Action(Action.SEND_FILES, app)
    zone(14f, 14f, 176f, 212f, send, "Pick files to send")
    val wide = (276f - 6) / 3
    SENDERS.forEachIndexed { i, (id, label) ->
        val chosen = id == app
        button(
            202 + i * (wide + 3), 14f, wide, 40f, if (chosen) Sym.check else null, label, if (chosen) colors.accent else colors.pillBg,
            if (chosen) colors.onAccent else colors.text, Action(Action.SET, "backend=$id"), "Send with $label", 16f, Type(12f, 600, 100, 100),
            left = if (i == 0 || chosen) 20f else JOINED, right = if (i == 2 || chosen) 20f else JOINED,
        )
    }
    paragraph(
        if (app.isEmpty()) "Android asks each time which app or nearby device gets them." else "They open in $name, where you pick the device.",
        plain(15f), colors.subtext, 206f, 70f, 268f, 3,
    )
    button(202f, 124f, 276f, 46f, Sym.content_paste_go, "Send the clipboard", colors.pillBg, colors.text, Action(Action.SEND_CLIP, app), symbolSize = 20f, style = style)
    button(202f, 178f, 276f, 48f, Sym.attach_file, "Choose files", colors.accent, colors.onAccent, send, style = style)
}
