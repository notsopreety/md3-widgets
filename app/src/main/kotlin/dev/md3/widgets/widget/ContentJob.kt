package dev.md3.widgets.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import dev.md3.widgets.engine.Need

/** Wakes up only when the calendar or the contacts have changed, and redraws the widgets that show them. */
class ContentJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        val watch = Watch.entries.firstOrNull { it.id == params.jobId } ?: return false
        // A trigger works once; the next one must be waiting before the change is read.
        watch.schedule(this)
        if (watch == Watch.CONTACTS) PeopleSource.forget()
        Updater.refresh(this, { _, spec -> watch.needs.any { it in spec.needs } }) { jobFinished(params, false) }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    enum class Watch(val id: Int, private val uri: Uri, vararg val needs: Need<*>) {
        CALENDAR(3, CalendarContract.CONTENT_URI, Need.AGENDA, Need.HOLIDAY),
        CONTACTS(4, ContactsContract.AUTHORITY_URI, Need.PEOPLE);

        internal fun schedule(context: Context) = context.getSystemService(JobScheduler::class.java).schedule(
            JobInfo.Builder(id, ComponentName(context, ContentJob::class.java))
                .addTriggerContentUri(JobInfo.TriggerContentUri(uri, JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
                .setTriggerContentUpdateDelay(1_000).setTriggerContentMaxDelay(10_000).build(),
        )

        /** Watches exactly while a placed widget shows it. */
        fun plan(app: Context, wanted: Boolean) {
            val jobs = app.getSystemService(JobScheduler::class.java)
            val planned = jobs.getPendingJob(id) != null
            if (wanted && !planned) schedule(app) else if (!wanted && planned) jobs.cancel(id)
        }
    }
}
