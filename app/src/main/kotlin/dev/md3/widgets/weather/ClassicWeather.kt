package dev.md3.widgets.weather

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle

private val INNER = toggle("innerShadow", "Inner shadow")

internal fun shapeSetting(default: String) = choice("backgroundShape", "Shape", default, *SHAPES.toTypedArray())

/** A Material shape as the background, darker towards its rim. */
private fun Pen.face(name: String, x: Float, y: Float, size: Float, color: Int, softness: Float = 24f, dark: Float = 0.35f) {
    shape(name, x, y, size, tint(color))
    if (set.bool("innerShadow")) innerShadow(placed(Shapes.unit(name), x, y, size), softness, dark)
}

// WeatherWidget
val ShapeWeather = weather("weather_default", "Slanted pill", flow = Flow.WHOLE, own = listOf(INNER)) { w ->
    shadowed(shadows) { face("Pill", 0f, 0f, 240f, colors.card) }
    text("${w.temperature}°", plain(88f, bold = true), colors.accent, 212f, 36f, 1f)
    weatherIcon(w.sky.icon(), 18f, 92f, 130f)
}

// ExpressiveWeatherWidget
val ExpressiveWeather = weather(
    "weather_expressive", "Shape and plate", 200f, 252f, own = listOf(shapeSetting("Cookie9Sided"), INNER),
) { w ->
    shadowed(shadows) { face(set.choice("backgroundShape"), 0f, 0f, 200f, colors.card) }
    weatherIcon(w.sky.icon(), 40f, 40f, 120f)
    rect(0f, 204f, 200f, 48f, Rounding.SMALL, tint(colors.inner))
    center("${w.temperature}${w.unit}", plain(42f, bold = true), colors.text, 100f, 228f)
}

// WeatherForecast2x1Widget
val ForecastWeather = weather("weather_forecast", "Forecast", 492f) { w ->
    card(Rounding.WINDOW)
    rect(14f, 14f, 210f, 176f, Rounding.WINDOW, tint(colors.inner))
    weatherIcon(w.sky.icon(), 29f, 29f, 58f)
    val small = plain(12f)
    w.days.firstOrNull()?.let { today ->
        text("H. ${today.high}°", small, colors.text, 212f, 26f, 1f)
        text("L. ${today.low}°", small, colors.text, 212f, 28f + small.height, 1f)
    }
    val big = plain(33f, bold = true)
    text("${w.temperature}${w.unit}", big, colors.text, 26f, 178f, 0f, 1f)
    text(elide(w.sky.label, plain(15f), 186f), plain(15f), colors.text, 26f, 174f - big.height, 0f, 1f, 0.95f)

    val wide = (242f - 24) / 3
    w.days.take(3).forEachIndexed { i, day ->
        val x = 236f + i * (wide + 12)
        rect(x, 14f, wide, 176f, wide / 2, tint(colors.pillBg))
        val name = plain(16f, bold = true)
        val high = plain(17f, bold = true)
        text(weekday(day), name, colors.text, x + wide / 2, 30f, 0.5f)
        weatherIcon(day.sky.icon(), x + wide / 2 - 22, 80f, 44f)
        text("${day.high}°", high, colors.text, x + wide / 2, 174f, 0.5f, 1f)
    }
    text(elide(w.city, plain(15f), 420f), plain(15f), colors.text, 14f, 214f, 0f, 0.5f)
    icon(Sym.refresh, 16f, colors.text, 466f, 214f)
}

// WeatherCard1x1Widget
val CardWeather = weather("weather_card", "Card") { w ->
    card(Rounding.WINDOW)
    text(elide(w.city, plain(16f), 208f), plain(16f), colors.text, 16f, 16f)
    text("${w.temperature}°", plain(48.4f, bold = true), colors.text, 16f, 75f, 0f, 0.5f)
    weatherIcon(w.sky.icon(), 190f, 42f, 34f)
    val small = plain(12f)
    w.days.firstOrNull()?.let { today ->
        text("H ${today.high}°", small, colors.text, 224f, 78f, 1f)
        text("L ${today.low}°", small, colors.text, 224f, 78f + small.height, 1f)
    }
    w.days.take(3).forEachIndexed { i, day ->
        val y = 158f + i * 28
        val range = "${day.low}°  ${day.high}°"
        val style = plain(15f)
        text(weekday(day), style, colors.text, 16f, y, 0f, 0.5f)
        text(range, style, colors.text, 224f, y, 1f, 0.5f)
        val spare = 208 - 60 - 20 - 32 - measure(range, style)
        weatherIcon(day.sky.icon(), 84f + spare / 2, y - 10, 20f)
    }
}

// WeatherIconWidget
val IconWeather = weather("weather_icon", "Icon", flow = Flow.WHOLE, own = listOf(shapeSetting("Cookie9Sided"), INNER)) { w ->
    shadowed(shadows) { face(set.choice("backgroundShape"), 0f, 0f, 240f, colors.card) }
    weatherIcon(w.sky.icon(), 65f, 65f, 110f)
}

// WeatherPillWidget
val PillWeather = weather("weather_pill", "Pill", 240f, 120f) { w ->
    card(60f)
    weatherIcon(w.sky.icon(), 18f, 21f, 78f)
    text("${w.temperature}°", plain(41.8f, bold = true), colors.text, 204f, 60f, 1f, 0.5f)
}

// WeatherCircleWidget
val CircleWeather = weather("weather_circle", "Cookie in a circle", flow = Flow.WHOLE, own = listOf(INNER)) { w ->
    shadowed(shadows) { circle(cx, cy, 120f, tint(colors.pillBg)) }
    face("Cookie12Sided", 12f, 12f, 216f, colors.card, 20f, 0.4f)
    val style = plain(17f)
    val top = cy - (90 + style.height) / 2
    weatherIcon(w.sky.icon(), 72f, top, 96f)
    val degrees = "${w.temperature}°"
    val city = elide(w.city, style, 100f)
    val left = cx - (measure(degrees, style) + 4 + measure(city, style)) / 2
    val x = left + text(degrees, style, colors.text, left, top + 90) + 4
    text(city, style, colors.text, x, top + 90)
}

// WeatherTypographyWidget
val TypographyWeather = weather("weather_typography", "Sentences") { w ->
    card(Rounding.LARGE + 12)
    val place = plain(
        when {
            w.city.length > 15 -> 22f
            w.city.length > 11 -> 25f
            w.city.length > 7 -> 28f
            else -> 30f
        },
        bold = true,
    )
    val sky = w.sky.label.lowercase(at.locale)
    val condition = plain(if (sky.length > 16) 18f else if (sky.length > 12) 20f else 22f, bold = true)
    val first = plain(32f, bold = true)
    val feels = plain(24f, bold = true)
    val last = plain(22f, bold = true)
    val heights = listOf(first, place, feels, condition, last).map { it.height }
    // Qt gives each row a part of the spare height that matches its own.
    val spare = (204 - 12 - heights.sum()) / heights.sum()
    var y = 18f
    fun row(i: Int, content: (Float) -> Unit) {
        val tall = heights[i] * (1 + spare)
        content(y + tall / 2)
        y += tall + 3
    }
    fun pair(a: String, aColor: Int, b: String, bColor: Int, style: Type): (Float) -> Unit = { middle ->
        val x = 18 + text(a, style, aColor, 18f, middle, 0f, 0.5f) + 10
        text(elide(b, style, 218 - x), style, bColor, x, middle, 0f, 0.5f)
    }
    row(0, pair("${w.temperature}${w.unit}", colors.text, "now", colors.subtext, first))
    row(1, pair("in", colors.subtext, w.city, colors.text, place))
    row(2, pair("feels", colors.subtext, "${w.feels}${w.unit}", colors.text, feels))
    row(3) { middle ->
        val size = condition.size + 2
        weatherIcon(w.sky.icon(), 18f, middle - size / 2, size)
        text(elide(sky, condition, 190 - size), condition, colors.text, 28 + size, middle, 0f, 0.5f)
    }
    row(4) { middle -> text("today", last, colors.subtext, 18f, middle, 0f, 0.5f) }
}

// WeatherHourly2x1Widget
val HourlyWeather = weather("weather_hourly", "Hourly", 492f) { w ->
    card(Rounding.WINDOW)
    weatherIcon(w.sky.icon(), 18f, 18f, 34f)
    val big = plain(41.8f, bold = true)
    val normal = plain(16f)
    text("${w.temperature}${w.unit}", big, colors.text, 18f, 52f)
    w.days.firstOrNull()?.let { today ->
        val x = 18 + text("${today.high}°", normal, colors.text, 18f, 52 + big.height) + 8
        text("${today.low}°", normal, colors.text.fade(0.65f), x, 52 + big.height)
    }
    val label = plain(17f, bold = true)
    text(elide(w.city, normal, 300f), normal, colors.text, 474f, 18f, 1f)
    text(w.sky.label, label, colors.text, 474f, 18 + normal.height, 1f)

    val top = 18 + normal.height + label.height + 8
    val degrees = plain(15f)
    val hour = plain(12f)
    var right = 474f
    for (slot in w.ahead(at.hour24 + 2).take(4).asReversed()) {
        val time = "${slot.hour.toString().padStart(2, '0')}:00"
        val wide = maxOf(24f, measure(time, hour), measure("${slot.temperature}°", degrees))
        val middle = right - wide / 2
        text("${slot.temperature}°", degrees, colors.text.fade(0.75f), middle, top, 0.5f)
        weatherIcon(slot.sky.icon(), middle - 12, top + degrees.height + 2, 24f)
        text(time, hour, colors.text.fade(0.65f), middle, top + degrees.height + 28, 0.5f)
        right -= wide + 16
    }

    val box = top + degrees.height + 28 + hour.height + 16
    rect(18f, box, 456f, 222 - box, Rounding.WINDOW, tint(colors.inner))
    val row = (222 - box - 20) / 2
    w.days.take(2).forEachIndexed { i, day ->
        val y = box + 10 + row * (i + 0.5f)
        text(weekday(day, "EEEE"), plain(16f, bold = true), colors.text, 34f, y, 0f, 0.5f)
        var x = 458 - text("${day.low}°", normal, colors.text.fade(0.65f), 458f, y, 1f, 0.5f) - 26
        x -= text("${day.high}°", normal, colors.text, x, y, 1f, 0.5f) + 22
        weatherIcon(day.sky.icon(), x - 22, y - 11, 22f)
    }
}
