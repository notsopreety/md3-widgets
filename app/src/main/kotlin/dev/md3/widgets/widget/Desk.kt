package dev.md3.widgets.widget

import android.content.Context
import androidx.core.content.edit
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Note
import dev.md3.widgets.engine.Occasion
import dev.md3.widgets.engine.Task
import dev.md3.widgets.engine.Tasks
import dev.md3.widgets.engine.Water
import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject

/** What the user keeps in the app itself. All widgets show the same, and it is saved on this phone only. */
object Desk {
    private fun prefs(context: Context) = context.getSharedPreferences("desk", Context.MODE_PRIVATE)

    internal fun <T> list(context: Context, key: String, of: (JSONObject) -> T): List<T> =
        JSONArray(prefs(context).getString(key, "[]")).let { all -> List(all.length()) { of(all.getJSONObject(it)) } }

    internal fun <T> save(context: Context, key: String, all: List<T>, to: (T) -> JSONObject) =
        prefs(context).edit { putString(key, JSONArray(all.map(to)).toString()) }

    // Water

    fun water(context: Context) = Water(JSONObject(prefs(context).getString("water", "{}")!!).let { days ->
        days.keys().asSequence().associate { LocalDate.parse(it) to days.getInt(it) }
    })

    private fun drink(context: Context, glasses: Int) {
        val today = LocalDate.now()
        val days = water(context).days.filterKeys { it > today.minusDays(14) }.toMutableMap()
        days[today] = if (glasses == 0) 0 else ((days[today] ?: 0) + glasses).coerceIn(0, 99)
        prefs(context).edit { putString("water", JSONObject(days.mapKeys { it.key.toString() }).toString()) }
        Updater.news(context, Need.WATER)
    }

    // Days to look forward to

    fun occasions(context: Context) = list(context, "dates") {
        Occasion(it.getLong("id"), it.getString("title"), LocalDate.parse(it.getString("date")), it.getBoolean("yearly"))
    }

    fun saveOccasions(context: Context, all: List<Occasion>) {
        save(context, "dates", all) { JSONObject().put("id", it.id).put("title", it.title).put("date", it.date.toString()).put("yearly", it.yearly) }
        Updater.news(context, Need.OCCASIONS)
    }

    // Tasks

    private class Entry(val task: Task, val done: LocalDate?)

    private fun entries(context: Context) = list(context, "tasks") { json ->
        Entry(
            Task(json.getLong("id"), json.getString("text"), json.optString("due").ifEmpty { null }?.let(LocalDate::parse)),
            json.optString("done").ifEmpty { null }?.let(LocalDate::parse),
        )
    }

    private fun saveEntries(context: Context, all: List<Entry>) {
        // Done tasks are only counted, and only for a day.
        save(context, "tasks", all.filter { it.done == null || it.done == LocalDate.now() }) {
            JSONObject().put("id", it.task.id).put("text", it.task.text).put("due", it.task.due?.toString().orEmpty()).put("done", it.done?.toString().orEmpty())
        }
        Updater.news(context, Need.TASKS)
    }

    fun tasks(context: Context) = entries(context).let { all ->
        Tasks(all.filter { it.done == null }.map { it.task }.sortedBy { it.due ?: LocalDate.MAX }, all.count { it.done == LocalDate.now() })
    }

    /** Adds [task], or changes the one with its id. */
    fun put(context: Context, task: Task) = entries(context).let { all ->
        val new = Entry(task, null)
        saveEntries(context, if (all.any { it.task.id == task.id }) all.map { if (it.task.id == task.id) new else it } else all + new)
    }

    fun finish(context: Context, id: Long) =
        saveEntries(context, entries(context).map { if (it.task.id == id) Entry(it.task, LocalDate.now()) else it })

    // Notes

    fun notes(context: Context) = list(context, "notes") { Note(it.getLong("id"), it.getString("title"), it.getString("text"), it.optBoolean("keep")) }

    fun put(context: Context, note: Note) = notes(context).let { all ->
        saveNotes(context, if (all.any { it.id == note.id }) all.map { if (it.id == note.id) note else it } else listOf(note) + all)
    }

    /** Takes a note that was shared; one [fromKeep] takes the place of the same note shared earlier. */
    fun take(context: Context, title: String, text: String, fromKeep: Boolean) = notes(context).let { all ->
        val old = all.firstOrNull { fromKeep && it.keep && (if (title.isEmpty()) it.text == text else it.title == title) }
        put(context, Note(old?.id ?: System.currentTimeMillis(), title.take(200), text.take(10_000), fromKeep))
    }

    fun drop(context: Context, note: Long) = saveNotes(context, notes(context).filter { it.id != note })

    private fun saveNotes(context: Context, all: List<Note>) {
        save(context, "notes", all) { JSONObject().put("id", it.id).put("title", it.title).put("text", it.text).put("keep", it.keep) }
        Updater.news(context, Need.NOTES)
    }

    // Breaks

    /** When the user last said they took a break. */
    fun pause(context: Context): LocalDateTime? = prefs(context).getString("pause", null)?.let(LocalDateTime::parse)

    /** Does what a tap asks for: "what:how". */
    fun run(context: Context, order: String) {
        val value = order.substringAfter(':')
        when (order.substringBefore(':')) {
            "water" -> drink(context, value.toInt())
            "pause" -> {
                prefs(context).edit { putString("pause", LocalDateTime.now().toString()) }
                Updater.news(context, Need.SCREEN)
            }
            "done" -> finish(context, value.toLong())
            "countdown", "stopwatch", "pomodoro" -> TimerStore.run(context, order.substringBefore(':'), value.split(':'))
        }
    }
}

object WaterSource : Source<Water>(Need.WATER) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = Desk.water(context)
}

object OccasionSource : Source<List<Occasion>>(Need.OCCASIONS) {
    /** What is over is not shown any more. */
    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = LocalDate.now().let { today ->
        Desk.occasions(context).filter { it.days(today) >= 0 }.sortedBy { it.days(today) }
    }
}

object TaskSource : Source<Tasks>(Need.TASKS) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = Desk.tasks(context)
}

object NoteSource : Source<List<Note>>(Need.NOTES) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = Desk.notes(context)
}
