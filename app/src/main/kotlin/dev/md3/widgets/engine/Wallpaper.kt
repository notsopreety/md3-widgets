package dev.md3.widgets.engine

import android.app.WallpaperManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import dev.md3.widgets.widget.Config

/**
 * Where all colours come from. Android makes a palette from the wallpaper for every app, but some
 * phones hand out a fixed or a grey one instead. Then the app asks for the wallpaper's own colours,
 * which needs no permission, and makes the palette itself.
 */
object Wallpaper {
    private const val PATIENCE = 2_500L

    /** Below this a colour looks grey. */
    private const val GREY = 6f

    /** The colour the wallpaper is known for, or null if there is none to be had. */
    private var seed by mutableStateOf<Int?>(null)
    /** Whether light texts are easier to read on the wallpaper; null when nobody knows. */
    var dim: Boolean? = null
        private set
    private var source by mutableStateOf(Config.Colours.AUTO)
    private val made = HashMap<Triple<Int, Float, Boolean>, ColorScheme>()

    /** The palette the user picked for everything, as "key:hue"; "auto" takes the colours from [source]. */
    private var palette by mutableStateOf(Tint.AUTO)

    /** Reads what was known last; [changed] is called on the main thread whenever the wallpaper has other colours. */
    fun start(context: Context, changed: () -> Unit) {
        val prefs = Config.prefs(context)
        seed = if (prefs.contains(SEED)) prefs.getInt(SEED, 0) else null
        dim = if (prefs.contains(DIM)) prefs.getBoolean(DIM, true) else null
        source = Config.colours(context)
        palette = prefs.getString(PALETTE, Tint.AUTO)!!
        WallpaperManager.getInstance(context).addOnColorsChangedListener(
            { _, which -> if (which and WallpaperManager.FLAG_SYSTEM != 0) Thread { read(context, changed) }.start() }, Handler(Looper.getMainLooper()),
        )
    }

    /** Asks for the colours again; not on the main thread, as Android may have to look at the picture first. */
    fun read(context: Context, changed: () -> Unit) {
        val manager = WallpaperManager.getInstance(context)
        fun ask() = manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        // Right after a change Android may not have them yet. A wallpaper that never gets any leaves it to the phone's palette.
        val colors = ask() ?: run { Thread.sleep(PATIENCE); ask() }
        // The first is the most common one, but a grey says little if there is a colour next to it.
        val all = listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor).map { it.toArgb() }
        val next = all.firstOrNull { chroma(it) >= 2 * GREY } ?: all.maxByOrNull(::chroma)
        val dark = colors?.primaryColor?.let { it.luminance() < 0.3f }
        if (next == seed && dark == dim) return
        Config.prefs(context).edit {
            if (next == null) remove(SEED) else putInt(SEED, next)
            if (dark == null) remove(DIM) else putBoolean(DIM, dark)
        }
        Handler(Looper.getMainLooper()).post {
            seed = next
            dim = dark
            changed()
        }
    }

    /** What the wallpaper is known by; another one nearly always differs in it. */
    val mark get() = "$seed/$dim"

    fun choose(context: Context, from: Config.Colours) {
        Config.put(context, from)
        source = from
    }

    /** The key of the [Tint] for everything, and the hue of a custom one. */
    val tint: Pair<String, Int> get() = palette.substringBefore(':') to (palette.substringAfter(':', "").toIntOrNull() ?: 200)

    fun paint(context: Context, key: String, hue: Int) {
        palette = "$key:$hue"
        Config.prefs(context).edit { putString(PALETTE, palette) }
    }

    fun ofHue(hue: Int): Int = ColorUtils.M3HCTToColor(hue.toFloat(), 60f, 55f)

    /** The seed of the palette in use, or null while it is the phone's. Pictures drawn with another one are out of date. */
    fun own(context: Context): Int? = tint.let { (key, hue) -> if (key == Tint.CUSTOM) ofHue(hue) else Tint.of(key)?.seed } ?: when (source) {
        Config.Colours.PHONE -> null
        Config.Colours.WALLPAPER -> seed
        Config.Colours.AUTO -> seed?.takeIf { chroma(it) >= GREY && chroma(context.getColor(android.R.color.system_accent1_600)) < GREY }
    }

    fun scheme(context: Context, dark: Boolean): ColorScheme {
        tint.let { (key, hue) ->
            Tint.of(key)?.let { return made(it.seed, it.strength, dark) }
            if (key == Tint.CUSTOM) return made(ofHue(hue), 48f, dark)
        }
        val own = own(context) ?: return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return made(own, 36f, dark)
    }

    fun made(seed: Int, strength: Float, dark: Boolean): ColorScheme = synchronized(made) {
        if (made.size > 40) made.clear()
        made.getOrPut(Triple(seed, strength, dark)) { make(seed, strength, dark) }
    }

    private fun hct(color: Int) = FloatArray(3).also { ColorUtils.colorToM3HCT(color, it) }

    private fun chroma(color: Int) = hct(color)[1]

    /** Material's "tonal spot" palette, the one Android uses itself. A grey wallpaper gives greys. */
    private fun make(seed: Int, chroma: Float, dark: Boolean): ColorScheme {
        val (hue, strength) = hct(seed)
        val grey = strength < GREY || chroma == 0f
        fun tones(turn: Float, chroma: Float) = { tone: Int -> Color(ColorUtils.M3HCTToColor((hue + turn) % 360, if (grey) 0f else chroma, tone.toFloat())) }
        val a = tones(0f, chroma)
        val b = tones(0f, minOf(chroma, 16f))
        val c = tones(60f, minOf(chroma, 24f))
        // The library is too rough for tints this faint, above all in the dark: they come out grey or of another
        // hue. So they take their direction from a stronger colour. A tone is the L of LAB.
        val lab = DoubleArray(3).also { ColorUtils.colorToLAB(ColorUtils.M3HCTToColor(hue, 24f, 50f), it) }
        fun tints(chroma: Float) = { tone: Int ->
            val share = if (grey) 0.0 else chroma / 24.0
            Color(ColorUtils.LABToColor(tone.toDouble(), lab[1] * share, lab[2] * share))
        }
        val n = tints(6f)
        val v = tints(8f)
        return if (dark) darkColorScheme(
            primary = a(80), onPrimary = a(20), primaryContainer = a(30), onPrimaryContainer = a(90), inversePrimary = a(40),
            secondary = b(80), onSecondary = b(20), secondaryContainer = b(30), onSecondaryContainer = b(90),
            tertiary = c(80), onTertiary = c(20), tertiaryContainer = c(30), onTertiaryContainer = c(90),
            background = n(6), onBackground = n(90), surface = n(6), onSurface = n(90), surfaceVariant = v(30), onSurfaceVariant = v(80),
            surfaceTint = a(80), inverseSurface = n(90), inverseOnSurface = n(20), outline = v(60), outlineVariant = v(30), scrim = n(0),
            surfaceBright = n(24), surfaceDim = n(6), surfaceContainerLowest = n(4), surfaceContainerLow = n(10), surfaceContainer = n(12),
            surfaceContainerHigh = n(17), surfaceContainerHighest = n(22),
            primaryFixed = a(90), primaryFixedDim = a(80), onPrimaryFixed = a(10), onPrimaryFixedVariant = a(30),
            secondaryFixed = b(90), secondaryFixedDim = b(80), onSecondaryFixed = b(10), onSecondaryFixedVariant = b(30),
            tertiaryFixed = c(90), tertiaryFixedDim = c(80), onTertiaryFixed = c(10), onTertiaryFixedVariant = c(30),
        ) else lightColorScheme(
            primary = a(40), onPrimary = a(100), primaryContainer = a(90), onPrimaryContainer = a(30), inversePrimary = a(80),
            secondary = b(40), onSecondary = b(100), secondaryContainer = b(90), onSecondaryContainer = b(30),
            tertiary = c(40), onTertiary = c(100), tertiaryContainer = c(90), onTertiaryContainer = c(30),
            background = n(98), onBackground = n(10), surface = n(98), onSurface = n(10), surfaceVariant = v(90), onSurfaceVariant = v(30),
            surfaceTint = a(40), inverseSurface = n(20), inverseOnSurface = n(95), outline = v(50), outlineVariant = v(80), scrim = n(0),
            surfaceBright = n(98), surfaceDim = n(87), surfaceContainerLowest = n(100), surfaceContainerLow = n(96), surfaceContainer = n(94),
            surfaceContainerHigh = n(92), surfaceContainerHighest = n(90),
            primaryFixed = a(90), primaryFixedDim = a(80), onPrimaryFixed = a(10), onPrimaryFixedVariant = a(30),
            secondaryFixed = b(90), secondaryFixedDim = b(80), onSecondaryFixed = b(10), onSecondaryFixedVariant = b(30),
            tertiaryFixed = c(90), tertiaryFixedDim = c(80), onTertiaryFixed = c(10), onTertiaryFixedVariant = c(30),
        )
    }

    private const val SEED = "wallpaper_seed"
    private const val DIM = "wallpaper_dim"
    private const val PALETTE = "palette"
}
