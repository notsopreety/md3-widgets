package dev.md3.widgets.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import dev.md3.widgets.engine.Weather
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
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
        WeatherJob.plan(context)
    }

    /** The last report, unless it is too old to be true. */
    fun latest(context: Context): Weather? {
        val prefs = prefs(context)
        if (System.currentTimeMillis() - prefs.getLong("time", 0) > STALE) return null
        return Weather(
            prefs.getString("city", "")!!, prefs.getInt("temperature", 0), prefs.getString("icon", "cloudy")!!,
            prefs.getInt("sunrise", 0), prefs.getInt("sunset", 0),
        )
    }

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
            "current" to "temperature_2m,weather_code,is_day", "daily" to "sunrise,sunset", "forecast_days" to "1",
            "timezone" to "auto", "temperature_unit" to if (fahrenheit) "fahrenheit" else "celsius",
        )
        // The user may have typed another city meanwhile.
        if (city(context) != query) return true
        val now = report.getJSONObject("current")
        val day = report.getJSONObject("daily")
        fun minutes(key: String) = LocalDateTime.parse(day.getJSONArray(key).getString(0)).let { it.hour * 60 + it.minute }
        prefs.edit {
            putInt("temperature", Math.round(now.getDouble("temperature_2m")).toInt())
            putString("icon", icon(now.getInt("weather_code"), now.getInt("is_day") == 1))
            putInt("sunrise", minutes("sunrise"))
            putInt("sunset", minutes("sunset"))
            putLong("time", System.currentTimeMillis())
        }
        return true
    }

    /** WMO weather codes to the names of the shell's icons. */
    private fun icon(code: Int, day: Boolean): String {
        val part = if (day) "day" else "night"
        return when (code) {
            0 -> "clear_$part"
            1 -> "mostly_clear_$part"
            2 -> "partly_cloudy_$part"
            45, 48 -> "haze_fog_dust_smoke"
            51, 53, 55 -> "drizzle"
            56, 57, 66, 67 -> "icy"
            61, 63, 80, 81 -> "showers_rain"
            65, 82 -> "heavy_rain"
            71, 73, 77, 85 -> "showers_snow"
            75, 86 -> "heavy_snow"
            95, 96, 99 -> "isolated_thunderstorms"
            else -> "cloudy"
        }
    }

    private fun get(address: String, vararg query: Pair<String, String>): JSONObject {
        val uri = Uri.parse(address).buildUpon().apply { query.forEach { (k, v) -> appendQueryParameter(k, v) } }.build()
        val connection = URL(uri.toString()).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        try {
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}

/** Fetches the weather about once an hour, while a widget that shows it is placed. */
class WeatherJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            var retry = false
            try {
                WeatherStore.fetch(this)
                Updater.refresh(this, { _, spec -> spec.usesWeather })
            } catch (e: IOException) {
                Log.i("WeatherJob", "No weather: ${e.message}")
                retry = true
            } catch (e: JSONException) {
                Log.w("WeatherJob", "Unexpected answer", e)
            }
            jobFinished(params, retry)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    companion object {
        private const val ID = 1

        /** Starts or stops the hourly job to match what is placed. Cheap when nothing changed. */
        fun plan(context: Context) {
            val app = context.applicationContext
            val jobs = app.getSystemService(JobScheduler::class.java)
            val wanted = WeatherStore.city(app).isNotEmpty() && Updater.placed(app).values.any { it.usesWeather }
            val planned = jobs.getPendingJob(ID) != null
            if (wanted && !planned) {
                jobs.schedule(
                    JobInfo.Builder(ID, ComponentName(app, WeatherJob::class.java))
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPeriodic(60 * 60 * 1000L)
                        .build(),
                )
            } else if (!wanted && planned) {
                jobs.cancel(ID)
            }
        }
    }
}
