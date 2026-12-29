package dev.md3.widgets

import dev.md3.widgets.engine.WidgetSpec

/** The versions of the app and what they brought, newest first. A new widget is listed here once. */
enum class Release(val label: String, added: String = "", updated: String = "") {
    V03("0.3", updated = """
    water_glass water_reminder todo_focus todo_board todo_column timer_countdown timer_stopwatch timer_pomodoro
    dice tic_tac_toe snake quote_day facts_lamp proverb facts sound_keys sound_slide switch_panel
    search_pixel android_search_bar media_circular circular_media media_halo media_poster media_stage media_bar media_four
    media_pill_keys media_lyrics media_android
    """),
    V02("0.2", added = """
    airplane_pill airplane_shape alarm_next app_folder app_folder_shape app_grid app_pill app_row app_shape battery_dots
    battery_liquid battery_ring bluetooth_shape clock_alarm_round clock_alarm_slant clock_bubbles clock_day_pill clock_drum
    clock_faces clock_four_tones clock_halves clock_lens clock_orbits clock_quarters clock_shape_marks clock_slim clock_split
    clock_stencil clock_stones compass contact_card contact_pill contact_shape data_usage dnd_pill dnd_shape earbuds_fill facts
    facts_lamp hotspot_pill hotspot_shape location_pill location_shape media_bar media_four media_pill_keys media_stage
    mobile_data_pill mobile_data_shape name_plate photo_clock photo_name photo_pair proverb quote_day rotation_pill rotation_shape
    screen_mood search_centre search_dots search_four search_panel search_ribbon search_round search_sides search_tiles search_tray
    search_trio snake sound_keys sound_mode sound_slide steps_card steps_donut steps_ring switch_panel tic_tac_toe torch_pill
    torch_shape vibrate_shape visibility_shape watch_battery weather_corner weather_details weather_humidity weather_large
    weather_stickers weather_sun weather_uv weather_visibility weather_wind wifi_shape wind_shape
    """),
    V01("0.1");

    val added = added.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
    val updated = updated.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()

    companion object {
        /** The latest one that brought widgets. */
        val fresh = entries.first { it.added.isNotEmpty() }
        private val of = Library.associate { spec -> spec.id to (entries.firstOrNull { spec.id in it.added } ?: entries.last()) }
        fun of(spec: WidgetSpec) = of.getValue(spec.id)
    }
}

val WidgetSpec.isNew get() = Release.of(this) == Release.fresh
val WidgetSpec.isUpdated get() = id in Release.entries.first().updated
