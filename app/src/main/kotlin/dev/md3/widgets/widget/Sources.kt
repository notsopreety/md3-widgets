package dev.md3.widgets.widget

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Status

/** Reads one [Need]. Runs on the widgets' thread, and only while something is drawn that shows it. */
abstract class Source<T : Any>(val need: Need<T>) {
    /** Null when it is not available now. */
    abstract fun read(context: Context, scopes: List<WidgetStore.Scope>): T?

    /** What the user has to do first, or null when all is set. */
    open fun setup(context: Context): Setup? = null

    /** What to say when [read] found nothing although all is set up. */
    open fun missing(context: Context): Missing? = null

    /** Starts or stops whatever tells the widgets about changes. [wanted] while a placed widget shows it. */
    open fun plan(context: Context, wanted: Boolean) {}

    protected fun allowed(context: Context, permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}

/**
 * Something only the user can grant: a [permission] to ask for, or a [screen] to open.
 * The texts are string resources; [title] also stands on the widget until it is done.
 */
class Setup(
    val symbol: Char, val title: Int, val hint: Int, val permission: String? = null, val screen: Intent? = null,
    val permissions: List<String> = listOfNotNull(permission),
)

object Sources {
    val all: List<Source<*>> = listOf(
        PhoneSource, BatterySource, WeatherSource, CalendarSource, ResourceSource, BluetoothSource, SwitchSource, TrackSource, LyricsSource,
        ScreenSource, HealthSource, StepSource, WaterSource, PeopleSource, HolidaySource, OccasionSource,
        TaskSource, NoteSource, TimerSource, ShelfSource, MailSource, LightSource, GithubSource, TranslationSource,
        DataSource, AlarmSource, HeadingSource,
    )

    fun of(needs: Set<Need<*>>) = all.filter { it.need in needs }

    fun read(context: Context, scopes: List<WidgetStore.Scope>): Status {
        val needs = scopes.flatMapTo(mutableSetOf()) { it.spec.needs }
        return of(needs).fold(Status()) { status, source -> add(context, status, source, scopes.filter { source.need in it.spec.needs }) }
    }

    private fun <T : Any> add(context: Context, status: Status, source: Source<T>, scopes: List<WidgetStore.Scope>): Status {
        source.read(context, scopes)?.let { return status.with(source.need, it) }
        val missing = source.setup(context)?.let { Missing(it.symbol, context.getString(it.title), Action.SETTINGS) }
            ?: source.missing(context) ?: return status
        return status.copy(missing = status.missing + (source.need to missing))
    }

    /** Matches everything that runs between two redraws to what is placed. Cheap when nothing changed. */
    fun plan(context: Context) {
        val app = context.applicationContext
        val needs = Updater.placed(app).values.flatMapTo(mutableSetOf()) { it.needs }
        all.forEach { it.plan(app, it.need in needs) }
    }
}
