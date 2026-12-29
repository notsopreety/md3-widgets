package dev.md3.widgets.engine

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import java.time.LocalDate
import java.time.LocalDateTime

/** Made-up contents, for the gallery while the real thing is not set up yet. Never shown on the home screen. */
object Samples {
    /** [status] with everything [spec] shows but does not have. */
    fun fill(status: Status, spec: WidgetSpec, now: LocalDateTime = LocalDateTime.now()): Status =
        spec.needs.fold(status) { full, need -> if (full[need] == null) fill(full, need, now) else full }

    private fun <T : Any> fill(status: Status, need: Need<T>, now: LocalDateTime) = status.with(need, need.sample(now))

    /** Everything there is, for tests. */
    fun all(now: LocalDateTime = LocalDateTime.now()) = with(Need) { listOf(STATUS, BATTERY, WEATHER, AGENDA, RESOURCES, BLUETOOTH, SWITCHES, TRACK, LYRICS, SCREEN, STEPS, WATER, PEOPLE, HOLIDAY, OCCASIONS) +
        listOf(TASKS, NOTES, TIMERS, SHELF, MAIL, LIGHTS, GITHUB, TRANSLATION, DATA, ALARM, HEADING, HEALTH) }
        .fold(Status()) { status, need -> fill(status, need, now) }

    val phone = Phone(80, false, 46, 62, true, "Design review" to "11:00 - 12:30", "Alarm" to "Thu 07:00")
    val battery = Battery("Pixel 11", 74, true, 95)
    val bluetooth = listOf(Device("Pixel Buds Pro", 82, Sym.headphones, true), Device("Watch", 56, Sym.watch, false))
    val switches = Switches(false, 60, false, true, true, "Pixel Buds Pro", Sym.headphones, true, false, false, rotation = true, location = true, mobileData = true)

    /** A made-up cover: evening sun over hills. Stands in for photos as well. */
    val picture by lazy {
        val size = 480
        createBitmap(size, size).also { bitmap ->
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            fun wash(top: Int, bottom: Int, from: Float) {
                paint.shader = LinearGradient(0f, from, 0f, size.toFloat(), top, bottom, Shader.TileMode.CLAMP)
            }
            wash(0xFF3B2F63.toInt(), 0xFFF2A65A.toInt(), 0f)
            canvas.drawPaint(paint)
            paint.shader = null
            paint.color = 0xFFFFE3B0.toInt()
            canvas.drawCircle(size * 0.62f, size * 0.42f, size * 0.15f, paint)
            fun hill(x: Float, y: Float, radius: Float, top: Int, bottom: Int) {
                wash(top, bottom, size * (y - radius))
                canvas.drawCircle(size * x, size * y, size * radius, paint)
            }
            hill(0.20f, 1.25f, 0.72f, 0xFFB65C5E.toInt(), 0xFF7A3B59.toInt())
            hill(0.90f, 1.30f, 0.70f, 0xFF8C4560.toInt(), 0xFF4D2A50.toInt())
            hill(0.45f, 1.62f, 0.85f, 0xFF4A2B52.toInt(), 0xFF231A38.toInt())
        }
    }

    val track by lazy {
        Track("Evening Light", "The Paper Hills", "Music", null, picture, 0xFFA5636A.toInt(), true, 83, 227, true, true, "Pixel Buds Pro", Sym.headphones)
    }
    val lyrics = Lyrics(
        listOf("The day is almost done", "We walk home by the river", "Evening light on every window", "And nobody needs to hurry", "Let the city hum along"), 2,
    )

    private const val GB = 1024L * 1024 * 1024
    val data = DataUse(640L * 1024 * 1024, 18 * GB, 2 * GB, 74 * GB)
    val resources = Resources(0.38f, 1420, Amount(7 * GB, 12 * GB), Amount(GB, 4 * GB), Amount(158 * GB, 256 * GB), 74, true, 31f)

    fun agenda(today: LocalDate = LocalDate.now()): List<Event> {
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
            ).mapIndexed { i, (low, high, sky) -> Weather.Day(today.plusDays(i.toLong()), low, high, sky) }, 19_000, 10,
        )
    }

    fun screen(now: LocalDateTime = LocalDateTime.now()): ScreenUse {
        val apps = listOf("Browser" to 74, "Messages" to 48, "Music" to 41, "Maps" to 26, "Camera" to 17, "Notes" to 12)
        val hours = listOf(0, 0, 0, 0, 0, 0, 4, 18, 26, 9, 12, 7, 31, 16, 8, 14, 11, 24, 22, 16, 0, 0, 0, 0).map { it * 60 }
        val late = listOf(-25, 40, -10, 75, -45, 5, -15)
        return ScreenUse(
            apps.map { (name, minutes) -> AppUse(name.lowercase(), name, null, minutes * 60) }, hours, 246 * 60,
            late.mapIndexed { i, by -> now.toLocalDate().minusDays(7L - i).atTime(23, 0).plusMinutes(by.toLong()) }, now.minusMinutes(32),
            listOf(201, 268, 233, 312, 187, 275, 218).map { it * 60 }, 47,
        )
    }

    private val walked = listOf(0, 0, 0, 0, 0, 0, 120, 840, 610, 190, 160, 240, 980, 420, 170, 210, 350, 1130, 780, 282, 0, 0, 0, 0)
    val steps = Steps(walked.sum(), listOf(7420, 9130, 5210, 8640, 10480, 6900, walked.sum()), walked)

    /** A night of four rounds, each lighter than the one before. */
    fun sleep(morning: LocalDate, minutes: Int): Sleep {
        val from = morning.minusDays(1).atTime(23, 12)
        val parts = listOf(
            Stage.LIGHT to 22, Stage.DEEP to 48, Stage.LIGHT to 30, Stage.REM to 14, Stage.AWAKE to 5, Stage.LIGHT to 38, Stage.DEEP to 34, Stage.LIGHT to 28, Stage.REM to 24,
            Stage.LIGHT to 44, Stage.DEEP to 16, Stage.LIGHT to 26, Stage.REM to 34, Stage.AWAKE to 7, Stage.LIGHT to 36, Stage.REM to 38,
        )
        var at = from
        val phases = parts.map { (stage, long) -> Phase(stage, at, at.plusMinutes(long.toLong())).also { at = it.to } }
        return Sleep(from, at, minutes, phases)
    }

    fun health(now: LocalDateTime = LocalDateTime.now()): Health {
        val today = now.toLocalDate()
        val exercise = listOf(32, 0, 45, 20, 60, 0, 28)
        val slept = listOf(402, 455, 388, 431, 476, 419, 432)
        return Health(
            today, steps.week.mapIndexed { i, n -> HealthDay(n, n!! * 74 / 100, n / 22, 1500 + n / 20, 4 + i, exercise[i], 1200 + 150 * i, 51 + i % 3, 128 + 4 * i, 58 + i % 4) },
            walked, listOf(56, 54, 53, 52, 54, 57, 66, 88, 82, 71, 69, 72, 96, 84, 74, 73, 78, 118, 92, 76, 0, 0, 0, 0),
            Pulse(72, now.minusMinutes(4)), slept.mapIndexed { i, minutes -> sleep(today.minusDays(6L - i), minutes) }, 71_400, 98,
        )
    }

    fun water(today: LocalDate = LocalDate.now()) =
        Water(listOf(5, 7, 6, 8, 4, 8, 7).mapIndexed { i, n -> today.minusDays(i.toLong()) to n }.toMap())

    private fun person(name: String) = Person(name, null, "")

    fun people(today: LocalDate = LocalDate.now()): People {
        fun birthday(name: String, days: Long, age: Long) = Occasion(0, name, today.plusDays(days).minusYears(age), true, person(name))
        return People(
            listOf(birthday("Mia Larsen", 6, 28), birthday("Jonas Weber", 19, 35), birthday("Ada Okafor", 37, 31), birthday("Leo Brandt", 52, 8)),
            listOf("Mia Larsen", "Jonas Weber", "Ada Okafor", "Leo Brandt", "Sam Rivera", "Noor Haddad").map(::person),
        )
    }

    fun holiday(today: LocalDate = LocalDate.now()) = Event("Public holiday", today.plusDays(12).atStartOfDay(), today.plusDays(12).atStartOfDay(), true)

    fun occasions(today: LocalDate = LocalDate.now()) = listOf("Trip to Lisbon" to 23L, "Marathon" to 48L, "Anniversary" to 96L, "New flat" to 131L)
        .mapIndexed { i, (title, days) -> Occasion(i.toLong(), title, today.plusDays(days), false) }

    fun tasks(today: LocalDate = LocalDate.now()) = Tasks(
        listOf(Task(1, "Book the train tickets", today), Task(2, "Water the plants", today.plusDays(1)), Task(3, "Call the dentist", null), Task(4, "Return the library books", null)), 2,
    )

    val notes = listOf(
        Note(1, "Groceries", "- Oat milk\n- Lemons\n- Coffee beans\n- Bread"),
        Note(2, "Ideas", "A shelf over the desk, with room for the plants and the speaker."),
    )

    fun timers(now: Long = System.currentTimeMillis()) = Timers(
        listOf(Countdown(1, 600, now + 384_000, 0, true, false).let { it.copy(left = 384_000) }), Stopwatch(0, 83_420, 2),
        Pomodoro(0, 16 * 60_000L + 24_000, 1, false, listOf(25, 5, 15, 4)),
    )

    val shelf by lazy { listOf(Item("", "Evening.webp", picture), Item("", "Invoice.pdf", null), Item("", "Train ticket.pdf", null), Item("", "Playlist.m3u", null)) }

    fun mail(now: LocalDateTime = LocalDateTime.now()) = listOf(
        Mail("Mia Larsen", "Photos from the weekend", now.minusMinutes(12)), Mail("City Library", "Two books are due soon", now.minusHours(2)),
        Mail("Jonas Weber", "Re: Trip to Lisbon", now.minusHours(5)),
    )

    val lights = listOf(
        Light("light.desk", "Desk lamp", true, 0.72f, 0xFFFFD9A0.toInt(), true), Light("light.sofa", "Sofa", true, 0.4f, 0xFFB79CFF.toInt(), true),
        Light("light.hall", "Hall", false, 0f, 0xFFFFE6C4.toInt(), true),
    )

    fun contributions(today: LocalDate = LocalDate.now()) = kotlin.random.Random(7).let { dice ->
        Contributions("octocat", List(371) { i -> if (dice.nextFloat() < 0.36f && i < 360) 0 else 1 + (dice.nextFloat() * dice.nextFloat() * 14).toInt() }, today)
    }

    val translation = Translation("en", "es", "Where is the nearest station?", "¿Dónde está la estación más cercana?")
}
