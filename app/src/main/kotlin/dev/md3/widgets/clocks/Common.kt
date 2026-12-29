package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.toggle

/*
 * Every file here is a port of clock widgets from ii-p3drovfx (GPL-3.0). Numbers are the
 * original design units; the original's name is given above each clock.
 */

internal val BACKGROUND = listOf(
    toggle("showBackground", "Card background"),
    toggle("textShadow", "Text shadow without card") { !it.bool("showBackground") },
)

/** The card of the type clocks; without it the content can cast a soft shadow of its own. */
internal fun Pen.frame(content: () -> Unit) {
    if (set.bool("showBackground")) {
        card()
        content()
    } else {
        shadowed(set.bool("textShadow"), radius = 16f, dy = 2f, alpha = 0.24f, block = content)
    }
}

internal val Pen.partIcon: Char
    get() = when {
        at.hour24 < 5 || at.hour24 >= 21 -> Sym.dark_mode
        at.hour24 < 12 -> Sym.wb_twilight
        at.hour24 < 18 -> Sym.wb_sunny
        else -> Sym.partly_cloudy_night
    }
