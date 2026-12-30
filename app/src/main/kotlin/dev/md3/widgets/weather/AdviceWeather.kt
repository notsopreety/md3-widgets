package dev.md3.widgets.weather

import android.graphics.Path
import dev.md3.widgets.engine.*

/* What the weather means for the day, and how it changes. */

private val HEAD = Type(17f, 600, 100, 100)
private val NOTE = Type(14f, 600, 100, 100)

private fun celsius(value: Int, w: Weather) = if (w.unit == "°F") ((value - 32) / 1.8f).toInt() else value

/** The chance that it gets wet, and whether to take an umbrella. */
val UmbrellaWeather = weather("weather_umbrella", "Umbrella") { w ->
    val chance = w.rain ?: 0
    val wet = w.sky.mood in setOf(Mood.RAIN, Mood.SNOW, Mood.STORM)
    val later = w.ahead(at.hour24).take(5).drop(1).firstOrNull { it.sky.mood in setOf(Mood.RAIN, Mood.SNOW, Mood.STORM) }
    val take = wet || chance >= 50 || later != null
    card(Rounding.VERY_LARGE, if (take) colors.pillFill else tint(colors.card))
    val ink = if (take) colors.onPillFill else colors.text
    badge(if (take) "Cookie12Sided" else "Sunny", 18f, 18f, 84f, colors.accent, if (take) Sym.umbrella else w.sky.symbol, 44f, colors.onAccent)
    if (w.rain != null) {
        text("$chance%", Type(30f, 780, 90, 100), ink, 222f, 46f, 1f, 0.5f)
        text("rain now", NOTE, ink, 222f, 74f, 1f, 0.5f, 0.75f)
    }
    val title = if (take) "Take an umbrella" else "No umbrella needed"
    wrap(title, Type(27f, 780, 92, 100), 204f, 2).forEachIndexed { i, line -> text(line, Type(27f, 780, 92, 100), ink, 20f, 142f + i * 29, 0f, 0.5f) }
    val why = when { wet -> w.sky.label; later != null -> "${later.sky.label} at ${at.clock(later.hour * 60)}"; take -> "Rain is likely"; else -> "Dry for the next hours" }
    text(elide(why, HEAD, 200f), HEAD, ink, 20f, 210f, 0f, 0.5f, 0.8f)
}

/** What to put on. */
val WearWeather = weather("weather_wear", "What to wear") { w ->
    card(Rounding.VERY_LARGE)
    val feels = celsius(w.feels, w)
    val (what, tip) = when {
        feels <= 0 -> "Winter coat" to "Hat and gloves too"
        feels <= 9 -> "Warm coat" to "It is cold out there"
        feels <= 15 -> "Jacket" to "Fresh, but fine"
        feels <= 20 -> "Light jumper" to "Mild outside"
        feels <= 26 -> "T-shirt" to "Nice and warm"
        else -> "Something light" to "Hot, drink enough"
    }
    val place = share(feels, -5, 32)
    badge("Cookie9Sided", 18f, 18f, 76f, colors.accent, Sym.checkroom, 42f, colors.onAccent)
    text("Feels like", NOTE, colors.subtext, 222f, 38f, 1f, 0.5f)
    text("${w.feels}°", Type(36f, 780, 90, 100), colors.text, 224f, 70f, 1f, 0.5f)
    text(what, fit(what, Type(30f, 800, 88, 100), 202f, 1000f, 16f), colors.text, 20f, 134f, 0f, 0.5f)
    text(tip, HEAD, colors.subtext, 20f, 164f, 0f, 0.5f)
    rect(20f, 198f, 200f, 12f, 6f, colors.pillBg)
    rect(20f, 198f, maxOf(12f, 200 * place), 12f, 6f, colors.pillFill)
    circle(20 + maxOf(10f, 190 * place), 204f, 12f, colors.accent)
}

/** Between the lowest and the highest of the day. */
val ThermometerWeather = weather("weather_thermometer", "Thermometer") { w ->
    card(Rounding.VERY_LARGE)
    val low = minOf(w.days.firstOrNull()?.low ?: w.temperature, w.temperature)
    val high = maxOf(w.days.firstOrNull()?.high ?: w.temperature, w.temperature)
    val filled = 128 * (0.08f + 0.84f * share(w.temperature, low, high))
    rect(34f, 24f, 44f, 164f, 22f, colors.pillBg)
    still(56f, 188f) { circle(56f, 188f, 32f, colors.accent) }
    rect(43f, 172 - filled, 26f, filled + 20, 13f, colors.accent)
    icon(w.sky.symbol, 30f, colors.onAccent, 56f, 188f, 1)
    text("$high°", HEAD, colors.subtext, 94f, 38f, 0f, 0.5f)
    text("$low°", HEAD, colors.subtext, 94f, 158f, 0f, 0.5f)
    val now = "${w.temperature}°"
    text(now, fit(now, Type(66f, 800, 88, 100), 118f, 1000f, 24f), colors.text, 104f, 98f, 0f, 0.5f)
    text(elide(w.sky.label, HEAD, 124f), HEAD, colors.accent, 102f, 206f, 0f, 0.5f)
}

/** The temperature of the next hours as a line. */
val CurveWeather = weather("weather_curve", "Temperature curve", 492f) { w ->
    card(Rounding.VERY_LARGE)
    weatherIcon(w.icon, 20f, 16f, 52f)
    val end = 84 + text("${w.temperature}°", Type(40f, 800, 90, 100), colors.text, 84f, 43f, 0f, 0.5f)
    text(elide(w.sky.label, HEAD, 240f), HEAD, colors.subtext, end + 12, 43f, 0f, 0.5f)
    text(elide(w.city, HEAD, 120f), HEAD, colors.accent, 470f, 43f, 1f, 0.5f)
    val hours = w.ahead(at.hour24).take(7).mapIndexed { i, hour -> if (i == 0) hour.copy(temperature = w.temperature) else hour }
    if (hours.size < 2) return@weather
    val low = hours.minOf { it.temperature }
    val high = hours.maxOf { it.temperature }
    val step = 420f / (hours.size - 1)
    val points = hours.mapIndexed { i, hour -> 36 + i * step to 170 - 52 * share(hour.temperature, low, high) }
    fun line() = Path().apply {
        moveTo(points[0].first, points[0].second)
        points.zipWithNext { (ax, ay), (bx, by) -> cubicTo((ax + bx) / 2, ay, (ax + bx) / 2, by, bx, by) }
    }
    path(line().apply { lineTo(points.last().first, 190f); lineTo(points[0].first, 190f); close() }, colors.pillFill.alpha(0.45f))
    stroke(line(), 6f, colors.accent)
    hours.forEachIndexed { i, hour ->
        val (x, y) = points[i]
        circle(x, y, if (i == 0) 9f else 5f, colors.accent)
        center("${hour.temperature}°", HEAD, colors.text, x, y - 22)
        center(if (i == 0) "Now" else at.clock(hour.hour * 60), NOTE.copy(size = 13f), colors.subtext, x, 212f)
    }
}

/** The temperature as large as the tile. */
val NumeralWeather = weather("weather_numeral", "Big number") { w ->
    card(Rounding.VERY_LARGE, colors.accent)
    val number = "${w.temperature}"
    center(number, fit(number, Type(170f, 900, 78, 100), 206f, 1000f, 60f), colors.onAccent, cx, 98f)
    badge(shapeOf(w), 162f, 162f, 66f, colors.pillFill, w.sky.symbol, 34f, colors.onPillFill)
    text(elide(w.sky.label, HEAD, 136f), HEAD, colors.onAccent, 20f, 214f, 0f, 0.5f)
}

/** Whether tomorrow is warmer. */
val TomorrowWeather = weather("weather_tomorrow", "Today and tomorrow", 492f) { w ->
    val days = w.days.take(2)
    if (days.size < 2) { card(Rounding.VERY_LARGE); center("No forecast yet", HEAD, colors.subtext, cx, cy); return@weather }
    val by = days[1].high - days[0].high
    val words = when { by >= 2 -> "$by° warmer"; by <= -2 -> "${-by}° colder"; else -> "About the same" }
    days.forEachIndexed { i, day ->
        val x = i * 250f
        val ink = if (i == 0) colors.text else colors.onPillFill
        rect(x, 0f, 242f, 240f, if (i == 0) 48f else 72f, if (i == 0) tint(colors.card) else colors.pillFill)
        text(if (i == 0) "Today" else "Tomorrow", HEAD, ink, x + 26, 34f, 0f, 0.5f, 0.8f)
        weatherIcon(day.sky.icon(true), x + 150, 24f, 70f)
        text("${day.high}°", Type(68f, 800, 88, 100), ink, x + 24, 128f, 0f, 0.5f)
        text("${day.low}°", Type(28f, 650, 95, 100), ink, x + 216, 140f, 1f, 0.5f, 0.7f)
        val line = if (i == 0) day.sky.label else words
        text(line, fit(line, HEAD, 190f, 1000f, 11f), if (i == 0) colors.accent else ink, x + 26, 204f, 0f, 0.5f)
    }
}

/** Tiles of different sizes, one fact each. */
val BentoWeather = weather("weather_bento", "Bento", 492f) { w ->
    rect(0f, 0f, 236f, 156f, 40f, tint(colors.card))
    weatherIcon(w.icon, 148f, 20f, 72f)
    text("${w.temperature}°", Type(72f, 800, 88, 100), colors.text, 20f, 70f, 0f, 0.5f)
    text(elide(w.sky.label, HEAD, 200f), HEAD, colors.subtext, 22f, 128f, 0f, 0.5f)
    rect(0f, 164f, 236f, 76f, 38f, colors.accent)
    val today = w.days.firstOrNull()
    icon(Sym.device_thermostat, 28f, colors.onAccent, 36f, 202f, 1)
    text("${today?.low ?: "–"}°  to  ${today?.high ?: "–"}°", Type(24f, 750, 95, 100), colors.onAccent, 62f, 202f, 0f, 0.5f)
    fun tile(x: Float, y: Float, wide: Float, high: Float, fill: Int, ink: Int, symbol: Char, value: String, label: String) {
        rect(x, y, wide, high, 32f, fill)
        icon(symbol, 26f, ink, x + 28, y + 28, 1)
        text(value, fit(value, Type(27f, 780, 90, 100), wide - 30, 1000f, 12f), ink, x + 17, y + high - 42, 0f, 0.5f)
        text(label, NOTE.copy(size = 13f), ink, x + 17, y + high - 18, 0f, 0.5f, 0.8f)
    }
    tile(244f, 0f, 120f, 116f, colors.pillFill, colors.onPillFill, Sym.air, w.wind, "Wind")
    tile(372f, 0f, 120f, 116f, tint(colors.card), colors.text, Sym.water_drop, w.humidity, "Humidity")
    tile(244f, 124f, 120f, 116f, tint(colors.card), colors.text, Sym.sunny, "${w.uv}", "UV index")
    val up = daylight(at, w) >= 1 || daylight(at, w) < 0
    tile(372f, 124f, 120f, 116f, colors.highlight, colors.onHighlight, if (up) Sym.wb_sunny else Sym.wb_twilight, at.clock(if (up) w.sunrise else w.sunset), if (up) "Sunrise" else "Sunset")
}

/** The day in two lines, and now on a cookie at the end of the pill; in a square tile the cookie is on top. */
val TodayWeather = weather("weather_today", "Today", 492f, 148f, own = listOf(shapeSetting("Cookie12Sided"))) { w ->
    card(74f)
    val day = w.days.firstOrNull()
    val range = "Today ${minOf(day?.low ?: w.temperature, w.temperature)}° / ${maxOf(day?.high ?: w.temperature, w.temperature)}°"
    fun cookie(x: Float, y: Float, size: Float) {
        shape(set.choice("backgroundShape"), x - size / 2, y - size / 2, size, colors.accent)
        weatherIcon(w.icon, x - size * 0.2f, y - size * 0.38f, size * 0.4f)
        center("${w.temperature}°", Type(size * 0.25f, 620, 100, 100), colors.onAccent, x + size * 0.015f, y + size * 0.18f)
    }
    val line = Type(27f, 520, 100, 100)
    if (tile.height > tile.width * 0.75f) {
        val (wide, tall) = tile
        still(cx, cy) {
            val size = minOf(wide * 0.56f, tall * 0.54f)
            val top = cy - tall / 2
            val large = line.copy(size = wide * 0.088f)
            cookie(cx, top + tall * 0.35f, size)
            center(range, fit(range, large, wide * 0.8f, 1000f, 12f), colors.text, cx, top + tall * 0.725f)
            val sky = large.copy(size = wide * 0.075f)
            center(elide(w.sky.label, sky, wide * 0.76f), sky, colors.subtext, cx, top + tall * 0.835f)
        }
        return@weather
    }
    text(range, fit(range, line, 262f, 1000f, 14f), colors.text, 40f, 54f, 0f, 0.5f)
    weatherIcon(w.icon, 38f, 77f, 34f)
    text(elide(w.sky.label, line.copy(size = 24f), 214f), line.copy(size = 24f), colors.subtext, 82f, 95f, 0f, 0.5f)
    rect(318f, 40f, 3f, 68f, 1.5f, colors.accent.alpha(0.45f))
    // It keeps its distance from the end of the pill and from the line.
    still(410f, 74f) { cookie(410f, 74f, minOf(132f, 2 * 82 * ease.kx - 16, 2 * 82 * tile.width / 492 - 16)) }
}
