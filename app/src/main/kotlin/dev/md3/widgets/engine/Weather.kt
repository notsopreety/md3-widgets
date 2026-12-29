package dev.md3.widgets.engine

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import org.json.JSONException
import org.json.JSONObject

/** One report. Temperatures are whole degrees in the user's unit; times are minutes after midnight. */
data class Weather(
    val city: String,
    val temperature: Int,
    val feels: Int,
    /** "°C" or "°F". */
    val unit: String,
    val sky: Sky,
    val day: Boolean,
    /** "62%". */
    val humidity: String,
    /** "14 km/h". */
    val wind: String,
    /** Where the wind comes from, in degrees. */
    val windFrom: Float,
    val uv: Int,
    val sunrise: Int,
    val sunset: Int,
    /** Every third hour of today and tomorrow. */
    val hours: List<Hour>,
    val days: List<Day>,
    /** How far one can see, in metres; null when the report does not say. */
    val visibility: Int? = null,
    /** How likely rain or snow is in this hour, in percent; null when the report does not say. */
    val rain: Int? = null,
) {
    data class Hour(val hour: Int, val temperature: Int, val sky: Sky)
    data class Day(val date: LocalDate, val low: Int, val high: Int, val sky: Sky)

    /** The temperature at which the air would let go of its water, by the Magnus formula. */
    val dew: Int? get() {
        val wet = humidity.removeSuffix("%").toIntOrNull()?.takeIf { it > 0 } ?: return null
        val celsius = if (unit == "°F") (temperature - 32) / 1.8 else temperature.toDouble()
        val gamma = ln(wet / 100.0) + 17.62 * celsius / (243.12 + celsius)
        val dew = 243.12 * gamma / (17.62 - gamma)
        return (if (unit == "°F") dew * 1.8 + 32 else dew).roundToInt()
    }

    /** Name of a picture in assets/weather. */
    val icon get() = sky.icon(day)

    /** The slots from now on. The shell keeps the running one, hence the two hours. */
    fun ahead(hour: Int): List<Hour> = hours.drop(maxOf(0, hours.indexOfFirst { it.hour + 2 >= hour }))

    companion object {
        /** Reads an answer of api.open-meteo.com. */
        @Throws(JSONException::class)
        fun parse(report: JSONObject, city: String): Weather {
            val now = report.getJSONObject("current")
            val daily = report.getJSONObject("daily")
            val hourly = report.getJSONObject("hourly")
            fun JSONObject.round(key: String) = optDouble(key, 0.0).roundToInt()
            fun minutes(key: String) = LocalDateTime.parse(daily.getJSONArray(key).getString(0)).let { it.hour * 60 + it.minute }
            fun JSONObject.number(key: String, i: Int) = getJSONArray(key).optDouble(i, 0.0).roundToInt()
            return Weather(
                city = city,
                temperature = now.round("temperature_2m"),
                feels = now.round("apparent_temperature"),
                unit = report.getJSONObject("current_units").getString("temperature_2m"),
                sky = Sky.of(now.getInt("weather_code")),
                day = now.optInt("is_day", 1) == 1,
                humidity = "${now.round("relative_humidity_2m")}%",
                wind = "${now.round("wind_speed_10m")} ${report.getJSONObject("current_units").getString("wind_speed_10m").replace("mp/h", "mph")}",
                windFrom = floor(now.optDouble("wind_direction_10m", 0.0) / 22.5 + 0.5).toFloat() % 16 * 22.5f,
                uv = now.round("uv_index"),
                visibility = now.optDouble("visibility").takeIf { !it.isNaN() }?.roundToInt(),
                rain = hourly.optJSONArray("precipitation_probability")?.let { chances ->
                    val hour = now.getString("time").take(13)
                    val times = hourly.getJSONArray("time")
                    (0 until times.length()).firstOrNull { times.getString(it).startsWith(hour) }?.let { chances.optDouble(it) }?.takeIf { !it.isNaN() }?.roundToInt()
                },
                sunrise = minutes("sunrise"),
                sunset = minutes("sunset"),
                hours = (0 until minOf(48, hourly.getJSONArray("time").length()) step 3).map {
                    Hour(it % 24, hourly.number("temperature_2m", it), Sky.of(hourly.number("weather_code", it)))
                },
                days = List(daily.getJSONArray("time").length()) {
                    Day(
                        LocalDate.parse(daily.getJSONArray("time").getString(it)), daily.number("temperature_2m_min", it),
                        daily.number("temperature_2m_max", it), Sky.of(daily.number("weather_code", it)),
                    )
                },
            )
        }
    }
}

/** The seven looks the weather widgets know, each with a Material shape of its own. */
enum class Mood(val shape: String, val night: String = shape) {
    CLEAR("VerySunny", "Circle"), PARTLY("Sunny", "Bun"), CLOUD("Puffy"), FOG("Pill"), RAIN("Gem"), SNOW("Clover8Leaf"), STORM("SoftBoom")
}

/** The kinds of weather Open-Meteo reports, grouped and named as in the shell. */
enum class Sky(val label: String, val mood: Mood, private val picture: String, val symbol: Char, private vararg val codes: Int) {
    CLEAR("Clear", Mood.CLEAR, "clear_*", Sym.clear_day, 0, 1),
    PARTLY("Partly Cloudy", Mood.PARTLY, "partly_cloudy_*", Sym.partly_cloudy_day, 2),
    OVERCAST("Overcast", Mood.CLOUD, "cloudy", Sym.cloud, 3),
    FOG("Fog", Mood.FOG, "haze_fog_dust_smoke", Sym.foggy, 45, 48),
    DRIZZLE("Light Drizzle", Mood.RAIN, "drizzle", Sym.rainy, 51, 53, 55),
    ICY_DRIZZLE("Freezing Drizzle", Mood.RAIN, "icy", Sym.rainy, 56, 57),
    RAIN("Light Rain", Mood.RAIN, "showers_rain", Sym.rainy, 61, 63, 65),
    ICY_RAIN("Freezing Rain", Mood.RAIN, "icy", Sym.rainy, 66, 67),
    SNOW("Moderate Snow", Mood.SNOW, "showers_snow", Sym.snowing_heavy, 71, 73, 75, 77),
    SHOWERS("Light Rain Shower", Mood.RAIN, "scattered_showers_*", Sym.rainy, 80, 81, 82),
    SNOW_SHOWERS("Snow Showers", Mood.SNOW, "showers_snow", Sym.cloudy_snowing, 85, 86),
    THUNDER("Thunderstorm", Mood.STORM, "isolated_scattered_thunderstorms_*", Sym.thunderstorm, 95),
    HAIL("Heavy Rain with Thunder", Mood.STORM, "strong_thunderstorms", Sym.thunderstorm, 96, 99);

    fun icon(day: Boolean = true) = picture.replace("*", if (day) "day" else "night")

    fun symbol(night: Boolean) = when {
        !night -> symbol
        this == CLEAR -> Sym.clear_night
        this == PARTLY -> Sym.partly_cloudy_night
        else -> symbol
    }

    companion object {
        fun of(code: Int) = entries.firstOrNull { code in it.codes } ?: CLEAR
    }
}
