package dev.md3.widgets.engine

/** A width and height in design units. */
data class Extent(val width: Float, val height: Float)

/** A second hand, drawn once and turned by the launcher. See SecondHand.kt. */
class SecondHand(val cx: Float, val cy: Float, val reach: Float, val thickness: Float, val draw: Pen.() -> Unit)

/**
 * One widget of the library. Everything else — gallery card, settings page, launcher entry,
 * preview — is derived from this.
 *
 * [id] is the shell's name for the widget and must never change: saved settings hang on it.
 */
class WidgetSpec(
    val id: String,
    val name: String,
    /** A heading inside its category; only the clocks are many enough to need one. */
    val group: String = "",
    val width: Float = 240f,
    val height: Float = 240f,
    own: List<Setting> = emptyList(),
    val needs: Set<Need<*>> = emptySet(),
    /** The one thing without which there is nothing to draw; the user is told how to supply it. */
    val requires: Need<*>? = null,
    val pace: Pace = Pace.MINUTE,
    val opens: Opens = Opens.CLOCK,
    /** Room around the design size for light that spills over the edge. */
    val bleed: Float = 0f,
    /** For widgets whose size follows their content or settings. */
    val extent: (Pen.() -> Extent)? = null,
    val second: (Pen.() -> SecondHand?)? = null,
    /** What it does with a tile of another shape. */
    val flow: Flow = Flow.SPREAD,
    /** Whether its texts get larger in a tile with room; not where they already take the full width. */
    val grows: Boolean = true,
    /** Common settings that would change nothing on this widget. */
    without: Set<String> = emptySet(),
    val draw: Pen.() -> Unit,
) {
    val settings: List<Setting> = own + Common.filter { it.key !in without && (it.key != "fit" || flow != Flow.WHOLE) } + Setting.Choice(
        "tap", "When tapped", if (opens == Opens.NOTHING) Action.SETTINGS else Action.OPEN,
        listOfNotNull(
            (Action.OPEN to opens.label).takeIf { opens != Opens.NOTHING }, (Action.REFRESH to "Refresh").takeIf { opens == Opens.WEATHER },
            // Where the whole widget is made of buttons there is nothing left to tap.
            (Action.OTHER to "Open an app").takeIf { opens != Opens.SWITCH && opens != Opens.APP }, Action.SETTINGS to "Customise", "none" to "Nothing",
        ), "Behaviour",
    ) + listOfNotNull(Setting.App(Action.OTHER_APP, "App to open", "Behaviour") { it.choice("tap") == Action.OTHER }.takeIf { opens != Opens.SWITCH && opens != Opens.APP })

    companion object {
        /** For clocks that are only text on the wallpaper. */
        val BACKGROUND = setOf("tint", "tintOpacity")

        /** What every widget has, as in the shell. */
        val Common = listOf(
            Setting.Choice("palette", "Palette", "auto", Tint.options, "Appearance"),
            Setting.Range("hue", "Hue", 200, 0, 350, 10, "Appearance", "°") { it.choice("palette") == Tint.CUSTOM },
            Setting.Choice("scheme", "Colours", "default", Palettes.schemes, "Appearance"),
            Setting.Choice(
                "theme", "Light or dark", "system",
                listOf("system" to "System", "light" to "Light", "dark" to "Dark"), "Appearance",
            ),
            Setting.Toggle("glass", "Liquid glass", false, "Appearance"),
            Setting.Range("clear", "Clearness", 70, 10, 100, 10, "Appearance", "%") { it.bool("glass") },
            Setting.Range("blur", "Blur radius", 2, 0, 30, 1, "Appearance", " dp") { it.bool("glass") },
            Setting.Range("bendHeight", "Refraction height", 24, 4, 60, 2, "Appearance", " dp") { it.bool("glass") },
            Setting.Range("bend", "Refraction amount", 52, 0, 120, 4, "Appearance", " dp") { it.bool("glass") },
            Setting.Range("prism", "Chromatic aberration", 50, 0, 100, 5, "Appearance", "%") { it.bool("glass") },
            Setting.Toggle("fluid", "Ripple when tapped", true, "Appearance", visible = { it.bool("glass") }),
            Setting.Range("shift", "Part of a wide wallpaper", 50, 0, 100, 5, "Appearance", "%") { it.bool("glass") },
            Setting.Toggle("tint", "See-through background", false, "Appearance", visible = { !it.bool("glass") }),
            Setting.Range("tintOpacity", "Background opacity", 55, 0, 100, 5, "Appearance", "%") { it.bool("tint") && !it.bool("glass") },
            Setting.Toggle("shadow", "Shadow", false, "Appearance"),
            Setting.Choice("fit", "In its tile", "fill", listOf("fill" to "Fills it", "keep" to "Keeps its shape"), "Appearance"),
            Setting.Range("scale", "Size", 100, 50, 100, 5, "Appearance", "%"),
        )
    }
}
