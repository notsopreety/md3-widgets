package dev.md3.widgets.weather

import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Mood
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Samples
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Weather
import dev.md3.widgets.engine.WidgetSpec

/*
 * Ports of the shell's weather widgets (ii-p3drovfx, GPL-3.0), in its design units. The
 * original's name is given above each one.
 */

internal val SHAPES = listOf(
    "Cookie9Sided" to "9-sided cookie", "Cookie12Sided" to "12-sided cookie", "Cookie7Sided" to "7-sided cookie",
    "Cookie6Sided" to "6-sided cookie", "Cookie4Sided" to "4-sided cookie", "Circle" to "Circle", "Pill" to "Pill",
    "Clover4Leaf" to "4-leaf clover", "Clover8Leaf" to "8-leaf clover", "Sunny" to "Sunny", "VerySunny" to "Very sunny",
    "Flower" to "Flower", "Puffy" to "Puffy", "SoftBurst" to "Soft burst", "Gem" to "Gem", "Pentagon" to "Pentagon",
)

/** A widget that is about the weather and nothing else. A tap asks for a new report. */
internal fun weather(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(),
    bleed: Float = 0f, without: Set<String> = emptySet(), flow: Flow = Flow.SPREAD, draw: Pen.(Weather) -> Unit,
) = WidgetSpec(
    id, name, width = width, height = height, own = own, bleed = bleed, without = without,
    needs = setOf(Need.WEATHER), requires = Need.WEATHER, pace = Pace.QUARTER, opens = Opens.WEATHER, flow = flow,
) { draw(at.status.weather ?: Samples.weather) }

internal fun Pen.isNight(w: Weather) = daylight(at, w) !in 0f..1f

/** How much of the day has passed: 0 at sunrise, 1 at sunset. */
internal fun daylight(at: Moment, w: Weather): Float =
    if (w.sunset <= w.sunrise) 0.5f else (at.hour24 * 60 + at.minute - w.sunrise).toFloat() / (w.sunset - w.sunrise)

internal fun Pen.shapeOf(w: Weather) = if (isNight(w)) w.sky.mood.night else w.sky.mood.shape

/** The colour that stands for a kind of weather. */
internal fun Pen.colorOf(mood: Mood) = when (mood) {
    Mood.CLEAR -> colors.accent
    Mood.PARTLY -> colors.highlight
    Mood.CLOUD -> colors.inner
    Mood.FOG -> colors.surfaceVariant
    Mood.RAIN -> colors.pillFill
    Mood.SNOW -> colors.subtext
    Mood.STORM -> colors.warning
}

internal fun Pen.weekday(day: Weather.Day, pattern: String = "EEE") =
    day.date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, at.locale)).replace(".", "")

/** Where [value] lies between [low] and [high], 0 to 1. */
internal fun share(value: Int, low: Int, high: Int) = ((value - low).toFloat() / maxOf(1, high - low)).coerceIn(0f, 1f)
