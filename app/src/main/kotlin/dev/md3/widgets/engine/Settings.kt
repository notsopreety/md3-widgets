package dev.md3.widgets.engine

/**
 * One option of a widget. A widget lists its settings, and the settings page, the stored
 * values and the defaults all follow from that list.
 */
sealed interface Setting {
    val key: String
    val label: String
    val group: String
    val visible: (Values) -> Boolean

    class Toggle(
        override val key: String,
        override val label: String,
        val default: Boolean,
        override val group: String = "",
        val hint: String = "",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    class Choice(
        override val key: String,
        override val label: String,
        val default: String,
        /** Stored value to the name shown. */
        val options: List<Pair<String, String>>,
        override val group: String = "",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    class Range(
        override val key: String,
        override val label: String,
        val default: Int,
        val min: Int,
        val max: Int,
        val step: Int,
        override val group: String = "",
        val unit: String = "",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    /** A picture of the user's; stored is the name of the app's own copy. */
    class Photo(
        override val key: String,
        override val label: String,
        override val group: String = "",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    /** One of the installed apps; stored is its launcher activity, see Apps. */
    class App(
        override val key: String,
        override val label: String,
        override val group: String = "This widget",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    /** Someone from the contacts; stored is what [Contact] reads. */
    class Contact(
        override val key: String,
        override val label: String,
        override val group: String = "This widget",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting

    class Input(
        override val key: String,
        override val label: String,
        override val group: String = "",
        override val visible: (Values) -> Boolean = { true },
    ) : Setting
}

/** A contact the user chose, kept with the widget; [photo] is the name of the app's own copy. */
data class Contact(val name: String, val number: String, val photo: String) {
    fun store() = listOf(name, number, photo).joinToString("\n") { it.replace('\n', ' ') }

    companion object {
        fun of(stored: String): Contact? = stored.split('\n').takeIf { it.size == 3 }?.let { (name, number, photo) -> Contact(name, number, photo) }
    }
}

/** Stored values over a schema's defaults. [read] returns null for anything never changed. */
class Values(settings: List<Setting>, private val read: (String) -> Any?) {
    private val byKey = settings.associateBy { it.key }

    /** Off for a setting the widget does not have. */
    fun bool(key: String): Boolean {
        val setting = byKey[key] as? Setting.Toggle ?: return false
        return read(key) as? Boolean ?: setting.default
    }

    fun int(key: String): Int {
        val setting = byKey.getValue(key) as Setting.Range
        return (read(key) as? Int ?: setting.default).coerceIn(setting.min, setting.max)
    }

    /** Of a palette of the user's own. */
    fun hue(): Int = if (byKey["hue"] is Setting.Range) int("hue") else 200

    /** "default" for a setting the widget does not have. */
    fun choice(key: String): String {
        val setting = byKey[key] as? Setting.Choice ?: return "default"
        return (read(key) as? String)?.takeIf { saved -> setting.options.any { it.first == saved } } ?: setting.default
    }

    fun text(key: String): String = read(key) as? String ?: ""

    /** Changes whenever any stored value does: tells one rendered picture from another. */
    fun signature(): List<Any?> = byKey.keys.map(read)
}
