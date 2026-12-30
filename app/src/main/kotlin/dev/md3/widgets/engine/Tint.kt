package dev.md3.widgets.engine

import android.content.Context
import androidx.compose.material3.ColorScheme

/** The palettes a widget, or all of them, can have instead of the wallpaper's. Each is made from one colour. */
enum class Tint(val key: String, val label: String, val seed: Int, val strength: Float = 48f) {
    ROSE("rose", "Rose", 0xFFE8175D.toInt()), CORAL("coral", "Coral", 0xFFFF5A3C.toInt()), ORANGE("orange", "Orange", 0xFFF57C00.toInt()),
    AMBER("amber", "Amber", 0xFFD9A400.toInt()), LIME("lime", "Lime", 0xFF7FA900.toInt()), GREEN("green", "Green", 0xFF2E9E44.toInt()),
    MINT("mint", "Mint", 0xFF00A884.toInt(), 36f), TEAL("teal", "Teal", 0xFF00959F.toInt(), 36f), SKY("sky", "Sky", 0xFF0B9BE0.toInt()),
    BLUE("blue", "Blue", 0xFF2F63E8.toInt()), INDIGO("indigo", "Indigo", 0xFF5A4FE0.toInt()), VIOLET("violet", "Violet", 0xFF8E3FE0.toInt()),
    PINK("pink", "Pink", 0xFFD63CB4.toInt()), SAND("sand", "Sand", 0xFF9A7B4F.toInt(), 22f), SLATE("slate", "Slate", 0xFF5B7186.toInt(), 16f),
    GREY("grey", "Grey", 0xFF808080.toInt(), 0f);

    companion object {
        const val AUTO = "auto"
        const val CUSTOM = "custom"
        val options = listOf(AUTO to "Same as the app") + entries.map { it.key to it.label } + (CUSTOM to "Your own")

        fun of(key: String) = entries.firstOrNull { it.key == key }

        /** The colours of the palette [key]; [hue] is for a [CUSTOM] one. */
        fun scheme(context: Context, key: String, hue: Int, dark: Boolean): ColorScheme {
            val tint = of(key)
            return when {
                tint != null -> Wallpaper.made(tint.seed, tint.strength, dark)
                key == CUSTOM -> Wallpaper.made(Wallpaper.ofHue(hue), 48f, dark)
                else -> Wallpaper.scheme(context, dark)
            }
        }
    }
}
