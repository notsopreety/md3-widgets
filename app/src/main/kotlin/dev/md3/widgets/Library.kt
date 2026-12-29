package dev.md3.widgets

import dev.md3.widgets.clocks.*
import dev.md3.widgets.dates.*
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.weather.*

/**
 * Every widget of the app, in the order the gallery shows them. The second text is added to a
 * widget's name in the launcher's list. After a change here run tools/widgets.py.
 */
enum class Category(val label: String, val noun: String, val widgets: List<WidgetSpec>) {
    CLOCKS("Clocks", "clock", listOf(
        CookieClock, DialClock, IosAnalogClock, CaliforniaClock,
        BloomClock, HourShapeClock, CapsuleClock, DomeClock, TotemClock, WordClock,
        WeightClock, WidthClock, StackClock, NumeralClock, DuoClock, GridCardClock, ExpressiveCardClock,
        NeuralClock, NeuralTallClock,
        DigitalClock, FlexClock, HoriClock, IosClock, IosTileClock, NothingClock, NothingWheelClock,
        ConcentricClock, WearOsClock, WearOsArcClock,
        MonthClock, TripleRingClock, ScallopDotClock, ScallopNumberClock, CirclePointerClock,
        NagasakiClock, NagasakiText,
    )),
    WEATHER("Weather", "weather", listOf(
        ForecastWeather, HourlyWeather, CardWeather, NeuralWeather, NeuralSquareWeather, MonolithWeather, DaylightWeather,
        RibbonWeather, StripWeather, CollageWeather, DialWeather, PatternWeather, RangesWeather, SilhouetteWeather,
        PillWeather, TypographyWeather, IconWeather, ShapeWeather, ExpressiveWeather, CircleWeather, NothingWeather,
    )),
    DATES("Calendar", "date", listOf(
        NeuralDate, MonthGridDate, NextEventDate, BannerDate, TypeDate, ShapesDate, StackDate, TileDate, MinimalDate,
        NeuralSquareDate, AgendaDate, ThreeDaysDate, WeekAgendaDate, MonthTallDate, WeekStripDate, PillDate,
    )),
}

val Library: List<WidgetSpec> = Category.entries.flatMap { it.widgets }

private val byId = Library.associateBy { it.id }

/** Null for an id no widget has (any more). */
fun widgetSpec(id: String?): WidgetSpec? = byId[id]
