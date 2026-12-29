package dev.md3.widgets

import dev.md3.widgets.clocks.*
import dev.md3.widgets.dates.*
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.media.*
import dev.md3.widgets.phone.*
import dev.md3.widgets.people.*
import dev.md3.widgets.photo.*
import dev.md3.widgets.utility.*
import dev.md3.widgets.weather.*
import dev.md3.widgets.wellbeing.*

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
    MEDIA("Music", "player", listOf(
        ShapePlayer, WatchPlayer, HaloPlayer, DeckPlayer, PosterPlayer, CoverPlayer, AndroidPlayer, VinylPlayer,
        NeuralPlayer, NeuralFadePlayer, NeuralSquarePlayer, NeuralTallPlayer, CompactPlayer, CdPlayer, RingPlayer, LyricsPlayer,
    )),
    PHOTO("Photos", "photo", listOf(
        ShapePhoto, CirclePhoto, SquarePhoto, WidePhoto, TallPhoto, FramedPhoto, WeatherPhoto, TemperaturePhoto,
    )),
    DEVICES("Devices", "battery", listOf(
        DeviceList, SmallDeviceList, DeviceFillCards, PhoneBattery, BarsBattery, CableBattery,
        EarbudsDevice, StemDevice, HeadphoneDevice, HeadphoneCookieDevice, PhoneDeck, PhoneKey, PhoneTower, SendDrop,
    )),
    RESOURCES("Resources", "monitor", listOf(
        ResourceTiles, ResourceColumns, ResourceFillCards, RamPill, DiskPill, CpuPill, DottedRam, DottedDisk, DottedCpu,
    )),
    SYSTEM("System", "switch", listOf(
        VolumePill, WifiPill, BluetoothPill, MicPill, DarkPill, RecordPill, EffectsPill, SessionGrid, SoundPortrait, SoundLandscape,
    )),
    UTILITY("Utilities", "", listOf(
        AtAGlance, PixelSearchBar, SearchShortcuts, AndroidSearchBar, SearchPill, QuickActions, AiChat,
        Notes, NotesWide, Inbox, InboxWide, Quote,
        TodoFocus, TodoBoard, TodoColumn, CountdownTimer, StopwatchTimer, PomodoroTimer, WaterGlass, WaterReminder,
        Converter, Translator, Shelf, ShelfWide, ShelfTall, FavoritesGrid, FavoritesRow, HomeDevices, GithubWide, GithubTall,
    )),
    WELLBEING("Wellbeing", "", listOf(
        ScreenRing, ScreenLimits, Bedtime, DayBalance, Vitals, Break,
    )),
    PEOPLE("People & dates", "", listOf(
        NextBirthday, Birthdays, Favorites, Countdowns, Holiday,
    )),
}

val Library: List<WidgetSpec> = Category.entries.flatMap { it.widgets }

private val byId = Library.associateBy { it.id }

/** Null for an id no widget has (any more). */
/** What a screen reader says for a whole widget: its name and the most important thing on it. */
fun WidgetSpec.spoken(at: Moment): String {
    val category = Category.entries.first { this in it.widgets }
    val news = when (category) {
        Category.CLOCKS -> "${at.hours}:${at.minutes}"
        Category.WEATHER -> at.status.weather?.let { "${it.temperature}${it.unit}, ${it.sky.label}" }
        Category.MEDIA -> at.status[Need.TRACK]?.let { "${it.title}, ${it.artist}" }
        Category.DATES -> at.date("EEEE, d MMMM")
        else -> null
    }
    return listOfNotNull("$name ${category.noun}".trim(), news).joinToString(", ")
}

fun widgetSpec(id: String?): WidgetSpec? = byId[id]
