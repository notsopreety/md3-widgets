package dev.md3.widgets.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import dev.md3.widgets.engine.Need
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException

/** Fetches what comes from the network, now and then, while a widget that shows it is placed. */
class WebJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        val feed = Feed.entries.firstOrNull { params.jobId == it.id || params.jobId == it.id + NOW } ?: return false
        Thread {
            var retry = false
            try {
                feed.fetch(this)
                Updater.refresh(this, { _, spec -> feed.need in spec.needs })
            } catch (e: IOException) {
                Log.i(TAG, "No ${feed.need}: ${e.message}")
                retry = true
            } catch (e: JSONException) {
                Log.w(TAG, "Unexpected answer", e)
            }
            jobFinished(params, retry)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    enum class Feed(internal val id: Int, internal val need: Need<*>, private val minutes: Long, internal val fetch: (Context) -> Unit) {
        WEATHER(10, Need.WEATHER, 30, { WeatherStore.fetch(it) }),
        GITHUB(11, Need.GITHUB, 60, GithubSource::fetch),
        LIGHTS(12, Need.LIGHTS, 15, LightSource::fetch);

        private fun job(context: Context, id: Int) = JobInfo.Builder(id, ComponentName(context, WebJob::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)

        /** Fetches once as soon as there is a network. */
        fun now(context: Context) {
            context.getSystemService(JobScheduler::class.java).schedule(job(context, id + NOW).build())
        }

        /** Starts or stops the regular job to match what is placed. */
        fun plan(app: Context, wanted: Boolean) {
            val jobs = app.getSystemService(JobScheduler::class.java)
            val planned = jobs.getPendingJob(id) != null
            if (wanted && !planned) jobs.schedule(job(app, id).setPeriodic(minutes * 60_000).build()) else if (!wanted && planned) jobs.cancel(id)
        }
    }

    companion object {
        /** Fetches the weather if the last report is older than it should be; the system may put jobs off for hours. */
        fun catchUp(context: Context) {
            val wanted = Updater.placed(context).values.any { Need.WEATHER in it.needs }
            if (wanted && WeatherStore.ready(context) && System.currentTimeMillis() - WeatherStore.time(context) > 45 * 60_000) Feed.WEATHER.now(context)
        }

        private const val TAG = "WebJob"
        private const val NOW = 100
    }
}

/** The text at [address]. With [body] it is sent there first. */
@Throws(IOException::class)
internal fun web(address: String, headers: Map<String, String> = emptyMap(), body: String? = null): String {
    val connection = URL(address).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    headers.forEach(connection::setRequestProperty)
    try {
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toByteArray()) }
        }
        if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
