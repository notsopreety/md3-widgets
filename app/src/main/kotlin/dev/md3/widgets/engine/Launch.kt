package dev.md3.widgets.engine

/** What the search and action widgets can open. The app knows how, see Launches. */
enum class Launch(val key: String, val label: String, val symbol: Char) {
    SEARCH("search", "Search", Sym.search), LENS("lens", "Google Lens", Sym.center_focus_strong), ASSISTANT("assistant", "Assistant", Sym.auto_awesome),
    VOICE("voice", "Voice search", Sym.mic), SONG("music_rec", "Name a song", Sym.music_note), TRANSLATOR("translator", "Translator", Sym.translate),
    NOTES("notes", "Notes", Sym.sticky_note_2), TASKS("tasks", "Tasks", Sym.task_alt), CAMERA("camera", "Camera", Sym.photo_camera),
    FILES("files", "Files", Sym.folder), MUSIC("music", "Music", Sym.play_circle), PHONE("phone", "Phone", Sym.call), MAIL("mail", "Mail", Sym.mail),
    MAPS("maps", "Maps", Sym.map), CALCULATOR("calculator", "Calculator", Sym.calculate), WALLPAPERS("wallpapers", "Wallpapers", Sym.wallpaper),
    SETTINGS("settings", "Settings", Sym.settings), SCREENSHOT("screenshot", "Screenshot", Sym.screenshot_region);

    val action get() = if (this == SCREENSHOT) Action(Action.GLOBAL, "screenshot") else Action(Action.LAUNCH, key)

    companion object {
        private val options = entries.map { it.key to it.label }.toTypedArray()

        /** A setting that lets the user pick one. */
        fun setting(key: String, label: String, default: Launch) = choice(key, label, default.key, *options)

        fun of(key: String) = entries.first { it.key == key }
    }
}
