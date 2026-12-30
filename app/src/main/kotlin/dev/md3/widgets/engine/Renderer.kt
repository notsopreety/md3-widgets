package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.core.graphics.createBitmap
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * A drawn widget. The second hand, if it has one, is a separate strip that turns around ([cx], [cy]).
 * The [zones] are in pixels here.
 */
class Picture(
    val bitmap: Bitmap, val second: Bitmap?, val cx: Float, val cy: Float, val zones: List<Zone>, val live: Live?,
    /** What moves, in design units: [scale] and [room] turn them into pixels. */
    val parts: Parts, val scale: Float, val room: Float,
)

object Renderer {
    /** The share of the screen's pixels one picture may have. Android allows a widget one and a half screens in all. */
    private const val MOST = 0.62f

    /** How far a design may be pulled apart. Beyond that a tile is left partly empty. */
    private const val WIDEST = 7f

    /** Draws [spec] as large as it fits into [maxWidth] × [maxHeight] pixels; with [fill], in the shape of that box. */
    fun draw(
        context: Context, spec: WidgetSpec, values: Values, at: Moment, dark: Boolean, maxWidth: Int, maxHeight: Int, placed: Boolean = false, lively: Boolean = false, fill: Boolean = placed,
        /** Collects the strokes, or moves them. [into] is an old picture of the same size to draw over. */
        film: Film? = null, tween: Tween? = null, into: Bitmap? = null,
        /** More units around the picture, for the check that looks for drawing beyond its edge. */
        air: Float = 0f,
        /** Where on the screen it lies, for glass to show what is behind. */
        spot: Spot? = null, wave: Wave? = null,
    ): Picture {
        val glass = values.bool("glass")
        val real = glass && spot != null && Backdrop.ready
        // A black face needs the light texts of the dark palette, whatever the phone's mode is.
        val black = spec.settings.any { it.key == "useBlackBg" } && values.bool("useBlackBg")
        val night = black || when (values.choice("theme")) {
            "light" -> false
            "dark" -> true
            // Through glass one sees the wallpaper, whatever the phone's mode is.
            else -> if (real) Lens.dim(context, spot!!, values.int("shift")) ?: dark else if (glass && placed) Wallpaper.dim ?: dark else dark
        }
        val colors = Palettes.of(Tint.scheme(context, values.choice("palette"), values.hue(), night), values.choice("scheme"), night).let { if (glass) Glass.of(it, values.int("clear"), real) else it }
        fun pen(canvas: Canvas, scale: Float, size: Extent) = Pen(context, canvas, scale, size.width, size.height, colors, values, at)

        val design = Extent(spec.width, spec.height)
        val drawn = spec.extent?.invoke(pen(Canvas(), 1f, design)) ?: design
        val missing = at.status.missing[spec.requires]
        val flow = if (missing != null) Flow.OWN else spec.flow
        var room = maxOf(spec.bleed, if (values.bool("shadow")) 10f else 0f)
        val part = values.int("scale") / 100f
        var scale = min(maxWidth / (drawn.width + 2 * room), maxHeight / (drawn.height + 2 * room)) * part
        // The tile in design units: one side is as long as the design's, the other longer.
        val tile = if (!fill || flow == Flow.WHOLE || values.choice("fit") == "keep") drawn else Extent(
            (maxWidth * part / scale - 2 * room).coerceIn(drawn.width, drawn.width * WIDEST),
            (maxHeight * part / scale - 2 * room).coerceIn(drawn.height, drawn.height * WIDEST),
        )
        // With that much room, texts and symbols may grow too, at the cost of a little space the other way.
        val across = tile.width / drawn.width
        val down = tile.height / drawn.height
        // Texts shorten themselves in a narrow tile, but would run into each other in a low one.
        val grow = if (flow != Flow.SPREAD || !spec.grows) 1f else if (down > across) down.pow(0.35f).coerceAtMost(1.3f) else across.pow(0.25f).coerceAtMost(1.1f)
        val size = if (flow == Flow.OWN) tile else drawn
        val ease = when (flow) {
            Flow.SPREAD -> Ease(tile.width / drawn.width / grow, tile.height / drawn.height / grow)
            Flow.CENTRE -> Ease(1f, 1f, (tile.width - drawn.width) / 2, (tile.height - drawn.height) / 2)
            else -> Ease.NONE
        }
        scale *= grow
        room += air
        val wide = tile.width / grow + 2 * room
        val tall = tile.height / grow + 2 * room
        val pixels = wide * scale * tall * scale
        val most = context.resources.displayMetrics.run { widthPixels * heightPixels } * MOST
        if (pixels > most) scale *= sqrt(most / pixels)

        val density = context.resources.displayMetrics.densityDpi
        val columns = ceil(wide * scale).toInt().coerceAtLeast(1)
        val rows = ceil(tall * scale).toInt().coerceAtLeast(1)
        val bitmap = into?.takeIf { it.width == columns && it.height == rows }?.apply { eraseColor(0) } ?: createBitmap(columns, rows)
        bitmap.density = density
        val canvas = Canvas(bitmap)
        val placement = Matrix().apply {
            setScale(scale, scale)
            preTranslate(room + ease.ox, room + ease.oy)
            preScale(ease.kx, ease.ky)
        }
        canvas.setMatrix(placement)
        val pen = pen(canvas, scale, size)
        pen.placement = placement
        pen.ease = ease
        pen.tile = Extent(tile.width / grow, tile.height / grow)
        pen.placed = placed
        pen.lively = lively
        pen.glass = glass
        if (real) {
            val dp = context.resources.displayMetrics.density
            val least = min(columns, rows).toFloat()
            pen.lens = Lens(
                context, spot!!, values.int("shift"),
                Optics(values.int("blur") * dp, (values.int("bendHeight") * dp).coerceAtMost(least * 0.45f), (values.int("bend") * dp).coerceAtMost(least * 0.7f), values.int("prism") / 100f),
                bitmap, wave, tween != null || wave != null,
            )
        }
        pen.film = film
        pen.tween = tween
        if (missing == null) spec.draw(pen) else pen.notice(missing)
        pen.lift()

        val hand = spec.second?.invoke(pen(Canvas(), scale, size))
        val quoteShift = (size.width - spec.width) / 2
        val strip = hand?.let {
            // Two units of air keep the edges of the turning strip smooth.
            val w = ceil((it.thickness + 4) * scale).toInt()
            val h = ceil((it.reach + 2) * 2 * scale).toInt()
            createBitmap(w, h).also { out ->
                out.density = density
                val turned = Canvas(out)
                turned.translate(w / 2f, h / 2f)
                turned.scale(scale, scale)
                turned.translate(-it.cx, -it.cy)
                it.draw(pen(turned, scale, Extent(it.cx * 2, it.cy * 2)))
            }
        }
        return Picture(
            bitmap, strip, (ease.x((hand?.cx ?: 0f) + quoteShift) + room) * scale, (ease.y(hand?.cy ?: 0f) + room) * scale,
            pen.zones.map { it.copy(x = (it.x + room) * scale, y = (it.y + room) * scale, width = it.width * scale, height = it.height * scale) },
            pen.live?.let { Live((it.x + room) * scale, (it.baseline + room) * scale, it.size * scale, it.color, it.end, it.down, it.centred) },
            pen.parts, scale, room,
        )
    }
}
