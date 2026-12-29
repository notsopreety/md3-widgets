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
import org.json.JSONException
import org.json.JSONObject

/**
 * The weather for the city the user typed in the app's settings, from Open-Meteo. Without a
 * city nothing is ever requested, and only the city's name and position are sent.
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

    /** The last report, unless it is too old to be true. */
    fun latest(context: Context): Weather? {
        val prefs = prefs(context)
        val time = prefs.getLong("time", 0)
        if (System.currentTimeMillis() - time > STALE) return null
        cached?.let { (at, weather) -> if (at == time) return weather }
        return try {
            Weather.parse(JSONObject(prefs.getString("report", "")!!), prefs.getString("city", "")!!).also { cached = time to it }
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
        if (query.isEmpty()) return false
        if (!prefs.contains("lat")) {
            val found = get("https://geocoding-api.open-meteo.com/v1/search", "name" to query, "count" to "1")
                .optJSONArray("results")?.optJSONObject(0) ?: return false
            prefs.edit {
                putString("lat", found.getDouble("latitude").toString())
                putString("lon", found.getDouble("longitude").toString())
                putString("city", found.getString("name"))
            }
        }
        val fahrenheit = context.resources.configuration.locales[0].country == "US"
        val report = get(
            "https://api.open-meteo.com/v1/forecast",
            "latitude" to prefs.getString("lat", "")!!, "longitude" to prefs.getString("lon", "")!!,
            "current" to "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,is_day,wind_speed_10m,wind_direction_10m,uv_index",
            "daily" to "sunrise,sunset,temperature_2m_max,temperature_2m_min,weather_code",
            "hourly" to "temperature_2m,weather_code", "timezone" to "auto",
            "temperature_unit" to if (fahrenheit) "fahrenheit" else "celsius",
            "wind_speed_unit" to if (fahrenheit) "mph" else "kmh",
        )
        // The user may have typed another city meanwhile.
        if (city(context) != query) return true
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
        if (WeatherStore.city(context).isNotEmpty()) null
        else Setup(Sym.location_on, R.string.need_city, R.string.need_city_hint, screen = Intent(context, SettingsActivity::class.java))

    override fun missing(context: Context) = Missing(Sym.cloud_off, context.getString(R.string.need_network), Action.REFRESH)

    override fun plan(context: Context, wanted: Boolean) = WebJob.Feed.WEATHER.plan(context, wanted && WeatherStore.city(context).isNotEmpty())
}
