package dev.md3.widgets.utility

import android.graphics.Path
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.engine.wavyBar
import dev.md3.widgets.widget.Config
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/* Widgets the shell does not have, made for the phone. */

/** The time of day, the user's name, the date and the sky. */
val Greeting = WidgetSpec("greeting", "Greeting", width = 492f, needs = setOf(Need.WEATHER), pace = Pace.QUARTER, opens = Opens.CALENDAR) {
    card()
    val night = at.hour24 < 6 || at.hour24 >= 21
    val weather = at.status.weather
    shape(if (night) "Cookie12Sided" else "Sunny", 306f, 30f, 180f, colors.primaryContainer)
    icon(weather?.sky?.symbol ?: if (night) Sym.bedtime else Sym.wb_sunny, 84f, colors.onPrimaryContainer, 396f, 120f, 1)
    val name = Config.name(context)
    val hello = "Good ${if (night) "night" else at.partOfDay.lowercase()}" + if (name.isEmpty()) "" else ",\n$name"
    // The name gets a line of its own.
    var y = 24f
    hello.split('\n').forEachIndexed { i, line ->
        val style = fit(line, Type(if (i == 0) 40f else 46f, if (i == 0) 500 else 800, 100, 100), 280f, 60f, 18f)
        text(elide(line, style, 280f), style, if (i == 0) colors.text else colors.accent, 24f, y)
        y += style.height
    }
    text(at.date("EEEE, d MMMM"), plain(18f), colors.subtext, 24f, if (weather == null) 216f else 176f, ay = 1f)
    if (weather != null) {
        val style = Type(16f, 600, 100, 100)
        val label = elide("${weather.temperature}° · ${weather.sky.label}", style, 230f)
        val wide = measure(label, style) + 28
        rect(24f, 184f, wide, 34f, 17f, colors.secondaryContainer)
        center(label, style, colors.onSecondaryContainer, 24 + wide / 2, 201f)
    }
}

/** How much of the day, week, month and year is over. */
val TimeBars = tool("time_left", "Time left", 492f, own = listOf(toggle("remaining", "Show what is left", false))) {
    card()
    val today = at.now.toLocalDate()
    val week = today.with(WeekFields.of(at.locale).dayOfWeek(), 1)
    val month = today.withDayOfMonth(1)
    val year = today.withDayOfYear(1)
    listOf(
        Triple("Day", today, today.plusDays(1)), Triple("Week", week, week.plusWeeks(1)),
        Triple("Month", month, month.plusMonths(1)), Triple("Year", year, year.plusYears(1)),
    ).forEachIndexed { i, (label, from, to) ->
        val whole = Duration.between(from.atStartOfDay(), to.atStartOfDay()).toMinutes()
        val over = Duration.between(from.atStartOfDay(), at.now).toMinutes().toFloat() / whole
        val share = if (set.bool("remaining")) 1 - over else over
        val y = 46f + i * 49
        text(label, Type(18f, 600, 100, 100), colors.text, 24f, y, ay = 0.5f)
        wavyBar(104f, y, 296f, share, if (i == 0) colors.accent else colors.accent.alpha(0.9f - i * 0.15f), colors.pillBg, 10f, 7f)
        text("${(share * 100).toInt()}%", Type(18f, 700, 100, 100), colors.accent, 468f, y, 1f, 0.5f)
    }
}

private const val MONTH = 29.530588853
private val NEW_MOON = LocalDateTime.of(2000, 1, 6, 18, 14)

/** Days since the last new moon. */
internal fun moonAge(utc: LocalDateTime) = (Duration.between(NEW_MOON, utc).toMinutes() / 1440.0).mod(MONTH)

private val PHASES = listOf("New moon", "Waxing crescent", "First quarter", "Waxing gibbous", "Full moon", "Waning gibbous", "Last quarter", "Waning crescent")

/** The moon as it stands tonight. */
val Moon = tool("moon", "Moon", own = listOf(toggle("southern", "Seen from the south", false))) {
    card()
    val age = moonAge(at.now.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime())
    val share = age / MONTH
    val r = 62f
    val y = 86f
    shape("Cookie12Sided", cx - 76, y - 76, 152f, colors.primaryContainer)
    circle(cx, y, r, colors.onPrimaryContainer.alpha(0.2f))
    // Half a circle of light and the edge of the shadow, an ellipse that swells and shrinks.
    val edge = r * cos(2 * PI * share).toFloat()
    val lit = Path().apply {
        for (i in 0..60) {
            val a = -PI / 2 + PI * i / 60
            lineOrMove(i, cx + r * cos(a).toFloat(), y + r * sin(a).toFloat())
        }
        for (i in 60 downTo 0) {
            val a = -PI / 2 + PI * i / 60
            lineTo(cx + edge * cos(a).toFloat(), y + r * sin(a).toFloat())
        }
        close()
    }
    // Waxing it is lit on the right, waning on the left; south of the equator the other way round.
    val left = share > 0.5 != set.bool("southern")
    turned(if (left) 180f else 0f, cx, y) { path(lit, colors.onPrimaryContainer) }
    val name = PHASES[(share * 8).roundToInt() % 8]
    text(name, fit(name, Type(20f, 700, 100, 100), 208f, 30f, 14f), colors.text, cx, 172f, 0.5f)
    val full = ((MONTH / 2 - age).mod(MONTH)).roundToInt()
    val light = (abs(1 - cos(2 * PI * share)) * 50).roundToInt()
    text(if (full == 0) "$light% lit" else "$light% lit · full in $full d", plain(15f), colors.subtext, cx, 199f, 0.5f)
}

private fun Path.lineOrMove(i: Int, x: Float, y: Float) = if (i == 0) moveTo(x, y) else lineTo(x, y)

/** A dot for every day of the year. */
val YearDots = tool("year_dots", "Year in dots", 492f, opens = Opens.CALENDAR) {
    card()
    val today = at.now.toLocalDate()
    val days = today.lengthOfYear()
    val columns = 31
    val step = 448f / columns
    text("${today.year}", Type(24f, 800, 100, 100), colors.text, 22f, 12f)
    val left = "${days - today.dayOfYear} days left"
    text(left, Type(16f, 500, 100, 100), colors.subtext, 470f, 18f, 1f)
    for (day in 1..days) {
        val x = 22 + step * ((day - 1) % columns + 0.5f)
        val y = 48 + step * ((day - 1) / columns + 0.5f)
        when {
            day == today.dayOfYear -> shape("Cookie9Sided", x - 8, y - 8, 16f, colors.accent)
            day < today.dayOfYear -> circle(x, y, 4.6f, colors.accent.alpha(0.65f))
            else -> circle(x, y, 4.6f, colors.pillBg)
        }
    }
}

/** A die that rolls when tapped. */
val Dice = tool("dice", "Dice", own = listOf(hidden("face"), hidden("rolls"))) {
    card()
    val face = set.text("face").toIntOrNull()?.coerceIn(1, 6) ?: 5
    val rolls = set.text("rolls").toIntOrNull() ?: 0
    // Every roll leaves it in another shape and at another angle.
    val shapes = listOf("Cookie4Sided", "Square", "Clover4Leaf", "Cookie6Sided", "Cookie9Sided", "Sunny")
    turned(rolls * 23f % 40 - 20, cx, cy) {
        shape(shapes[rolls.mod(shapes.size)], cx - 90, cy - 90, 180f, colors.accent)
        val far = 32f
        val spots = buildList {
            if (face % 2 == 1) add(0f to 0f)
            if (face > 1) { add(-far to -far); add(far to far) }
            if (face > 3) { add(far to -far); add(-far to far) }
            if (face == 6) { add(-far to 0f); add(far to 0f) }
        }
        spots.forEach { (x, y) -> circle(cx + x, cy + y, 11f, colors.onAccent) }
    }
    zone(0f, 0f, width, height, put("face=${Random.nextInt(1, 7)};rolls=${(rolls + 1) % 1000}"), "$face. Roll the die")
}
