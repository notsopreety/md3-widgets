# MD3 Widgets

320 home screen widgets in Material 3 Expressive, coloured by your wallpaper (Material You): clocks,
weather, calendar, music, photos, devices and Bluetooth, resources, system, apps, utilities, games,
wellbeing, people and dates. Each one can be customised by kind or one by one. Most designs are ported
from the desktop widgets of the Quickshell setup ii-p3drovfx. [WIDGETS.md](WIDGETS.md) shows all of them.

Kotlin and Jetpack Compose; works on any Android 12+ phone, including AOSP-based ROMs (no Google
Play services).

## Build

Needs JDK 21 and Android SDK Platform 37.2.

    ./gradlew installDebug       # app on a connected device
    ./gradlew lintDebug          # checks
    ./gradlew assembleRelease    # minified; app/build/outputs/apk/release/app-release.apk

The release build is signed if `keystore.properties` names a key (`storeFile`, `keyAlias`, `password`);
otherwise it is unsigned, and Android refuses to install it. Neither file belongs in git.

## How it works

A widget is a `WidgetSpec`: a name, a design size, its own settings, the information it needs and a
function that draws it with a `Pen`. The home screen, the gallery and the launcher's previews all
use that one function, so they always look the same.

    app/src/main/kotlin/dev/md3/widgets/
      Library.kt   every widget by category
      engine/      drawing (Pen, Parts, Shapes, Type), colour schemes (Colors), settings, samples
      clocks/ weather/ dates/ media/ photo/ phone/ apps/ utility/ wellbeing/ people/    the widgets
      widget/      updating, taps, and one Source for each kind of information
      ui/          the app's screens: Discover, Library, My widgets, a widget's page, settings, updates, about
      update/      looks for a new version on GitHub and installs it

**Light on the system.** One process draws for all widgets, on one background thread. It never
wakes a sleeping phone, reads only what the placed widgets need, and redraws a widget only when
something it shows has changed. Running timers tick in the launcher itself.

**Moving widgets.** The launcher animates the music widgets too (`engine/Motion.kt`, `widget/Beat.kt`,
`res/anim`): it gets the parts that move as small pictures and slides or turns them at the screen's own
rate. The app only tells it where the song is, every ten seconds for a bar and every second for a ring,
and stops when the music does or the screen goes off. Android sends the launcher the whole widget each
time and starts all its animations again, so each of these beats has to go on from exactly where things
are, and may set nothing twice. Under *Settings > Motion and time* it can be turned off; left to
itself the app does so on weak phones and in battery saver.
Cookies and round covers turn with `Pen.turning`; what lies on them, like the symbol of a button, is a
picture of its own that stays upright. A layout has room for two. The lines of lyrics are all drawn at one
size and differ only in brightness, so that the old and the new picture cover each other while they move.

**Colours.** They come from Android's palette. Some phones hand out a grey or fixed one instead; then
`engine/Wallpaper.kt` takes the wallpaper's colours and makes the palette itself. *Settings > Colours
from* chooses between the two.

A palette from `engine/Tint.kt` can take their place, for everything or for one widget.

**Liquid glass.** `engine/Glass.kt` makes a widget's areas see-through and lays light along their edges;
`engine/Lens.kt` bends what is behind them. How deep a point lies inside the outline gives the slope of the glass
there, and with it how far the light is displaced, a little further for blue than for red. Blur radius, refraction
height, refraction amount and chromatic aberration are settings, for all widgets or for one. It is all drawn once per
change, so glass that is only looked at costs nothing.

Android gives a widget neither the wallpaper nor its own place on the screen. So the user picks the wallpaper once
(`engine/Backdrop.kt`), and each tap on a widget tells where it lies (`widget/Spots.kt`): the intents of our own
components are mutable, so the launcher can fill in the bounds of what was tapped. Wallpapers that scroll with the
pages cannot be followed. Without a picture, or once the wallpaper has changed, only the light is drawn.

**What a tap opens.** `Launches.kt` finds the weather, health, clock and other apps that are installed; the user
can pick others, and which AI answers, under *Settings > AI* and *Apps to open*. `HelperActivity` tries one after
the other until one opens.

**Google Keep.** Google gives apps no access to the notes of a private account. Notes shared from Keep to this app
(`ShareActivity`) show on the note widgets and are replaced when shared again; there is no sync by itself.

**Nothing is cut.** In a tile narrower or lower than the design, `Pen.within` keeps round things inside.
The debug build checks every widget in many tile shapes: `am broadcast -n <app>/dev.md3.widgets.ExportReceiver
--ez edges true` logs each one that draws over its edge.

**Movement after a tap.** While a widget is drawn, `engine/Tween.kt` keeps a list of its strokes. When it
changes, the old and the new list are matched and every box, bar, arc and text travels to its new place on
a spring; numbers roll. No widget has to do anything for it. Changes that come with the minute are not
moved, to save power. The same movement shows on a widget's page when a setting changes.

**Removing.** Android has no way for an app to take a widget off the home screen. `widget/Removal.kt`
switches the widget's kind off for a moment, and the launcher drops all widgets of that kind.

**Updates.** `update/AppUpdate.kt` reads this repository's releases when the app is opened, at most twice a
day. It takes the first `.apk` of the newest release that is no draft or pre-release, checks its size and
SHA-256, and hands it to Android's installer. For that the tag has to be `v` and the version, and
`versionCode` has to rise with each release.

**Settings.** A setting is looked up on the placed widget, then on its kind, then among those for all
widgets (`WidgetStore`). `Config` holds what is no widget's setting: units, clock, motion, name.

**Information.** A `Need` names a kind of information and has a sample for the gallery. A `Source`
reads it, says which permission or setup is missing, and starts listening only while a placed widget
wants it.

**Health data** comes from Health Connect (Android 14 or newer), where watches and fitness apps put what they
measure. `HealthSource` only reads it, at most every 15 minutes, as Health Connect limits how often it may be
asked; the last answer stays in a file on the phone that is never backed up. Steps are also counted by the
phone's own sensor, and the higher of the two counts is shown.

**Tiles of any shape.** A widget is designed for one size, and `engine/Flow.kt` says what it does with
another: by default the `Pen` moves everything apart until the tile is full, stretching boxes and bars but
never texts, symbols or circles. A dial keeps to the middle of its card (`Flow.CENTRE`), a bare shape is
only enlarged (`Flow.WHOLE`), and a widget may lay itself out (`Flow.OWN`). What has to stay together, such
as a number on its shape, goes into `still(x, y) { }`. `Families` in `Library.kt` lists widgets that stand
in for each other on wide, square and tall tiles. The user can also
choose *In its tile > Keeps its shape* for any widget (`fit`); then nothing is stretched. `TILE=4x2 tools/draw.sh ...`
shows the result.

## Adding a widget

1. Write it in the package of its category:

       val Hello = WidgetSpec("hello", "Hello", width = 240f, height = 240f, own = listOf(toggle("bold", "Bold"))) {
           card()
           center("Hello", plain(32f, bold = set.bool("bold")), colors.text, cx, cy)
       }

2. Add it to its category in `Library.kt`.
3. Add its id to the coming version in `Releases.kt`, so that the app shows it as new.
4. Run `tools/previews.sh hello` with the debug build on a connected device. It draws the preview and
   writes the provider, manifest and picker entries. (`tools/widgets.py` alone does only the latter.)

New information takes a line in `engine/Need.kt` and a `Source` in `widget/`.

To try the music widgets without a player, start the debug build's own (it makes no sound):

    adb shell am broadcast -n dev.md3.widgets.debug/dev.md3.widgets.PlayReceiver

The tools:

    tools/draw.sh <name> <light|dark> <widgets>    draws widgets on one sheet in build/drawings/
    tools/previews.sh <widgets>                    the launcher's preview pictures
    tools/symbols.py                               after using a new Material Symbol
    tools/widgets.py                               after changing Library.kt or a widget's size

An id must not change once released: placed widgets and their settings are stored under it.

## What leaves the phone

Nothing, except what these widgets ask for:

| Widget | Service | Sent |
| --- | --- | --- |
| Weather | open-meteo.com | the chosen city, or the phone's position rounded to about a kilometre if that is turned on. Android's own geocoder names the place |
| Song lyrics (off by default) | lrclib.net | title and artist of the song |
| Translator | mymemory.translated.net | the text typed there |
| GitHub activity | github.com | the user name chosen |
| Looking for updates (can be turned off) | github.com | nothing about you or your phone |
| Home devices | your own Home Assistant | your access token |

## Credits and licences

The widgets are derived from ii-p3drovfx, so this project is under the GPL-3.0 (`LICENSE`).

Google Sans Flex, JetBrains Mono, Readex Pro and Space Grotesk: SIL Open Font License
(`app/src/main/assets/licenses/`). Material Symbols: Apache 2.0. The Google logo: Bootstrap Icons, MIT.

**Before publishing the app or its source**, replace what is not free to pass on: the SF Pro, Ndot and
Nagasaki fonts in `assets/fonts` and the product pictures in `assets/devices`.
