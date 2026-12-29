package dev.md3.widgets.clocks

import dev.md3.widgets.engine.WidgetSpec

/** Every widget of the app, in the order the gallery shows them. */
val Library: List<WidgetSpec> = listOf(
    CookieClock, DialClock, IosAnalogClock, CaliforniaClock,
    BloomClock, HourShapeClock, CapsuleClock, DomeClock, TotemClock, WordClock,
    WeightClock, WidthClock, StackClock, NumeralClock, DuoClock, GridCardClock, ExpressiveCardClock,
    NeuralClock, NeuralTallClock,
    DigitalClock, FlexClock, HoriClock, IosClock, IosTileClock, NothingClock, NothingWheelClock,
    ConcentricClock, WearOsClock, WearOsArcClock,
    MonthClock, TripleRingClock, ScallopDotClock, ScallopNumberClock, CirclePointerClock,
    NagasakiClock, NagasakiText,
)

private val byId = Library.associateBy { it.id }

fun widgetSpec(id: String): WidgetSpec = byId.getValue(id)
