package dev.md3.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import dev.md3.widgets.engine.Film
import dev.md3.widgets.engine.Moment
import dev.md3.widgets.engine.Tween
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Renderer
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Status
import dev.md3.widgets.engine.Track
import dev.md3.widgets.engine.Values
import dev.md3.widgets.engine.WidgetSpec
import dev.md3.widgets.engine.Samples
import dev.md3.widgets.engine.Spot
import dev.md3.widgets.widget.Updater
import java.io.File
import java.time.LocalDateTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Draws every widget with sample data and logs how long each takes.
 *
 *     adb shell am broadcast -n dev.md3.widgets.debug/dev.md3.widgets.ExportReceiver \
 *         --ei size 480 [--es tile 4x2] [--ez idle true] --ez dark false [--es only clock_cookie --es set key=value,key=value]
 */
open class ExportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra("remove")?.let { id ->
            val t = System.currentTimeMillis()
            CoroutineScope(Updater.dispatcher).launch {
                Log.i("Export", "removed $id ${dev.md3.widgets.widget.Removal.remove(context, widgetSpec(id)!!)} ${System.currentTimeMillis() - t}")
            }
            return
        }
        // --es pin media_bar asks the launcher to add it, while the app is open.
        intent.getStringExtra("pin")?.let { return Unit.also { _ -> dev.md3.widgets.widget.Providers.requestPin(context, widgetSpec(it)!!) } }
        // --es lyrics on turns them on for every widget that has them.
        if (intent.hasExtra("lyrics")) context.getSharedPreferences("widgets", Context.MODE_PRIVATE).edit {
            for (id in listOf("media_android", "media_lyrics")) putBoolean("$id/lyrics", intent.getStringExtra("lyrics") == "on")
        }
        val size = intent.getIntExtra("size", 480)
        val dark = intent.getBooleanExtra("dark", false)
        // The tile to fill, in cells; without it, each widget has the shape of its design.
        val tile = intent.getStringExtra("tile")?.split('x')?.map { it.toFloat() }
        // Ids or categories, separated by commas.
        val only = intent.getStringExtra("only")?.split(',')
        val chosen = Category.entries.flatMap { c -> c.widgets.filter { only == null || c.name.lowercase() in only || it.id in only } }
        val suffix = intent.getStringExtra("suffix").orEmpty()
        val changes = intent.getStringExtra("set").orEmpty().split(',').filter { '=' in it }
            .associate { it.substringBefore('=') to parse(it.substringAfter('=')) }
        val at = Moment(
            LocalDateTime.of(2026, 9, 16, 10, 8, 36), true, Locale.UK,
            Samples.all(LocalDateTime.of(2026, 9, 16, 10, 8, 36)).let { if (intent.getBooleanExtra("idle", false)) it.with(Need.TRACK, Track.NONE) else it },
        )
        if (intent.hasExtra("colours")) return Unit.also { _ ->
            Log.i("Export", "wallpaper colours: " + android.app.WallpaperManager.getInstance(context).getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM))
        }
        // --es wallpaper '#cc3333' paints it in one colour, "" brings the system's own back.
        intent.getStringExtra("wallpaper")?.let { color ->
            val manager = android.app.WallpaperManager.getInstance(context)
            if (color.isEmpty()) manager.clear() else manager.setBitmap(createBitmap(200, 400).apply { eraseColor(color.toColorInt()) })
            return
        }
        if (intent.getBooleanExtra("edges", false)) return edges(context, at, chosen, intent.getStringExtra("tag") ?: "Export")
        if (intent.getBooleanExtra("check", false)) return check(context, at, chosen, intent.getStringExtra("tag") ?: "Export")
        val out = File(context.filesDir, "export").apply { mkdirs() }
        val pending = goAsync()
        CoroutineScope(Updater.dispatcher).launch {
            for (spec in chosen) {
                val scale = size / 240f
                val values = Values(spec.settings) { changes[it] }
                // A cell of a usual phone is a little higher than wide.
                val (w, h) = tile?.let { (across, down) -> across * 120f to down * 132f } ?: (spec.width to spec.height)
                fun draw() = Renderer.draw(context, if (tile == null) spec else spec.forTile(w.toInt(), h.toInt(), values), values, at, dark, (w * scale).toInt(), (h * scale).toInt(), fill = tile != null, spot = Spot(100f, 400f, w * scale, h * scale))
                try {
                    val t0 = System.nanoTime()
                    draw()
                    val t1 = System.nanoTime()
                    val picture = draw()
                    val t2 = System.nanoTime()
                    Log.i("Export", "%-22s first %6.1f ms, then %5.1f ms, %d×%d".format(spec.id, (t1 - t0) / 1e6, (t2 - t1) / 1e6, picture.bitmap.width, picture.bitmap.height))
                    picture.second?.let { strip ->
                        Canvas(picture.bitmap).run {
                            rotate(at.second * 6f, picture.cx, picture.cy)
                            drawBitmap(strip, picture.cx - strip.width / 2f, picture.cy - strip.height / 2f, null)
                        }
                    }
                    File(out, "${spec.id}$suffix.png").outputStream().use { picture.bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                } catch (e: RuntimeException) {
                    Log.e("Export", "FAILED ${spec.id}", e)
                }
            }
            Log.i("Export", "done")
            pending.finish()
        }
    }

    /** Draws every value of every setting once and names those that crash or change nothing. */
    private fun check(context: Context, at: Moment, widgets: List<WidgetSpec>, tag: String) {
        val pending = goAsync()
        CoroutineScope(Updater.dispatcher).launch {
            var count = 0
            for (spec in widgets) {
                fun draw(changes: Map<String, Any>, moment: Moment = at, width: Int = 120, height: Int = 120, fill: Boolean = false): Int? = try {
                    count++
                    val picture = Renderer.draw(context, spec, Values(spec.settings) { changes[it] }, moment, false, width, height, fill = fill, spot = Spot(100f, 400f, width.toFloat(), height.toFloat()))
                    fun hash(bitmap: Bitmap?) = bitmap?.let { b -> IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }.contentHashCode() }
                    listOf(hash(picture.bitmap), hash(picture.second)).hashCode()
                } catch (e: RuntimeException) {
                    Log.e(tag, "FAILED ${spec.id} $changes", e)
                    null
                }
                val basis = spec.settings.associate { setting ->
                    setting.key to when (setting) {
                        is Setting.Toggle -> listOf(true, false)
                        is Setting.Choice -> setting.options.map { it.first }
                        is Setting.Range -> listOf(setting.min, setting.max)
                        is Setting.Photo -> listOf("", "missing.webp")
                        is Setting.App -> listOf("", "${context.packageName}/dev.md3.widgets.MainActivity", "no.such/no.such.App")
                        is Setting.Contact -> listOf("", "Mia Larsen\n+4912345\n")
                        is Setting.Input -> listOf("", "Hello from the test")
                    }
                }
                for (setting in spec.settings) {
                    if (setting.key == "tap") continue
                    // Make the setting matter: try it under each state in which its page shows it.
                    val contexts = listOf(emptyMap<String, Any>()) + basis.filterKeys { it != setting.key }
                        .flatMap { (key, values) -> values.map { mapOf(key to it) } }
                    val shown = contexts.filter { change -> setting.visible(Values(spec.settings) { change[it] }) }
                    if (shown.isEmpty()) { Log.e(tag, "NEVER SHOWN ${spec.id} ${setting.key}"); continue }
                    val values = basis.getValue(setting.key)
                    // How it fits shows only in a tile of another shape.
                    val tile = setting.key == "fit"
                    if (values.map { draw(shown.first() + (setting.key to it), width = if (tile) 300 else 120, fill = tile) }.distinct().size < 2) {
                        val works = shown.drop(1).any { change -> values.map { draw(change + (setting.key to it)) }.distinct().size > 1 }
                        Log.w(tag, (if (works) "depends " else "NO EFFECT ") + spec.id + " " + setting.key)
                    }
                }
                motion(context, spec, at, basis, tag)
                for (locale in listOf("de", "ar", "ja", "hi")) draw(emptyMap(), Moment(at.now, false, Locale.forLanguageTag(locale), at.status))
                draw(emptyMap(), Moment(at.now.withHour(0).withMinute(0), false, Locale.US, Status()))
                draw(emptyMap(), Moment(at.now.withMonth(2).withHour(23).withMinute(59), true, Locale.US, Status()))
                for ((w, h) in listOf(1 to 1, 40 to 600, 600 to 40, 300 to 150, 150 to 300, 200 to 200)) { draw(mapOf("shadow" to true), at, w, h); draw(emptyMap(), at, w, h, true) }
            }
            Log.i(tag, "$count pictures")
            Log.i(tag, "done")
            pending.finish()
        }
    }

    /** Names every widget that draws beyond the edge of its picture, where it would be cut, in tiles of many shapes. */
    private fun edges(context: Context, at: Moment, widgets: List<WidgetSpec>, tag: String) {
        val pending = goAsync()
        CoroutineScope(Updater.dispatcher).launch {
            val tiles = listOf(null, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 5 to 1, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 2 to 3, 3 to 3, 4 to 3, 2 to 4, 4 to 4, 1 to 4)
            val idle = Moment(at.now, at.is24h, at.locale, at.status.with(Need.TRACK, Track.NONE))
            for (raw in widgets) for (moment in if (Need.TRACK in raw.needs) listOf(at, idle) else listOf(at)) for (tile in tiles) try {
                val values = Values(raw.settings) { if (it == "shadow") false else null }
                val (w, h) = tile?.let { (across, down) -> across * 90 to down * 99 } ?: ((raw.width * 0.75f).toInt() to (raw.height * 0.75f).toInt())
                val spec = if (tile == null) raw else raw.forTile(w, h, values)
                val air = 40f
                val picture = Renderer.draw(context, spec, values, moment, false, w, h, fill = tile != null, air = air)
                val b = picture.bitmap
                val edge = air * picture.scale
                val pixels = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
                var left = 0f; var top = 0f; var right = 0f; var bottom = 0f
                for (y in 0 until b.height) for (x in 0 until b.width) if (pixels[y * b.width + x] ushr 24 > 24) {
                    left = maxOf(left, edge - x); right = maxOf(right, x + 1 - (b.width - edge))
                    top = maxOf(top, edge - y); bottom = maxOf(bottom, y + 1 - (b.height - edge))
                }
                if (maxOf(left, top, right, bottom) > 1.6f) Log.w(tag, "CUT %s %s%s left %.0f top %.0f right %.0f bottom %.0f of %d×%d".format(
                    raw.id, tile?.let { "${it.first}x${it.second}" } ?: "own", if (moment === idle) " idle" else "", left, top, right, bottom, w, h))
            } catch (e: RuntimeException) {
                Log.e(tag, "FAILED ${raw.id} $tile", e)
            }
            Log.i(tag, "done")
            pending.finish()
        }
    }

    /** A movement has to begin with the old picture and to end with the new one. */
    private fun motion(context: Context, spec: WidgetSpec, at: Moment, basis: Map<String, List<Any>>, tag: String) {
        class Shot(val film: Film, val bitmap: Bitmap)
        fun draw(changes: Map<String, Any>, film: Film?, tween: Tween?) =
            Renderer.draw(context, spec, Values(spec.settings) { changes[it] }, at, false, 160, 160, film = film, tween = tween).bitmap
        fun shot(changes: Map<String, Any>) = Film().let { Shot(it, draw(changes, it, null)) }
        /** The mean difference of all channels, from 0 to 255. */
        fun apart(a: Bitmap, b: Bitmap): Int {
            fun pixels(m: Bitmap) = IntArray(m.width * m.height).also { m.getPixels(it, 0, m.width, 0, 0, m.width, m.height) }
            val x = pixels(a)
            val y = pixels(b)
            var sum = 0L
            for (i in x.indices) for (shift in 0..24 step 8) sum += kotlin.math.abs((x[i] ushr shift and 255) - (y[i] ushr shift and 255))
            return (sum / (x.size * 4)).toInt()
        }
        for ((key, values) in basis) {
            if (key == "tap" || values.size < 2) continue
            try {
                val old = shot(mapOf(key to values.first()))
                val new = shot(mapOf(key to values.last()))
                if (old.bitmap.width != new.bitmap.width || old.bitmap.height != new.bitmap.height) continue
                val tween = Tween(old.film, new.film)
                if (!tween.possible || !tween.moves) continue
                val changes = mapOf(key to values.last())
                val end = tween.run { seek(Tween.MILLIS); apart(draw(changes, null, this), new.bitmap) }
                for (millis in listOf(60L, 200L, 400L)) tween.run { seek(millis); draw(changes, null, this) }
                val start = tween.run { seek(0); apart(draw(changes, null, this), old.bitmap) }
                if (end > 1) Log.e(tag, "END ${spec.id} $key is off by $end")
                if (start > 6) Log.w(tag, "START ${spec.id} $key is off by $start of ${apart(old.bitmap, new.bitmap)}")
            } catch (e: RuntimeException) {
                Log.e(tag, "FAILED motion ${spec.id} $key", e)
            }
        }
    }

    private fun parse(text: String): Any = text.toBooleanStrictOrNull() ?: text.toIntOrNull() ?: text
}

/** The same in processes of their own, so that several parts of the check run at once without sharing anything. */
class ExportReceiver2 : ExportReceiver()
class ExportReceiver3 : ExportReceiver()
class ExportReceiver4 : ExportReceiver()
