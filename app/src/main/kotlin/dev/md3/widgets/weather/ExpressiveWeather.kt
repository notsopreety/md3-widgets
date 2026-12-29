package dev.md3.widgets.weather

import android.graphics.Path
import android.graphics.RectF
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Family
import dev.md3.widgets.engine.Mood
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.mix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// WeatherMonolithWidget
val MonolithWeather = weather("weather_monolith", "Monolith") { w ->
    card()
    val city = Type(12f, 720, 125, spacing = 1.6f)
    text(elide(w.city.uppercase(at.locale), city, 138f), city, colors.subtext, 18f, 18f)
    paragraph(w.sky.label, Type(20f, 330, 100, 100, slnt = -10), colors.text, 18f, 22 + city.height, 138f, 2, 0.9f)
    shape(shapeOf(w), 168f, 14f, 58f, colors.accent)
    icon(w.sky.symbol, 26f, colors.onAccent, 197f, 43f, 1)

    val degrees = "${w.temperature}"
    val style = fit(degrees, Type(158f, 880, 25, 50), 168f, 400f, 60f)
    val wide = baseline(degrees, style, colors.text, 14f, 224f)
    baseline("°", Type(64f, 260, 100, 100), colors.accent, 16 + wide, 224f - ((style.size - 64) * 0.72f).roundToInt() / ease.ky)

    val today = w.days.firstOrNull() ?: return@weather
    val number = Type(19f, 640, 70, 100)
    fun extreme(value: Int, symbol: Char, y: Float, color: Int, tint: Int) {
        val x = 222 - text("$value°", number, color, 222f, y, 1f, 0.5f) - 8
        icon(symbol, 14f, tint, x, y)
    }
    extreme(today.high, Sym.arrow_upward, 222 - number.height * 1.5f, colors.text, colors.accent)
    extreme(today.low, Sym.arrow_downward, 222 - number.height * 0.5f, colors.subtext, colors.subtext)
}

// WeatherDaylightWidget
val DaylightWeather = weather("weather_daylight", "Daylight", 492f) { w ->
    card()
    val city = Type(15f, 560, 100, 100)
    text(elide(w.city, city, 200f), city, colors.subtext, 18f, 18f)
    val degrees = "${w.temperature}°"
    // Text.HorizontalFit keeps the line as tall as the full size would be.
    val big = fit(degrees, Type(92f, 230, 151, 100), 210f, 400f, 40f)
    text(degrees, big, colors.text, 15f, 16 + city.height)
    paragraph(
        w.sky.label.uppercase(at.locale), Type(22f, 820, 55), colors.accent, 18f, 12 + city.height + big.height, 200f, 2, 0.85f,
    )
    text("Feels like ${w.feels}°", Type(15f, 450, 100, 100, slnt = -10), colors.subtext, 18f, 222f, 0f, 1f)

    val night = isNight(w)
    val passed = if (night) {
        val since = Math.floorMod(at.hour24 * 60 + at.minute - w.sunset, 1440)
        (since.toFloat() / (1440 - (w.sunset - w.sunrise))).coerceIn(0f, 1f)
    } else {
        daylight(at, w)
    }
    val middle = 236 + 119f
    val rx = 93f
    val horizon = 18 + 152f
    val ry = 128f
    val oval = RectF(middle - rx, horizon - ry, middle + rx, horizon + ry)
    stroke(Path().apply { addArc(oval, 180f, 180f) }, 10f, colors.pillBg)
    stroke(Path().apply { addArc(oval, 180f, max(0.5f, 180 * passed)) }, 10f, if (night) colors.inner else colors.accent)

    rect(236f, horizon + 14, 238f, 38f, 19f, colors.pillBg)
    val time = Type(15f, 650, 85, 100)
    icon(Sym.wb_twilight, 16f, colors.subtext, 258f, horizon + 33)
    text(at.clock(w.sunrise), time, colors.text, 270f, horizon + 33, 0f, 0.5f)
    icon(Sym.nights_stay, 16f, colors.subtext, 452f, horizon + 33)
    text(at.clock(w.sunset), time, colors.text, 440f, horizon + 33, 1f, 0.5f)

    val angle = PI * (1 + passed)
    val px = (middle + rx * cos(angle)).toFloat()
    val py = (horizon + ry * sin(angle)).toFloat()
    val body = if (night) "Circle" else "VerySunny"
    shape(body, px - 31, py - 31, 62f, tint(colors.card))
    shape(body, px - 25, py - 25, 50f, if (night) colors.inner else colors.accent)
    icon(if (night) Sym.bedtime else w.sky.symbol, 22f, if (night) colors.text else colors.onAccent, px, py, 1)
}

// WeatherRangesWidget
val RangesWeather = weather("weather_ranges", "Week", 240f, 492f) { w ->
    card()
    val hero = Path().apply { addRoundRect(RectF(12f, 12f, 228f, 208f), 24f, 24f, Path.Direction.CW) }
    masked(hero) {
        path(hero, colors.accent)
        shape(shapeOf(w), 136f, 38f, 150f, mix(colors.onAccent, colors.accent, 0.2f))
    }
    icon(w.sky.symbol, 34f, colors.accent, 187f, 113f, 1)
    val city = Type(16f, 600, 100, 100)
    text(elide(w.city, city, 96f), city, colors.onAccent, 28f, 28f)
    val sky = Type(16f, 500, 110, 100, slnt = -10)
    text(elide(w.sky.label, sky, 184f), sky, colors.onAccent, 28f, 192f, 0f, 1f, 0.85f)
    text("${w.temperature}°", Type(88f, 560, 100, 100), colors.onAccent, 24f, 202 - sky.height, 0f, 1f)

    val days = w.days.take(5)
    val low = days.minOfOrNull { it.low } ?: 0
    val high = days.maxOfOrNull { it.high } ?: 1
    val row = (492 - 218 - 12 - 16) / 5f
    val dayStyle = Type(13f, 700, family = Family.EXPRESSIVE, spacing = 0.6f)
    days.forEachIndexed { i, day ->
        val y = 218 + i * (row + 4) + row / 2
        val today = i == 0
        val name = (if (today) "Today" else weekday(day)).uppercase(at.locale)
        text(elide(name, dayStyle, 47f), dayStyle, if (today) colors.accent else colors.text, 16f, y, 0f, 0.5f)
        icon(day.sky.symbol, 18f, colors.subtext, 71f, y, 1)
        text("${day.low}°", Type(14f, 500, 75, 100), colors.subtext, 110f, y, 1f, 0.5f)
        text("${day.high}°", Type(14f, 760, 75, 100), colors.text, 202f, y, 0f, 0.5f)
        val from = share(day.low, low, high)
        val track = 78f
        rect(118f, y - 5, track, 10f, 5f, colors.pillBg)
        val wide = max(10f, track * (share(day.high, low, high) - from))
        rect(118 + track * from, y - 5, wide, 10f, 5f, if (today) colors.accent else colors.pillFill)
        if (today) rect(118 + track * share(w.temperature, low, high) - 2, y - 10, 4f, 20f, 2f, colors.text)
    }
}

// WeatherRibbonWidget
val RibbonWeather = weather("weather_ribbon", "Ribbon", 492f) { w ->
    card()
    val x = 24 + text("${w.temperature}°", Type(80f, 110, 100, 100), colors.text, 14f, 4f)
    var edge = 474f
    w.days.firstOrNull()?.let { today ->
        val style = Type(12f, 700, 90, 100)
        listOf("H ${today.high}°", "L ${today.low}°").forEachIndexed { i, label ->
            val wide = measure(label, style) + 18
            rect(474 - wide, 22f + i * 26, wide, 24f, 12f, if (i == 0) colors.accent else colors.pillBg)
            center(label, style, if (i == 0) colors.onAccent else colors.text, 474 - wide / 2, 34f + i * 26)
            edge = minOf(edge, 474 - wide)
        }
    }
    val sky = Type(21f, 950, 80)
    val room = edge - 10 - x
    text(elide(w.sky.label.uppercase(at.locale), sky, room), sky, colors.text, x, 24f)
    val city = Type(15f, family = Family.READING)
    text(elide(w.city, city, room), city, colors.subtext, x, 24 + sky.height)

    val steps = w.ahead(at.hour24).take(8)
    if (steps.isEmpty()) return@weather
    val low = steps.minOf { it.temperature }
    val high = steps.maxOf { it.temperature }
    val base = 96 + 104f
    val points = steps.mapIndexed { i, step ->
        val px = 18 + 22 + 412f * (if (steps.size > 1) i / (steps.size - 1f) else 0.5f)
        px to base - 26 - (base - 26 - 118) * share(step.temperature, low, high)
    }
    rect(18f, base, 456f, 3f, 1.5f, colors.pillBg)
    if (points.size > 1) {
        val ridge = Path().apply {
            moveTo(points[0].first, points[0].second)
            for ((a, b) in points.zipWithNext()) (a.first + b.first).let { cubicTo(it / 2, a.second, it / 2, b.second, b.first, b.second) }
        }
        val area = Path(ridge).apply {
            lineTo(points.last().first, base)
            lineTo(points.first().first, base)
            close()
        }
        path(area, mix(colors.accent, tint(colors.card), 0.28f))
        stroke(ridge, 4f, colors.accent)
    }
    steps.forEachIndexed { i, step ->
        val (px, py) = points[i]
        val now = i == 0
        val degrees = Type(13f, if (now) 800 else 600, 90, 100)
        text("${step.temperature}°", degrees, if (now) colors.accent else colors.text, px, py - 4, 0.5f, 1f)
        val label = if (now) "Now" else "${step.hour.toString().padStart(2, '0')}h"
        text(label, Type(11f, 550, 100, 100), colors.subtext, px, base + 6, 0.5f)
    }
    rect(points[0].first - 1.5f, points[0].second, 3f, base - points[0].second, 1.5f, colors.accent)
}

// WeatherCollageWidget
val CollageWeather = weather("weather_collage", "Collage") { w ->
    card()
    shape(shapeOf(w), 12f, 12f, 158f, colors.accent)
    val degrees = Type(54f, 700, family = Family.EXPRESSIVE)
    val tall = 26 * 1.2f
    val top = 95 - (tall - 8 + degrees.height) / 2
    icon(w.sky.symbol, 26f, colors.onAccent, 91f, top + tall / 2, 1)
    text("${w.temperature}°", degrees, colors.onAccent, 91f, top + tall - 8, 0.5f)

    circle(192f, 54f, 36f, colors.inner)
    turned(w.windFrom + 180, 192f, 26 + 28 * 0.6f) { icon(Sym.arrow_upward, 28f, colors.text, 192f, 26 + 28 * 0.6f, 1) }
    text(w.wind.takeWhile { it.isDigit() }, Type(17f, 700, 60, 100), colors.text, 192f, 79f, 0.5f, 1f)

    shape("Clover4Leaf", 122f, 122f, 104f, colors.pillFill)
    val humidity = Type(22f, 800, 125, 100)
    val start = 174 - (21.6f - 2 + humidity.height) / 2
    icon(Sym.humidity_percentage, 18f, colors.onPillFill, 174f, start + 10.8f, 1)
    text(w.humidity, humidity, colors.onPillFill, 174f, start + 19.6f, 0.5f)

    shape("Sunny", 22f, 170f, 60f, colors.highlight)
    val label = Type(9f, 700, 120, spacing = 1f)
    val uv = Type(20f, 600, 100, 100, slnt = -10)
    val y = 200 - (label.height - 4 + uv.height) / 2
    text("UV", label, colors.onHighlight, 52f, y, 0.5f)
    text("${w.uv}", uv, colors.onHighlight, 52f, y + label.height - 4, 0.5f)
}

private fun noise(column: Int, row: Int): Float {
    val v = sin(column * 12.9898 + row * 78.233) * 43758.5453
    return (v - floor(v)).toFloat()
}

private val BOLT = listOf(4, 4, 3, 3, 4, 4, 3, 3)

// WeatherPatternWidget
val PatternWeather = weather("weather_pattern", "Pattern") { w ->
    card()
    val c = 25f
    val mood = w.sky.mood
    val night = isNight(w)
    for (row in 0..7) for (column in 0..7) {
        // Room for the temperature.
        if (column < 3 && row > 5) continue
        val x = 20 + c * (column + 0.5f)
        val y = 20 + c * (row + 0.5f)
        fun dot(size: Float, color: Int) = circle(x, y, size / 2, color)
        fun bar(wide: Float, tall: Float, color: Int, angle: Float = 0f) =
            turned(angle, x, y) { rect(x - wide / 2, y - tall / 2, wide, tall, minOf(wide, tall) / 2, color) }
        val far = hypot(7f - column, row.toFloat()) / hypot(7f, 7f)
        when (mood) {
            Mood.CLEAR -> dot(max(2f, c * 0.92f * max(0f, 1 - far).pow(if (night) 2.2f else 1.3f)), colorOf(Mood.CLEAR))
            Mood.PARTLY ->
                if (far < 0.45f) dot(max(3f, c * 0.9f * (1 - far / 0.45f)), colorOf(Mood.CLEAR))
                else dot(c * (0.25f + 0.6f * row / 7), colorOf(Mood.CLOUD))
            Mood.CLOUD -> dot(c * (0.3f + 0.55f * (0.5f + 0.5f * sin(column * 1.1f + row * 0.6f))), colorOf(Mood.CLOUD))
            Mood.FOG -> bar(c * (0.55f + 0.4f * noise(column, row)), c * 0.22f, colorOf(if (row % 2 == 0) Mood.FOG else Mood.CLOUD))
            Mood.SNOW -> noise(column, row).let { if (it > 0.45f) dot(c * (0.18f + 0.3f * it), colorOf(Mood.SNOW)) }
            Mood.RAIN, Mood.STORM ->
                if (mood == Mood.STORM && row in 1..6 && column == BOLT[row]) dot(c * 0.78f, colorOf(Mood.STORM))
                else bar(c * 0.16f, c * (0.5f + 0.35f * noise(column, row)), colorOf(if (mood == Mood.STORM) Mood.CLOUD else Mood.RAIN), 18f)
        }
    }
    baseline("${w.temperature}°", Type(40f, 520, 88, 100), colors.text, 20f, 220f)
}

// WeatherSilhouetteWidget
val SilhouetteWeather = weather("weather_silhouette", "Silhouette", 240f, 492f) { w ->
    card()
    val style = Type(30f, 380, 100, 100)
    val middle = 18 + max(style.height, 31.2f) / 2
    icon(w.sky.symbol, 26f, colors.accent, 31f, middle, 1)
    text("${w.temperature}°", style, colors.text, 50f, middle, 0f, 0.5f)
    val steps = w.ahead(at.hour24)
    if (steps.isEmpty()) return@weather
    val low = steps.minOf { it.temperature }
    val high = steps.maxOf { it.temperature }
    fun midnight(i: Int) = i > 0 && steps[i].hour == 0
    val row = (492 - 36 - 52 - 3f * (steps.size - 1) - 12 * steps.indices.count(::midnight)) / steps.size
    var y = 70f
    steps.forEachIndexed { i, step ->
        if (midnight(i)) y += 12
        val wide = 204 * (0.22f + 0.78f * share(step.temperature, low, high))
        rect(cx - wide / 2, y, wide, row, row / 2, colorOf(step.sky.mood))
        y += row + 3
    }
}

// WeatherStripWidget
val StripWeather = weather("weather_strip", "Strip", 492f) { w ->
    card()
    val days = w.days.take(5)
    val low = days.minOfOrNull { it.high } ?: 0
    val high = days.maxOfOrNull { it.high } ?: 1
    val wide = (468 - 24) / 5f
    val dayStyle = Type(11f, 650, 125, spacing = 1.2f)
    val lowStyle = Type(17f, 330, 100, 100)
    val highStyle = Type(40f, 780, 50, 100)
    days.forEachIndexed { i, day ->
        val x = 12 + i * (wide + 6)
        val middle = x + wide / 2
        val today = i == 0
        val content = if (today) colors.onAccent else colors.text
        val fill = if (today) colors.onAccent else colorOf(day.sky.mood)
        rect(x, 12f, wide, 216f, Rounding.LARGE, if (today) colors.accent else colors.pillBg)
        val y = 22 + 56 * (1 - share(day.high, low, high))
        shape(day.sky.mood.shape, middle - 26, y, 52f, fill)
        icon(day.sky.symbol, 22f, if (today) colors.accent else colors.contentOn(fill), middle, y + 26, 1)
        val name = (if (today) "Today" else weekday(day)).uppercase(at.locale)
        text(name, dayStyle, content, middle, 216f, 0.5f, 1f)
        val above = 216 - dayStyle.height - 2
        text("${day.low}°", lowStyle, content, middle, above, 0.5f, 1f, 0.7f)
        text("${day.high}°", highStyle, content, middle, above - lowStyle.height + 6, 0.5f, 1f)
    }
}

// WeatherDialWidget
val DialWeather = weather("weather_dial", "Dial", flow = Flow.CENTRE) { w ->
    card()
    ring(cx, cy, 70f, 6f, colors.pillBg)
    val steps = w.ahead(at.hour24).take(8)
    val low = steps.minOfOrNull { it.temperature } ?: 0
    val high = steps.maxOfOrNull { it.temperature } ?: 1
    fun around(angle: Float, radius: Float) =
        (cx + radius * cos(Math.toRadians(angle.toDouble()))).toFloat() to (cy + radius * sin(Math.toRadians(angle.toDouble()))).toFloat()
    for (step in steps) {
        val start = step.hour * 15f - 90
        arc(cx, cy, 70f, start + 1.5f, 42f, 8 + 16 * share(step.temperature, low, high), colorOf(step.sky.mood), round = false)
        val (x, y) = around(start + 22.5f, 100f)
        center("${step.temperature}°", Type(12f, 680, 85, 100), colors.text, x, y)
    }
    for (hour in listOf(0, 6, 12, 18)) {
        val (x, y) = around(hour * 15f - 90, 48f)
        center("$hour", Type(10f, 500, 100, 100), colors.subtext, x, y)
    }
    turned((at.hour24 + at.minute / 60f) * 15) { rect(cx - 2, cy - 56, 4f, 20f, 2f, colors.accent) }
    val style = Type(34f, 700, 95, 100)
    val top = cy - (21.6f - 6 + style.height) / 2
    icon(w.sky.symbol, 18f, colors.accent, cx, top + 10.8f, 1)
    text("${w.temperature}°", style, colors.text, cx, top + 15.6f, 0.5f)
}

/** The dots of each picture, as columns and rows; rows count upwards. */
private object Dots {
    private val cloud = listOf(
        listOf(1, 2), listOf(0, 1, 2, 3), listOf(0, 1, 2, 3, 4, 5), listOf(0, 1, 2, 3, 4, 5), listOf(0, 1, 2, 3), listOf(0, 1, 2, 3, 4),
        (0..7).toList(), (0..7).toList(), (0..5).toList(), (0..4).toList(), (0..2).toList(), listOf(0, 1),
    )
    private val smallCloud = listOf(
        emptyList(), listOf(1, 2), (0..3).toList(), (0..4).toList(), (0..4).toList(), (0..3).toList(), (0..4).toList(),
    )

    private fun columns(all: List<List<Int>>, up: Int = 0) = all.flatMapIndexed { x, ys -> ys.map { x to it + up } }
    private fun row(y: Int, xs: IntRange) = xs.map { it to y }

    val sun = (3..5).flatMap { x -> (3..5).map { x to it } } +
        listOf(4 to 7, 4 to 1, 1 to 4, 7 to 4, 2 to 6, 6 to 6, 2 to 2, 6 to 2)
    val moon = row(7, 2..3) + row(6, 1..3) + row(5, 0..2) + row(4, 0..2) + row(3, 0..2) + row(2, 1..3) + row(1, 2..4) +
        row(0, 3..4) + listOf(7 to 7, 7 to 5, 6 to 6, 8 to 6)
    val cloudOnly = columns(cloud)
    val cloudSun = listOf(1 to 5, 2 to 7, 4 to 8, 6 to 7, 7 to 5) +
        columns(smallCloud + listOf((0..4).toList(), (0..3).toList(), (0..2).toList(), listOf(1)))
    val cloudMoon = row(8, 7..8) + row(7, 6..7) + row(6, 6..7) + row(5, 7..8) + (10 to 8) +
        columns(smallCloud + listOf((0..3).toList(), (0..2).toList(), listOf(1)))
    val rain = columns(cloud, 3) + listOf(2 to 1, 3 to 0, 5 to 1, 6 to 0, 8 to 1, 9 to 0)
    val thunder = columns(cloud, 4) + listOf(6 to 4, 5 to 3, 4 to 2, 5 to 2, 4 to 1, 3 to 0)
    val snow = columns(cloud, 3) + listOf(2 to 1, 4 to 0, 6 to 1, 8 to 0, 10 to 1)
    val fog = row(5, 2..9) + row(3, 1..10) + row(1, 2..9)

    fun of(mood: Mood, night: Boolean) = when (mood) {
        Mood.CLEAR -> if (night) moon else sun
        Mood.PARTLY -> if (night) cloudMoon else cloudSun
        Mood.CLOUD -> cloudOnly
        Mood.FOG -> fog
        Mood.RAIN -> rain
        Mood.SNOW -> snow
        Mood.STORM -> thunder
    }
}

// NothingWeatherWidget
val NothingWeather = weather("nothing_weather_circle", "Nothing dots", flow = Flow.WHOLE) { w ->
    shadowed(shadows) { circle(cx, cy, 120f, tint(colors.card)) }
    val dots = Dots.of(w.sky.mood, at.hour24 !in 6..17)
    val left = dots.minOf { it.first }
    val right = dots.maxOf { it.first }
    val bottom = dots.minOf { it.second }
    val top = dots.maxOf { it.second }
    val step = (132 - 28f) / maxOf(right - left + 1, top - bottom + 1)
    for ((x, y) in dots) {
        circle(cx + (x - (left + right) / 2f) * step, cy - (y - (bottom + top) / 2f) * step, max(1.5f, step * 0.4f), colors.text)
    }
}
