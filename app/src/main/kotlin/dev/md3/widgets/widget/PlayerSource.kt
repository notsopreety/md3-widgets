package dev.md3.widgets.widget

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.core.net.toUri
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Lyrics
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Track
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import org.json.JSONException
import org.json.JSONObject

/** What plays, from the player's media session. Android shows those only to apps with notification access. */
object TrackSource : Source<Track>(Need.TRACK) {
    private const val ART = 640

    private fun service(context: Context) = ComponentName(context, PlayerService::class.java)

    internal fun allowed(context: Context) =
        context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(service(context))

    override fun setup(context: Context) = if (allowed(context)) null else Setup(
        Sym.music_note, R.string.need_media, R.string.need_media_hint,
        screen = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, service(context).flattenToString()),
    )

    internal fun sessions(context: Context): List<MediaController> = if (!allowed(context)) emptyList() else try {
        context.getSystemService(MediaSessionManager::class.java).getActiveSessions(service(context))
    } catch (_: SecurityException) {
        emptyList() // Taken away this very moment.
    }

    /** The one that plays, or else the one used last. */
    internal fun controller(context: Context): MediaController? = sessions(context).let { all ->
        all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull { it.metadata != null }
    }

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Track? {
        val player = controller(context) ?: return null
        val about = player.metadata ?: return null
        val state = player.playbackState
        val title = about.text(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return null
        val artist = about.text(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val (art, tone) = Art.of(context, "${player.packageName}/$title/$artist", about)
        val (name, icon) = Apps.of(context, player.packageName)
        val switches = SwitchSource.read(context, scopes)
        val can = state?.actions ?: 0
        val millis = position(state)
        return Track(
            title, artist.orEmpty(), name, icon, art, tone, state?.state == PlaybackState.STATE_PLAYING, (millis / 1000).toInt(),
            (about.getLong(MediaMetadata.METADATA_KEY_DURATION) / 1000).toInt().coerceAtLeast(0),
            can and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L, can and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            switches.output, switches.outputSymbol, millis, state?.playbackSpeed?.takeIf { it > 0 } ?: 1f,
        )
    }

    private fun MediaMetadata.text(vararg keys: String) = keys.firstNotNullOfOrNull { key -> getText(key)?.toString()?.ifBlank { null } }

    /** The state only says where the song was at some moment; in milliseconds. */
    internal fun position(state: PlaybackState?): Long {
        if (state == null || state.position < 0) return 0
        if (state.state != PlaybackState.STATE_PLAYING) return state.position
        return state.position + ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
    }

    /** The screen of the song in its app. */
    fun open(context: Context): PendingIntent? {
        val player = controller(context) ?: return null
        player.sessionActivity?.let { return it }
        val launch = context.packageManager.getLaunchIntentForPackage(player.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun command(context: Context, what: String) {
        val player = controller(context) ?: return
        when (what.substringBefore(':')) {
            "seek" -> (player.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0).takeIf { it > 0 }?.let { player.transportControls.seekTo(it * what.substringAfter(':').toInt() / 100) }
            "previous" -> player.transportControls.skipToPrevious()
            "next" -> player.transportControls.skipToNext()
            else -> if (player.playbackState?.state == PlaybackState.STATE_PLAYING) player.transportControls.pause() else player.transportControls.play()
        }
    }

    override fun plan(context: Context, wanted: Boolean) {
        if (!allowed(context)) return
        // The inbox widgets live off the same service.
        val needed = wanted || Updater.placed(context).values.any { Need.MAIL in it.needs }
        val running = PlayerService.running
        if (needed && running == null) NotificationListenerService.requestRebind(service(context))
        if (!needed) running?.requestUnbind()
    }

    /** The cover of the last song; every read of it from the player is a fresh copy of the whole picture. */
    private object Art {
        private var key = ""
        private var last: Pair<Bitmap?, Int?> = null to null

        @Synchronized
        fun of(context: Context, song: String, about: MediaMetadata): Pair<Bitmap?, Int?> {
            if (song == key && last.first != null) return last
            val full = listOf(MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                .firstNotNullOfOrNull { about.getBitmap(it) } ?: load(context, about)
            val art = full?.let {
                val by = ART.toFloat() / maxOf(it.width, it.height)
                val small = if (by < 1) it.scale((it.width * by).toInt().coerceAtLeast(1), (it.height * by).toInt().coerceAtLeast(1)) else it
                // The drawing code reads its pixels, which pictures on the graphics card do not allow.
                if (small.config == Bitmap.Config.HARDWARE) small.copy(Bitmap.Config.ARGB_8888, false) else small
            }
            key = song
            last = art to art?.scale(16, 16)?.scale(1, 1)?.get(0, 0)
            return last
        }

        @Synchronized
        fun forget() {
            key = ""
        }

        private fun load(context: Context, about: MediaMetadata): Bitmap? {
            val address = about.text(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, MediaMetadata.METADATA_KEY_ART_URI, MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            val uri = (address ?: return null).toUri()
            if (uri.scheme != "content") return null
            return try {
                context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null // Meant for others only.
            }
        }
    }

    internal fun forgetArt() = Art.forget()
}

/** The words of the song that plays, from lrclib.net, for the widgets whose user turned that on. */
object LyricsSource : Source<Lyrics>(Need.LYRICS) {
    const val SETTING = "lyrics"

    class Line(val at: Long, val text: String)

    private val net = Executors.newSingleThreadExecutor()
    private val found = LruCache<String, List<Line>>(8)
    private val asked = HashSet<String>()

    private fun wanted(context: Context, scope: WidgetStore.Scope) = WidgetStore.values(context, scope).bool(SETTING)

    override fun missing(context: Context) = Missing(Sym.lyrics, context.getString(R.string.need_lyrics), Action.SETTINGS)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Lyrics? {
        if (scopes.none { wanted(context, it) }) return null
        val player = TrackSource.controller(context) ?: return Lyrics(emptyList(), -1)
        val lines = lines(context, player) ?: return Lyrics(emptyList(), -1)
        val now = TrackSource.position(player.playbackState)
        return Lyrics(lines.map { it.text }, lines.indexOfLast { it.at <= now })
    }

    /** Lyrics that need not be fetched. */
    internal fun put(title: String, artist: String, text: String) {
        found.put("$artist/$title", parse(text))
    }

    /** Null until they are here. */
    private fun lines(context: Context, player: MediaController): List<Line>? {
        val about = player.metadata ?: return null
        val title = about.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
        val artist = about.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: return null
        val key = "$artist/$title"
        found[key]?.let { return it }
        if (!synchronized(asked) { asked.add(key) }) return null
        val app = context.applicationContext
        net.execute {
            try {
                found.put(key, fetch(title, artist, about.getLong(MediaMetadata.METADATA_KEY_DURATION) / 1000))
                Updater.news(app, Need.LYRICS) { PlayerService.running?.let { it.mainExecutor.execute(it::beat) } }
            } catch (e: IOException) {
                Log.i("Lyrics", "No lyrics: ${e.message}")
                synchronized(asked) { asked.remove(key) }
            } catch (e: JSONException) {
                Log.w("Lyrics", "Unexpected answer", e)
            }
        }
        return null
    }

    private fun fetch(title: String, artist: String, seconds: Long): List<Line> {
        val address = "https://lrclib.net/api/get".toUri().buildUpon()
            .appendQueryParameter("track_name", title).appendQueryParameter("artist_name", artist)
            .apply { if (seconds > 0) appendQueryParameter("duration", "$seconds") }.build()
        val connection = URL(address.toString()).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        try {
            if (connection.responseCode == 404) return emptyList()
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
            val answer = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            return if (answer.isNull("syncedLyrics")) emptyList() else parse(answer.getString("syncedLyrics"))
        } finally {
            connection.disconnect()
        }
    }

    private val LINE = Regex("""\[(\d+):(\d+(?:\.\d+)?)](.*)""")

    /** Lines like "[01:23.45] some words". */
    internal fun parse(text: String): List<Line> = text.lines().mapNotNull { line ->
        val (minutes, seconds, words) = LINE.matchEntire(line.trim())?.destructured ?: return@mapNotNull null
        Line(minutes.toLong() * 60_000 + (seconds.toDouble() * 1000).toLong(), words.trim())
    }.filter { it.text.isNotEmpty() }.sortedBy { it.at }

    private fun known(player: MediaController) = player.metadata?.let {
        found["${it.getString(MediaMetadata.METADATA_KEY_ARTIST)}/${it.getString(MediaMetadata.METADATA_KEY_TITLE)}"]
    }

    /** A line slides in for a moment; it starts to a little before it is sung. */
    private const val AHEAD = 150

    /** The line that is sung, -1 before the first. */
    internal fun now(player: MediaController): Int? {
        val now = TrackSource.position(player.playbackState) + AHEAD
        return known(player)?.indexOfLast { it.at <= now }
    }

    /** Milliseconds until the next line begins, or null if none does. */
    internal fun next(player: MediaController): Long? {
        val now = TrackSource.position(player.playbackState) + AHEAD
        return known(player)?.firstOrNull { it.at > now }?.let { it.at - now }
    }
}

/**
 * Android binds this while the user allows notification access and a music widget is placed; it is
 * what lets the widgets hear of a new song at once. It looks at no notification.
 */
class PlayerService : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())
    private var watched = emptyList<MediaController>()
    private val tell = Runnable { Updater.news(this, Need.TRACK, Need.LYRICS) { main.post(::beat) } }
    private val progress = Runnable { step(false) }
    private val sing = Runnable { sing() }

    private val changes = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = soon()
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            TrackSource.forgetArt()
            soon()
        }

        override fun onSessionDestroyed() = soon()
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { watch() }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) return rest()
            // The animations stood still meanwhile.
            step(true)
            if (Updater.sings) sing()
            soon()
        }
    }

    /** Players report one change in several pieces; one drawing is enough for all of them. */
    private fun soon() {
        main.removeCallbacks(tell)
        main.postDelayed(tell, 150)
    }

    private fun lively() = getSystemService(PowerManager::class.java).isInteractive &&
        TrackSource.controller(this)?.playbackState?.state == PlaybackState.STATE_PLAYING

    private fun position() = TrackSource.position(TrackSource.controller(this)?.playbackState)

    private fun rest() {
        main.removeCallbacks(progress)
        main.removeCallbacks(sing)
    }

    /** While something plays and the screen is on, keeps the moving widgets on time. */
    fun beat() {
        rest()
        if (!lively()) return
        plan()
        if (Updater.sings) sing()
    }

    private fun plan() {
        main.removeCallbacks(progress)
        if (lively()) Updater.nextBeat()?.let { main.postDelayed(progress, maxOf(it, 0)) }
    }

    private fun step(all: Boolean) {
        if (lively()) Updater.beat(this, all, ::position) { main.post(::plan) }
    }

    private fun sing() {
        main.removeCallbacks(sing)
        if (!lively()) return
        val player = TrackSource.controller(this) ?: return
        Updater.sing(this, LyricsSource.now(player) ?: return, position()) { main.post(::plan) }
        LyricsSource.next(player)?.let { main.postDelayed(sing, maxOf(it, 50)) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Players are drawn for one orientation.
        Updater.refresh(this, { _, spec -> Need.TRACK in spec.needs }) { main.post(::beat) }
    }

    private fun watch() {
        watched.forEach { it.unregisterCallback(changes) }
        watched = TrackSource.sessions(this).onEach { it.registerCallback(changes, main) }
        soon()
    }

    override fun onListenerConnected() {
        running = this
        try {
            getSystemService(MediaSessionManager::class.java).addOnActiveSessionsChangedListener(sessions, ComponentName(this, PlayerService::class.java), main)
        } catch (_: SecurityException) {
            return // Taken away again already.
        }
        registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) })
        watch()
        Updater.news(this, Need.MAIL)
        Sources.plan(this) // Lets go again at once if no widget needs it.
    }

    internal fun mail(): List<StatusBarNotification> = try {
        activeNotifications.orEmpty().filter(MailSource::isMail)
    } catch (_: SecurityException) {
        emptyList() // Not connected yet.
    }

    override fun onNotificationPosted(note: StatusBarNotification) = mail(note)

    override fun onNotificationRemoved(note: StatusBarNotification) = mail(note)

    private fun mail(note: StatusBarNotification) {
        if (MailSource.isMail(note)) Updater.news(this, Need.MAIL)
    }

    override fun onListenerDisconnected() = stop()

    override fun onDestroy() {
        stop()
        super.onDestroy()
    }

    private fun stop() {
        if (running !== this) return
        running = null
        main.removeCallbacksAndMessages(null)
        getSystemService(MediaSessionManager::class.java).removeOnActiveSessionsChangedListener(sessions)
        watched.forEach { it.unregisterCallback(changes) }
        watched = emptyList()
        unregisterReceiver(screen)
    }

    companion object {
        @Volatile
        var running: PlayerService? = null
            private set
    }
}
