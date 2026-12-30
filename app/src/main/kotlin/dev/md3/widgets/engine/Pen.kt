package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import java.io.IOException
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** The shell's corner radii. */
object Rounding {
    const val VERY_SMALL = 8f
    const val SMALL = 12f
    const val NORMAL = 17f
    const val WINDOW = 18f
    const val LARGE = 24f
    const val VERY_LARGE = 32f
}

/** Digits the launcher keeps counting. See [Pen.ticking]. */
class Live(val x: Float, val baseline: Float, val size: Float, val color: Int, val end: Long, val down: Boolean, val centred: Boolean)

/**
 * What a clock draws with. All numbers are the shell's design units; [scale] turns them into
 * pixels. Text is laid out the way Qt does it, so a position copied from the shell's source
 * lands in the same place: a line is ascent + descent tall and [text] places that box.
 */
class Pen(
    val context: Context,
    canvas: Canvas,
    /** Pixels per design unit. */
    val scale: Float,
    val width: Float,
    val height: Float,
    val colors: WidgetColors,
    val set: Values,
    val at: Moment,
) {
    var canvas = canvas
        private set
    private val fonts = Fonts.get(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val type = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val box = RectF()

    /** Remembers the strokes, to move them to where the next picture has them. */
    var film: Film? = null

    /** The movement this picture is a moment of. */
    var tween: Tween? = null

    /**
     * Every stroke goes through here. What comes back is where it is at this moment of the
     * [tween]; one without a counterpart fades in where it belongs.
     */
    private fun stroke(kind: Int, key: Any?, color: Int, path: Path?, vararg at: Float, style: Type? = null): Stroke? {
        film?.let { it.strokes += Stroke(kind, key, style, color, path?.let(::Path), at) }
        val tween = tween ?: return null
        val old = tween.old()
        if (old == null) return Stroke(kind, key, style, if (kind == Stroke.CUT) color else color.fade(tween.tint), path, at)
        return Stroke(kind, key, style, tween.color(old.color, color), path?.let { tween.path(old.path, it) }, tween.mix(old.at, at))
    }

    /** How far apart things are on a tile of another shape than the design. See Flow.kt. */
    var ease = Ease.NONE

    val cx get() = width / 2
    val cy get() = height / 2
    val shadows = set.bool("shadow")

    /** Parts that were made tappable while drawing. */
    val zones = mutableListOf<Zone>()

    /** Makes a part of the picture answer taps with [action]; [label] is what a screen reader says. */
    fun zone(x: Float, y: Float, w: Float, h: Float, action: Action, label: String) {
        zones += Zone(ease.x(x), ease.y(y), w * ease.kx, h * ease.ky, action, label)
    }

    /** Whether everything is made of glass; then areas get [light]. */
    var glass = false

    /** Bends what lies behind the glass; null without a copy of the wallpaper. */
    var lens: Lens? = null

    @Suppress("DEPRECATION") // A canvas over a bitmap does know its matrix.
    private fun pixels(outline: Path) = Path().also { outline.transform(canvas.matrix, it) }

    /** Before an area is filled with [color]: a smaller pane bends what is below it. True if that is the wallpaper itself, which comes after. */
    private fun lay(outline: Path, color: Int): Boolean {
        val lens = lens ?: return false
        if (masks > 0 || color == colors.text || color == colors.subtext || color == colors.card || Color.alpha(color) !in 16..214) return false
        val shape = pixels(outline)
        if (lens.free(shape)) return true
        lens.drop(canvas, shape)
        return false
    }

    private fun rounded(r: Float) = Path().apply { addRoundRect(box, r, r, Path.Direction.CW) }

    /** Fills [outline] by [draw], with what glass needs before and after. */
    private inline fun glazed(outline: () -> Path, size: Float, color: Int, draw: () -> Unit) {
        val path = if (glass && size >= Glass.LEAST) outline() else null
        val free = path != null && lay(path, color)
        draw()
        if (free) lens?.pane(canvas, pixels(path))
        if (path != null) light(path, color)
    }

    /** The one that a mask is about to cut gets its light afterwards, along the cut. */
    private var masks = 0
    private var pane = false

    /** Light on an area that was just filled with [color], if it is made of glass. */
    private fun light(outline: Path, color: Int) {
        if (!glass || color == colors.text || color == colors.subtext || Color.alpha(color) < 16) return
        val body = color == colors.card
        if (masks > 0) { if (body) pane = true } else {
            if (body) lens?.pane(canvas, pixels(outline))
            Glass.light(canvas, outline, body, colors.dark, lens != null)
        }
    }

    /** A background colour with the widget's own opacity applied. */
    fun tint(color: Int): Int = if (glass) color else if (set.bool("tint")) color.fade(set.int("tintOpacity") / 100f) else color

    // Text

    /** How much of the design a line of text takes up. Texts do not stretch, so on a tall tile it is less. */
    val Type.height get() = line / ease.ky
    val Type.ascent get() = rise / ease.ky

    private fun prepare(style: Type) {
        type.typeface = fonts.typeface(style)
        type.textSize = style.size
        type.fontFeatureSettings = if (style.tnum) "tnum" else null
        type.style = if (style.bold) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
        type.strokeWidth = if (style.bold) style.size / 24 else 0f
    }

    fun measure(text: String, style: Type): Float {
        prepare(style)
        return (type.measureText(text) + style.spacing * text.length) / ease.kx
    }

    /**
     * Draws one line. ([x], [y]) is the point of its box that [ax] and [ay] name:
     * 0 is the left or top edge, 0.5 the middle, 1 the right or bottom. Returns the width.
     */
    fun text(
        text: String, style: Type, color: Int, x: Float, y: Float,
        ax: Float = 0f, ay: Float = 0f, alpha: Float = 1f,
    ): Float = baseline(text, style, color, x, y + (style.rise - style.line * ay) / ease.ky, ax, alpha)

    fun center(text: String, style: Type, color: Int, x: Float, y: Float, alpha: Float = 1f): Float =
        text(text, style, color, x, y, 0.5f, 0.5f, alpha)

    fun baseline(
        text: String, style: Type, color: Int, x: Float, y: Float, ax: Float = 0f, alpha: Float = 1f,
    ): Float {
        if (text.isEmpty()) return 0f
        val width = measure(text, style)
        val ink = if (alpha == 1f) color else color.fade(alpha)
        film?.let { it.strokes += Stroke(Stroke.TEXT, text, style, ink, null, floatArrayOf(x - width * ax, y)) }
        val now = tween
        val old = now?.old()
        if (now == null) {
            letter(text, style, ink, x - width * ax, y)
        } else if (old == null) {
            letter(text, style, ink.fade(now.tint), x - width * ax, y)
        } else {
            val left = now.mix(old.at[0], x - width * ax)
            val base = now.mix(old.at[1], y)
            val was = old.style ?: style
            if (old.key == text && was.family == style.family) {
                val size = now.mix(was.size, style.size).coerceAtLeast(1f)
                letter(text, if (size == style.size) style else style.copy(size = size), now.color(old.color, ink), left, base)
            } else {
                // One leaves before the other arrives, so they are never read on top of each other.
                val out = 1 - now.tint * 2.4f
                val into = (now.tint - 0.4f) / 0.6f
                val way = minOf(style.size * 0.4f, 12f) / ease.ky
                if (out > 0) letter(old.key as String, was, old.color.fade(out), old.at[0], old.at[1] - way * (1 - out))
                if (into > 0) letter(text, style, ink.fade(into), x - width * ax, y + way * (1 - now.share.coerceAtMost(1.04f)) * 1.4f)
            }
        }
        return width
    }

    private fun letter(text: String, style: Type, color: Int, left: Float, y: Float) {
        prepare(style)
        type.color = color
        even(left, y) { x, base -> letters(text, style, x, base, if (style.bold) style.size / 48 else 0f) }
    }

    private fun letters(text: String, style: Type, left: Float, y: Float, grow: Float) {
        if (style.spacing == 0f) {
            canvas.drawText(text, left + grow, y - grow, type)
        } else {
            // Qt adds the spacing after every letter. Paint.letterSpacing splits it around the
            // letter on some Android versions and not on others, so the letters are placed here.
            for (i in text.indices) {
                val offset = type.getRunAdvance(text, 0, text.length, 0, text.length, false, i)
                canvas.drawText(text, i, i + 1, left + offset + i * style.spacing + grow, y - grow, type)
            }
        }
    }

    /** Cuts a centred text, widened by [grow] on all sides, out of what is already on the layer. */
    fun punch(text: String, style: Type, x: Float, y: Float, grow: Float) {
        val width = measure(text, style)
        type.color = Color.BLACK
        type.style = Paint.Style.FILL_AND_STROKE
        type.strokeWidth += grow * 2
        type.strokeJoin = Paint.Join.ROUND
        type.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        val shift = if (style.bold) style.size / 48 else 0f
        even(x - width / 2, y) { left, y -> canvas.drawText(text, left + shift, y - style.line / 2 + style.rise - shift, type) }
        type.xfermode = null
    }

    /**
     * Letters along a circle, centred on [middle] degrees (0 is right, clockwise). They stand on the
     * outside of the circle, or with [inward] on its inside, reading left to right at the bottom.
     */
    fun curved(text: String, style: Type, color: Int, x: Float, y: Float, radius: Float, middle: Float, inward: Boolean = false) = still(x, y) {
        val turn = if (inward) -1f else 1f
        val perUnit = Math.toDegrees(1.0 / radius).toFloat()
        val widths = text.map { measure(it.toString(), style) }
        var angle = middle - turn * widths.sum() / 2 * perUnit
        text.forEachIndexed { i, letter ->
            angle += turn * widths[i] / 2 * perUnit
            turned(if (inward) angle - 90 else angle + 90, x, y) {
                center(letter.toString(), style, color, x, if (inward) y + radius else y - radius)
            }
            angle += turn * widths[i] / 2 * perUnit
        }
    }

    /** The largest size up to the style's own, but at least [min], that fits (Qt's Text.Fit). */
    fun fit(text: String, style: Type, maxWidth: Float, maxHeight: Float, min: Float): Type {
        val wide = measure(text, style)
        // Without a real limit to its height a text must not grow into what is below it.
        val most = if (maxHeight >= 400f) minOf(1f, ease.ky) else ease.boost
        val by = minOf(most, maxWidth / wide, maxHeight * ease.ky / style.line)
        return style.copy(size = floor(style.size * by).coerceAtLeast(min))
    }

    /** Whether this is for the home screen, where the launcher moves [parts] and [ticking] texts. */
    var placed = false

    /** Whether they may be animated; otherwise they only move in steps. */
    var lively = false
    val parts = Parts()

    var live: Live? = null
        private set

    /**
     * A text such as 4:59 that counts by the second towards [end], or up from it, in milliseconds
     * since 1970. The launcher does the counting, in a font of its own; elsewhere [text] is drawn.
     */
    fun ticking(text: String, style: Type, color: Int, x: Float, baseline: Float, end: Long, down: Boolean, centred: Boolean = false) {
        if (placed) live = Live(x, baseline, style.size * 0.84f, color, end, down, centred)
        else baseline(text, style, color, x, baseline, if (centred) 0.5f else 0f)
    }

    /** Shortens a text that is too wide. */
    fun elide(text: String, style: Type, maxWidth: Float): String {
        if (measure(text, style) <= maxWidth) return text
        var end = text.length
        while (end > 0 && measure(text.take(end) + "…", style) > maxWidth) end--
        return text.take(end).trimEnd() + "…"
    }

    /** Breaks a text at its spaces into at most [lines] lines; the last one is cut short if need be. */
    fun wrap(text: String, style: Type, maxWidth: Float, lines: Int): List<String> {
        val out = mutableListOf<String>()
        var rest = text.trim()
        while (rest.isNotEmpty() && out.size < lines - 1 && measure(rest, style) > maxWidth) {
            var end = rest.length
            while (end > 0 && measure(rest.take(end), style) > maxWidth) end = rest.lastIndexOf(' ', end - 1)
            // A single word that is too long is left for the last line to shorten.
            if (end <= 0) break
            out += rest.take(end)
            rest = rest.drop(end).trim()
        }
        if (rest.isNotEmpty()) out += elide(rest, style, maxWidth)
        return out
    }

    /** Draws wrapped lines from [y] down, [leading] line heights apart. Returns the height used. */
    fun paragraph(
        text: String, style: Type, color: Int, x: Float, y: Float, maxWidth: Float, lines: Int,
        leading: Float = 1f, ax: Float = 0f, alpha: Float = 1f,
    ): Float {
        val step = style.line * leading / ease.ky
        val all = wrap(text, style, maxWidth, lines)
        // Qt takes the room it saves off the top of each line.
        all.forEachIndexed { i, line -> text(line, style, color, x, y + step * i - (style.line / ease.ky - step), ax, 0f, alpha) }
        return step * all.size
    }

    fun icon(symbol: Char, size: Float, color: Int, x: Float, y: Float, fill: Int = 0, alpha: Float = 1f) =
        center(symbol.toString(), Type(size, family = Family.ICON, fill = fill), color, x, y, alpha)

    // Areas

    private fun fill(color: Int): Paint = paint.apply {
        reset()
        isAntiAlias = true
        this.color = color
    }

    private fun line(color: Int, thickness: Float, round: Boolean): Paint = fill(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = thickness
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        strokeJoin = if (round) Paint.Join.ROUND else Paint.Join.MITER
    }

    fun rect(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Int) {
        val s = stroke(Stroke.BOX, null, color, null, x, y, w, h, radius) ?: return boxed(x, y, w, h, radius) { r -> glazed({ rounded(r) }, minOf(box.width(), box.height()), color) { canvas.drawRoundRect(box, r, r, fill(color)) } }
        boxed(s.at[0], s.at[1], s.at[2].coerceAtLeast(0f), s.at[3].coerceAtLeast(0f), s.at[4].coerceAtLeast(0f)) { r -> glazed({ rounded(r) }, minOf(box.width(), box.height()), s.color) { canvas.drawRoundRect(box, r, r, fill(s.color)) } }
    }

    /**
     * Sets [box] to where a box is on the tile, for [draw] to draw it without distortion. It grows
     * with the space around it, but what is round stays round and what is thin stays thin.
     */
    private inline fun boxed(x: Float, y: Float, w: Float, h: Float, radius: Float, draw: (Float) -> Unit) {
        val round = w == h && radius >= w / 2
        val wide = if (round || w <= THIN) w else w * ease.kx
        val tall = if (round || h <= THIN) h else h * ease.ky
        even(x + w / 2, y + h / 2) { mx, my ->
            box.set(mx - wide / 2, my - tall / 2, mx + wide / 2, my + tall / 2)
            draw(minOf(radius, wide / 2, tall / 2))
        }
    }

    /** Runs [draw] with the point ([x], [y]) on a canvas whose units are as wide as they are high. */
    inline fun even(x: Float, y: Float, draw: (Float, Float) -> Unit) {
        if (ease.flat) return draw(x, y)
        canvas.withSave {
            canvas.scale(1 / ease.kx, 1 / ease.ky)
            draw(x * ease.kx, y * ease.ky)
        }
    }

    /** Draws [block] in its own proportions, held at ([x], [y]): for things that belong together. */
    inline fun still(x: Float, y: Float, block: () -> Unit) {
        val before = ease
        if (before.flat) return block()
        val whole = placement
        canvas.withSave {
            canvas.translate(x, y)
            canvas.scale(1 / before.kx, 1 / before.ky)
            canvas.translate(-x, -y)
            placement = Matrix(whole).apply { preTranslate(x, y); preScale(1 / before.kx, 1 / before.ky); preTranslate(-x, -y) }
            ease = before.at(x, y)
            block()
            ease = before
            placement = whole
        }
    }

    /** A bottom edge where long lists end: from see-through to [color]. */
    fun fadeOut(x: Float, y: Float, w: Float, h: Float, color: Int) {
        val shader = LinearGradient(0f, y, 0f, y + h, color.alpha(0f), color, Shader.TileMode.CLAMP)
        canvas.drawRect(x, y, x + w, y + h, fill(Color.BLACK).apply { this.shader = shader })
    }

    fun border(x: Float, y: Float, w: Float, h: Float, radius: Float, thickness: Float, color: Int) {
        val s = stroke(Stroke.BORDER, null, color, null, x, y, w, h, radius, thickness)
        val at = s?.at ?: floatArrayOf(x, y, w, h, radius, thickness)
        val inset = at[5] / 2
        boxed(at[0], at[1], at[2], at[3], at[4]) { r ->
            box.inset(inset, inset)
            canvas.drawRoundRect(box, r - inset, r - inset, line(s?.color ?: color, at[5], false))
        }
    }

    /**
     * The share of its size that a round thing keeps, [half] wide around a point. Where the tile leaves
     * less room than the design it would hang over the edge and be cut.
     */
    fun within(x: Float, y: Float, half: Float): Float {
        if (ease.kx >= 1 && ease.ky >= 1) return 1f
        val beside = minOf(x, width - x)
        val above = minOf(y, height - y)
        // What the design itself lets run over the edge is meant to.
        if (half <= 0 || beside < half - 0.5f || above < half - 0.5f) return 1f
        // Some of the air the design has around it stays.
        val air = minOf(beside - half, above - half, 10f).coerceAtLeast(0f)
        return minOf(1f, (beside - air) * ease.kx / half, (above - air) * ease.ky / half)
    }

    fun circle(x: Float, y: Float, radius: Float, color: Int) {
        val radius = radius * within(x, y, radius)
        val s = stroke(Stroke.CIRCLE, null, color, null, x, y, radius)
        even(s?.at?.get(0) ?: x, s?.at?.get(1) ?: y) { x, y ->
            val r = (s?.at?.get(2) ?: radius).coerceAtLeast(0f)
            glazed({ Path().apply { addCircle(x, y, r, Path.Direction.CW) } }, r * 2, s?.color ?: color) { canvas.drawCircle(x, y, r, fill(s?.color ?: color)) }
        }
    }

    fun ring(x: Float, y: Float, radius: Float, thickness: Float, color: Int) {
        val s = stroke(Stroke.RING, null, color, null, x, y, radius, thickness)
        val at = s?.at ?: floatArrayOf(x, y, radius, thickness)
        even(at[0], at[1]) { x, y -> canvas.drawCircle(x, y, at[2].coerceAtLeast(0f), line(s?.color ?: color, at[3].coerceAtLeast(0f), false)) }
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float, color: Int, round: Boolean = true) {
        val s = stroke(Stroke.LINE, null, color, null, x1, y1, x2, y2, thickness)
        val at = s?.at ?: floatArrayOf(x1, y1, x2, y2, thickness)
        even(at[0], at[1]) { x, y -> canvas.drawLine(x, y, at[2] * ease.kx, at[3] * ease.ky, line(s?.color ?: color, at[4].coerceAtLeast(0f), round)) }
    }

    /** Angles in degrees; 0 points right and they grow clockwise. */
    fun arc(
        x: Float, y: Float, radius: Float, start: Float, sweep: Float, thickness: Float, color: Int,
        round: Boolean = true,
    ) {
        val s = stroke(Stroke.ARC, null, color, null, x, y, radius, start, sweep, thickness)
        val at = s?.at ?: floatArrayOf(x, y, radius, start, sweep, thickness)
        even(at[0], at[1]) { x, y ->
            box.set(x - at[2], y - at[2], x + at[2], y + at[2])
            canvas.drawArc(box, at[3], at[4], false, line(s?.color ?: color, at[5].coerceAtLeast(0f), round))
        }
    }

    fun path(path: Path, color: Int) {
        val s = stroke(Stroke.PATH, null, color, path)
        val outline = s?.path ?: path
        glazed({ outline }, Glass.LEAST, s?.color ?: color) { canvas.drawPath(outline, fill(s?.color ?: color)) }
    }

    fun stroke(path: Path, thickness: Float, color: Int, round: Boolean = true) {
        val s = stroke(Stroke.OUTLINE, null, color, path, thickness)
        trace(s?.path ?: path, s?.at?.get(0)?.coerceAtLeast(0f) ?: thickness, s?.color ?: color, round)
    }

    private fun trace(path: Path, thickness: Float, color: Int, round: Boolean) = even(0f, 0f) { _, _ ->
        val eased = if (ease.flat) path else Path().also { path.transform(Matrix().apply { setScale(ease.kx, ease.ky) }, it) }
        canvas.drawPath(eased, line(color, thickness, round))
    }

    /** A 1×1 path from [Shapes], in the box at ([x], [y]). */
    fun shape(unit: Path, x: Float, y: Float, size: Float, color: Int, rotation: Float = 0f) =
        path(placed(unit, x, y, size, rotation), color)

    fun shape(name: String, x: Float, y: Float, size: Float, color: Int, rotation: Float = 0f) =
        shape(Shapes.unit(name), x, y, size, color, rotation)

    fun placed(unit: Path, x: Float, y: Float, size: Float, rotation: Float = 0f) = Path().apply {
        val matrix = Matrix()
        val shown = size * within(x + size / 2, y + size / 2, size / 2)
        matrix.setScale(shown, shown)
        matrix.postTranslate(-shown / 2, -shown / 2)
        if (rotation != 0f) matrix.postRotate(rotation)
        matrix.postScale(1 / ease.kx, 1 / ease.ky)
        matrix.postTranslate(x + size / 2, y + size / 2)
        unit.transform(matrix, this)
    }

    /** A circle, as an outline to fill or to cut with. */
    fun disk(x: Float, y: Float, radius: Float) = Path().apply {
        addOval(x - radius / ease.kx, y - radius / ease.ky, x + radius / ease.kx, y + radius / ease.ky, Path.Direction.CW)
    }

    /** A box with round corners, as an outline. */
    fun rounded(x: Float, y: Float, w: Float, h: Float, radius: Float) = Path().apply {
        val r = minOf(radius, w * ease.kx / 2, h * ease.ky / 2)
        addRoundRect(x, y, x + w, y + h, r / ease.kx, r / ease.ky, Path.Direction.CW)
    }

    /** A rounded bar from ([x], [y]) outwards. [tail] is how far it reaches past the pivot. */
    fun hand(x: Float, y: Float, angle: Float, length: Float, thickness: Float, color: Int, tail: Float = 0f) =
        turned(angle, x, y) { rect(x - thickness / 2, y - length, thickness, length + tail, thickness / 2, color) }

    inline fun turned(angle: Float, x: Float = cx, y: Float = cy, block: () -> Unit) =
        still(x, y) {
            canvas.withSave {
                canvas.rotate(turn(angle), x, y)
                block()
            }
        }

    /** The angle at this moment, the short way round. */
    fun turn(angle: Float): Float {
        film?.let { it.strokes += Stroke(Stroke.TURN, null, null, 0, null, floatArrayOf(angle)) }
        val tween = tween ?: return angle
        val from = tween.old()?.at?.get(0) ?: return angle
        val way = ((angle - from) % 360 + 540) % 360 - 180
        return tween.mix(angle - way, angle)
    }

    /** The outline to cut with at this moment. */
    fun cut(path: Path): Path = stroke(Stroke.CUT, null, 0, path)?.path ?: path

    inline fun clipped(path: Path, block: () -> Unit) =
        canvas.withSave {
            canvas.clipPath(cut(path))
            block()
        }

    /** Draws [block] as one picture at [alpha], so that parts that overlap do not add up. */
    inline fun faded(alpha: Float, block: () -> Unit) {
        if (alpha == 1f) return block()
        val saved = canvas.saveLayerAlpha(null, (alpha * 255).toInt())
        block()
        canvas.restoreToCount(saved)
    }

    /** What [block] draws in a box, as a picture of its own. */
    fun layer(x: Float, y: Float, w: Float, h: Float, block: () -> Unit): Bitmap {
        val target = canvas
        val whole = placement
        val out = createBitmap(ceil(w * scale * ease.kx).toInt().coerceAtLeast(1), ceil(h * scale * ease.ky).toInt().coerceAtLeast(1))
        out.density = context.resources.displayMetrics.densityDpi
        placement = Matrix().apply {
            setScale(scale * ease.kx, scale * ease.ky)
            preTranslate(-x, -y)
        }
        canvas = Canvas(out).apply { setMatrix(placement) }
        block()
        canvas = target
        placement = whole
        return out
    }

    /** Runs [block] outside of the film: its picture does not take part in the movement between two states. */
    fun <T> calmly(block: () -> T): T {
        val (reel, now) = film to tween
        film = null
        tween = null
        return block().also { film = reel; tween = now }
    }

    /** Lets go of the picture: [parts] keep the pen to draw with it later. */
    fun lift() {
        canvas = Canvas()
        film = null
        tween = null
    }

    // Shadows and light

    private fun blur(radius: Float) = BlurMaskFilter((radius * scale).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)

    /** Draws [block] with its blurred outline underneath. */
    fun shadowed(on: Boolean, radius: Float = 4.7f, dy: Float = 0f, alpha: Float = 0.3f, block: () -> Unit) {
        if (!on) return block()
        val target = canvas
        val layer = createBitmap(target.width, target.height)
        canvas = Canvas(layer).apply { setMatrix(placement) }
        block()
        canvas = target
        val offset = IntArray(2)
        val soft = layer.extractAlpha(Paint().apply { maskFilter = blur(radius) }, offset)
        target.withSave {
            // Both bitmaps are in pixels already.
            val inverse = Matrix()
            placement.invert(inverse)
            target.concat(inverse)
            target.drawBitmap(soft, offset[0].toFloat(), offset[1] + dy * scale, fill(Color.BLACK.alpha(alpha)))
            target.drawBitmap(layer, 0f, 0f, null)
        }
        soft.recycle()
        layer.recycle()
    }

    /** Design units to pixels, before any rotation. Set by the renderer. */
    var placement = Matrix()

    /** The size of the tile, in units as wide as they are high. Set by the renderer. */
    var tile = Extent(width, height)

    /** Draws [block] on the whole tile, whatever its shape, even where the contents only take the middle. */
    inline fun whole(block: (Float, Float) -> Unit) {
        val before = ease
        canvas.withSave {
            canvas.translate(-before.ox / before.kx, -before.oy / before.ky)
            canvas.scale(1 / before.kx, 1 / before.ky)
            ease = Ease.NONE
            block(tile.width, tile.height)
            ease = before
        }
    }

    /** The background most widgets sit on. */
    fun card(radius: Float = Rounding.LARGE, color: Int = tint(colors.card)) {
        whole { w, h ->
            if (shadows) {
                box.set(-1f, 0f, w + 1, h + 2)
                // Through glass its own shadow would show.
                canvas.drawRoundRect(box, radius, radius, fill(Color.BLACK.alpha(0.3f)).apply { maskFilter = BlurMaskFilter(7f, if (lens != null) BlurMaskFilter.Blur.OUTER else BlurMaskFilter.Blur.NORMAL) })
            }
            rect(0f, 0f, w, h, radius, color)
        }
    }

    /** The two soft crescents of light on a glass face, inside [outline]. */
    fun glass(outline: Path, size: Float, x: Float = cx - size / 2, y: Float = cy - size / 2) = clipped(outline) {
        crescent(x, y, size, 0.42f, false)
        crescent(x, y, size, 0.28f, true)
    }

    private fun crescent(x: Float, y: Float, size: Float, strength: Float, mirrored: Boolean) = canvas.withSave {
        if (mirrored) canvas.rotate(180f, x + size / 2, y + size / 2)
        val x1 = x + 0.40f * size
        val y1 = y + 0.04f * size
        val x2 = x + 0.96f * size
        val y2 = y + 0.60f * size
        val path = Path()
        path.moveTo(x1, y1)
        bend(path, x1, y1, x2, y2, 0.48f * size, true)
        bend(path, x2, y2, x1, y1, 0.35f * size, false)
        path.close()
        val light = Color.WHITE.alpha(strength)
        val paint = fill(Color.WHITE)
        paint.shader = LinearGradient(
            x1, y1, x2, y2, intArrayOf(0x00FFFFFF, light, light, 0x00FFFFFF), floatArrayOf(0f, 0.3f, 0.7f, 1f),
            Shader.TileMode.CLAMP,
        )
        paint.maskFilter = BlurMaskFilter(16f * size / 240, BlurMaskFilter.Blur.NORMAL)
        canvas.drawPath(path, paint)
    }

    /** The shorter arc of [radius] between two points. */
    private fun bend(path: Path, x1: Float, y1: Float, x2: Float, y2: Float, radius: Float, clockwise: Boolean) {
        val dx = x2 - x1
        val dy = y2 - y1
        val chord = sqrt(dx * dx + dy * dy)
        val r = maxOf(radius, chord / 2)
        val rise = sqrt(maxOf(0f, r * r - chord * chord / 4))
        val side = if (clockwise) 1 else -1
        val ox = (x1 + x2) / 2 - dy / chord * rise * side
        val oy = (y1 + y2) / 2 + dx / chord * rise * side
        val start = Math.toDegrees(kotlin.math.atan2((y1 - oy).toDouble(), (x1 - ox).toDouble())).toFloat()
        val end = Math.toDegrees(kotlin.math.atan2((y2 - oy).toDouble(), (x2 - ox).toDouble())).toFloat()
        var sweep = end - start
        if (clockwise && sweep < 0) sweep += 360
        if (!clockwise && sweep > 0) sweep -= 360
        path.arcTo(RectF(ox - r, oy - r, ox + r, oy + r), start, sweep)
    }

    /** Leaves only what lies inside [outline] of everything [block] draws, with a smooth edge. */
    fun masked(outline: Path, block: () -> Unit) {
        val saved = canvas.saveLayer(null, null)
        val shape = cut(outline)
        val outer = pane
        pane = false
        masks++
        block()
        masks--
        val shines = pane
        pane = outer
        val mask = Path(shape).apply { fillType = Path.FillType.INVERSE_WINDING }
        canvas.drawPath(mask, fill(Color.BLACK).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
        canvas.restoreToCount(saved)
        if (shines) light(shape, colors.card)
    }

    /** Lets [block] show only as much as [opacity] says along the way from ([x1], [y1]) to ([x2], [y2]). */
    fun veiled(x1: Float, y1: Float, x2: Float, y2: Float, vararg opacity: Pair<Float, Float>, block: () -> Unit) {
        val saved = canvas.saveLayer(null, null)
        block()
        val shader = LinearGradient(
            x1, y1, x2, y2, opacity.map { Color.BLACK.alpha(it.second) }.toIntArray(), opacity.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
        )
        canvas.drawPaint(fill(Color.BLACK).apply { this.shader = shader; xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        canvas.restoreToCount(saved)
    }

    /** Keeps of the current layer as much as [opacity] says at each share of the way out from ([x], [y]). */
    fun keep(x: Float, y: Float, rx: Float, ry: Float, vararg opacity: Pair<Float, Float>) {
        val shader = RadialGradient(
            x, y, rx, opacity.map { Color.BLACK.alpha(it.second) }.toIntArray(), opacity.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
        )
        shader.setLocalMatrix(Matrix().apply { setScale(1f, ry / rx, x, y) })
        canvas.drawPaint(fill(Color.BLACK).apply { this.shader = shader; xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
    }

    /** Changes the colours of what [block] draws. */
    fun filtered(filter: ColorFilter, block: () -> Unit) {
        val saved = canvas.saveLayer(null, Paint().apply { colorFilter = filter })
        block()
        canvas.restoreToCount(saved)
    }

    /** A round gradient over the whole of what is clipped, [rx] by [ry] wide. */
    fun glow(x: Float, y: Float, rx: Float, ry: Float, vararg stops: Pair<Float, Int>) {
        val shader = RadialGradient(x, y, rx, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)
        shader.setLocalMatrix(Matrix().apply { setScale(1f, ry / rx, x, y) })
        canvas.drawPaint(fill(Color.BLACK).apply { this.shader = shader })
    }

    /** A soft dark rim along the inside of a circle. */
    fun innerShadow(x: Float, y: Float, radius: Float, softness: Float, alpha: Float) {
        innerShadow(disk(x, y, radius), softness, alpha)
    }

    fun innerShadow(inside: Path, softness: Float, alpha: Float) {
        val outside = Path(inside).apply {
            addRect(-width, -height, width * 2, height * 2, Path.Direction.CW)
            fillType = Path.FillType.EVEN_ODD
        }
        clipped(inside) {
            canvas.drawPath(outside, fill(Color.BLACK.alpha(alpha)).apply { maskFilter = BlurMaskFilter(softness, BlurMaskFilter.Blur.NORMAL) })
        }
    }

    // Shared pieces

    /** Stands in for a widget that still needs something from the user. */
    fun notice(missing: Missing) {
        card()
        val low = height < 160
        val style = Type(if (low) 15f else 17f, 550, 100, 100)
        val lines = wrap(missing.text, style, width - if (low) 96 else 40, 3)
        if (low) {
            shape("Cookie9Sided", 14f, cy - 26, 52f, colors.accent)
            icon(missing.symbol, 26f, colors.onAccent, 40f, cy, 1)
            lines.forEachIndexed { i, line -> text(line, style, colors.text, 78f, cy + (i - lines.size / 2f) * style.line) }
        } else {
            val top = cy - (72 + 12 + lines.size * style.line) / 2
            shape("Cookie9Sided", cx - 36, top, 72f, colors.accent)
            icon(missing.symbol, 34f, colors.onAccent, cx, top + 36, 1)
            lines.forEachIndexed { i, line -> text(line, style, colors.text, cx, top + 84 + i * style.line, 0.5f) }
        }
    }

    /** Material's progress ring: a wavy indicator, a flat track and a gap between them. */
    fun progressRing(
        x: Float, y: Float, size: Float, value: Float, thickness: Float, waves: Int, wavy: Boolean,
        indicator: Int, track: Int,
    ) = still(x, y) {
        val amplitude = thickness * 0.32f
        val radius = size / 2 - thickness / 2 - amplitude
        val sweep = value.coerceIn(0f, 1f) * 360
        val gap = if (sweep > 0 && sweep < 360) 8f else 0f
        if (sweep < 360) arc(x, y, radius, -90 + sweep + gap, maxOf(0f, 360 - sweep - gap * 2), thickness, track)
        if (sweep <= 0) return@still
        val count = maxOf(2, ceil(sweep).toInt())
        val wave = if (wavy) amplitude else 0f
        val points = Shapes.polyline(count) { i ->
            val degrees = sweep * i / count
            val theta = (degrees - 90) * PI / 180
            val r = radius + wave * sin(degrees * PI / 180 * waves)
            (x + r * cos(theta)).toFloat() to (y + r * sin(theta)).toFloat()
        }
        stroke(points, thickness, indicator)
    }

    /** A picture from the assets, or null if it is missing. */
    fun asset(name: String): Bitmap? = pictures.getOrPut(name) {
        try {
            context.assets.open(name).use(BitmapFactory::decodeStream)
        } catch (_: IOException) {
            null
        }
    }

    fun picture(asset: String, x: Float, y: Float, size: Float) {
        bitmap(asset(asset) ?: return, x, y, size, size)
    }

    /** A picture in its own proportions, in the middle of where the box is. */
    fun bitmap(bitmap: Bitmap, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f) =
        still(x + w / 2, y + h / 2) { stretched(bitmap, x, y, w, h, alpha) }

    fun stretched(bitmap: Bitmap, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f) {
        film?.let { it.strokes += Stroke(Stroke.IMAGE, bitmap, null, Color.BLACK.alpha(alpha), null, floatArrayOf(x, y, w, h)) }
        val now = tween ?: return image(bitmap, x, y, w, h, alpha)
        val old = now.old() ?: return image(bitmap, x, y, w, h, alpha * now.tint)
        val at = now.mix(old.at, floatArrayOf(x, y, w, h))
        val was = old.key as Bitmap
        if (was !== bitmap && !was.isRecycled && now.tint < 1) {
            image(was, at[0], at[1], at[2], at[3], Color.alpha(old.color) / 255f)
            image(bitmap, at[0], at[1], at[2], at[3], alpha * now.tint)
        } else image(bitmap, at[0], at[1], at[2], at[3], now.mix(Color.alpha(old.color) / 255f, alpha).coerceIn(0f, 1f))
    }

    private fun image(bitmap: Bitmap, x: Float, y: Float, w: Float, h: Float, alpha: Float) {
        box.set(x, y, x + w, y + h)
        canvas.drawBitmap(bitmap, null, box, fill(Color.BLACK.alpha(alpha)).apply { isFilterBitmap = true })
    }

    /** A straight gradient over a box, from ([x1], [y1]) to ([x2], [y2]). */
    fun gradient(
        x: Float, y: Float, w: Float, h: Float, x1: Float, y1: Float, x2: Float, y2: Float, vararg stops: Pair<Float, Int>, radius: Float = 0f,
    ) {
        val shader = LinearGradient(x1, y1, x2, y2, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)
        box.set(x, y, x + w, y + h)
        canvas.drawRoundRect(box, radius / ease.kx, radius / ease.ky, fill(Color.BLACK).apply { this.shader = shader })
    }

    fun weatherIcon(name: String, x: Float, y: Float, size: Float) {
        val dark = "weather/dark/$name.webp"
        picture(if (colors.dark && dark in darkIcons) dark else "weather/light/$name.webp", x, y, size)
    }

    private val darkIcons by lazy {
        context.assets.list("weather/dark").orEmpty().map { "weather/dark/$it" }.toSet()
    }

    companion object {
        /** Lines and bars up to this thick do not get thicker on a larger tile. */
        const val THIN = 9f
        private val pictures = java.util.Collections.synchronizedMap(HashMap<String, Bitmap?>())
    }
}
