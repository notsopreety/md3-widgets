package dev.md3.widgets.weather

import dev.md3.widgets.engine.*

/* The weather on smooth stones. They bend with the tile, so they fill one of any shape. */

private val BIG = Type(84f, 800, 88, 100)
private val WORD = Type(17f, 650, 100, 100)
private val NOTE = Type(14f, 600, 100, 100)

/** Temperature on a stone, with the degree sign hanging outside its middle. */
private fun Pen.degrees(value: Int, style: Type, color: Int, x: Float, y: Float, most: Float) {
    val number = "$value"
    val big = fit(number, style, most, 1000f, 16f)
    val wide = measure(number, big)
    center(number, big, color, x, y)
    text("°", big.copy(size = big.size * 0.6f), color, x + wide / 2, y - big.size * 0.42f / ease.ky, 0f, 0f, 0.8f)
}

private fun words(w: Weather) = "H ${w.days.first().high}°  L ${w.days.first().low}°"

/** One stone with everything on it. */
val PebbleWeather = weather("weather_pebble", "Pebble") { w ->
    pebble(0, 0f, 0f, 240f, 240f, tint(colors.card))
    weatherIcon(w.icon, 88f, 26f, 64f)
    degrees(w.temperature, BIG, colors.text, cx, 126f, 150f)
    center(w.sky.label, fit(w.sky.label, WORD, 160f, 1000f, 11f), colors.accent, cx, 176f)
    if (w.days.isNotEmpty()) center(words(w), NOTE, colors.subtext, cx, 200f)
}

/** Three stones on top of each other. */
val CairnWeather = weather("weather_cairn", "Stacked pebbles") { w ->
    pebble(3, 6f, 124f, 228f, 116f, tint(colors.card))
    pebble(1, 30f, 58f, 176f, 74f, colors.pillFill)
    pebble(4, 74f, 0f, 92f, 66f, colors.accent)
    icon(w.sky.symbol, 38f, colors.onAccent, cx, 33f, 1)
    center(elide(w.sky.label, WORD, 144f), WORD, colors.onPillFill, 118f, 86f)
    if (w.days.isNotEmpty()) center(words(w), NOTE, colors.onPillFill, 118f, 108f)
    degrees(w.temperature, Type(74f, 800, 90, 100), colors.text, cx, 182f, 150f)
}

/** A large stone for now and four small ones for the details. */
val PebblesWeather = weather("weather_pebbles", "Pebbles", 492f) { w ->
    pebble(2, 0f, 0f, 236f, 240f, tint(colors.card))
    weatherIcon(w.icon, 86f, 28f, 60f)
    degrees(w.temperature, BIG, colors.text, 118f, 126f, 146f)
    center(w.sky.label, fit(w.sky.label, WORD, 150f, 1000f, 11f), colors.subtext, 118f, 180f)
    val facts = listOf(
        Triple(Sym.air, w.wind, "Wind"), Triple(Sym.water_drop, w.humidity, "Humidity"),
        Triple(Sym.umbrella, w.rain?.let { "$it%" } ?: "–", "Rain"), Triple(Sym.sunny, "${w.uv}", "UV index"),
    )
    val fills = listOf(colors.pillFill to colors.onPillFill, colors.accent to colors.onAccent, colors.highlight to colors.onHighlight, colors.pillFill to colors.onPillFill)
    facts.forEachIndexed { i, (symbol, value, label) ->
        val x = 246f + i % 2 * 125
        val y = i / 2 * 123f
        val (fill, ink) = fills[i]
        pebble(i + 1, x, y, 121f, 117f, fill)
        icon(symbol, 24f, ink, x + 60, y + 29, 1)
        center(value, fit(value, Type(25f, 760, 92, 100), 92f, 1000f, 11f), ink, x + 60, y + 60)
        center(label, NOTE.copy(size = 13f), ink, x + 60, y + 86, 0.8f)
    }
}

/** The next hours, a stone each. */
val PebbleHours = weather("weather_pebble_hours", "Pebble hours", 492f, 120f) { w ->
    val hours = w.ahead(at.hour24).take(5)
    val wide = (492f - 4 * 6) / 5
    hours.forEachIndexed { i, hour ->
        val x = i * (wide + 6)
        val now = i == 0
        val ink = if (now) colors.onAccent else colors.text
        pebble(i, x, 0f, wide, 120f, if (now) colors.accent else tint(colors.card))
        center(if (now) "Now" else at.clock(hour.hour * 60), fit(if (now) "Now" else at.clock(hour.hour * 60), NOTE, wide - 24, 1000f, 9f), ink, x + wide / 2, 25f, 0.85f)
        icon(hour.sky.symbol, 30f, if (now) ink else colors.accent, x + wide / 2, 56f, 1)
        center("${if (now) w.temperature else hour.temperature}°", Type(23f, 760, 95, 100), ink, x + wide / 2, 91f)
    }
}

/** The week as stones, the warm days lying higher. */
val PebbleWeek = weather("weather_pebble_week", "Pebble week", 492f) { w ->
    card(Rounding.VERY_LARGE)
    val days = w.days.take(6)
    if (days.isEmpty()) return@weather
    val low = days.minOf { it.low }
    val high = days.maxOf { it.high }
    val wide = 456f / days.size
    days.forEachIndexed { i, day ->
        val x = 18 + i * wide + wide / 2
        val today = day.date == at.now.toLocalDate()
        center(weekday(day), if (today) WORD else WORD.copy(wght = 500), if (today) colors.accent else colors.subtext, x, 26f)
        val top = 48 + 44 * (1 - share(day.high, low, high))
        val end = 224 - 40 * share(day.low, low, high)
        val ink = if (today) colors.onAccent else colors.onPillFill
        pebble(i, x - wide / 2 + 3, top, wide - 6, end - top, if (today) colors.accent else colors.pillFill)
        center("${day.high}°", Type(21f, 760, 92, 100), ink, x, top + 23)
        icon(day.sky.symbol, 24f, ink, x, (top + end) / 2 + 1, 1)
        center("${day.low}°", Type(16f, 600, 95, 100), ink, x, end - 19, 0.8f)
    }
}
