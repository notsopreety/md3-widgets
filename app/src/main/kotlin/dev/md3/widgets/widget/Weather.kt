package dev.md3.widgets.widget

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.core.net.toUri
import dev.md3.widgets.R
import dev.md3.widgets.SettingsActivity
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Weather
import java.io.IOException
import java.util.Locale
import org.json.JSONException
import org.json.JSONObject

/**
 * The weather from Open-Meteo, for the city the user typed or for where the phone is. Until they
 * chose one of the two nothing is ever requested, and only the city's name or a position rounded
 * to about a kilometre is sent.
 */
object WeatherStore {
    private const val STALE = 6 * 60 * 60 * 1000L

    private fun prefs(context: Context) = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    fun city(context: Context): String = prefs(context).getString("query", "")!!

    fun setCity(context: Context, city: String) {
        if (city.trim() == city(context)) return
        prefs(context).edit { clear().putString("query", city.trim()) }
        Sources.plan(context)
    }

    /** Whether the weather follows the phone instead of [city]. */
    fun follows(context: Context) = prefs(context).getBoolean("follow", false) && Place.allowed(context)

    fun follow(context: Context, on: Boolean) {
        if (on == follows(context)) return
        val city = city(context)
        prefs(context).edit { clear().putString("query", city).putBoolean("follow", on) }
        Sources.plan(context)
    }

    /** Whether there is a place to ask about. */
    fun ready(context: Context) = follows(context) || city(context).isNotEmpty()

    /** When the last report came. */
    fun time(context: Context) = prefs(context).getLong("time", 0)

    /** After a change of units: the next report has the new ones. */
    fun forget(context: Context) = prefs(context).edit { putLong("time", 0) }

    /** Remembers where the phone is. False if that is not known, now or from before. */
    private fun locate(context: Context): Boolean {
        val prefs = prefs(context)
        val here = Place.find(context) ?: return prefs.contains("lat")
        // About a kilometre: enough for the weather, and no one's address.
        val lat = String.format(Locale.ROOT, "%.2f", here.latitude)
        val lon = String.format(Locale.ROOT, "%.2f", here.longitude)
        if (lat == prefs.getString("lat", "") && lon == prefs.getString("lon", "") && prefs.getString("city", "") != "") return true
        val name = Place.name(context, here.latitude, here.longitude)
        prefs.edit {
            putString("lat", lat)
            putString("lon", lon)
            putString("city", name.orEmpty())
        }
        return true
    }

    /** The last report, unless it is too old to be true. */
    fun latest(context: Context): Weather? {
        val prefs = prefs(context)
        val time = prefs.getLong("time", 0)
        if (System.currentTimeMillis() - time > STALE) return null
        cached?.let { (at, weather) -> if (at == time) return weather }
        return try {
            Weather.parse(JSONObject(prefs.getString("report", "")!!), prefs.getString("city", "")!!.ifEmpty { context.getString(R.string.here) }).also { cached = time to it }
        } catch (_: JSONException) {
            null
        }
    }

    /** The parsed report and when it came, so a redraw does not read it again. */
    @Volatile
    private var cached: Pair<Long, Weather>? = null

    /** Fetches and saves a report. Returns false if no such city exists. Call off the main thread. */
    @Throws(IOException::class, JSONException::class)
    fun fetch(context: Context): Boolean {
        val prefs = prefs(context)
        val query = city(context)
        val follows = follows(context)
        if (follows) {
            if (!locate(context)) throw IOException("No location")
        } else if (query.isEmpty()) return false
        else if (!prefs.contains("lat")) {
            val found = get("https://geocoding-api.open-meteo.com/v1/search", "name" to query, "count" to "1")
                .optJSONArray("results")?.optJSONObject(0) ?: return false
            prefs.edit {
                putString("lat", found.getDouble("latitude").toString())
                putString("lon", found.getDouble("longitude").toString())
                putString("city", found.getString("name"))
            }
        }
        val fahrenheit = when (Config.units(context)) {
            Config.Units.AUTO -> context.resources.configuration.locales[0].country in listOf("US", "LR", "BS", "BZ", "KY", "PW", "FM", "MH")
            else -> Config.units(context) == Config.Units.FAHRENHEIT
        }
        val report = get(
            "https://api.open-meteo.com/v1/forecast",
            "latitude" to prefs.getString("lat", "")!!, "longitude" to prefs.getString("lon", "")!!,
            "current" to "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,is_day,wind_speed_10m,wind_direction_10m,uv_index,visibility",
            "daily" to "sunrise,sunset,temperature_2m_max,temperature_2m_min,weather_code",
            "hourly" to "temperature_2m,weather_code,precipitation_probability", "timezone" to "auto",
            "temperature_unit" to if (fahrenheit) "fahrenheit" else "celsius",
            "wind_speed_unit" to if (fahrenheit) "mph" else "kmh",
        )
        // The user may have typed another city meanwhile.
        if (city(context) != query || follows(context) != follows) return true
        Weather.parse(report, "") // Throws on anything unusable, before it replaces a good report.
        prefs.edit {
            putString("report", report.toString())
            putLong("time", System.currentTimeMillis())
        }
        return true
    }

    private fun get(address: String, vararg query: Pair<String, String>) =
        JSONObject(web(address.toUri().buildUpon().apply { query.forEach { (k, v) -> appendQueryParameter(k, v) } }.build().toString()))
}

object WeatherSource : Source<Weather>(Need.WEATHER) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = WeatherStore.latest(context)

    override fun setup(context: Context) =
        if (WeatherStore.ready(context)) null
        else Setup(Sym.location_on, R.string.need_city, R.string.need_city_hint, screen = Intent(context, SettingsActivity::class.java))

    override fun missing(context: Context) = Missing(Sym.cloud_off, context.getString(R.string.need_network), Action.REFRESH)

    override fun plan(context: Context, wanted: Boolean) = WebJob.Feed.WEATHER.plan(context, wanted && WeatherStore.ready(context))
}
