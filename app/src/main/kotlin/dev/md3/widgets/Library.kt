package dev.md3.widgets

import dev.md3.widgets.apps.*
import dev.md3.widgets.clocks.*
import dev.md3.widgets.dates.*
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Values
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.media.*
import dev.md3.widgets.phone.*
import dev.md3.widgets.people.*
import dev.md3.widgets.photo.*
import dev.md3.widgets.utility.*
import dev.md3.widgets.weather.*
import dev.md3.widgets.wellbeing.*
import kotlin.math.abs
import kotlin.math.ln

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
        QuarterClock, ShapeMarksClock, FacesClock, BubbleClock, OrbitClock, AlarmRoundClock, AlarmSlantClock, DrumClock,
        HalvesClock, StoneClock, StencilClock, LensClock, SlimClock, SplitClock, DayPillClock, FourTonesClock,
        PebbleClock,
    )),
    WEATHER("Weather", "weather", listOf(
        ForecastWeather, HourlyWeather, CardWeather, NeuralWeather, NeuralSquareWeather, MonolithWeather, DaylightWeather,
        RibbonWeather, StripWeather, CollageWeather, DialWeather, PatternWeather, RangesWeather, SilhouetteWeather,
        PillWeather, TypographyWeather, IconWeather, ShapeWeather, ExpressiveWeather, CircleWeather, NothingWeather,
        WindWeather, HumidityWeather, VisibilityWeather, UvWeather,
        DetailsWeather, CornerWeather, StickerWeather, LargeWeather, SunWeather, VisibilityShape, WindShape,
        PebbleWeather, CairnWeather, PebblesWeather, PebbleHours, PebbleWeek, BentoWeather, CurveWeather, TomorrowWeather,
        TodayWeather, UmbrellaWeather, WearWeather, ThermometerWeather, NumeralWeather,
    )),
    DATES("Calendar", "date", listOf(
        NeuralDate, MonthGridDate, NextEventDate, BannerDate, TypeDate, ShapesDate, StackDate, TileDate, MinimalDate,
        NeuralSquareDate, AgendaDate, ThreeDaysDate, WeekAgendaDate, MonthTallDate, WeekStripDate, PillDate,
        TimeBars, YearDots, Moon, PebbleDate,
    )),
    MEDIA("Music", "player", listOf(
        ShapePlayer, WatchPlayer, HaloPlayer, DeckPlayer, PosterPlayer, CoverPlayer, AndroidPlayer, VinylPlayer,
        NeuralPlayer, NeuralFadePlayer, NeuralSquarePlayer, NeuralTallPlayer, CompactPlayer, CdPlayer, RingPlayer, LyricsPlayer,
        PillKeysPlayer, FourPlayer, StagePlayer, BarPlayer, PebblePlayer,
    )),
    PHOTO("Photos", "photo", listOf(
        ShapePhoto, CirclePhoto, SquarePhoto, WidePhoto, TallPhoto, FramedPhoto, WeatherPhoto, TemperaturePhoto,
        PairPhoto, NamedPhoto, ClockPhoto,
    )),
    DEVICES("Devices", "battery", listOf(
        DeviceList, SmallDeviceList, DeviceFillCards, PhoneBattery, BarsBattery, CableBattery,
        EarbudsDevice, StemDevice, HeadphoneDevice, HeadphoneCookieDevice,
        RingBattery, DotsBattery, LiquidBattery, WatchBattery, EarbudsFill, PebbleBattery,
    )),
    RESOURCES("Resources", "monitor", listOf(
        ResourceTiles, ResourceColumns, ResourceFillCards, RamPill, DiskPill, CpuPill, DottedRam, DottedDisk, DottedCpu, DataUsage,
    )),
    SYSTEM("System", "switch", listOf(
        VolumePill, WifiPill, BluetoothPill, MicPill, DarkPill, RecordPill, SessionGrid,
        SwitchPanel, SoundMode, TorchPill, QuietPill, RotationPill, DataPill, HotspotPill, AirplanePill, LocationPill,
        DataShape, BluetoothShape, WifiShape, TorchShape, RotationShape, AirplaneShape, HotspotShape, QuietShape, LocationShape, VibrateShape,
        SoundKeys, SoundSlide,
    )),
    APPS("Apps", "", listOf(
        AppShape, AppPill, Folder, FolderShape, AppRow, AppGrid,
    )),
    UTILITY("Utilities", "", listOf(
        Greeting, AtAGlance, PixelSearchBar, SearchShortcuts, AndroidSearchBar, SearchPill, QuickActions, AiChat, AiBar, AiTrio, AiShape,
        SearchRibbon, SearchTiles, SearchTrio, SearchFour, SearchPanel, SearchRound, SearchDots, SearchTray, SearchCentre, SearchSides,
        Notes, NotesWide, StickyNote, Inbox, InboxWide, Quote,
        TodoFocus, TodoBoard, TodoColumn, CountdownTimer, StopwatchTimer, PomodoroTimer, WaterGlass, WaterReminder,
        Converter, Translator, Shelf, ShelfWide, ShelfTall, FavoritesGrid, FavoritesRow, HomeDevices, GithubWide, GithubTall,
        NextAlarmClock, Compass, NamePlate, Proverb, Facts, QuoteOfTheDay, FactLamp,
    )),
    GAMES("Games", "", listOf(
        TicTacToe, Dice,
    )),
    WELLBEING("Wellbeing", "", listOf(
        ScreenRing, ScreenLimits, Bedtime, DayBalance, Vitals, Break, StepRing, StepCard, StepDonut, ScreenMood,
        ScreenWeek, ScreenHours, ScreenApps, ScreenBubbles, ScreenPill, ScreenFill, ScreenUnlocks, ScreenSplit,
        ScreenPebbles, ScreenGauge, ScreenDial, ScreenCompare, ScreenTop, ScreenStrip, ScreenSentence, UnlockDots, ScreenLeft, ScreenStreak, ScreenNights,
        StepWeek, StepHours, StepPill, StepFill, StepDays, PebbleSteps,
        HealthRings, HealthRingsWide, HeartRate, HeartDay, SleepNight, SleepWeek, SleepRing,
        HealthTiles, Distance, Calories, Exercise, Body, HealthDayTall,
    )),
    PEOPLE("People & dates", "", listOf(
        NextBirthday, Birthdays, Favorites, Countdowns, Holiday, ContactCard, ContactShape, ContactPill,
    )),
}

val Library: List<WidgetSpec> = Category.entries.flatMap { it.widgets }

/** The same widget, designed for tiles of different shapes. They have the same settings. */
private val Families = listOf(
    listOf(NeuralPlayer, NeuralSquarePlayer, NeuralTallPlayer), listOf(NeuralWeather, NeuralSquareWeather), listOf(NeuralDate, NeuralSquareDate),
    listOf(NeuralClock, NeuralTallClock), listOf(Notes, NotesWide), listOf(Inbox, InboxWide), listOf(Shelf, ShelfWide, ShelfTall),
    listOf(GithubWide, GithubTall), listOf(TodoBoard, TodoColumn), listOf(DeviceList, SmallDeviceList),
).flatMap { family -> family.map { it to family } }.toMap()

/** The design to draw this widget with on a tile of [width] × [height]: its own, or a relative that has more of its shape. */
fun WidgetSpec.forTile(width: Int, height: Int, values: Values): WidgetSpec {
    if (values.choice("fit") == "keep") return this
    fun strain(spec: WidgetSpec) = abs(ln(width.toFloat() / height * spec.height / spec.width))
    return Families[this]?.minBy { if (it === this) strain(it) - 0.1f else strain(it) } ?: this
}

private val byId = Library.associateBy { it.id }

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

/** Null for an id no widget has (any more). */
fun widgetSpec(id: String?): WidgetSpec? = byId[id]
