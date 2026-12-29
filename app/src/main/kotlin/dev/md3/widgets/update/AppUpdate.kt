package dev.md3.widgets.update

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import dev.md3.widgets.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A version on GitHub that is newer than this one. */
class Version(val tag: String, val title: String, val notes: String, val page: String, val date: String, val apk: String?, val size: Long, val sha256: String?) {
    val number get() = tag.removePrefix("v")

    fun json(): JSONObject = JSONObject().put("tag", tag).put("title", title).put("notes", notes).put("page", page)
        .put("date", date).put("apk", apk.orEmpty()).put("size", size).put("sha256", sha256.orEmpty())

    companion object {
        fun of(o: JSONObject) = Version(
            o.getString("tag"), o.getString("title"), o.getString("notes"), o.getString("page"), o.getString("date"),
            o.getString("apk").ifEmpty { null }, o.getLong("size"), o.getString("sha256").ifEmpty { null },
        )
    }
}

enum class Trouble { OFFLINE, BUSY, BROKEN, DAMAGED, REFUSED }

/**
 * Looks for a newer version on GitHub when the app is opened, at most twice a day, and installs it
 * with Android's own installer, which only accepts an APK signed with the same key.
 */
object AppUpdate {
    private const val TAG = "AppUpdate"
    private const val URL_RELEASES = "https://api.github.com/repos/notsopreety/md3-widgets/releases?per_page=10"
    private const val OFTEN = 12 * 60 * 60 * 1000L
    private const val AGENT = "md3-widgets"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    /** Everything newer than this app, newest first. */
    var versions by mutableStateOf(emptyList<Version>())
        private set
    var checking by mutableStateOf(false)
        private set
    var checked by mutableLongStateOf(0L)
        private set
    var trouble by mutableStateOf<Trouble?>(null)
        private set

    /** From 0 to 1 while a version is downloaded. */
    var progress by mutableStateOf<Float?>(null)
        private set

    /** True while Android's installer has it. */
    var installing by mutableStateOf(false)
        internal set
    var automatic by mutableStateOf(true)
        private set
    private var hidden by mutableStateOf("")

    val latest get() = versions.firstOrNull()

    /** What to tell the user about on the first page. */
    val news get() = latest?.takeIf { it.tag != hidden }

    private fun prefs(context: Context) = context.getSharedPreferences("update", Context.MODE_PRIVATE)
    private fun folder(context: Context) = File(context.cacheDir, "updates")

    /** Shows what is known, and asks again if that was long ago. */
    fun start(context: Context) {
        val app = context.applicationContext
        val prefs = prefs(app)
        automatic = prefs.getBoolean("automatic", true)
        hidden = prefs.getString("hidden", "")!!
        checked = prefs.getLong("checked", 0)
        if (versions.isEmpty()) versions = try {
            JSONArray(prefs.getString("versions", "[]")).let { all -> List(all.length()) { Version.of(all.getJSONObject(it)) } }.filter { newer(it.tag) }
        } catch (_: JSONException) {
            emptyList()
        }
        if (versions.isEmpty()) scope.launch { folder(app).deleteRecursively() }
        if (automatic && System.currentTimeMillis() - checked > OFTEN) check(app, false)
    }

    fun setAutomatic(context: Context, on: Boolean) {
        automatic = on
        prefs(context).edit { putBoolean("automatic", on) }
    }

    fun hide(context: Context) {
        hidden = latest?.tag ?: return
        prefs(context).edit { putString("hidden", hidden) }
    }

    /** With [loud] the user asked for it and hears of trouble. */
    fun check(context: Context, loud: Boolean) {
        if (checking) return
        val app = context.applicationContext
        checking = true
        if (loud) trouble = null
        scope.launch {
            try {
                val connection = open(URL_RELEASES)
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                val found = when (connection.responseCode) {
                    200 -> parse(connection.inputStream.use { it.readBytes().decodeToString() })
                    403, 429 -> return@launch fail(Trouble.BUSY, loud)
                    else -> return@launch fail(Trouble.BROKEN, loud)
                }
                versions = found
                checked = System.currentTimeMillis()
                prefs(app).edit { putString("versions", JSONArray(found.map(Version::json)).toString()).putLong("checked", checked) }
            } catch (e: IOException) {
                Log.w(TAG, "No answer", e)
                fail(Trouble.OFFLINE, loud)
            } catch (e: JSONException) {
                Log.w(TAG, "Not understood", e)
                fail(Trouble.BROKEN, loud)
            } finally {
                checking = false
            }
        }
    }

    private fun fail(what: Trouble, loud: Boolean) {
        if (loud) trouble = what
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", AGENT)
    }

    private fun parse(text: String): List<Version> {
        val all = JSONArray(text)
        return List(all.length()) { all.getJSONObject(it) }.filter { !it.getBoolean("draft") && !it.getBoolean("prerelease") && newer(it.getString("tag_name")) }.map { release ->
            val assets = release.getJSONArray("assets")
            val apk = List(assets.length()) { assets.getJSONObject(it) }.firstOrNull { it.getString("name").endsWith(".apk") }
            Version(
                release.getString("tag_name"), release.optString("name"), release.optString("body").replace("\r", ""), release.getString("html_url"),
                release.optString("published_at").take(10), apk?.getString("browser_download_url"), apk?.getLong("size") ?: 0,
                apk?.optString("digest")?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
            )
        }.sortedWith { a, b -> compare(b.tag, a.tag) }
    }

    private fun numbers(tag: String) = tag.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }

    internal fun compare(a: String, b: String): Int {
        val left = numbers(a)
        val right = numbers(b)
        for (i in 0 until maxOf(left.size, right.size)) {
            val way = (left.getOrNull(i) ?: 0).compareTo(right.getOrNull(i) ?: 0)
            if (way != 0) return way
        }
        return 0
    }

    private fun newer(tag: String) = compare(tag, BuildConfig.VERSION_NAME) > 0

    fun mayInstall(context: Context) = context.packageManager.canRequestPackageInstalls()

    /** Downloads the newest version, unless that is done already, and hands it to the installer. */
    fun install(context: Context) {
        val version = latest ?: return
        val url = version.apk ?: return
        if (progress != null || installing) return
        val app = context.applicationContext
        trouble = null
        progress = 0f
        job = scope.launch {
            val folder = folder(app).apply { mkdirs() }
            val apk = File(folder, "${version.number}.apk")
            try {
                if (!apk.exists()) {
                    val part = File(folder, "part")
                    if (!download(url, version, part)) {
                        part.delete()
                        trouble = Trouble.DAMAGED
                        return@launch
                    }
                    folder.listFiles()?.forEach { if (it != part) it.delete() }
                    part.renameTo(apk)
                }
                progress = 1f
                hand(app, apk)
            } catch (e: IOException) {
                Log.w(TAG, "Could not download or install", e)
                trouble = Trouble.OFFLINE
            } finally {
                progress = null
            }
        }
    }

    fun cancel() {
        job?.cancel()
    }

    /** False if what arrived is not what GitHub says it should be. */
    private suspend fun download(url: String, version: Version, file: File): Boolean {
        val connection = open(url)
        if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
        val sum = MessageDigest.getInstance("SHA-256")
        var done = 0L
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    kotlin.coroutines.coroutineContext[Job]?.let { if (it.isCancelled) throw kotlinx.coroutines.CancellationException() }
                    output.write(buffer, 0, read)
                    sum.update(buffer, 0, read)
                    done += read
                    if (version.size > 0) progress = (done.toFloat() / version.size).coerceAtMost(1f)
                }
            }
        }
        if (version.size > 0 && done != version.size) return false
        return version.sha256 == null || sum.digest().joinToString("") { "%02x".format(it) } == version.sha256
    }

    @SuppressLint("RequestInstallPackagesPolicy") // Only for its own updates.
    private fun hand(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        // One that was left halfway takes up room.
        installer.mySessions.forEach { installer.abandonSession(it.sessionId) }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setSize(apk.length()) }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            installing = true
            // The installer adds its answer, so this one has to be changeable. Only this app can receive it.
            val answer = PendingIntent.getBroadcast(
                context, id, Intent(context, InstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(answer.intentSender)
        }
    }

    internal fun answer(ok: Boolean, refused: Boolean) {
        installing = false
        if (!ok && !refused) trouble = Trouble.REFUSED
    }
}

/** What the installer says: first that the user has to agree, then how it went. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PackageInstaller.STATUS_SUCCESS -> AppUpdate.answer(ok = true, refused = false)
            PackageInstaller.STATUS_FAILURE_ABORTED -> AppUpdate.answer(ok = false, refused = true)
            else -> {
                Log.w("AppUpdate", intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty())
                AppUpdate.answer(ok = false, refused = false)
            }
        }
    }
}
