package dev.md3.widgets.widget

import android.Manifest
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import dev.md3.widgets.R
import dev.md3.widgets.engine.Event
import dev.md3.widgets.engine.Need
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** The phone's calendars, read only with the user's permission and never sent anywhere. */
object CalendarSource {
    fun allowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** The visible events the widgets can show, by time. Null without the permission. */
    fun read(context: Context): List<Event>? {
        if (!allowed(context)) return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        // A month view begins with the last days of the month before, and the week may too.
        val from = today.withDayOfMonth(1).minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(35).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
        }.build()
        val columns = arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY)
        val events = mutableListOf<Event>()
        context.contentResolver.query(uri, columns, "${Instances.VISIBLE} = 1", null, Instances.BEGIN)?.use { rows ->
            while (rows.moveToNext()) {
                // All-day events are stored in UTC and can belong to a neighbouring day here.
                val allDay = rows.getInt(3) == 1
                fun time(column: Int) = LocalDateTime.ofInstant(Instant.ofEpochMilli(rows.getLong(column)), if (allDay) ZoneOffset.UTC else zone)
                events += Event(rows.getString(0).orEmpty().ifBlank { context.getString(R.string.event) }, time(1), time(2), allDay)
            }
        }
        return events.sortedWith(compareBy({ it.start.toLocalDate() }, { it.start }))
    }
}

/** Wakes up only when something in the calendar has changed, and redraws the widgets that show it. */
class CalendarJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        // A trigger works once; the next one must be waiting before the change is read.
        jobScheduler(this).schedule(job(this))
        Updater.refresh(this, { _, spec -> Need.AGENDA in spec.needs }) { jobFinished(params, false) }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private const val ID = 3

        private fun jobScheduler(context: Context) = context.getSystemService(JobScheduler::class.java)

        private fun job(context: Context) = JobInfo.Builder(ID, ComponentName(context, CalendarJob::class.java))
            .addTriggerContentUri(JobInfo.TriggerContentUri(CalendarContract.CONTENT_URI, JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
            .setTriggerContentUpdateDelay(1_000).setTriggerContentMaxDelay(10_000).build()

        /** Watches the calendar exactly while a placed widget shows it. */
        fun plan(context: Context) {
            val app = context.applicationContext
            val wanted = CalendarSource.allowed(app) && Updater.placed(app).values.any { Need.AGENDA in it.needs }
            val planned = jobScheduler(app).getPendingJob(ID) != null
            if (wanted && !planned) jobScheduler(app).schedule(job(app)) else if (!wanted && planned) jobScheduler(app).cancel(ID)
        }
    }
}

/** Starts and stops everything that runs between two redraws, to match what is placed. */
fun planJobs(context: Context) {
    WeatherJob.plan(context)
    CalendarJob.plan(context)
}
