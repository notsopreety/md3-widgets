package dev.md3.widgets.engine

// Short names for what every widget file writes over and over: settings and text styles.

/** The heading over the settings only this widget has. */
private const val OWN = "This widget"

fun toggle(key: String, label: String, default: Boolean = true, group: String = OWN, visible: (Values) -> Boolean = { true }) =
    Setting.Toggle(key, label, default, group, visible = visible)

fun choice(
    key: String, label: String, default: String, vararg options: Pair<String, String>,
    group: String = OWN, visible: (Values) -> Boolean = { true },
) = Setting.Choice(key, label, default, options.toList(), group, visible)

fun range(
    key: String, label: String, default: Int, min: Int, max: Int, step: Int, unit: String = "",
    group: String = OWN, visible: (Values) -> Boolean = { true },
) = Setting.Range(key, label, default, min, max, step, group, unit, visible)

/** Text as the shell writes it when a widget sets nothing: weight 450, fully round. */
fun plain(size: Float, bold: Boolean = false) = Type(size, 450, 100, 100, bold = bold)

/** The shell drops all axes from texts that are only digits. */
fun digits(size: Float, bold: Boolean = false) = Type(size, bold = bold)

fun mono(size: Float, spacing: Float = 0f) = Type(size, family = Family.MONO, spacing = spacing)
