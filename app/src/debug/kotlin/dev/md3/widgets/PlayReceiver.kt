package dev.md3.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import dev.md3.widgets.widget.LyricsSource
import dev.md3.widgets.widget.TrackSource

/** A silent player with three songs, to try the music widgets with. */
class PlayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        session?.release()
        session = MediaSession(context.applicationContext, "test").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = show(context, true)
                override fun onPause() = show(context, false, TrackSource.position(session?.controller?.playbackState))
                override fun onSkipToNext() = skip(1)
                override fun onSkipToPrevious() = skip(-1)
                override fun onSeekTo(position: Long) = show(context, true, position)

                private fun skip(by: Int) {
                    song = (song + by).mod(songs.size)
                    show(context, true, 0)
                }
            })
            isActive = true
        }
        // Made-up lyrics, so that nothing has to be fetched.
        for ((title, artist) in songs) LyricsSource.put(title, artist, (0..70).joinToString("\n") { "[${it * 3 / 60}:${it * 3 % 60}.00] ${LINES[it % LINES.size]} ${it + 1}" })
        show(context, true, 65_000)
    }

    private fun show(context: Context, playing: Boolean, position: Long = session?.controller?.playbackState?.position ?: 0) {
        val (title, artist) = songs[song]
        session?.setMetadata(
            MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 214_000)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, BitmapFactory.decodeResource(context.resources, R.drawable.preview_media_cd)).build(),
        )
        session?.setPlaybackState(
            PlaybackState.Builder().setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, position, 1f)
                .setActions(
                    PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO,
                ).build(),
        )
    }

    private companion object {
        val songs = listOf("First Light" to "The Test Tones", "A Title That Is Rather Long for a Widget" to "Placeholder Quartet", "Third" to "Solo")
        val LINES = listOf("This is line number", "And one that is long enough to be broken in two, number", "Short", "La la la")
        var song = 0
        var session: MediaSession? = null
    }
}
