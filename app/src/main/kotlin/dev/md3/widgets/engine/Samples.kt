package dev.md3.widgets.engine

import java.time.LocalDate

/** Made-up contents, for the gallery while the real thing is not set up yet. Never shown on the home screen. */
object Samples {
    /** [status] with everything [spec] cannot do without. */
    fun fill(status: Status, spec: WidgetSpec): Status = when (spec.requires) {
        Need.WEATHER -> status.copy(weather = status.weather ?: weather, missing = emptyMap())
        else -> status
    }.let { if (Need.AGENDA in spec.needs && it.agenda == null) it.copy(agenda = agenda(LocalDate.now()), missing = emptyMap()) else it }

    fun agenda(today: LocalDate): List<Event> {
        fun event(day: Long, title: String, from: Int, to: Int) =
            today.plusDays(day).let { Event(title, it.atTime(from, 0), it.atTime(to, 30), false) }
        return listOf(
            event(-2, "Yoga", 18, 19), event(0, "Design review", 11, 12), event(0, "Lunch with Sam", 13, 13), event(0, "Cinema", 20, 22),
            event(1, "Dentist", 9, 9), event(2, "Train to Hamburg", 8, 10), event(2, "Workshop", 12, 16), event(2, "Dinner", 19, 21),
            event(4, "Football", 17, 18), event(9, "Concert", 20, 22),
        )
    }

    val weather = run {
        val today = LocalDate.now()
        val hours = listOf(14, 13, 15, 18, 21, 23, 20, 17, 15, 14, 16, 19, 22, 21, 18, 16)
        val skies = listOf(Sky.CLEAR, Sky.CLEAR, Sky.PARTLY, Sky.PARTLY, Sky.CLEAR, Sky.OVERCAST, Sky.RAIN, Sky.RAIN)
        Weather(
            "Berlin", 21, 20, "°C", Sky.PARTLY, true, "62%", "14 km/h", 225f, 5, 6 * 60 + 40, 19 * 60 + 20,
            hours.mapIndexed { i, t -> Weather.Hour(i * 3 % 24, t, skies[i % skies.size]) },
            listOf(
                Triple(13, 23, Sky.PARTLY), Triple(14, 22, Sky.RAIN), Triple(11, 18, Sky.THUNDER), Triple(12, 20, Sky.OVERCAST),
                Triple(13, 24, Sky.CLEAR), Triple(15, 25, Sky.CLEAR), Triple(14, 21, Sky.SHOWERS),
            ).mapIndexed { i, (low, high, sky) -> Weather.Day(today.plusDays(i.toLong()), low, high, sky) },
        )
    }
}
