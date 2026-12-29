# MD3 Widgets

171 home screen widgets in Material 3 Expressive, coloured by your wallpaper (Material You): clocks,
weather, calendar, music, photos, devices and Bluetooth, resources, system, utilities, wellbeing,
people and dates. Each one can be customised by kind or one by one. The designs are ported from the
desktop widgets of the Quickshell setup ii-p3drovfx.

Kotlin and Jetpack Compose; works on any Android 12+ phone, including AOSP-based ROMs (no Google
Play services).

## Build

Needs JDK 21 and Android SDK Platform 37.2.

    ./gradlew installDebug       # app on a connected device
    ./gradlew lintDebug          # checks
    ./gradlew assembleRelease    # minified, unsigned

## How it works

A widget is a `WidgetSpec`: a name, a design size, its own settings, the information it needs and a
function that draws it with a `Pen`. The home screen, the gallery and the launcher's previews all
use that one function, so they always look the same.

    app/src/main/kotlin/dev/md3/widgets/
      Library.kt   every widget by category
      engine/      drawing (Pen, Parts, Shapes, Type), colour schemes (Colors), settings, samples
      clocks/ weather/ dates/ media/ photo/ phone/ utility/ wellbeing/ people/    the widgets
      widget/      updating, taps, and one Source for each kind of information
      ui/          the app's screens

**Light on the system.** One process draws for all widgets, on one background thread. It never
wakes a sleeping phone, reads only what the placed widgets need, and redraws a widget only when
something it shows has changed. Running timers tick in the launcher itself.

**Information.** A `Need` names a kind of information and has a sample for the gallery. A `Source`
reads it, says which permission or setup is missing, and starts listening only while a placed widget
wants it.

## Adding a widget

1. Write it in the package of its category:

       val Hello = WidgetSpec("hello", "Hello", width = 240f, height = 240f, own = listOf(toggle("bold", "Bold"))) {
           card()
           center("Hello", plain(32f, bold = set.bool("bold")), colors.text, cx, cy)
       }

2. Add it to its category in `Library.kt`.
3. Run `tools/previews.sh hello` with the debug build on a connected device. It draws the preview and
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
| Weather | open-meteo.com | the chosen city or its position |
| Song lyrics (off by default) | lrclib.net | title and artist of the song |
| Translator | mymemory.translated.net | the text typed there |
| GitHub activity | github.com | the user name chosen |
| Home devices | your own Home Assistant | your access token |

## Credits and licences

The widgets are derived from ii-p3drovfx, so this project is under the GPL-3.0 (`LICENSE`).

Google Sans Flex, JetBrains Mono, Readex Pro and Space Grotesk: SIL Open Font License
(`app/src/main/assets/licenses/`). Material Symbols: Apache 2.0. The Google logo: Bootstrap Icons, MIT.

**Before publishing the app or its source**, replace what is not free to pass on: the SF Pro, Ndot and
Nagasaki fonts in `assets/fonts` and the product pictures in `assets/devices`.
