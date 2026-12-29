package dev.md3.widgets.clocks

import android.graphics.Path
import dev.md3.widgets.engine.Extent
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec

private const val CHARACTER = "Character"

private val NAGASAKI = Type(192f, family = Family.NAGASAKI)

/** The font asks for a gap under each line, which Qt includes when it centres one. */
private const val LINE_GAP = 0.03f * 192

// NagasakiClock
val NagasakiClock = WidgetSpec(
    "clock_nagasaki", "Nagasaki", CHARACTER, own = listOf(toggle("monochrome", "One colour", false)),
) {
    card()
    val one = set.bool("monochrome")
    val tones = if (one) List(4) { colors.text } else listOf(colors.text, colors.accent, colors.subtext, colors.onAccent)
    val digits = (at.hours + at.minutes).map(Char::toString)
    val outline = Path().apply { addRoundRect(0f, 0f, width, height, Rounding.LARGE, Rounding.LARGE, Path.Direction.CW) }
    clipped(outline) {
        var x = cx - (digits.sumOf { measure(it, NAGASAKI).toDouble() }.toFloat() + 12) / 2
        digits.forEachIndexed { i, digit ->
            x += text(digit, NAGASAKI, tones[i], x, cy + height * 0.12f - LINE_GAP / 2, 0f, 0.5f) + 4
        }
    }
}

// NagasakiTextClock
val NagasakiText = WidgetSpec(
    "nagasaki_text", "Nagasaki text", CHARACTER,
    extent = { Extent(maxOf(240f, measure(at.hours + at.minutes, NAGASAKI)), 240f) },
) {
    shadowed(shadows) { center(at.hours + at.minutes, NAGASAKI, colors.card, cx, cy + height * 0.12f - LINE_GAP / 2) }
}
