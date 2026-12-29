package dev.md3.widgets.engine

/** What a tap does. The updater turns it into an intent; the drawing code only names it. */
data class Action(val name: String, val value: String = "") {
    companion object {
        /** Whatever the widget is about: the clock app, the calendar, the player. */
        const val OPEN = "open"
        const val REFRESH = "refresh"
        const val SETTINGS = "settings"
        const val NEW_EVENT = "new_event"
    }
}

/** A part of a widget that answers taps by itself. In design units, relative to the design size. */
data class Zone(val x: Float, val y: Float, val width: Float, val height: Float, val action: Action, val label: String)

/** How often a widget's picture can change by itself. News, such as a new song, redraws it anyway. */
enum class Pace(val minutes: Int) { MINUTE(1), QUARTER(15), DAY(24 * 60) }

/** What a widget shows besides the time. Only what the placed widgets need is ever read. */
enum class Need { WEATHER, STATUS, AGENDA }

/** Where a tap on a widget leads, with the name of that choice in its settings. */
enum class Opens(val label: String) { CLOCK("Open clock"), WEATHER("Refresh"), CALENDAR("Open calendar") }
