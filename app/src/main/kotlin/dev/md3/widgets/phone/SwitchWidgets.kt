package dev.md3.widgets.phone

import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Ringer
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Switches
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.badge
import dev.md3.widgets.engine.button
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.corners
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.snug
import dev.md3.widgets.engine.toggle
import kotlin.math.PI
import kotlin.math.sin

/* Ports of the shell's system widgets (ii-p3drovfx, GPL-3.0). */

/** A pill that lights up while [state] says on, with what it reads then. */
private fun switch(id: String, name: String, width: Float, height: Float, does: String, state: Pen.(Switches) -> Triple<Boolean, Char, String>) =
    WidgetSpec(id, name, width = width, height = height, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SWITCH) {
        val (on, symbol, label) = state(at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now))
        val content = if (on) colors.onAccent else colors.text
        card(60f, tint(if (on) colors.accent else colors.card))
        icon(symbol, 38f, content, 46f, 60f)
        val style = plain(24f, bold = true)
        val fitted = fit(label, style, 148f, 100f, 16f)
        text(elide(label, fitted, 148f), fitted, content, 78f, 60f, 0f, 0.5f)
        if (set.choice("tap") == Action.OPEN) zone(0f, 0f, 240f, 120f, Action(Action.SWITCH, does), name)
    }

val VolumePill = switch("volume_mute_pill", "Mute", 240f, 120f, "sound") {
    Triple(it.muted, if (it.muted) Sym.volume_off else Sym.volume_up, if (it.muted) "Muted" else "Volume")
}
val WifiPill = switch("wifi_pill", "Wi-Fi", 240f, 120f, "wifi") {
    Triple(it.wifi, if (it.wifi) Sym.wifi else Sym.wifi_off, if (it.wifi) "Wi-Fi" else "Off")
}
val BluetoothPill = switch("bluetooth_pill", "Bluetooth", 240f, 120f, "bluetooth") {
    Triple(it.bluetooth, if (it.bluetooth) Sym.bluetooth else Sym.bluetooth_disabled, if (it.bluetooth) "Bluetooth" else "Off")
}
val MicPill = switch("mic_pill", "Microphone", 240f, 120f, "mic") {
    Triple(it.micMuted, if (it.micMuted) Sym.mic_off else Sym.mic, if (it.micMuted) "Mic muted" else "Microphone")
}
val DarkPill = switch("dark_mode_pill", "Dark mode", 240f, 120f, "dark") {
    Triple(it.night, if (it.night) Sym.dark_mode else Sym.light_mode, if (it.night) "Dark mode" else "Light mode")
}
val RecordPill = switch("screen_record_pill", "Screen recorder", 240f, 120f, "record") {
    Triple(it.recording, if (it.recording) Sym.stop else Sym.videocam, if (it.recording) "Recording" else "Record")
}
// The rest of this group is not from the shell.
val TorchPill = switch("torch_pill", "Torch", 240f, 120f, "torch") {
    Triple(it.torch, if (it.torch) Sym.flashlight_on else Sym.flashlight_off, "Torch")
}
val QuietPill = switch("dnd_pill", "Do not disturb", 240f, 120f, "dnd") {
    Triple(it.quiet, if (it.quiet) Sym.do_not_disturb_on else Sym.do_not_disturb_off, "Quiet")
}
val RotationPill = switch("rotation_pill", "Auto-rotate", 240f, 120f, "rotation") {
    Triple(it.rotation, if (it.rotation) Sym.screen_rotation else Sym.screen_lock_rotation, if (it.rotation) "Rotates" else "Locked")
}
val DataPill = switch("mobile_data_pill", "Mobile data", 240f, 120f, "data") {
    Triple(it.mobileData && !it.airplane, Sym.signal_cellular_alt, "Data")
}
val HotspotPill = switch("hotspot_pill", "Hotspot", 240f, 120f, "hotspot") { Triple(it.hotspot, Sym.wifi_tethering, "Hotspot") }
val AirplanePill = switch("airplane_pill", "Airplane mode", 240f, 120f, "airplane") {
    Triple(it.airplane, if (it.airplane) Sym.flight else Sym.airplanemode_inactive, "Airplane")
}
val LocationPill = switch("location_pill", "Location", 240f, 120f, "location") {
    Triple(it.location, if (it.location) Sym.location_on else Sym.location_off, "Location")
}

private val PLATES = arrayOf(
    "Circle" to "Circle", "Cookie4Sided" to "4-sided cookie", "Cookie6Sided" to "6-sided cookie", "Cookie9Sided" to "9-sided cookie", "Cookie12Sided" to "12-sided cookie",
    "Clover4Leaf" to "4-leaf clover", "Clover8Leaf" to "8-leaf clover", "Sunny" to "Sunny", "Flower" to "Flower", "Gem" to "Gem", "Pentagon" to "Pentagon", "Square" to "Square",
)

/** A switch on a shape. On a tile of one cell there is only room for its symbol. */
private fun shaped(id: String, name: String, plate: String, does: String, state: Pen.(Switches) -> Triple<Boolean, Char, String>) = WidgetSpec(
    id, name, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SWITCH, flow = Flow.WHOLE,
    own = listOf(choice("plate", "Shape", plate, *PLATES), toggle("label", "Name on it")),
) {
    val (on, symbol, label) = state(at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now))
    val content = if (on) colors.onAccent else colors.text
    val named = set.bool("label") && 240 * scale / context.resources.displayMetrics.density > 90
    shape(set.choice("plate"), 0f, 0f, 240f, tint(if (on) colors.accent else colors.card))
    icon(symbol, if (named) 76f else 104f, content, cx, if (named) 98f else cy, 1)
    if (named) center(label, fit(label, Type(25f, 650, 95, 100), 150f, 1000f, 14f), content, cx, 162f)
    if (set.choice("tap") == Action.OPEN) zone(0f, 0f, 240f, 240f, Action(Action.SWITCH, if (does == "vibrate" && on) "ring" else does), name)
}

val DataShape = shaped("mobile_data_shape", "Mobile data", "Circle", "data") { Triple(it.mobileData && !it.airplane, Sym.signal_cellular_alt, "Mobile data") }
val BluetoothShape = shaped("bluetooth_shape", "Bluetooth", "Gem", "bluetooth") { Triple(it.bluetooth, if (it.bluetooth) Sym.bluetooth else Sym.bluetooth_disabled, "Bluetooth") }
val WifiShape = shaped("wifi_shape", "Wi-Fi", "Clover4Leaf", "wifi") { Triple(it.wifi, if (it.wifi) Sym.wifi else Sym.wifi_off, "Wi-Fi") }
val TorchShape = shaped("torch_shape", "Torch", "Sunny", "torch") { Triple(it.torch, if (it.torch) Sym.flashlight_on else Sym.flashlight_off, "Torch") }
val RotationShape = shaped("rotation_shape", "Auto-rotate", "Cookie9Sided", "rotation") {
    Triple(it.rotation, if (it.rotation) Sym.screen_rotation else Sym.screen_lock_rotation, "Auto-rotate")
}
val AirplaneShape = shaped("airplane_shape", "Airplane mode", "Cookie4Sided", "airplane") { Triple(it.airplane, if (it.airplane) Sym.flight else Sym.airplanemode_inactive, "Airplane") }
val HotspotShape = shaped("hotspot_shape", "Hotspot", "Flower", "hotspot") { Triple(it.hotspot, Sym.wifi_tethering, "Hotspot") }
val QuietShape = shaped("dnd_shape", "Do not disturb", "Clover8Leaf", "dnd") { Triple(it.quiet, if (it.quiet) Sym.do_not_disturb_on else Sym.do_not_disturb_off, "Quiet") }
val LocationShape = shaped("location_shape", "Location", "Pentagon", "location") { Triple(it.location, if (it.location) Sym.location_on else Sym.location_off, "Location") }
val VibrateShape = shaped("vibrate_shape", "Vibrate", "Cookie6Sided", "vibrate") { Triple(it.ringer == Ringer.VIBRATE, Sym.vibration, "Vibrate") }

private val Ringer.symbol get() = when (this) { Ringer.RING -> Sym.notifications; Ringer.VIBRATE -> Sym.vibration; Ringer.SILENT -> Sym.notifications_off }

private fun sound(id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), flow: Flow = Flow.SPREAD, draw: Pen.(Ringer) -> Unit) =
    WidgetSpec(id, name, width = width, height = height, own = own, flow = flow, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SWITCH) {
        draw((at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now)).ringer)
    }

private fun Pen.choose(mode: Ringer, x: Float, y: Float, w: Float, h: Float) {
    if (set.choice("tap") == Action.OPEN) zone(x, y, w, h, Action(Action.SWITCH, mode.key), mode.label)
}

/** Three keys; the one that is on turns into a cookie or lights up. */
val SoundKeys = sound("sound_keys", "Sound keys") { now ->
    fun key(mode: Ringer, x: Float, y: Float, w: Float, h: Float) {
        val on = mode == now
        val content = if (on) colors.onAccent else colors.text
        if (on && w == h) snug(w).let { shape("Cookie9Sided", x + w / 2 - it / 2, y + h / 2 - it / 2, it, colors.accent) }
        else if (w == h) circle(x + w / 2, y + h / 2, snug(w) / 2, tint(colors.card))
        else rect(x, y, w, h, w / 2, tint(if (on) colors.accent else colors.card))
        icon(mode.symbol, 42f, content, x + w / 2, y + h / 2, 1)
        choose(mode, x, y, w, h)
    }
    key(Ringer.SILENT, 0f, 0f, 114f, 240f)
    key(Ringer.VIBRATE, 126f, 0f, 114f, 114f)
    key(Ringer.RING, 126f, 126f, 114f, 114f)
}

/** A slide with three places, along the longer side of its tile. */
val SoundSlide = sound("sound_slide", "Sound slide", 240f, 120f, listOf(choice("way", "Direction", "auto", "auto" to "Automatic", "across" to "Across", "down" to "Upright")), Flow.OWN) { now ->
    val across = when (set.choice("way")) { "across" -> true; "down" -> false; else -> width >= height }
    // Told to lie across a high tile it takes a strip of it, and the other way round.
    val thick = if (across) minOf(height, width / 2) else minOf(width, height / 2)
    val long = if (across) width else height
    val x0 = if (across) 0f else (width - thick) / 2
    val y0 = if (across) (height - thick) / 2 else 0f
    shadowed(shadows) { rect(x0, y0, if (across) long else thick, if (across) thick else long, thick / 2, tint(colors.card)) }
    val step = (long - thick) / 2
    val knob = minOf(thick * 0.78f, 2 * (step - 5) - thick * 0.32f)
    listOf(Ringer.SILENT, Ringer.VIBRATE, Ringer.RING).forEachIndexed { i, mode ->
        // Upright, loud is at the top.
        val along = thick / 2 + step * if (across) i else 2 - i
        val x = if (across) along else x0 + thick / 2
        val y = if (across) y0 + thick / 2 else along
        if (mode == now) badge("Cookie9Sided", x - knob / 2, y - knob / 2, knob, colors.accent, mode.symbol, knob * 0.45f, colors.onAccent)
        else icon(mode.symbol, thick * 0.24f, colors.subtext, x, y)
        val part = long / 3 * if (across) i else 2 - i
        if (across) choose(mode, part, 0f, long / 3, height) else choose(mode, 0f, part, width, long / 3)
    }
}

/** Ring, vibrate or silent. */
val SoundMode = WidgetSpec(
    "sound_mode", "Sound mode", width = 492f, height = 120f, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SWITCH,
) {
    val now = (at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now)).ringer
    card(60f)
    var x = 12f
    Ringer.entries.forEachIndexed { i, mode ->
        val on = mode == now
        val wide = if (on) 224f else 118f
        val symbol = when (mode) { Ringer.RING -> Sym.notifications; Ringer.VIBRATE -> Sym.vibration; Ringer.SILENT -> Sym.notifications_off }
        button(
            x, 12f, wide, 96f, symbol, if (on) mode.label else "", if (on) colors.accent else colors.pillBg, if (on) colors.onAccent else colors.text,
            Action(Action.SWITCH, mode.key).takeIf { set.choice("tap") == Action.OPEN }, mode.label, 36f, Type(26f, 650, 100, 100),
            left = if (on || i == 0) 48f else 16f, right = if (on || i == 2) 48f else 16f,
        )
        x += wide + 4
    }
}

/** Eight switches on one card. */
val SwitchPanel = WidgetSpec(
    "switch_panel", "Switch panel", width = 492f, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SWITCH,
) {
    val s = at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now)
    card(Rounding.VERY_LARGE)
    listOf(
        listOf("wifi", "Wi-Fi", if (s.wifi) Sym.wifi else Sym.wifi_off, s.wifi), listOf("bluetooth", "Bluetooth", if (s.bluetooth) Sym.bluetooth else Sym.bluetooth_disabled, s.bluetooth),
        listOf("data", "Data", Sym.signal_cellular_alt, s.mobileData && !s.airplane), listOf("airplane", "Airplane", Sym.flight, s.airplane),
        listOf("torch", "Torch", if (s.torch) Sym.flashlight_on else Sym.flashlight_off, s.torch), listOf("dnd", "Quiet", Sym.do_not_disturb_on, s.quiet),
        listOf("rotation", "Rotate", Sym.screen_rotation, s.rotation), listOf("location", "Location", Sym.location_on, s.location),
    ).forEachIndexed { i, (does, label, symbol, on) ->
        val x = 14 + 116f * (i % 4)
        val y = 14 + 106f * (i / 4)
        val lit = on as Boolean
        // On is round, off is square, as Android's own quick settings do it.
        rect(x + 4, y + 2, 108f, 70f, if (lit) 35f else 20f, if (lit) colors.accent else colors.pillBg)
        icon(symbol as Char, 32f, if (lit) colors.onAccent else colors.text, x + 58, y + 37, 1)
        val style = Type(14f, 600, 95, 100)
        text(label as String, fit(label, style, 110f, 1000f, 10f), if (lit) colors.text else colors.subtext, x + 58, y + 76, 0.5f)
        if (set.choice("tap") == Action.OPEN) zone(x, y, 116f, 104f, Action(Action.SWITCH, does as String), label)
    }
}

// SessionGridWidget. A phone has no session to leave; the other two tiles lead to what is kept with the power menu.
val SessionGrid = still("session_grid", "Power and lock") {
    card()
    val size = 104f
    val tiles = listOf(
        listOf("lock", "Lock", Sym.lock, "Cookie4Sided"), listOf("power", "Power menu", Sym.power_settings_new, "Cookie9Sided"),
        listOf("screenshot", "Screenshot", Sym.screenshot, "Clover4Leaf"), listOf("settings", "Quick settings", Sym.toggle_on, "Cookie6Sided"),
    )
    tiles.forEachIndexed { i, (id, label, symbol, shape) ->
        val x = 12 + (i % 2) * (size + 8)
        val y = 12 + (i / 2) * (size + 8)
        fun corner(at: Int) = if (at == i) Rounding.LARGE else JOINED
        corners(x, y, size, size, corner(0), corner(1), corner(3), corner(2), colors.pillBg)
        badge(shape as String, x + 12, y + 12, 44f, colors.pillFill, symbol as Char, 22f, colors.onPillFill)
        val style = Type(16f, 600, 100, 100)
        text(label as String, fit(label, style, 80f, 100f, 11f), colors.text, x + 14, y + size - 14, 0f, 1f)
        zone(x, y, size, size, Action(Action.GLOBAL, id as String), label)
    }
}
