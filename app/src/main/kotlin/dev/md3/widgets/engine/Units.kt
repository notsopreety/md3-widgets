package dev.md3.widgets.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10

/** The shell's units: each as its size in the first unit of its kind; temperatures go through Celsius. */
class Units(val key: String, val label: String, val symbol: Char, val from: String, val to: String, vararg val units: Pair<String, Double>) {
    fun convert(value: Double, from: String, to: String): Double =
        if (key == "temperature") toCelsius(value, from).let { if (to == "°F") it * 9 / 5 + 32 else if (to == "K") it + 273.15 else it }
        else value * size(from) / size(to)

    private fun toCelsius(value: Double, unit: String) = if (unit == "°F") (value - 32) * 5 / 9 else if (unit == "K") value - 273.15 else value

    private fun size(unit: String) = units.first { it.first == unit }.second

    companion object {
        val all = listOf(
            Units("length", "Length", Sym.straighten, "cm", "in", "mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0, "in" to 0.0254, "ft" to 0.3048, "yd" to 0.9144, "mi" to 1609.344),
            Units("weight", "Weight", Sym.scale, "kg", "lb", "mg" to 0.001, "g" to 1.0, "kg" to 1000.0, "t" to 1e6, "oz" to 28.349523125, "lb" to 453.59237, "st" to 6350.29318),
            Units("temperature", "Temperature", Sym.thermostat, "°C", "°F", "°C" to 1.0, "°F" to 1.0, "K" to 1.0),
            Units("data", "Data", Sym.storage, "GB", "GiB", "B" to 1.0, "KB" to 1e3, "MB" to 1e6, "GB" to 1e9, "TB" to 1e12, "KiB" to 1024.0, "MiB" to 1048576.0, "GiB" to 1073741824.0, "TiB" to 1099511627776.0),
            Units("area", "Area", Sym.square_foot, "m²", "ft²", "cm²" to 0.0001, "m²" to 1.0, "ha" to 1e4, "km²" to 1e6, "in²" to 0.00064516, "ft²" to 0.09290304, "ac" to 4046.8564224, "mi²" to 2589988.110336),
            Units("volume", "Volume", Sym.water_full, "L", "gal", "mL" to 0.001, "L" to 1.0, "m³" to 1000.0, "tsp" to 0.00492892159375, "tbsp" to 0.01478676478125, "cup" to 0.2365882365, "fl oz" to 0.0295735295625, "gal" to 3.785411784),
            Units("speed", "Speed", Sym.speed, "km/h", "mph", "m/s" to 1.0, "km/h" to 1 / 3.6, "mph" to 0.44704, "kn" to 1852.0 / 3600, "ft/s" to 0.3048),
            Units("time", "Time", Sym.schedule, "h", "min", "ms" to 0.001, "s" to 1.0, "min" to 60.0, "h" to 3600.0, "d" to 86400.0, "wk" to 604800.0, "yr" to 31557600.0),
        )

        fun of(key: String) = all.first { it.key == key }

        /** Takes "1,5", "1.5", "1 500" and "-3"; null for anything else. With both marks, the last one is the decimal point. */
        fun parse(text: String): Double? {
            val plain = text.filterNot(Char::isWhitespace)
            val comma = plain.lastIndexOf(',')
            val dot = plain.lastIndexOf('.')
            return (if (comma > dot) plain.replace(".", "").replace(',', '.') else plain.replace(",", "")).toDoubleOrNull()?.takeIf(Double::isFinite)
        }

        /** Five significant digits, without trailing zeros. */
        fun format(value: Double): String {
            if (value == 0.0) return "0"
            val size = abs(value)
            if (size >= 1e15 || size < 1e-6) return "%.3e".format(Locale.ROOT, value).replace(Regex("\\.?0+e\\+?"), "e").replace("e+", "e")
            val digits = (4 - floor(log10(size)).toInt()).coerceIn(0, 10)
            return "%.${digits}f".format(Locale.ROOT, value).let { if ('.' in it) it.trimEnd('0').trimEnd('.') else it }
        }
    }
}
