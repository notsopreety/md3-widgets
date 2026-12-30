package dev.md3.widgets.engine

import android.content.Context
import android.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.roundToInt

/** [share] of [a] over the rest of [b], alpha included. */
fun mix(a: Int, b: Int, share: Float): Int = ColorUtils.blendARGB(b, a, share)

fun Int.alpha(alpha: Float): Int = ColorUtils.setAlphaComponent(this, (alpha.coerceIn(0f, 1f) * 255).roundToInt())

/** Multiplies the alpha a colour already has. */
fun Int.fade(by: Float): Int = alpha(Color.alpha(this) / 255f * by)

/** The colours a clock paints with, named after what they do in the widget. */
class WidgetColors(
    val scheme: String,
    val dark: Boolean,
    val card: Int,
    val text: Int,
    val subtext: Int,
    val accent: Int,
    val onAccent: Int,
    val pillBg: Int,
    val pillFill: Int,
    val onPillFill: Int,
    val onPillBg: Int,
    val inner: Int,
    val success: Int,
    val warning: Int,
    val surfaceVariant: Int,
    val m3: ColorScheme,
) {
    val primary = m3.primary.toArgb()
    val onPrimary = m3.onPrimary.toArgb()
    val primaryContainer = m3.primaryContainer.toArgb()
    val onPrimaryContainer = m3.onPrimaryContainer.toArgb()
    val secondaryContainer = m3.secondaryContainer.toArgb()
    val onSecondaryContainer = m3.onSecondaryContainer.toArgb()
    val onSurface = m3.onSurface.toArgb()

    /** The one spot that should stand out most, and what is written on it. */
    val highlight = when (scheme) {
        "default" -> m3.onSurfaceVariant.toArgb()
        "hero_primary" -> onPrimary
        "muted_surface", "secondary_fixed" -> accent
        "tertiary_showcase" -> primary
        else -> pillFill
    }
    val onHighlight = when (scheme) {
        "default" -> m3.surfaceContainerHigh.toArgb()
        "hero_primary" -> primary
        "muted_surface" -> onAccent
        "secondary_fixed" -> m3.onSecondaryFixed.toArgb()
        "tertiary_showcase" -> onPrimary
        else -> onPillFill
    }

    /** Whichever of the two text colours reads better on [fill]. */
    fun contentOn(fill: Int): Int {
        fun light(color: Int) = 0.2126f * Color.red(color) + 0.7152f * Color.green(color) + 0.0722f * Color.blue(color)
        return if (abs(light(text) - light(fill)) >= abs(light(card) - light(fill))) text else card
    }
}

object Palettes {
    val schemes = listOf(
        "default" to "Default surface",
        "expressive_primary" to "Expressive primary",
        "expressive_secondary" to "Expressive secondary",
        "expressive_tertiary" to "Expressive tertiary",
        "hero_primary" to "Hero primary",
        "vibrant_mix" to "Vibrant mix",
        "muted_surface" to "Muted surface",
        "secondary_fixed" to "Secondary fixed",
        "tertiary_showcase" to "Tertiary showcase",
        "error_alert" to "Error alert",
        "inverse_surface" to "Inverse surface",
        "tri_blend" to "Tri-colour blend",
    )

    fun of(context: Context, scheme: String, dark: Boolean): WidgetColors =
        of(Wallpaper.scheme(context, dark), scheme, dark)

    fun of(m: ColorScheme, scheme: String, dark: Boolean): WidgetColors {
        val primary = m.primary.toArgb()
        val onPrimary = m.onPrimary.toArgb()
        val primaryC = m.primaryContainer.toArgb()
        val onPrimaryC = m.onPrimaryContainer.toArgb()
        val secondary = m.secondary.toArgb()
        val onSecondary = m.onSecondary.toArgb()
        val secondaryC = m.secondaryContainer.toArgb()
        val onSecondaryC = m.onSecondaryContainer.toArgb()
        val tertiary = m.tertiary.toArgb()
        val onTertiary = m.onTertiary.toArgb()
        val tertiaryC = m.tertiaryContainer.toArgb()
        val onTertiaryC = m.onTertiaryContainer.toArgb()
        val error = m.error.toArgb()
        val onError = m.onError.toArgb()
        val errorC = m.errorContainer.toArgb()
        val onErrorC = m.onErrorContainer.toArgb()
        val surface = m.onSurface.toArgb()
        val surfaceV = m.surfaceVariant.toArgb()
        val high = m.surfaceContainerHigh.toArgb()
        val highest = m.surfaceContainerHighest.toArgb()
        val success = if (dark) 0xFFB5CCBA.toInt() else 0xFF4F6354.toInt()
        val successC = if (dark) 0xFF374B3E.toInt() else 0xFFD1E8D5.toInt()

        fun colors(
            card: Int, text: Int, sub: Float, accent: Int, onAccent: Int, pillBg: Int, pillFill: Int, onPillFill: Int,
            inner: Int, good: Int, warning: Int, variant: Int, onPillBg: Int = text,
        ) = WidgetColors(
            scheme, dark, card, text, text.alpha(sub), accent, onAccent, pillBg, pillFill, onPillFill, onPillBg,
            inner, good, warning, variant, m,
        )

        return when (scheme) {
            "expressive_primary" -> colors(
                primaryC, onPrimaryC, 0.7f, primary, onPrimary, mix(primary, primaryC, 0.25f), primary, onPrimary,
                mix(primary, primaryC, 0.35f), tertiary, mix(error, primary, 0.3f), mix(primaryC, high, 0.5f),
            )
            "expressive_secondary" -> colors(
                secondaryC, onSecondaryC, 0.7f, secondary, onSecondary, mix(secondary, secondaryC, 0.25f), secondary,
                onSecondary, mix(secondary, secondaryC, 0.35f), primary, mix(error, secondary, 0.3f),
                mix(secondaryC, high, 0.5f),
            )
            "expressive_tertiary" -> colors(
                tertiaryC, onTertiaryC, 0.7f, tertiary, onTertiary, mix(tertiary, tertiaryC, 0.25f), tertiary,
                onTertiary, mix(tertiary, tertiaryC, 0.35f), successC, mix(error, tertiary, 0.3f),
                mix(tertiaryC, high, 0.5f),
            )
            "hero_primary" -> colors(
                primary, onPrimary, 0.75f, primaryC, onPrimaryC, mix(onPrimary, primary, 0.2f), primaryC, onPrimaryC,
                mix(onPrimary, primary, 0.25f), secondaryC, errorC, mix(primary, onPrimary, 0.2f),
            )
            "vibrant_mix" -> colors(
                mix(primaryC, tertiaryC, 0.4f), onPrimaryC, 0.7f, tertiary, onTertiary, mix(primary, tertiaryC, 0.3f),
                tertiary, onTertiary, mix(primaryC, tertiaryC, 0.6f), primary, mix(error, tertiary, 0.4f),
                mix(primary, tertiaryC, 0.2f),
            )
            "muted_surface" -> colors(
                m.surfaceContainerLow.toArgb(), surface, 0.6f, secondary, onSecondary, high, secondaryC, onSecondaryC,
                m.surfaceContainer.toArgb(), tertiary, error, surfaceV,
            )
            "secondary_fixed" -> {
                val fixed = m.secondaryFixed.toArgb()
                val onFixed = m.onSecondaryFixed.toArgb()
                colors(
                    fixed, onFixed, 0.65f, secondary, onSecondary, mix(fixed, secondary, 0.25f), secondaryC,
                    onSecondaryC, mix(fixed, secondary, 0.3f), success, mix(error, secondary, 0.2f),
                    mix(fixed, onFixed, 0.15f),
                )
            }
            "tertiary_showcase" -> colors(
                tertiaryC, onTertiaryC, 0.65f, tertiary, onTertiary, mix(tertiary, tertiaryC, 0.2f), primary,
                onPrimary, mix(tertiary, tertiaryC, 0.3f), secondary, mix(error, primary, 0.25f),
                mix(primary, tertiaryC, 0.2f),
            )
            "error_alert" -> colors(
                errorC, onErrorC, 0.65f, error, onError, mix(error, errorC, 0.25f), error, onError,
                mix(error, errorC, 0.35f), success, mix(error, onErrorC, 0.5f), mix(error, errorC, 0.2f),
            )
            "inverse_surface" -> {
                val inverse = m.inverseSurface.toArgb()
                val onInverse = m.inverseOnSurface.toArgb()
                val accent = m.inversePrimary.toArgb()
                colors(
                    inverse, onInverse, 0.6f, accent, onInverse, mix(inverse, accent, 0.3f), accent, onInverse,
                    mix(inverse, onInverse, 0.2f), mix(success, inverse, 0.3f), mix(error, accent, 0.3f),
                    mix(inverse, onInverse, 0.15f),
                )
            }
            "tri_blend" -> colors(
                high, onPrimaryC, 0.6f, secondary, onSecondary, mix(secondary, tertiaryC, 0.35f), tertiary, onTertiary,
                mix(primary, tertiaryC, 0.25f), primary, mix(error, secondary, 0.4f), mix(primaryC, tertiaryC, 0.3f),
            )
            else -> colors(
                high, m.onSurfaceVariant.toArgb(), 0.6f, primary, onPrimary, highest, secondaryC, onSecondaryC,
                highest, success, error, surfaceV, onPillBg = surface,
            )
        }
    }
}

/** How well [ink] stands out from [paper]; what is behind a see-through one is not known, so its own colour counts. */
fun contrast(ink: Int, paper: Int): Double = androidx.core.graphics.ColorUtils.calculateContrast(ink, paper or (0xFF shl 24))
