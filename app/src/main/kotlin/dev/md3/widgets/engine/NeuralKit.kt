package dev.md3.widgets.engine

import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

/** The glowing card of the neural widgets, its tiles and their colours. */
class NeuralKit(val pen: Pen) {
    private val c = pen.colors
    val standard = c.scheme == "default" && !pen.set.bool("useSchemeBackground")
    val text = if (standard) c.onSurface else c.text
    private val inverse = c.m3.inverseSurface.toArgb()
    val primaryTile =
        if (c.dark) FloatArray(3).let { ColorUtils.colorToHSL(inverse, it); it[2] = 0.98f; ColorUtils.HSLToColor(it) } else inverse
    val onPrimaryTile = c.m3.inversePrimary.toArgb()
    val onTonalTile = if (c.scheme == "inverse_surface") inverse else c.onPillFill

    /** For labels with a faint fill of their own colour. */
    val tag = if (standard) c.accent else c.text

    fun card() {
        if (pen.glass) return pen.card(Rounding.VERY_LARGE)
        val low = if (c.dark) c.m3.surfaceContainerLow.toArgb() else c.m3.surfaceContainerLowest.toArgb()
        val surface = pen.tint(if (standard) mix(low, c.accent, if (c.dark) 0.90f else 0.94f) else c.card)
        val light = if (c.dark) mix(c.onAccent, c.accent, 0.78f) else c.accent
        val dots = if (c.dark) c.accent else c.onAccent
        pen.whole { w, h -> Neural.card(pen, w, h, Rounding.VERY_LARGE, surface, light, dots) }
    }

    fun tile(x: Float, y: Float, w: Float, h: Float, radius: Float, primary: Boolean,
             lights: List<Float> = listOf(0.08f, 0.16f, 0.88f, 0.88f), emphasis: Float = if (primary) 0.35f else 0.15f) =
        Neural.tile(
            pen, x, y, w, h, radius, if (primary) primaryTile else c.pillFill, c.accent,
            if (primary) onPrimaryTile else onTonalTile, lights, emphasis,
        )

    /** A small rounded label with an icon. Returns its width; [room] is the most it may take. */
    fun pill(label: String, symbol: Char?, x: Float, y: Float, color: Int, fill: Int, room: Float = 1000f): Float {
        val style = Type(13f, 550, 100, 100)
        val by = 1 / pen.ease.kx
        val start = (if (symbol == null) 11f else 31f) * by
        val shown = pen.elide(label, style, room - start - 11 * by)
        val wide = start + pen.measure(shown, style) + 11 * by
        pen.rect(x, y, wide, 28f, 14f, fill)
        if (symbol != null) pen.icon(symbol, 16f, color, x + 18 * by, y + 14)
        pen.text(shown, style, color, x + start, y + 14, 0f, 0.5f)
        return wide
    }

    companion object {
        val PLAIN = toggle("useSchemeBackground", "Plain colour scheme background", false)

        /** Text in the shell's title font. */
        fun title(size: Float, wght: Int, wdth: Int) = Type(size, wght, wdth, 100)
    }
}
