package dev.md3.widgets.weather

import android.graphics.Path
import dev.md3.widgets.engine.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/* More reports. Not from the shell. */

private fun Pen.big(w: Weather) = "${w.temperature}°"

private fun facts(w: Weather) = listOfNotNull(
    w.rain?.let { Triple(Sym.umbrella, "Rain", "$it%") }, Triple(Sym.water_drop, "Humidity", w.humidity), Triple(Sym.air, "Wind", w.wind),
)

/** The temperature and what else there is to know. */
val DetailsWeather = weather("weather_details", "Details") { w ->
    card(Rounding.VERY_LARGE)
    val city = fit(w.city, Type(19f, 650, 100, 100), 124f, 1000f, 12f)
    text(elide(w.city, city, 124f), city, colors.subtext, 20f, 14f)
    text(big(w), Type(56f, 780, 90, 100), colors.text, 18f, 108f, 0f, 1f)
    weatherIcon(w.icon, 142f, 18f, 82f)
    facts(w).forEachIndexed { i, (symbol, name, value) ->
        val y = 134f + 37 * i
        icon(symbol, 23f, colors.accent, 32f, y, 1)
        text(name, Type(17f, 550, 95, 100), colors.subtext, 50f, y, 0f, 0.5f)
        text(value, fit(value, Type(18f, 700, 95, 100), 92f, 1000f, 12f), colors.text, 220f, y, 1f, 0.5f)
    }
}

/** Sky in one corner, temperature in the other. */
val CornerWeather = weather("weather_corner", "Corners") { w ->
    card(Rounding.VERY_LARGE)
    weatherIcon(w.icon, 14f, 14f, 88f)
    val city = fit(w.city, Type(21f, 700, 100, 100), 112f, 1000f, 12f)
    text(elide(w.city, city, 112f), city, colors.text, 220f, 26f, 1f)
    val sky = fit(w.sky.label, Type(16f, 550, 100, 100), 112f, 1000f, 11f)
    text(w.sky.label, sky, colors.subtext, 220f, 52f, 1f)
    text(big(w), Type(84f, 800, 85, 100), colors.accent, 18f, 208f, 0f, 1f)
    w.days.firstOrNull()?.let { text("↓ ${it.low}°   ↑ ${it.high}°", Type(18f, 600, 100, 100), colors.subtext, 21f, 224f, 0f, 1f) }
}

/** A round card with two stickers on it. */
val StickerWeather = weather("weather_stickers", "Stickers", flow = Flow.WHOLE) { w ->
    circle(cx, cy, 116f, tint(colors.card))
    val city = fit(w.city, Type(34f, 750, 95, 100), 190f, 1000f, 16f)
    center(elide(w.city, city, 196f), city, colors.text, cx, cy)
    text(at.date("EEEE"), fit(at.date("EEEE"), Type(17f, 550, 100, 100), 86f, 1000f, 11f), colors.subtext, 60f, 88f, 0f, 0.5f)
    val sky = fit(w.sky.label, Type(17f, 550, 100, 100), 100f, 1000f, 11f)
    text(w.sky.label, sky, colors.subtext, 190f, 152f, 1f, 0.5f)
    shape("Cookie4Sided", 150f, 0f, 90f, colors.accent)
    center(big(w), fit(big(w), Type(32f, 780, 95, 100), 66f, 1000f, 18f), colors.onAccent, 196f, 45f)
    shape("Cookie9Sided", 0f, 148f, 92f, colors.pillFill)
    weatherIcon(w.icon, 15f, 163f, 62f)
}

/** How far one can see, on a cookie. */
val VisibilityShape = weather("visibility_shape", "Visibility on a cookie", flow = Flow.WHOLE) { w ->
    circle(cx, cy, 118f, tint(colors.card))
    shape("Cookie12Sided", 18f, 18f, 204f, colors.pillFill)
    val miles = w.unit == "°F"
    val far = w.visibility?.let { if (miles) it / 1609.344f else it / 1000f }
    val number = when { far == null -> "–"; far < 10 -> "%.1f".format(Locale.ROOT, far).removeSuffix(".0"); else -> "${far.roundToInt()}" }
    icon(Sym.visibility, 34f, colors.accent, cx, 66f, 1)
    center(number, fit(number, Type(78f, 800, 90, 100), 150f, 1000f, 30f), colors.onPillFill, cx, 122f)
    center(if (miles) "miles" else "km", Type(20f, 600, 100, 100), colors.onPillFill, cx, 176f, 0.8f)
}

private val POINTS = listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")

/** An arrow that flies with the wind, with its speed on it. */
val WindShape = weather("wind_shape", "Wind on an arrow", flow = Flow.WHOLE) { w ->
    shape("Cookie9Sided", 0f, 0f, 240f, tint(colors.card))
    turned(w.windFrom + 180) {
        val head = Path().apply {
            moveTo(cx, 34f)
            lineTo(cx + 74, 172f)
            quadTo(cx, 138f, cx - 74, 172f)
            close()
        }
        path(head, colors.pillFill)
        stroke(head, 22f, colors.pillFill)
    }
    val speed = w.wind.substringBefore(' ')
    center(speed, fit(speed, Type(70f, 800, 90, 100), 120f, 1000f, 30f), colors.text, cx, 112f)
    center(w.wind.substringAfter(' ', ""), Type(19f, 650, 100, 100), colors.accent, cx, 154f)
    val from = "from ${POINTS[(w.windFrom / 45f).roundToInt() % 8]}"
    center(from, fit(from, Type(16f, 550, 100, 100), 130f, 1000f, 11f), colors.subtext, cx, 184f)
}

/** Sunrise and sunset, and where between them the sun is now. */
val SunWeather = weather("weather_sun", "Sunrise and sunset") { w ->
    card(Rounding.VERY_LARGE)
    val now = daylight(at, w)
    fun row(symbol: Char, plate: String, name: String, time: Int, y: Float, left: Boolean, fill: Int, content: Int) {
        val x = if (left) 52f else 188f
        snug(72f).let { shape(plate, x - it / 2, y - it / 2, it, fill) }
        icon(symbol, 38f, content, x, y, 1)
        val edge = if (left) 100f else 140f
        val ax = if (left) 0f else 1f
        text(name, Type(18f, 600, 100, 100), colors.subtext, edge, y - 14, ax, 0.5f)
        val clock = at.clock(time)
        text(clock, fit(clock, Type(28f, 750, 90, 100), 122f, 1000f, 16f), colors.text, edge, y + 12, ax, 0.5f)
    }
    row(Sym.wb_sunny, "Sunny", "Sunrise", w.sunrise, 54f, true, colors.accent, colors.onAccent)
    row(Sym.bedtime, "Cookie9Sided", "Sunset", w.sunset, 186f, false, colors.pillFill, colors.onPillFill)
    val wave = { x: Float -> 120 + 6 * sin((x - 20) / 200 * 10 * PI).toFloat() }
    fun part(from: Float, to: Float) = Path().apply {
        moveTo(from, wave(from))
        var x = from
        while (x < to) { x = minOf(x + 2, to); lineTo(x, wave(x)) }
    }
    val x = 20 + 200 * now.coerceIn(0f, 1f)
    stroke(part(20f, 220f), 5f, colors.pillBg)
    if (now > 0) stroke(part(20f, x), 5f, colors.accent)
    if (now in 0f..1f) circle(x, wave(x), 9f, colors.accent)
}

/** Now, the next days and all details on one wide card. */
val LargeWeather = weather("weather_large", "Large", 492f) { w ->
    card(Rounding.VERY_LARGE)
    val city = fit(w.city, Type(18f, 650, 100, 100), 120f, 1000f, 12f)
    text(elide(w.city, city, 120f), city, colors.subtext, 22f, 18f)
    text(big(w), Type(60f, 780, 90, 100), colors.text, 20f, 104f, 0f, 1f)
    weatherIcon(w.icon, 150f, 18f, 82f)
    w.days.drop(1).take(3).forEachIndexed { i, day ->
        val y = 134f + 37 * i
        text(weekday(day), Type(18f, 600, 100, 100), colors.text, 22f, y, 0f, 0.5f)
        weatherIcon(day.sky.icon(true), 88f, y - 16, 32f)
        text("${day.low}°", Type(17f, 550, 100, 100), colors.subtext, 184f, y, 1f, 0.5f)
        text("${day.high}°", Type(17f, 700, 100, 100), colors.text, 230f, y, 1f, 0.5f)
    }
    rect(252f, 14f, 226f, 212f, Rounding.LARGE, colors.pillBg)
    val sky = fit(w.sky.label, Type(23f, 700, 100, 100), 190f, 1000f, 14f)
    text(w.sky.label, sky, colors.onPillBg, 270f, 41f, 0f, 0.5f)
    val rows = listOf(Triple(Sym.thermostat, "Feels like", "${w.feels}°")) + facts(w)
    rows.forEachIndexed { i, (symbol, name, value) ->
        val y = 82f + (if (rows.size > 3) 40 else 50) * i
        icon(symbol, 23f, colors.accent, 282f, y, 1)
        text(name, Type(17f, 550, 95, 100), colors.onPillBg, 302f, y, 0f, 0.5f, 0.75f)
        text(value, fit(value, Type(18f, 700, 95, 100), 84f, 1000f, 12f), colors.onPillBg, 462f, y, 1f, 0.5f)
    }
}
