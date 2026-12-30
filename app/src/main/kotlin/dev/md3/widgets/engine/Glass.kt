package dev.md3.widgets.engine

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.withSave

/**
 * The colours and the light of clear, thick glass: a bright rim where it catches the sun, the same light
 * coming out again on the far side, a soft glow along the inside of the edge and a sheen across the top.
 * What is seen through it is bent by [Lens], once the app has a copy of the wallpaper.
 */
object Glass {
    /** Smaller things stay flat; light on them would only be noise. In design units. */
    const val LEAST = 30f

    /** The colours of [c] as glass, [clear] percent see-through. */
    fun of(c: WidgetColors, clear: Int, real: Boolean): WidgetColors {
        val dark = c.dark
        val body = if (dark) mix(c.card, 0xFF0A0C10.toInt(), 0.45f) else mix(c.card, Color.WHITE, 0.35f)
        // Over the real wallpaper only a tint is needed.
        val solid = if (real) (1 - clear / 100f) * 0.62f else 0.80f - clear / 100f * 0.68f
        val white = Color.WHITE
        val ink = if (dark) white else 0xFF0E1116.toInt()
        val soft = if (dark) white.alpha(0.14f) else white.alpha(0.42f)
        // Coloured glass lets a little through as well; what is written on it must stay easy to read.
        return WidgetColors(
            c.scheme, dark, body.alpha(solid), ink, ink.alpha(if (dark) 0.76f else 0.70f), c.accent.alpha(if (real) 0.74f else 0.90f), c.onAccent, soft, c.pillFill.alpha(if (real) 0.62f else 0.78f), c.onPillFill,
            ink, soft, c.success, c.warning, if (dark) white.alpha(0.20f) else white.alpha(0.5f), c.m3,
        )
    }

    /** Lays the light on the pane [outline], whose shadow side is at the bottom right. [body] is the large pane of a widget. */
    fun light(canvas: Canvas, outline: Path, body: Boolean, dark: Boolean, real: Boolean) {
        val at = RectF()
        @Suppress("DEPRECATION") outline.computeBounds(at, true)
        val size = minOf(at.width(), at.height())
        if (size < LEAST) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val white = Color.WHITE
        fun across(vararg stops: Pair<Float, Float>) = LinearGradient(
            at.left + at.width() * 0.1f, at.top, at.right - at.width() * 0.1f, at.bottom, stops.map { white.alpha(it.second) }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
        )
        canvas.withSave {
            canvas.clipPath(outline)
            if (body) {
                // The sheen: more light above than below.
                paint.shader = LinearGradient(0f, at.top, 0f, at.bottom, intArrayOf(white.alpha(if (real) 0.10f else if (dark) 0.16f else 0.34f), white.alpha(if (real) 0f else 0.02f), white.alpha(if (real) 0.05f else if (dark) 0.07f else 0.16f)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
                canvas.drawPath(outline, paint)
                // The edge is thick, so it gathers light from inside.
                val thick = if (real) 4f else (size * 0.07f).coerceIn(5f, 16f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = thick
                paint.maskFilter = BlurMaskFilter(thick * 0.55f, BlurMaskFilter.Blur.NORMAL)
                paint.shader = across(0f to 0.50f, 0.4f to 0.08f, 0.62f to 0.05f, 1f to 0.38f)
                canvas.drawPath(outline, paint)
                paint.maskFilter = null
            }
            // Half of this line is cut off by the clip.
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (body) 3f else 2.2f
            paint.shader = if (body) across(0f to 0.95f, 0.3f to 0.28f, 0.65f to 0.18f, 1f to 0.75f) else across(0f to 0.70f, 0.35f to 0.10f, 0.7f to 0.06f, 1f to 0.42f)
            canvas.drawPath(outline, paint)
        }
    }
}
