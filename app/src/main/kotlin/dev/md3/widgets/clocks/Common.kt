package dev.md3.widgets.clocks

import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.Values

/*
 * Every file here is a port of clock widgets from ii-p3drovfx (GPL-3.0). Numbers are the
 * original design units; the original's name is given above each clock.
 */

internal const val CLOCK = "Clock"

internal fun toggle(key: String, label: String, default: Boolean = true, group: String = CLOCK, visible: (Values) -> Boolean = { true }) =
    Setting.Toggle(key, label, default, group, visible = visible)

internal fun choice(
    key: String, label: String, default: String, vararg options: Pair<String, String>,
    group: String = CLOCK, visible: (Values) -> Boolean = { true },
) = Setting.Choice(key, label, default, options.toList(), group, visible)

internal fun range(
    key: String, label: String, default: Int, min: Int, max: Int, step: Int, unit: String = "",
    group: String = CLOCK, visible: (Values) -> Boolean = { true },
) = Setting.Range(key, label, default, min, max, step, group, unit, visible)

/** Text as the shell writes it when a widget sets nothing: weight 450, fully round. */
internal fun plain(size: Float, bold: Boolean = false) = Type(size, 450, 100, 100, bold = bold)

/** The shell drops all axes from texts that are only digits. */
internal fun digits(size: Float, bold: Boolean = false) = Type(size, bold = bold)

internal fun mono(size: Float, spacing: Float = 0f) = Type(size, family = Family.MONO, spacing = spacing)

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
        at.hour24 < 5 || at.hour24 >= 21 -> '\uE51C' // dark_mode
        at.hour24 < 12 -> '\uE1C6' // wb_twilight
        at.hour24 < 18 -> '\uE430' // wb_sunny
        else -> '\uEA46' // nights_stay
    }
