package dev.md3.widgets.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.createBitmap
import dev.md3.widgets.R
import dev.md3.widgets.engine.Bar
import dev.md3.widgets.engine.FLOW
import dev.md3.widgets.engine.Picture
import dev.md3.widgets.engine.TURN
import dev.md3.widgets.engine.Track

/**
 * A placed music widget that moves. The launcher animates it from one beat to the next; a beat
 * tells it where the song really is, which takes a handful of numbers instead of a new picture.
 */
class Beat(private val picture: Picture, val track: Track, val lively: Boolean) {
    /** The same after the user moved the song to where [track] is. */
    constructor(old: Beat, track: Track) : this(old.picture, track, old.lively) {
        line = old.line
        lines = old.lines
    }

    private val since = SystemClock.elapsedRealtime()
    private val parts = picture.parts
    private var line = parts.words?.now ?: -1
    private var lines: Bitmap? = null

    val moves get() = !parts.none
    val sings get() = parts.words != null

    /** When the launcher has to hear of it again, by the clock that never stops. */
    var due = 0L
        private set

    /**
     * Plans the next correction for a full second of the song, when texts change; the [first] after
     * something else moved as soon as that movement is over.
     */
    private fun plan(millis: Long, first: Boolean) {
        val past = (millis + 500) % 1000 - 500
        val wait = if (first && (parts.count != null || parts.dial != null)) (1000 - past).let { if (it < SETTLE) it + 1000 else it } else period - past
        due = SystemClock.elapsedRealtime() + wait
    }

    /** Milliseconds between two beats: a ring has to be drawn for each step, a bar glides by itself. */
    private val period get() = if (!lively) CALM else if (parts.dial != null) RING else GLIDE

    /** The layout it was drawn into; only that can be corrected. */
    val layout get() = layout(lively)

    /** Where the song should be by now, if nobody has touched it. */
    val expected get() = track.millis + ((SystemClock.elapsedRealtime() - since) * track.speed).toLong()

    private fun px(units: Float) = units * picture.scale

    private fun RemoteViews.size(id: Int, w: Float, h: Float) {
        setViewLayoutWidth(id, px(w), TypedValue.COMPLEX_UNIT_PX)
        setViewLayoutHeight(id, px(h), TypedValue.COMPLEX_UNIT_PX)
    }

    private fun RemoteViews.left(id: Int, x: Float) = setViewLayoutMargin(id, RemoteViews.MARGIN_LEFT, px(x), TypedValue.COMPLEX_UNIT_PX)

    private fun RemoteViews.top(id: Int, y: Float) = setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, px(y), TypedValue.COMPLEX_UNIT_PX)

    private fun RemoteViews.place(id: Int, x: Float, y: Float, w: Float, h: Float) {
        size(id, w, h)
        left(id, x + picture.room)
        top(id, y + picture.room)
        setViewVisibility(id, View.VISIBLE)
    }

    /** (Re)starts the animation of the only child of a flipper. */
    private fun RemoteViews.start(id: Int) {
        if (lively) setDisplayedChild(id, 0)
    }

    /** Everything, for a widget that is drawn anew. */
    fun fill(views: RemoteViews) = views.run {
        val whole = picture.bitmap
        setViewLayoutWidth(R.id.parts, whole.width.toFloat(), TypedValue.COMPLEX_UNIT_PX)
        setViewLayoutHeight(R.id.parts, whole.height.toFloat(), TypedValue.COMPLEX_UNIT_PX)
        clear(this) // What moves is made visible again as it is placed.
        parts.discs.zip(DISCS).forEach { (it, ids) ->
            // The box ends where the widget does, so a disc that hangs over its edge is cut off there.
            val hidden = maxOf(0f, -it.y)
            place(ids.box, it.x, it.y + hidden, it.size, it.size - hidden)
            size(ids.disc, it.size, it.size)
            top(ids.disc, -hidden)
            size(ids.top, it.size, it.size)
            top(ids.top, -hidden)
            setImageViewBitmap(ids.top, it.top ?: NOTHING)
        }
        parts.bar?.let {
            place(R.id.bar, it.x, it.y, it.w, it.h)
            size(R.id.strip, it.grip + it.w + 24, it.h)
            size(R.id.wave_box, it.grip, it.h)
            size(R.id.flow, it.length, it.h)
            size(R.id.wave, it.grip + 2 * it.length, it.h)
            size(R.id.rest, it.w + 24, it.h)
            left(R.id.rest, it.grip - 8)
            setImageViewBitmap(R.id.wave, it.wave)
            setImageViewBitmap(R.id.rest, it.rest)
        }
        parts.count?.let {
            place(R.id.count_box, it.x, it.y, it.w, it.h)
            setViewLayoutHeight(R.id.count_picture, px(it.h) * FRAMES, TypedValue.COMPLEX_UNIT_PX)
        }
        parts.dial?.let { place(R.id.dial, it.x, it.y, it.w, it.h) }
        parts.bars?.let {
            place(R.id.bars, it.x, it.y, it.w, it.h)
            BARS.forEach { bar -> setInt(bar, "setColorFilter", it.color) }
        }
        parts.words?.let {
            place(R.id.words, it.x, it.y, it.w, it.h)
            for ((flipper, image) in listOf(R.id.line_out to R.id.line_out_picture, R.id.line_in to R.id.line_in_picture)) {
                setViewLayoutHeight(flipper, px(it.row), TypedValue.COMPLEX_UNIT_PX)
                size(image, it.w, it.h)
            }
            size(R.id.line_still, it.w, it.h)
        }
        step(this, track.millis, true)
    }

    /**
     * Puts everything to where it is at [millis] of the song. Android hands the launcher the whole
     * widget each time, with every animation that was ever started, so all of them have to go on
     * from here, and those that are over have to find nothing to move.
     * With [before], the lines that were shown, the new ones push them up.
     */
    fun step(views: RemoteViews, millis: Long, first: Boolean = false, before: Bitmap? = null) = views.run {
        plan(millis, first)
        parts.discs.zip(DISCS).forEach { (it, ids) ->
            setImageViewBitmap(ids.picture, it.frame(millis % TURN * 360f / TURN))
            start(ids.disc)
        }
        parts.words?.let {
            // Nothing may be set twice in one update: Android would keep both, and more with every beat.
            val now = lines ?: it.frame(line).also { now -> lines = now }
            setImageViewBitmap(R.id.line_still, if (before == null) now else NOTHING)
            setImageViewBitmap(R.id.line_out_picture, before ?: NOTHING)
            setImageViewBitmap(R.id.line_in_picture, if (before == null) NOTHING else now)
            if (before != null) {
                setDisplayedChild(R.id.line_out, 0)
                setDisplayedChild(R.id.line_in, 0)
            }
        }
        parts.bar?.let { bar(it, millis) }
        parts.dial?.let { setImageViewBitmap(R.id.dial, it.frame(track.share(millis))) }
        parts.count?.let { count ->
            val second = (millis / 1000).toInt()
            // A picture per second, one below the other.
            val texts = List(FRAMES) { i -> count.frame(second + (i * track.speed).toInt()) }
            val strip = createBitmap(texts[0].width, (px(count.h) * FRAMES).toInt().coerceAtLeast(1))
            val canvas = Canvas(strip)
            texts.forEachIndexed { i, text -> canvas.drawBitmap(text, 0f, px(count.h) * i, null) }
            setImageViewBitmap(R.id.count_picture, strip)
            start(R.id.count)
        }
    }

    private fun RemoteViews.bar(bar: Bar, millis: Long) {
        val way = bar.room * GLIDE * track.speed / (track.length * 1000f)
        setViewLayoutWidth(R.id.step, px(way), TypedValue.COMPLEX_UNIT_PX)
        left(R.id.strip, bar.start + bar.room * track.share(millis) - bar.grip)
        start(R.id.step)
        left(R.id.wave, bar.length * (millis % FLOW / FLOW.toFloat() - 1))
        start(R.id.flow)
    }

    /** Moves on to line [now], at [millis] of the song. False if that line is already shown. */
    fun sing(views: RemoteViews, now: Int, millis: Long): Boolean {
        val words = parts.words ?: return false
        if (now == line) return false
        val next = words.frame(now)
        // Only a step to the very next line is a movement; after a jump the new lines are simply there.
        val before = lines.takeIf { now == line + 1 && lively }
        line = now
        lines = next
        step(views, millis, true, before)
        return true
    }

    companion object {
        /** Always given as a bitmap: Android would keep a resource next to the bitmap it should replace. */
        val NOTHING = createBitmap(1, 1)

        private class DiscIds(val box: Int, val disc: Int, val picture: Int, val top: Int)

        private val DISCS = listOf(
            DiscIds(R.id.disc_box, R.id.disc, R.id.disc_picture, R.id.disc_top),
            DiscIds(R.id.disc_box_2, R.id.disc_2, R.id.disc_picture_2, R.id.disc_top_2),
        )

        /** Hides all that moves. */
        fun clear(views: RemoteViews) = PARTS.forEach { views.setViewVisibility(it, View.GONE) }

        private val PARTS = listOf(R.id.bar, R.id.disc_box, R.id.disc_box_2, R.id.dial, R.id.count_box, R.id.words, R.id.bars)

        fun layout(lively: Boolean) = if (lively) R.layout.widget_media else R.layout.widget_media_calm

        /** As long as the animation in res/anim/slide.xml. */
        /** The longest single movement on a widget. */
        private const val SETTLE = 750L
        private const val GLIDE = 10_000L
        private const val RING = 1_000L
        private const val CALM = 5_000L
        private val BARS = listOf(R.id.bar_0, R.id.bar_1, R.id.bar_2, R.id.bar_3)

        /** As many as res/anim/count.xml has steps, and the first. */
        private const val FRAMES = 12
    }
}
