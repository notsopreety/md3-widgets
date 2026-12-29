package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.core.graphics.createBitmap
import kotlin.math.ceil
import kotlin.math.min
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
    /** The most pixels one widget may take; keeps a widget's update far below the system's limit. */
    private const val MAX_PIXELS = 1_000_000f

    /** Draws [spec] as large as it fits into [maxWidth] × [maxHeight] pixels. */
    fun draw(context: Context, spec: WidgetSpec, values: Values, at: Moment, dark: Boolean, maxWidth: Int, maxHeight: Int, placed: Boolean = false, lively: Boolean = false): Picture {
        // A black face needs the light texts of the dark palette, whatever the phone's mode is.
        val black = spec.settings.any { it.key == "useBlackBg" } && values.bool("useBlackBg")
        val night = black || when (values.choice("theme")) {
            "light" -> false
            "dark" -> true
            else -> dark
        }
        val colors = Palettes.of(context, values.choice("scheme"), night)
        fun pen(canvas: Canvas, scale: Float, size: Extent) = Pen(context, canvas, scale, size.width, size.height, colors, values, at)

        val design = Extent(spec.width, spec.height)
        val size = spec.extent?.invoke(pen(Canvas(), 1f, design)) ?: design
        val room = maxOf(spec.bleed, if (values.bool("shadow")) 10f else 0f)
        val wide = size.width + 2 * room
        val tall = size.height + 2 * room
        var scale = min(maxWidth / wide, maxHeight / tall) * values.int("scale") / 100f
        val pixels = wide * scale * tall * scale
        if (pixels > MAX_PIXELS) scale *= sqrt(MAX_PIXELS / pixels)

        val density = context.resources.displayMetrics.densityDpi
        val bitmap = createBitmap(ceil(wide * scale).toInt().coerceAtLeast(1), ceil(tall * scale).toInt().coerceAtLeast(1))
        bitmap.density = density
        val canvas = Canvas(bitmap)
        val placement = Matrix().apply {
            setScale(scale, scale)
            preTranslate(room, room)
        }
        canvas.setMatrix(placement)
        val pen = pen(canvas, scale, size)
        pen.placement = placement
        pen.placed = placed
        pen.lively = lively
        val missing = at.status.missing[spec.requires]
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
            bitmap, strip, ((hand?.cx ?: 0f) + quoteShift + room) * scale, ((hand?.cy ?: 0f) + room) * scale,
            pen.zones.map { it.copy(x = (it.x + room) * scale, y = (it.y + room) * scale, width = it.width * scale, height = it.height * scale) },
            pen.live?.let { Live((it.x + room) * scale, (it.baseline + room) * scale, it.size * scale, it.color, it.end, it.down, it.centred) },
            pen.parts, scale, room,
        )
    }
}
