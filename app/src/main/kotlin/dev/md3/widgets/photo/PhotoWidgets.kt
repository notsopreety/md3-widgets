package dev.md3.widgets.photo

import android.graphics.Path
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Rounding
import dev.md3.widgets.engine.Samples
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Shapes
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Weather
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.alpha
import dev.md3.widgets.engine.argb
import dev.md3.widgets.engine.choice
import dev.md3.widgets.engine.digits
import dev.md3.widgets.engine.image
import dev.md3.widgets.engine.plain
import dev.md3.widgets.engine.toggle

/* Ports of the shell's photo widgets (ii-p3drovfx, GPL-3.0). */

private val PHOTO = Setting.Photo("photo", "Photo", "Look")

private fun photo(id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), needs: Set<Need<*>> = emptySet(), flow: Flow = Flow.SPREAD, draw: Pen.() -> Unit) =
    WidgetSpec(
        id, name, width = width, height = height, own = listOf(PHOTO) + own, needs = needs,
        pace = if (needs.isEmpty()) Pace.DAY else Pace.QUARTER, opens = Opens.NOTHING, flow = flow, draw = draw,
    )

/** The chosen picture inside [outline]; until there is one, an example that says what to do. */
private fun Pen.picture(outline: Path, x: Float, y: Float, w: Float, h: Float, under: Int) = masked(outline) {
    val chosen = Photos.load(context, set.text("photo"))
    if (chosen == null) {
        image(Samples.picture, x, y, w, h)
        circle(x + w / 2, y + h / 2, 30f, colors.accent)
        icon(Sym.add_photo_alternate, 32f, colors.onAccent, x + w / 2, y + h / 2)
    } else {
        path(outline, under)
        image(chosen, x, y, w, h)
    }
}

private fun Pen.plainPhoto() {
    if (shadows) card(Rounding.WINDOW)
    picture(rounded(0f, 0f, width, height, Rounding.WINDOW), 0f, 0f, width, height, tint(colors.card))
}

// PlainPhoto1x1Widget, PlainPhoto2x1Widget, PlainPhoto1x2Widget
val SquarePhoto = photo("photo_plain_1x1", "Square") { plainPhoto() }
val WidePhoto = photo("photo_plain_2x1", "Wide", 492f) { plainPhoto() }
val TallPhoto = photo("photo_plain_1x2", "Tall", 240f, 492f) { plainPhoto() }

// PhotoWidget
val CirclePhoto = photo("photo", "Cookie in a circle", 260f, 260f, flow = Flow.WHOLE) {
    circle(cx, cy, 130f, tint(colors.card))
    picture(placed(Shapes.unit("Cookie12Sided"), 8f, 8f, 244f), 8f, 8f, 244f, 244f, tint(colors.inner))
}

// Photo1x1Widget
val ShapePhoto = photo(
    "photo_1x1", "In a shape", flow = Flow.WHOLE, own = listOf(
        choice(
            "backgroundShape", "Shape", "Cookie9Sided", "Cookie9Sided" to "9-sided cookie", "Cookie12Sided" to "12-sided cookie", "Cookie7Sided" to "7-sided cookie",
            "Cookie4Sided" to "4-sided cookie", "Clover4Leaf" to "4-leaf clover", "Clover8Leaf" to "8-leaf clover", "Sunny" to "Sunny", "SoftBurst" to "Soft burst",
            "Puffy" to "Puffy", "Flower" to "Flower", "Heart" to "Heart", "Arch" to "Arch", "Slanted" to "Slanted", "Gem" to "Gem", "Pentagon" to "Pentagon",
            "Circle" to "Circle", "Rectangle" to "Rectangle",
        ),
    ),
) {
    val name = set.choice("backgroundShape")
    val outline = if (name == "Rectangle") rounded(0f, 0f, 240f, 240f, Rounding.WINDOW) else placed(Shapes.unit(name), 0f, 0f, 240f)
    picture(outline, 0f, 0f, 240f, 240f, tint(colors.card))
}

private val OVERLAY = toggle("showOverlay", "Weather on the photo")

private fun Pen.framed() {
    picture(rounded(2f, 2f, width - 4, height - 4, Rounding.WINDOW - 2), 2f, 2f, width - 4, height - 4, tint(colors.inner))
    border(0f, 0f, width, height, Rounding.WINDOW, 4f, colors.card)
}

private fun Pen.weather(): Weather = at.status.weather ?: Samples.weather

// PhotoWeather2x1Widget
val WeatherPhoto = photo("photo_weather_2x1", "With weather", 492f, own = listOf(OVERLAY), needs = setOf(Need.WEATHER)) {
    framed()
    if (!set.bool("showOverlay") || at.status.weather == null) return@photo
    val w = weather()
    rect(16f, 148f, 460f, 76f, Rounding.WINDOW, colors.card.alpha(0.75f))
    val style = plain(17f)
    val low = plain(12f)
    val top = 186 - (style.height + 2 + low.height) / 2
    text(elide(w.sky.label, style, 316f), style, colors.text, 30f, top)
    text(elide(if (w.city.isEmpty()) "Humidity ${w.humidity}" else "Humidity ${w.humidity} in ${w.city}", low, 316f), low, colors.subtext, 30f, top + style.height + 2)
    circle(378f, 186f, 24f, colors.inner)
    center("${w.temperature}°", plain(16f, bold = true), colors.text, 378f, 186f)
    circle(438f, 186f, 24f, colors.m3.primary.argb)
    val night = at.hour24 * 60 + at.minute !in w.sunrise..w.sunset
    icon(w.sky.symbol(night), 26f, colors.m3.onPrimary.argb, 438f, 186f, 1)
}

// PhotoPill2x1Widget
val FramedPhoto = photo("photo_pill_2x1", "Framed", 492f) { framed() }

// PhotoMinimalTemp2x1Widget
val TemperaturePhoto = photo("photo_minimal_temp_2x1", "With temperature", 492f, own = listOf(OVERLAY), needs = setOf(Need.WEATHER)) {
    card(Rounding.WINDOW)
    picture(rounded(4f, 4f, 484f, 232f, Rounding.WINDOW - 4), 4f, 4f, 484f, 232f, tint(colors.inner))
    if (!set.bool("showOverlay") || at.status.weather == null) return@photo
    val w = weather()
    val style = digits(22f, bold = true)
    val figure = "${w.temperature}${w.unit}"
    val wide = measure(figure, style) + 32
    rect(476 - wide, 176f, wide, 48f, 24f, colors.card.alpha(0.75f))
    center(figure, style, colors.text, 476 - wide / 2, 200f)
}
