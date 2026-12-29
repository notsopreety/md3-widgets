package dev.md3.widgets.weather

import dev.md3.widgets.engine.NeuralKit
import dev.md3.widgets.engine.NeuralKit.Companion.title
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.fade
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle

private val OPTIONS = listOf(NeuralKit.PLAIN, toggle("showCity", "City"))

// NeuralWeatherWidget
val NeuralWeather = weather("weather_neural", "Neural", 492f, own = OPTIONS, bleed = 12f, without = setOf("shadow")) { w ->
    val kit = NeuralKit(this)
    kit.card()
    val edge = 330f
    var x = 22f + text("${w.temperature}", title(108f, 900, 118), kit.text, 22f, 2f)
    x += text("°", title(72f, 760, 100), colors.accent, x, 12f) + 6
    val room = edge - x - 12
    val showCity = set.bool("showCity") && w.city.isNotEmpty()
    if (showCity && room >= 96) kit.pill(w.city, Sym.location_on, x, 30f, kit.tag, kit.tag.fade(0.16f), room)
    val style = title(19f, 680, 108)
    x = 26 + text(elide(w.sky.label, style, edge - 38), style, kit.text, 26f, 121f) + 6
    if (showCity && room < 96 && edge - x - 12 > 48) {
        baseline(elide("· ${w.city}", plain(16f), edge - x - 12), plain(16f), kit.text, x, 121 + style.ascent, 0f, 0.78f)
    }
    shape(shapeOf(w), edge, 24f, 136f, colors.accent)
    icon(w.sky.symbol(isNight(w)), 68f, colors.onAccent, edge + 68, 92f, 1)

    x = 22f
    fun fact(symbol: Char, value: String, primary: Boolean, lights: List<Float>) {
        val text = if (primary) title(19f, 810, 130) else title(16f, 680, 108)
        val color = if (primary) kit.onPrimaryTile else kit.onTonalTile
        val wide = 27 + measure(value, text) + 36
        kit.tile(x, 164f, wide, 54f, 27f, primary, lights)
        icon(symbol, 20f, color, x + 28, 191f, 1)
        text(value, text, color, x + 45, 191f, 0f, 0.5f)
        x += wide + 8
    }
    fact(Sym.thermostat, "${w.feels}°", true, listOf(0.08f, 0.16f, 0.88f, 0.88f))
    fact(Sym.humidity_percentage, w.humidity, false, listOf(0.06f, 0.20f, 0.35f, 1f))
    fact(Sym.air, w.wind, false, listOf(0.94f, 0.80f, 0.98f, 0.57f))
}

// NeuralSquareWeatherWidget
val NeuralSquareWeather = weather(
    "weather_neural_square", "Neural square", own = OPTIONS, bleed = 12f, without = setOf("shadow"),
) { w ->
    val kit = NeuralKit(this)
    kit.card()
    val y = 22 + paragraph(w.sky.label, title(22f, 860, 112), kit.text, 22f, 20f, 196f, 2, 0.92f)
    val below = if (set.bool("showCity")) w.city else "Feels like ${w.feels}°"
    text(elide(below, plain(15f), 196f), plain(15f), kit.text, 22f, y, alpha = 0.78f)
    kit.tile(16f, 106f, 208f, 118f, 34f, true)
    val degrees = "${w.temperature}°"
    text(degrees, fit(degrees, title(82f, 900, 112), 110f, 200f, 36f), kit.onPrimaryTile, 32f, 165f, 0f, 0.5f)
    shape(shapeOf(w), 150f, 136f, 58f, kit.onPrimaryTile)
    icon(w.sky.symbol(isNight(w)), 30f, kit.primaryTile, 179f, 165f, 1)
}
