package dev.md3.widgets.engine

/** What the search and action widgets can open. The app knows how, see Launches. */
enum class Launch(val key: String, val label: String, val symbol: Char) {
    SEARCH("search", "Search", Sym.search), LENS("lens", "Google Lens", Sym.center_focus_strong), ASSISTANT("assistant", "Your AI", Sym.auto_awesome),
    VOICE("voice", "Voice search", Sym.mic), SONG("music_rec", "Name a song", Sym.music_note), TRANSLATOR("translator", "Translator", Sym.translate),
    GEMINI("gemini", "Gemini", Sym.auto_awesome), CHATGPT("chatgpt", "ChatGPT", Sym.auto_awesome), CLAUDE("claude", "Claude", Sym.auto_awesome),
    PERPLEXITY("perplexity", "Perplexity", Sym.auto_awesome), AI_MODE("ai_mode", "Google AI Mode", Sym.auto_awesome),
    NOTES("notes", "Notes", Sym.sticky_note_2), TASKS("tasks", "Tasks", Sym.task_alt), CAMERA("camera", "Camera", Sym.photo_camera),
    FILES("files", "Files", Sym.folder), MUSIC("music", "Music", Sym.play_circle), PHONE("phone", "Phone", Sym.call), MAIL("mail", "Mail", Sym.mail),
    MAPS("maps", "Maps", Sym.map), CALCULATOR("calculator", "Calculator", Sym.calculate), WALLPAPERS("wallpapers", "Wallpapers", Sym.wallpaper),
    WEATHER("weather", "Weather", Sym.partly_cloudy_day), HEALTH("health", "Health", Sym.monitor_heart), CLOCK("clock", "Clock", Sym.schedule),
    CALENDAR("calendar", "Calendar", Sym.calendar_month), PHOTOS("photos", "Photos", Sym.photo_library),
    SETTINGS("settings", "Settings", Sym.settings), SCREENSHOT("screenshot", "Screenshot", Sym.screenshot_region);

    val action get() = if (this == SCREENSHOT) Action(Action.GLOBAL, "screenshot") else Action(Action.LAUNCH, key)

    /** One that answers questions. */
    val thinks get() = symbol == Sym.auto_awesome

    companion object {
        private val options = entries.map { it.key to it.label }.toTypedArray()

        /** A setting that lets the user pick one. */
        fun setting(key: String, label: String, default: Launch) = choice(key, label, default.key, *options)

        /** The same for widgets that only ask questions. */
        fun mind(key: String, label: String = "Ask", default: Launch = ASSISTANT) = choice(key, label, default.key, *entries.filter { it.thinks }.map { it.key to it.label }.toTypedArray())

        fun of(key: String) = entries.first { it.key == key }
    }
}
