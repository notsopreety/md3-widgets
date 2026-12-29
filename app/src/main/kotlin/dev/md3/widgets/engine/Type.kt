package dev.md3.widgets.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.util.LruCache
import dev.md3.widgets.R
import java.io.IOException

enum class Family { FLEX, EXPRESSIVE, READING, MONO, NAGASAKI, NDOT, SF, SANS, ICON }

/** A text style in design units. The axes only mean something to [Family.FLEX]. */
data class Type(
    val size: Float,
    val wght: Int = 400,
    val wdth: Int = 100,
    val rond: Int = 0,
    val opsz: Int = 18,
    val slnt: Int = 0,
    val family: Family = Family.FLEX,
    val spacing: Float = 0f,
    val tnum: Boolean = false,
    val fill: Int = 0,
    /** Thickens the outline, as Qt does when a weight is asked for on top of explicit axes. */
    val bold: Boolean = false,
) {
    private val metrics get() = when (family) {
        Family.FLEX -> 0.966f to 0.286f
        Family.EXPRESSIVE -> 0.985f to 0.215f
        Family.READING -> 1f to 0.25f
        Family.MONO -> 1.02f to 0.3f
        Family.NAGASAKI -> 1f to 0.293f
        Family.NDOT -> 1.101f to 0.2f
        Family.SF -> if (wght == 400 || wght == 500 || wght == 700) 0.952f to 0.241f else 0.966f to 0.286f
        Family.SANS -> 0.927f to 0.244f
        Family.ICON -> 1.1f to 0.1f
    }

    /** Distance from the top of the line to the baseline, in the text's own units. See [Pen.ascent]. */
    val rise get() = metrics.first * size
    val line get() = (metrics.first + metrics.second) * size
}

/**
 * Builds typefaces once and shares them. Every variation of a font is made from one [Font],
 * which maps its file straight from the APK, so another weight costs next to no memory.
 */
class Fonts private constructor(private val context: Context) {
    private data class Key(val family: Family, val a: Int, val b: Int = 0, val c: Int = 0, val d: Int = 0, val e: Int = 0)

    private val bases = HashMap<String, Font?>()
    private val typefaces = LruCache<Key, Typeface>(96)

    @Synchronized
    fun typeface(type: Type): Typeface {
        val key = when (type.family) {
            Family.FLEX -> Key(type.family, type.wght, type.wdth, type.rond, type.opsz, type.slnt)
            Family.ICON -> Key(type.family, type.fill)
            else -> Key(type.family, type.wght)
        }
        return typefaces[key] ?: build(type).also { typefaces.put(key, it) }
    }

    private fun build(type: Type): Typeface = when (type.family) {
        Family.FLEX -> flex(type)
        Family.ICON -> asset("material_symbols.ttf")?.let { varied(it, "'FILL' ${type.fill}") }
        Family.EXPRESSIVE -> asset(
            when {
                type.wght >= 600 -> "space_grotesk_bold.otf"
                type.wght >= 450 -> "space_grotesk_medium.otf"
                else -> "space_grotesk_regular.otf"
            },
        )?.let(::typeface)
        Family.READING ->
            asset(if (type.wght >= 600) "readex_pro_bold.ttf" else "readex_pro_regular.ttf")?.let(::typeface)
        Family.MONO -> asset("jetbrains_mono.ttf")?.let(::typeface)
        Family.NAGASAKI -> asset("nagasaki.ttf")?.let(::typeface)
        Family.NDOT -> asset("ndot57.otf")?.let(::typeface)
        // The phone's own font, for clocks that ask for no particular one.
        Family.SANS -> Typeface.create(Typeface.SANS_SERIF, type.wght, false)
        // The three weights the original ships; it draws the others with Google Sans Flex too.
        Family.SF -> when (type.wght) {
            400 -> "regular"
            500 -> "medium"
            700 -> "bold"
            else -> null
        }?.let { asset("sf_pro_display_$it.otf") }?.let(::typeface)
    } ?: flex(type)

    private fun flex(type: Type): Typeface {
        val base = bases.getOrPut("flex") { Font.Builder(context.resources, R.font.google_sans_flex).build() }!!
        return varied(
            base,
            "'wght' ${type.wght}, 'wdth' ${type.wdth}, 'ROND' ${type.rond}, 'opsz' ${type.opsz}, 'slnt' ${type.slnt}",
        )
    }

    /** Null when the file was left out of the build: the text then falls back to Google Sans Flex. */
    private fun asset(name: String): Font? = bases.getOrPut(name) {
        try {
            Font.Builder(context.assets, "fonts/$name").build()
        } catch (_: IOException) {
            null
        }
    }

    private fun varied(base: Font, axes: String) =
        typeface(Font.Builder(base).setFontVariationSettings(axes).build())

    private fun typeface(font: Font): Typeface =
        Typeface.CustomFallbackBuilder(FontFamily.Builder(font).build()).setSystemFallback("sans-serif").build()

    companion object {
        @SuppressLint("StaticFieldLeak") // Holds the application context only.
        @Volatile
        private var instance: Fonts? = null

        fun get(context: Context): Fonts = instance ?: synchronized(this) {
            instance ?: Fonts(context.applicationContext).also { instance = it }
        }
    }
}
