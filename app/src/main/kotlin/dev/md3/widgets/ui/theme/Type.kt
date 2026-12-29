package dev.md3.widgets.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.md3.widgets.R

/** Google Sans Flex at one point of its weight, width and roundness axes. */
private fun flex(weight: Int, width: Float = 100f) = FontFamily(
    Font(
        R.font.google_sans_flex,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(width),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
)

private val body = flex(450)
private val label = flex(600)
private val title = flex(650)
private val wide = flex(740, width = 125f)
private val extraWide = flex(840, width = 151f)

/** The M3 scale: hierarchy comes from the font's width axis as much as from size. */
val AppTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = extraWide),
        displayMedium = displayMedium.copy(fontFamily = extraWide),
        displaySmall = displaySmall.copy(fontFamily = extraWide),
        headlineLarge = headlineLarge.copy(fontFamily = extraWide),
        headlineMedium = headlineMedium.copy(fontFamily = wide),
        headlineSmall = headlineSmall.copy(fontFamily = wide),
        titleLarge = titleLarge.copy(fontFamily = title),
        titleMedium = titleMedium.copy(fontFamily = title),
        titleSmall = titleSmall.copy(fontFamily = title),
        bodyLarge = bodyLarge.copy(fontFamily = body),
        bodyMedium = bodyMedium.copy(fontFamily = body),
        bodySmall = bodySmall.copy(fontFamily = body),
        labelLarge = labelLarge.copy(fontFamily = label),
        labelMedium = labelMedium.copy(fontFamily = label),
        labelSmall = labelSmall.copy(fontFamily = label),
    )
}

/** A small capitals line above a title. */
val CaptionStyle = TextStyle(
    fontFamily = flex(700, width = 112f),
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.05.em,
)

/** The system font the widgets use (see res/layout/widget_stack_clock.xml), for their previews. */
val WidgetFontFamily = FontFamily(
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("google-sans"), weight = FontWeight.ExtraBold),
)
