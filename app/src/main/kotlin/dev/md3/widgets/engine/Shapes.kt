@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.engine

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Material shapes as paths that fill a 1×1 box. Built once, then shared. */
object Shapes {
    private val paths = ConcurrentHashMap<String, Path>()

    private val reaches = ConcurrentHashMap<String, Float>()

    /** The distance of the shape's farthest point from its middle; half its size for a circle. */
    fun reach(name: String): Float = reaches.getOrPut(name) { along(unit(name), 180).maxOf { (x, y) -> hypot(x - 0.5f, y - 0.5f) } }

    fun unit(name: String): Path = paths.getOrPut(name) { polygon(name).toPath() }

    /** The shell's "cookie": a Material shape where one exists, a rounded star elsewhere. */
    fun cookie(sides: Int): Path = when (sides) {
        0, 1 -> unit("Circle")
        4, 6, 7, 9, 12 -> unit("Cookie${sides}Sided")
        else -> paths.getOrPut("star$sides") {
            val rounding = CornerRounding((if (sides < 17) 1.5f else 1.1f) / sides)
            val star = RoundedPolygon.star(sides, 1f, 0.8f, rounding).toPath()
            star.transform(Matrix().apply { setRotate(30f) })
            val points = star.approximate(0.001f)
            var left = Float.MAX_VALUE
            var top = Float.MAX_VALUE
            var right = -Float.MAX_VALUE
            var bottom = -Float.MAX_VALUE
            for (i in points.indices step 3) {
                left = minOf(left, points[i + 1]); right = maxOf(right, points[i + 1])
                top = minOf(top, points[i + 2]); bottom = maxOf(bottom, points[i + 2])
            }
            val side = maxOf(right - left, bottom - top)
            star.apply {
                transform(
                    Matrix().apply {
                        setTranslate(-(left + right) / 2, -(top + bottom) / 2)
                        postScale(1 / side, 1 / side)
                        postTranslate(0.5f, 0.5f)
                    },
                )
            }
        }
    }

    /** A circle whose edge is a sine wave. */
    fun sine(sides: Int): Path = paths.getOrPut("sine$sides") {
        polyline(360) { i ->
            val angle = 2 * PI * i / 360
            val r = 0.48 + 0.02 * sin(angle * sides + PI / 2)
            (0.5 + cos(angle) * r).toFloat() to (0.5 + sin(angle) * r).toFloat()
        }.apply { close() }
    }

    fun polyline(steps: Int, point: (Int) -> Pair<Float, Float>): Path = Path().apply {
        for (i in 0..steps) {
            val (x, y) = point(i)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }

    /** Points at equal distances along [path]. */
    fun along(path: Path, count: Int): List<Pair<Float, Float>> {
        val measure = PathMeasure(path, false)
        val at = FloatArray(2)
        return List(count) {
            measure.getPosTan(measure.length * it / count, at, null)
            at[0] to at[1]
        }
    }

    private fun polygon(name: String): RoundedPolygon = when (name) {
        "Square" -> MaterialShapes.Square
        "Arch" -> MaterialShapes.Arch
        "Pill" -> MaterialShapes.Pill
        "Pentagon" -> MaterialShapes.Pentagon
        "Gem" -> MaterialShapes.Gem
        "Sunny" -> MaterialShapes.Sunny
        "VerySunny" -> MaterialShapes.VerySunny
        "Cookie4Sided" -> MaterialShapes.Cookie4Sided
        "Cookie6Sided" -> MaterialShapes.Cookie6Sided
        "Cookie7Sided" -> MaterialShapes.Cookie7Sided
        "Cookie9Sided" -> MaterialShapes.Cookie9Sided
        "Cookie12Sided" -> MaterialShapes.Cookie12Sided
        "Clover4Leaf" -> MaterialShapes.Clover4Leaf
        "Clover8Leaf" -> MaterialShapes.Clover8Leaf
        "Burst" -> MaterialShapes.Burst
        "SoftBurst" -> MaterialShapes.SoftBurst
        "Flower" -> MaterialShapes.Flower
        "Puffy" -> MaterialShapes.Puffy
        "Ghostish" -> MaterialShapes.Ghostish
        "Heart" -> MaterialShapes.Heart
        "Slanted" -> MaterialShapes.Slanted
        "Bun" -> MaterialShapes.Bun
        "SoftBoom" -> MaterialShapes.SoftBoom
        "Oval" -> MaterialShapes.Oval
        "Diamond" -> MaterialShapes.Diamond
        "Triangle" -> MaterialShapes.Triangle
        "Fan" -> MaterialShapes.Fan
        "ClamShell" -> MaterialShapes.ClamShell
        else -> MaterialShapes.Circle
    }
}
