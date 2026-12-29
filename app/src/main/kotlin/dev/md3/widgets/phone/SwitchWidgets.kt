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
