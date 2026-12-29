package dev.md3.widgets.clocks

import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.engine.Neural
import dev.md3.widgets.engine.NeuralKit
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.mix
import dev.md3.widgets.engine.toggle

private const val NEURAL = "Neural"

private val OPTIONS = listOf(
    toggle("useSchemeBackground", "Plain colour scheme background", false),
    toggle("showDate", "Date"),
    // A launcher picture can only change once a minute, so there is no option for seconds.
)

/** The date, icon and part of day the two neural clocks share. */
private class ClockKit(val pen: Pen) {
    private val c = pen.colors
    val neural = NeuralKit(pen)
    val primaryText get() = neural.text
    val onPrimaryTile get() = neural.onPrimaryTile
    val onTonalTile get() = neural.onTonalTile

    fun card() = neural.card()

    fun tile(x: Float, y: Float, w: Float, h: Float, radius: Float, primary: Boolean, lights: List<Float>, emphasis: Float) =
        neural.tile(x, y, w, h, radius, primary, lights, emphasis)

    fun badge(x: Float, y: Float, size: Float, textSize: Float, wght: Int) {
        pen.shape("Sunny", x, y, size, c.accent)
        pen.center(pen.at.upper("MMM").take(3), Type(textSize, wght, 96, 100), c.onAccent, x + size / 2, y + size / 2)
    }

    /** An icon and a word in the middle of a tile. */
    fun status(x: Float, y: Float, label: String, style: Type, color: Int, icon: Boolean = true) = with(pen) {
        var left = x - (measure(label, style) + if (icon) 28 else 0) / 2
        if (icon) {
            icon(partIcon, 20f, color, left + 10, y, 1)
            left += 28
        }
        text(label, style, color, left, y, 0f, 0.5f)
    }

    val part = pen.at.partOfDay + if (pen.at.is24h) "" else " · ${pen.at.meridiem}"
}

private fun Pen.weekday() = at.date("EEEE").replaceFirstChar { it.uppercase(at.locale) }

// NeuralClockWidget
val NeuralClock = WidgetSpec("clock_neural", "Neural", NEURAL, 492f, own = OPTIONS, bleed = 12f, without = setOf("shadow")) {
    val kit = ClockKit(this)
    kit.card()
    kit.tile(18f, 18f, 248f, 204f, 34f, true, listOf(0.08f, 0.14f, 0.90f, 0.90f), 0.42f)
    val hours = fit(at.hours, Type(102f, 940, 128, 100, 144), 208f, 98f, 78f)
    center(at.hours, hours, kit.onPrimaryTile, 142f, 18 + 12 - 2 + 49f)
    val minutes = fit(at.minutes, Type(102f, 820, 128, 100, 144), 208f, 98f, 78f)
    center(at.minutes, minutes, kit.onPrimaryTile, 142f, 18 + 12 + 84 + 49f, 0.86f)

    val x = 282f
    val right = 474f
    val showDate = set.bool("showDate")
    if (showDate) {
        text(at.date("dd"), Type(76f, 920, 116, 100, 96), kit.primaryText, x, 12f)
        kit.badge(right - 48, 22f, 48f, 12f, 880)
        val style = Type(22f, 820, 106, 100)
        text(elide(weekday(), style, 192f), style, colors.accent, x, 18f + 126, 0f, 1f)
    } else {
        shape("Sunny", x, 32f, 48f, colors.accent)
        icon(partIcon, 22f, colors.onAccent, x + 24, 56f, 1)
        val style = Type(28f, 860, 108, 100)
        text(elide(at.partOfDay, style, 192f), style, kit.primaryText, x, 90f)
    }
    kit.tile(x, 166f, 192f, 56f, 22f, false, listOf(0.08f, 0.18f, 0.92f, 0.84f), 0.22f)
    val label = if (showDate) kit.part else if (at.is24h) weekday() else at.meridiem
    kit.status(x + 96, 194f, label, Type(17f, 800, 112, 100), kit.onTonalTile, showDate)
}

// NeuralTallClockWidget
val NeuralTallClock = WidgetSpec("clock_neural_tall", "Neural tall", NEURAL, 240f, 492f, own = OPTIONS, bleed = 12f, without = setOf("shadow")) {
    val kit = ClockKit(this)
    kit.card()
    val showDate = set.bool("showDate")
    if (showDate) {
        kit.tile(18f, 18f, 204f, 98f, 26f, false, listOf(0.08f, 0.16f, 0.90f, 0.86f), 0.20f)
        text(at.date("dd"), Type(48f, 920, 118, 100, 72), kit.onTonalTile, 34f, 28f)
        kit.badge(206f - 36, 34f, 36f, 10f, 860)
        val style = Type(16f, 760, 112, 100)
        text(elide(weekday(), style, 172f), style, kit.onTonalTile, 34f, 100f, 0f, 1f, 0.9f)
    }
    val top = if (showDate) 128f else 94f
    val hours = fit(at.hours, Type(136f, 920, 118, 100, 144), 208f, 146f, 96f)
    center(at.hours, hours, kit.primaryText, 120f, top + 73)
    val minutes = fit(at.minutes, Type(136f, 860, 112, 100, 144), 208f, 146f, 96f)
    center(at.minutes, minutes, colors.accent, 120f, top + 114 + 73)
    kit.tile(18f, height - 74, 204f, 54f, 27f, true, listOf(0.08f, 0.16f, 0.88f, 0.88f), 0.40f)
    kit.status(120f, height - 47, kit.part, Type(17f, 840, 118, 100), kit.onPrimaryTile)
}
