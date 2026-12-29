package dev.md3.widgets.engine

/** What a tap does. The updater turns it into an intent; the drawing code only names it. */
data class Action(val name: String, val value: String = "") {
    constructor(name: String, value: Int) : this(name, value.toString())

    companion object {
        /** Whatever the widget is about: the clock app, the calendar, the player. */
        const val OPEN = "open"
        const val REFRESH = "refresh"
        const val SETTINGS = "settings"
        const val NEW_EVENT = "new_event"

        /** Changes a setting of this very widget: "key=value", or several with ";" between them. */
        const val SET = "set"

        /** A switch of the phone; the value says which. */
        const val SWITCH = "switch"

        /** The player: toggle, previous, next, or "seek:" with a percentage. */
        const val MEDIA = "media"

        /** Changes what the user keeps in the app, such as "water:1"; see Desk. */
        const val DESK = "desk"

        /** The page of the app where such a thing is written: tasks, notes, dates and so on. */
        const val EDIT = "edit"

        /** The dialler with the number in the value. */
        const val DIAL = "dial"

        /** A text message to the number in the value. */
        const val MESSAGE = "message"

        /** An installed app, by its launcher activity. */
        const val APP = "app"

        /** Reads the compass for a few seconds. */
        const val COMPASS = "compass"

        /** An app or a search, by its key in Launches. */
        const val LAUNCH = "launch"

        /** A web address. */
        const val WEB = "web"

        /** Files on the shelf: "add", "share", or an address to open. */
        const val SHELF = "shelf"

        /** Puts the value on the clipboard. */
        const val COPY = "copy"

        /** The translator: "from:codes", "to:codes", "swap:", "clear:" or "speak:". */
        const val TRANSLATE = "translate"

        /** The lamps: "toggle:id", "level:id:percent" or "all". */
        const val LIGHT = "light"

        /** Something only an accessibility service may do; the value says what. */
        const val GLOBAL = "global"
    }
}

/** A part of a widget that answers taps by itself. In design units, relative to the design size. */
data class Zone(val x: Float, val y: Float, val width: Float, val height: Float, val action: Action, val label: String)

/**
 * How often a widget's picture can change by itself. News, such as a new song, redraws it anyway.
 * [NEWS] widgets do not show the time: each minute they are only drawn again if what they show changed.
 */
enum class Pace(val minutes: Int) { NEWS(1), MINUTE(1), QUARTER(15), DAY(24 * 60) }

/** Where a tap on a widget leads, with the name of that choice in its settings. */
enum class Opens(val label: String) {
    CLOCK("Open clock"), WEATHER("Refresh"), CALENDAR("Open calendar"), BATTERY("Open battery usage"), STORAGE("Open device info"),
    BLUETOOTH("Open Bluetooth"), SWITCH("Switch"), PLAYER("Open player"),
    SCREEN("Open Digital Wellbeing"), HEALTH("Open Health Connect"), CONTACTS("Open contacts"), DATES("Edit dates"), TASKS("Edit tasks"), NOTES("Edit notes"),
    MAIL("Open mail"), TRANSLATE("Open translator"), GITHUB("Open GitHub"), ASSISTANT("Open assistant"), SEARCH("Search"),
    APP("Open"), DATA("Open data usage"), COMPASS("Find north"), NOTHING("Nothing"),
}
