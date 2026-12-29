package dev.md3.widgets.engine

import kotlin.math.sqrt

/*
 * How a widget fills a tile that has not the shape it was designed for. A design is a drawing of,
 * say, 492 × 240 units; the tile may be nearly square, or a long strip.
 */
enum class Flow {
    /**
     * Everything moves apart until the tile is filled. Boxes, buttons, bars and pictures grow with
     * the space; texts, symbols and round things keep their shape. The Pen does all of it, so a
     * widget is still written for one size.
     */
    SPREAD,

    /** The widget lays itself out for any [Pen.width] and [Pen.height]. */
    OWN,

    /** The card fills the tile, what is on it stays together in the middle: a dial. */
    CENTRE,

    /** A shape of its own without a card: as large as it fits. */
    WHOLE,
}

/**
 * From a design to the tile: a point moves to [kx] · x + [ox], [ky] · y + [oy], in units that are as
 * wide as they are high.
 */
class Ease(val kx: Float, val ky: Float, val ox: Float = 0f, val oy: Float = 0f) {
    val flat = kx == 1f && ky == 1f

    /** How much larger a text may get that is fitted into a box. */
    val boost = sqrt(maxOf(kx, ky, 1f)).coerceAtMost(1.4f)

    fun x(x: Float) = kx * x + ox
    fun y(y: Float) = ky * y + oy

    /** The same place, but without spreading what is around it. */
    fun at(x: Float, y: Float) = Ease(1f, 1f, x(x) - x, y(y) - y)

    companion object {
        val NONE = Ease(1f, 1f)
    }
}
