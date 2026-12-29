# MD3 Widgets

Home screen widgets in Material 3 Expressive, coloured by your wallpaper (Material You).
Kotlin and Jetpack Compose; works on any Android 12+ phone, including AOSP-based ROMs
(no Google Play services).

## Build

Needs JDK 21 and Android SDK Platform 37.2.

    ./gradlew installDebug       # app on a connected device
    ./gradlew lintDebug          # checks
    ./gradlew assembleRelease    # minified, unsigned

## Layout

    app/src/main/kotlin/dev/md3/widgets/
      ui/theme/    colours, type scale
      ui/          screens and shared components
      widget/      widget providers and the catalog
    app/src/main/res/layout, xml    what the launcher draws

## Adding a widget

1. Layout in `res/layout/`, using the `widget_*` colours so it follows the wallpaper.
2. Provider info in `res/xml/`, an `AppWidgetProvider` in `widget/`, a `<receiver>` in the manifest.
3. A Compose preview in `ui/`, and an entry in `WidgetCatalog`. The home screen lists it from there.

## Credits

Google Sans Flex is under the SIL Open Font License (`app/src/main/assets/licenses/`); Material Symbols are Apache 2.0.
