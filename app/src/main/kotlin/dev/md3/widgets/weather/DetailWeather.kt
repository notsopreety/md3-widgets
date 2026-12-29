package dev.md3.widgets.weather

import android.graphics.Path
import dev.md3.widgets.engine.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* One thing about the weather each. */

private val HEAD = Type(17f, 600, 100, 100)

private fun Pen.head(symbol: Char, label: String, color: Int = colors.subtext) {
    icon(symbol, 22f, color, 30f, 31f, 1)
    text(label, HEAD, color, 48f, 31f, 0f, 0.5f)
}

/** The wind on a compass; the arrow flies with it. */
val WindWeather = weather("weather_wind", "Wind", flow = Flow.CENTRE) { w ->
    card()
    for (i in 0 until 48) if (i % 12 != 0) {
        val a = i * PI / 24
        val long = if (i % 6 == 0) 12f else 7f
        line(
            cx + (102 * sin(a)).toFloat(), cy - (102 * cos(a)).toFloat(), cx + ((102 - long) * sin(a)).toFloat(), cy - ((102 - long) * cos(a)).toFloat(),
            3f, colors.subtext.alpha(0.45f),
        )
    }
    listOf("N", "E", "S", "W").forEachIndexed { i, name ->
        val a = i * PI / 2
        center(name, Type(19f, 750, 100, 100), if (i == 0) colors.accent else colors.text, cx + (95 * sin(a)).toFloat(), cy - (95 * cos(a)).toFloat())
    }
    shape("Cookie12Sided", cx - 54, cy - 54, 108f, colors.pillBg)
    turned(w.windFrom + 180) { icon(Sym.navigation, 34f, colors.accent, cx, cy - 66, 1) }
    val speed = w.wind.substringBefore(' ')
    val style = fit(speed, Type(48f, 760, 90, 100), 80f, 60f, 24f)
    center(speed, style, colors.text, cx, cy - 8)
    center(w.wind.substringAfter(' ', ""), Type(16f, 550, 100, 100), colors.subtext, cx, cy + 26)
}

/** The water in the air, as high as it stands. */
val HumidityWeather = weather("weather_humidity", "Humidity") { w ->
    val share = (w.humidity.removeSuffix("%").toIntOrNull() ?: 0) / 100f
    masked(rounded(0f, 0f, width, height, Rounding.LARGE)) {
        rect(0f, 0f, width, height, 0f, tint(colors.card))
        for (layer in 0..1) {
            val top = height * (1 - share) + if (layer == 0) -10 else 4
            path(
                Path().apply {
                    moveTo(0f, height)
                    for (i in 0..60) lineTo(width * i / 60, top + 7 * sin(i / 60f * 4 * PI + layer * 2.2).toFloat())
                    lineTo(width, height)
                    close()
                },
                if (layer == 0) colors.pillFill.alpha(0.55f) else colors.pillFill,
            )
        }
    }
    w.dew?.let { text("Dew point $it°", Type(17f, 550, 100, 100), if (height * (1 - share) < 62) colors.onPillFill else colors.subtext, 20f, 62f, 0f, 0.5f) }
    // Written on water or above it.
    head(Sym.water_drop, "Humidity", if (share > 0.88f) colors.onPillFill else colors.subtext)
    val low = share > 0.32f
    text(w.humidity, Type(72f, 760, 90, 100), if (low) colors.onPillFill else colors.text, 20f, 226f, 0f, 1f)
}

/** How far one can see. */
val VisibilityWeather = weather("weather_visibility", "Visibility") { w ->
    card()
    head(Sym.visibility, "Visibility")
    val metres = w.visibility
    // Rows of hills; those too far away are lost in the haze.
    val clear = when { metres == null -> 0; metres >= 20_000 -> 5; metres >= 10_000 -> 4; metres >= 4_000 -> 3; metres >= 1_000 -> 2; else -> 1 }
    repeat(5) { i ->
        val near = 4 - i
        rect(20 + near * 14f, 58f + i * 14, 200 - near * 28f, 8f, 4f, if (near < clear) colors.accent.alpha(1 - near * 0.14f) else colors.pillBg)
    }
    val miles = w.unit == "°F"
    val far = metres?.let { if (miles) it / 1609.344f else it / 1000f }
    val number = when { far == null -> "–"; far < 10 -> "%.1f".format(Locale.ROOT, far).removeSuffix(".0"); else -> "${far.roundToInt()}" }
    val end = 20 + text(number, Type(68f, 760, 90, 100), colors.text, 20f, 212f, 0f, 1f)
    text(if (miles) "mi" else "km", Type(22f, 550, 100, 100), colors.subtext, end + 6, 200f, 0f, 1f)
    val words = when (clear) { 0 -> "Not reported"; 5 -> "Very clear"; 4 -> "Clear"; 3 -> "Hazy"; 2 -> "Poor"; else -> "Fog" }
    text(words, Type(16f, 600, 100, 100), colors.accent, 21f, 226f, 0f, 1f)
}

/** The UV index on its scale from 0 to 11. */
val UvWeather = weather("weather_uv", "UV index", flow = Flow.CENTRE) { w ->
    card()
    val word = when { w.uv <= 2 -> "Low"; w.uv <= 5 -> "Moderate"; w.uv <= 7 -> "High"; w.uv <= 10 -> "Very high"; else -> "Extreme" }
    val steps = 11
    repeat(steps) { i ->
        val on = i < w.uv
        arc(cx, cy + 8, 88f, 150 + i * 240f / steps + 1.5f, 240f / steps - 3, 16f, if (!on) colors.pillBg else if (w.uv >= 8) colors.warning else colors.accent, round = false)
    }
    center("${w.uv}", Type(80f, 760, 100, 100), colors.text, cx, cy)
    center("UV index", Type(15f, 550, 100, 100), colors.subtext, cx, cy + 48)
    center(word, Type(20f, 700, 100, 100), if (w.uv >= 8) colors.warning else colors.accent, cx, cy + 84)
}
