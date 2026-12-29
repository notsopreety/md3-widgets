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
    val group: String,
    val width: Float = 240f,
    val height: Float = 240f,
    own: List<Setting> = emptyList(),
    /** What the picture shows besides the time, so the updater only reads what it needs. */
    val usesWeather: Boolean = false,
    val usesStatus: Boolean = false,
    /** Room around the design size for light that spills over the edge. */
    val bleed: Float = 0f,
    /** For widgets whose size follows their content or settings. */
    val extent: (Pen.() -> Extent)? = null,
    val second: (Pen.() -> SecondHand?)? = null,
    /** Common settings that would change nothing on this widget. */
    without: Set<String> = emptySet(),
    val draw: Pen.() -> Unit,
) {
    val settings: List<Setting> = own + Common.filter { it.key !in without }

    companion object {
        /** For clocks that are only text on the wallpaper. */
        val BACKGROUND = setOf("tint", "tintOpacity")

        /** What every widget has, as in the shell. */
        val Common = listOf(
            Setting.Choice("scheme", "Colours", "default", Palettes.schemes, "Appearance"),
            Setting.Choice(
                "theme", "Light or dark", "system",
                listOf("system" to "System", "light" to "Light", "dark" to "Dark"), "Appearance",
            ),
            Setting.Toggle("tint", "See-through background", false, "Appearance"),
            Setting.Range("tintOpacity", "Background opacity", 55, 0, 100, 5, "Appearance", "%") { it.bool("tint") },
            Setting.Toggle("shadow", "Shadow", false, "Appearance"),
            Setting.Range("scale", "Size", 100, 50, 100, 5, "Appearance", "%"),
            Setting.Choice(
                "tap", "When tapped", "clock",
                listOf("clock" to "Open clock", "settings" to "Customise", "none" to "Nothing"), "Behaviour",
            ),
        )
    }
}
