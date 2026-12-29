package dev.md3.widgets.utility

import android.graphics.Matrix
import android.graphics.Path
import androidx.core.graphics.PathParser
import dev.md3.widgets.engine.Flow
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Launch
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Opens
import dev.md3.widgets.engine.Pace
import dev.md3.widgets.engine.Pen
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Type
import dev.md3.widgets.engine.WidgetSpec

/* What the ports of the shell's utility and productivity widgets (ii-p3drovfx, GPL-3.0) share. */

/** A widget that needs nothing but its settings. */
internal fun tool(
    id: String, name: String, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(), opens: Opens = Opens.NOTHING, flow: Flow = Flow.SPREAD, draw: Pen.() -> Unit,
) = WidgetSpec(id, name, width = width, height = height, own = own, pace = Pace.DAY, opens = opens, flow = flow, draw = draw)

/** A widget about one thing. */
internal fun <T : Any> about(
    id: String, name: String, need: Need<T>, width: Float = 240f, height: Float = 240f, own: List<Setting> = emptyList(),
    opens: Opens = Opens.NOTHING, pace: Pace = Pace.NEWS, flow: Flow = Flow.SPREAD, draw: Pen.(T) -> Unit,
) = WidgetSpec(id, name, width = width, height = height, own = own, needs = setOf(need), requires = need, pace = pace, opens = opens, flow = flow) {
    draw(at.status[need] ?: need.sample(at.now))
}

/** The shell's small capitals over a widget. */
internal val CAPTION = Type(12f, 450, 100, 100, spacing = 1.5f)
internal val TITLE = Type(22f, 550, 100, 100)

internal fun edit(page: String) = Action(Action.EDIT, page)
internal fun desk(order: String) = Action(Action.DESK, order)
internal fun put(change: String) = Action(Action.SET, change)

/** A setting the widget changes by itself when tapped; the settings page leaves it out. */
internal fun hidden(key: String) = Setting.Input(key, "") { false }

internal fun Pen.launch(launch: Launch, x: Float, y: Float, w: Float, h: Float) = zone(x, y, w, h, launch.action, launch.label)

/** A small pill with a text in it, its right edge at [right]. */
internal fun Pen.chip(text: String, right: Float, y: Float, fill: Int, color: Int, style: Type = Type(12f, 450, 100, 100), room: Float = 18f) {
    val wide = measure(text, style) + room
    rect(right - wide, y, wide, 24f, 12f, fill)
    center(text, style, color, right - wide / 2, y + 12)
}

internal object Logos {
    val google by lazy {
        unit(
            "M15.545 6.558a9.4 9.4 0 0 1 .139 1.626c0 2.434-.87 4.492-2.384 5.885h.002C11.978 15.292 10.158 16 8 16A8 8 0 1 1 8 0a7.7 7.7 0 0 1 " +
                "5.352 2.082l-2.284 2.284A4.35 4.35 0 0 0 8 3.166c-2.087 0-3.86 1.408-4.492 3.304a4.8 4.8 0 0 0 0 3.063h.003c.635 1.893 2.405 3.301 " +
                "4.492 3.301 1.078 0 2.004-.276 2.722-.764h-.003a3.7 3.7 0 0 0 1.599-2.431H8v-3.08z",
            16f,
        )
    }
    val spark by lazy {
        unit(
            "M190.476 352.208C177.82 268.687 112.265 203.133 28.744 190.476C112.265 177.82 177.82 112.265 190.476 28.744" +
                "C203.133 112.265 268.687 177.82 352.208 190.476C268.687 203.133 203.133 268.687 190.476 352.208Z",
            380.952f,
        )
    }

    private fun unit(data: String, size: Float) = PathParser.createPathFromPathData(data).apply { transform(Matrix().apply { setScale(1 / size, 1 / size) }) }
}

internal fun Pen.logo(logo: Path, size: Float, color: Int, x: Float, y: Float) = shape(logo, x - size / 2, y - size / 2, size, color)
