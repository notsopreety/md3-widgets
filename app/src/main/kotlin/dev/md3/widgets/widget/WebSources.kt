package dev.md3.widgets.widget

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.edit
import androidx.core.net.toUri
import dev.md3.widgets.DeskActivity
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Contributions
import dev.md3.widgets.engine.Light
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Translation
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A year on GitHub, from the public profile page. No account and no key is needed. */
object GithubSource : Source<Contributions>(Need.GITHUB) {
    private fun prefs(context: Context) = context.getSharedPreferences("github", Context.MODE_PRIVATE)

    fun login(context: Context) = prefs(context).getString("login", "")!!

    fun setLogin(context: Context, login: String) = prefs(context).edit { clear().putString("login", login.trim().removePrefix("@")) }

    override fun setup(context: Context) =
        if (login(context).isNotEmpty()) null else Setup(Sym.commit, R.string.need_github, R.string.need_github_hint, screen = DeskActivity.intent(context, "github"))

    override fun missing(context: Context) = Missing(Sym.cloud_off, context.getString(R.string.no_answer), Action.REFRESH)

    override fun plan(context: Context, wanted: Boolean) = WebJob.Feed.GITHUB.plan(context, wanted && login(context).isNotEmpty())

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Contributions? {
        val prefs = prefs(context)
        val days = prefs.getString("days", null) ?: return null
        return Contributions(login(context), days.split(',').map(String::toInt), LocalDate.parse(prefs.getString("until", null)))
    }

    fun fetch(context: Context) {
        val login = login(context).ifEmpty { return }
        val days = parse(web("https://github.com/users/${Uri.encode(login)}/contributions"))
        if (days.isEmpty()) throw IOException("No contributions on the page")
        prefs(context).edit { putString("days", days.values.joinToString(",")).putString("until", days.lastKey().toString()) }
    }

    private val CELL = Regex("""<td[^>]*\bdata-date="([\d-]+)"[^>]*>""")
    private val ID = Regex("""\bid="([^"]+)"""")
    private val TIP = Regex("""<tool-tip[^>]*\bfor="([^"]+)"[^>]*>\s*([\d,]+|No) contribution""")

    /** Each day is a table cell; how many contributions it had stands in the tooltip for it. */
    internal fun parse(page: String): java.util.TreeMap<LocalDate, Int> {
        val counts = TIP.findAll(page).associate { it.groupValues[1] to (it.groupValues[2].replace(",", "").toIntOrNull() ?: 0) }
        return CELL.findAll(page).associateTo(java.util.TreeMap()) { cell ->
            LocalDate.parse(cell.groupValues[1]) to (ID.find(cell.value)?.let { counts[it.groupValues[1]] } ?: 0)
        }
    }
}

/**
 * The lamps of a Home Assistant in the user's home, through its own interface. Android has none
 * that would let a widget see smart devices.
 */
object LightSource : Source<List<Light>>(Need.LIGHTS) {
    private val net = Executors.newSingleThreadExecutor()

    /** Its own file, so that the key is easy to leave out of backups. */
    private fun prefs(context: Context) = context.getSharedPreferences("home", Context.MODE_PRIVATE)

    fun address(context: Context) = prefs(context).getString("address", "")!!
    fun token(context: Context) = prefs(context).getString("token", "")!!

    fun connect(context: Context, address: String, token: String) = prefs(context).edit {
        clear().putString("address", address.trim().trimEnd('/').let { if (it.isEmpty() || "://" in it) it else "http://$it" }).putString("token", token.trim())
    }

    private fun ready(context: Context) = address(context).isNotEmpty() && token(context).isNotEmpty()

    override fun setup(context: Context) =
        if (ready(context)) null else Setup(Sym.home_iot_device, R.string.need_home, R.string.need_home_hint, screen = DeskActivity.intent(context, "home"))

    override fun missing(context: Context) = Missing(Sym.cloud_off, context.getString(R.string.no_answer), Action.REFRESH)

    override fun plan(context: Context, wanted: Boolean) = WebJob.Feed.LIGHTS.plan(context, wanted && ready(context))

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): List<Light>? =
        prefs(context).getString("states", null)?.let { parse(JSONArray(it)) }

    private fun call(context: Context, path: String, body: JSONObject? = null) =
        web(address(context) + "/api/" + path, mapOf("Authorization" to "Bearer ${token(context)}", "Content-Type" to "application/json"), body?.toString())

    fun fetch(context: Context) {
        if (!ready(context)) return
        val all = JSONArray(call(context, "states"))
        val lights = JSONArray()
        for (i in 0 until all.length()) all.getJSONObject(i).let { if (it.getString("entity_id").startsWith("light.")) lights.put(it) }
        prefs(context).edit { putString("states", lights.toString()) }
    }

    internal fun parse(all: JSONArray) = List(all.length()) { i ->
        val state = all.getJSONObject(i)
        val about = state.optJSONObject("attributes") ?: JSONObject()
        val id = state.getString("entity_id")
        val on = state.optString("state") == "on"
        val rgb = about.optJSONArray("rgb_color")
        val warm = about.optJSONArray("supported_color_modes")?.length() == 1 && rgb == null
        Light(
            id, about.optString("friendly_name", id.substringAfter('.')), on,
            if (!on) 0f else if (about.isNull("brightness")) 1f else about.getInt("brightness") / 255f,
            if (rgb != null && rgb.length() == 3) Color.rgb(rgb.getInt(0), rgb.getInt(1), rgb.getInt(2)) else if (warm) 0xFFFFD9A0.toInt() else 0xFFFFE9CC.toInt(),
            state.optString("state") != "unavailable",
        )
    }.sortedByDescending { it.online }

    /** Runs a tap: "toggle:id", "level:id:percent" or "all". */
    fun run(context: Context, order: String, done: () -> Unit) {
        val app = context.applicationContext
        net.execute {
            try {
                val (what, id, value) = (order + "::").split(':')
                val lights = read(app, emptyList()).orEmpty()
                when (what) {
                    "level" -> call(app, "services/light/turn_on", JSONObject().put("entity_id", id).put("brightness_pct", value.toInt()))
                    "all" -> call(app, "services/light/turn_" + if (lights.any { it.on }) "off" else "on", JSONObject().put("entity_id", JSONArray(lights.map { it.id })))
                    else -> call(app, "services/light/toggle", JSONObject().put("entity_id", id))
                }
                fetch(app)
            } catch (_: IOException) {
                // The widget keeps showing what it last knew.
            } catch (_: JSONException) {
            } finally {
                Updater.news(app, Need.LIGHTS, done = done)
            }
        }
    }

}

/**
 * Translates what the user types into the translator's page, and nothing else, with MyMemory: it is
 * free, needs no key and allows such use. The shell's own way, Google's website, turns apps away.
 */
object TranslationSource : Source<Translation>(Need.TRANSLATION) {
    private fun prefs(context: Context) = context.getSharedPreferences("translator", Context.MODE_PRIVATE)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = prefs(context).run {
        Translation(
            getString("from", "auto")!!, getString("to", null) ?: "en", getString("text", "")!!, getString("result", "")!!, getString("found", "")!!, getBoolean("failed", false),
        )
    }

    fun save(context: Context, new: Translation) {
        prefs(context).edit {
            putString("from", new.from).putString("to", new.to).putString("text", new.text).putString("result", new.result)
            putString("found", new.found).putBoolean("failed", new.failed)
        }
        Updater.news(context, Need.TRANSLATION)
    }

    /** Asks for the translation of [what] and saves it. Blocks. */
    fun translate(context: Context, what: Translation): Translation {
        val new = if (what.text.isBlank()) what.copy(result = "", found = "", failed = false) else try {
            val query = "https://api.mymemory.translated.net/get".toUri().buildUpon().appendQueryParameter("q", what.text)
                .appendQueryParameter("langpair", (if (what.from == "auto") "Autodetect" else what.from) + "|" + what.to).build()
            val answer = JSONObject(web(query.toString()))
            // Its errors come as a "translation" of their own, told apart only by the status.
            if (answer.optInt("responseStatus") != 200) throw IOException(answer.optString("responseDetails"))
            val data = answer.getJSONObject("responseData")
            what.copy(result = data.getString("translatedText"), found = data.optString("detectedLanguage"), failed = false)
        } catch (_: IOException) {
            what.copy(failed = true)
        } catch (_: JSONException) {
            what.copy(failed = true)
        }
        return new.also { save(context, it) }
    }

    /** Runs a tap: "from:codes" or "to:codes" with the languages to go through, "swap:", "clear:" or "speak:". */
    fun run(context: Context, order: String, done: () -> Unit) {
        val old = read(context, emptyList())
        val codes = order.substringAfter(':').split('+')
        fun after(code: String, all: List<String>) = all[(all.indexOf(code) + 1) % all.size]
        val new = when (order.substringBefore(':')) {
            "from" -> old.copy(from = after(old.from, listOf("auto") + codes))
            "to" -> old.copy(to = after(old.to, codes).let { if (it == old.from) after(it, codes) else it })
            "clear" -> old.copy(text = "")
            "speak" -> return speak(context.applicationContext, old, done)
            else -> (if (old.from == "auto") old.found else old.from).ifEmpty { return done() }
                .let { old.copy(from = old.to, to = it, text = old.result.ifEmpty { old.text }) }
        }
        net.execute { translate(context.applicationContext, new); done() }
    }

    /** Reads the translation aloud with the phone's own voice. */
    private fun speak(context: Context, what: Translation, done: () -> Unit) {
        var voice: TextToSpeech? = null
        voice = TextToSpeech(context) { status ->
            val ready = voice.takeIf { status == TextToSpeech.SUCCESS && it != null }
            ready?.language = Locale.forLanguageTag(what.to)
            ready?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) = ready.shutdown()

                @Deprecated("Still abstract")
                override fun onError(id: String) = ready.shutdown()
            })
            ready?.speak(what.result, TextToSpeech.QUEUE_FLUSH, null, "translation") ?: voice?.shutdown()
            done()
        }
    }

    private val net = Executors.newSingleThreadExecutor()
}
