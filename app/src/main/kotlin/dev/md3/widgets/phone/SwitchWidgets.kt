package dev.md3.widgets.phone

import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.JOINED
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Switches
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
import dev.md3.widgets.engine.rounded
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.topography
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
val EffectsPill = switch("easy_effects_pill", "Sound effects", 240f, 120f, "effects") { Triple(it.playing, Sym.graphic_eq, "Sound effects") }

private val SOUND = listOf(
    toggle("topography", "Contour lines"),
    choice("art", "Picture", "shape", "shape" to "Shape", "none" to "None"),
    toggle("showDevice", "Output"), toggle("showState", "State"), toggle("showWave", "Wave"), toggle("showName", "Name"), toggle("showButtons", "Buttons"),
)

/** EasyEffects' presets have no counterpart on Android: this shows where the sound goes and leads to the phone's own equaliser. */
private fun sound(id: String, name: String, width: Float, height: Float, wide: Boolean) = WidgetSpec(
    id, name, width = width, height = height, own = SOUND, needs = setOf(Need.SWITCHES), requires = Need.SWITCHES, pace = Pace.NEWS, opens = Opens.SOUND,
) {
    val now = at.status[Need.SWITCHES] ?: Need.SWITCHES.sample(at.now)
    val lit = now.playing && !now.muted
    val m = colors.m3
    // Lit, the shell always uses the primary container; the user's scheme wins where one is chosen.
    val own = colors.scheme != "default"
    val fill = if (own) colors.card else if (lit) m.primaryContainer.argb else colors.card
    val content = if (own) colors.text else if (lit) m.onPrimaryContainer.argb else colors.onSurface
    masked(rounded(0f, 0f, this.width, this.height, Rounding.VERY_LARGE)) {
        rect(0f, 0f, this.width, this.height, 0f, tint(fill))
        if (set.bool("topography")) topography(this.width, this.height, content.alpha(if (lit) 0.36f else 0.105f), 12f, 190f, 1f, 2f)
    }
    val art = set.choice("art") == "shape"
    val left = if (wide && art) 24 + 273.6f + 24 else 24f
    val room = this.width - 24 - left

    fun pill(symbol: Char?, dot: Boolean, label: String, x: Float, y: Float, most: Float): Float {
        val style = plain(13f)
        val lead = if (symbol != null) 24f else if (dot) 14f else 0f
        val shown = elide(label, style, most - 28 - lead)
        val w = 28 + lead + measure(shown, style)
        rect(x, y, w, 32f, 16f, content.alpha(0.18f))
        if (symbol != null) icon(symbol, 18f, content, x + 23, y + 16, 1)
        if (dot) circle(x + 18, y + 16, 4f, content)
        text(shown, style, content, x + 14 + lead, y + 16, 0f, 0.5f)
        return w + 8
    }
    var x = left
    if (set.bool("showDevice")) x += pill(now.outputSymbol, false, now.output, x, 24f, room * 0.6f)
    if (set.bool("showState")) pill(null, lit, if (now.muted) "Muted" else if (now.playing) "Playing now" else "Silent", x, 24f, room)

    var bottom = this.height - 24
    if (set.bool("showButtons")) {
        val half = (room - 8) / 2
        button(left, bottom - 52, half, 52f, Sym.tune, "Edit effects", content, fill, Action(Action.SWITCH, "effects"))
        button(
            left + half + 8, bottom - 52, half, 52f, if (now.muted) Sym.volume_up else Sym.volume_off, if (now.muted) "Unmute" else "Mute",
            content.alpha(0.16f), content, Action(Action.SWITCH, "sound"),
        )
        bottom -= 52 + if (wide) 16 else 24
    }
    if (set.bool("showName")) {
        val style = Type(52f, 760, 100, 100)
        val fitted = fit(now.output, style, room, 100f, 32f)
        text(elide(now.output, fitted, room), fitted, content, left, bottom, 0f, 1f)
        bottom -= fitted.height
        text("Media volume · ${now.volume}%", plain(14f), content.alpha(0.8f), left, bottom, 0f, 1f)
        bottom -= plain(14f).height + 8
    }
    if (set.bool("showWave")) {
        val height = if (lit) 6.4f else 0f
        val wave = Shapes.polyline(120) { i -> left + 2 + (room - 4) * i / 120 to bottom - 20 + height * sin(i / 120f * 6 * 2 * PI).toFloat() }
        stroke(wave, 4f, content.alpha(0.55f))
        bottom -= 48
    }
    if (!art) return@WidgetSpec
    val top = if (wide) 24f else 72f
    val high = if (wide) this.height - 24 else bottom
    val size = minOf(232f, high - top, if (wide) 273.6f else room)
    if (size < 60) return@WidgetSpec
    val mx = if (wide) 24 + 136.8f else this.width / 2
    val my = (top + high) / 2
    shape(if (lit) "Cookie12Sided" else "Cookie9Sided", mx - size / 2, my - size / 2, size, content.alpha(if (lit) 0.15f else 0.08f))
    val core = size * 144 / 232
    badge(
        "Cookie7Sided", mx - core / 2, my - core / 2, core, if (own) colors.accent else if (lit) content else colors.secondaryContainer,
        now.outputSymbol, core / 2, if (own) colors.onAccent else if (lit) fill else colors.onSecondaryContainer,
    )
}

val SoundPortrait = sound("easyeffects_preset_portrait", "Sound output, tall", 360f, 640f, false)
val SoundLandscape = sound("easyeffects_preset_landscape", "Sound output, wide", 720f, 320f, true)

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
