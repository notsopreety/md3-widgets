package dev.md3.widgets.widget

import android.content.Context
import dev.md3.widgets.engine.Health
import dev.md3.widgets.engine.HealthDay
import dev.md3.widgets.engine.Phase
import dev.md3.widgets.engine.Pulse
import dev.md3.widgets.engine.Sleep
import dev.md3.widgets.engine.Stage
import java.io.File
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Keeps the last answer of Health Connect for when Android has ended the app. Never part of a backup. */
internal object HealthStore {
    private fun file(context: Context) = File(context.noBackupFilesDir, "health.json")

    fun clear(context: Context) {
        file(context).delete()
    }

    fun save(context: Context, health: Health, time: Long) = try {
        file(context).writeText(write(health).put("time", time).toString())
    } catch (_: IOException) {
        // It is only read again a little later.
    }

    fun load(context: Context): Pair<Health, Long>? = try {
        file(context).takeIf { it.exists() }?.let { JSONObject(it.readText()) }?.let { read(it) to it.getLong("time") }
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    } catch (_: DateTimeException) {
        null
    }

    private fun write(health: Health) = JSONObject().put("day", health.day.toString())
        .put("days", JSONArray(health.days.map { JSONArray(it.run { listOf(steps, meters, active, burned, floors, exercise, milliliters, low, high, resting) }.map { n -> n ?: -1 }) }))
        .put("hours", JSONArray(health.hours)).put("pulses", JSONArray(health.pulses))
        .put("nights", JSONArray(health.nights.map { night ->
            if (night == null) JSONObject() else JSONObject().put("from", "${night.from}").put("to", "${night.to}").put("minutes", night.minutes)
                .put("phases", JSONArray(night.phases.map { "${it.stage}/${it.from}/${it.to}" }))
        })).put("grams", health.grams ?: -1).put("oxygen", health.oxygen ?: -1)
        .apply { health.pulse?.let { put("bpm", it.bpm).put("at", "${it.at}") } }

    private fun read(o: JSONObject): Health {
        fun known(n: Int) = n.takeIf { it >= 0 }
        fun numbers(a: JSONArray) = List(a.length(), a::getInt)
        val days = o.getJSONArray("days")
        val nights = o.getJSONArray("nights")
        return Health(
            LocalDate.parse(o.getString("day")),
            List(days.length()) { i -> numbers(days.getJSONArray(i)).map(::known).let { HealthDay(it[0], it[1], it[2], it[3], it[4], it[5], it[6], it[7], it[8], it[9]) } },
            numbers(o.getJSONArray("hours")), numbers(o.getJSONArray("pulses")),
            if (o.has("bpm")) Pulse(o.getInt("bpm"), LocalDateTime.parse(o.getString("at"))) else null,
            List(nights.length()) { i ->
                nights.getJSONObject(i).takeIf { it.has("from") }?.let { night ->
                    val phases = night.getJSONArray("phases")
                    Sleep(LocalDateTime.parse(night.getString("from")), LocalDateTime.parse(night.getString("to")), night.getInt("minutes"), List(phases.length()) {
                        val (stage, from, to) = phases.getString(it).split('/')
                        Phase(Stage.entries.first { known -> known.name == stage }, LocalDateTime.parse(from), LocalDateTime.parse(to))
                    })
                }
            },
            known(o.getInt("grams")), known(o.getInt("oxygen")),
        )
    }
}
