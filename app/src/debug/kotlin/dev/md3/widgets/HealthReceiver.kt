package dev.md3.widgets

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.InsertRecordsResponse
import android.health.connect.datatypes.ActiveCaloriesBurnedRecord
import android.health.connect.datatypes.DistanceRecord
import android.health.connect.datatypes.ExerciseSessionRecord
import android.health.connect.datatypes.ExerciseSessionType
import android.health.connect.datatypes.HeartRateRecord
import android.health.connect.datatypes.Metadata
import android.health.connect.datatypes.Record
import android.health.connect.datatypes.SleepSessionRecord
import android.health.connect.datatypes.StepsRecord
import android.health.connect.datatypes.WeightRecord
import android.health.connect.datatypes.units.Energy
import android.health.connect.datatypes.units.Length
import android.health.connect.datatypes.units.Mass
import android.os.OutcomeReceiver
import android.util.Log
import dev.md3.widgets.widget.Updater
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Puts a known week into Health Connect of a test device, to compare with what the widgets show. */
@SuppressLint("NewApi", "MissingPermission")
class HealthReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // --ez read true logs what the widgets get instead.
        if (intent.getBooleanExtra("read", false)) return Unit.also {
            val health = dev.md3.widgets.widget.HealthSource.latest(context)
            Log.i("Export", "health: $health")
            CoroutineScope(Updater.dispatcher).launch {
                Log.i("Export", "steps: ${dev.md3.widgets.widget.StepSource.read(context, emptyList())}")
                dev.md3.widgets.widget.ScreenSource.read(context, emptyList())?.let { Log.i("Export", "screen: ${it.week.map { s -> s / 60 }} min, ${it.unlocks} unlocks, ${it.apps.size} apps") }
            }
        }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val meta = Metadata.Builder().build()
        val all = mutableListOf<Record>()
        fun at(day: LocalDate, minute: Int): Instant = day.atStartOfDay(zone).toInstant().plusSeconds(minute * 60L)
        for (ago in 0..6L) {
            val day = today.minusDays(ago)
            // 1000 steps for each day back and 3000 more, 700 m for every 1000 steps, 50 kcal, 20 minutes; all just after midnight.
            val steps = 3000 + 1000 * ago
            all += StepsRecord.Builder(meta, at(day, 1), at(day, 6), steps).build()
            all += DistanceRecord.Builder(meta, at(day, 1), at(day, 6), Length.fromMeters(steps * 0.7)).build()
            all += ActiveCaloriesBurnedRecord.Builder(meta, at(day, 1), at(day, 6), Energy.fromCalories(steps * 50.0)).build()
            all += ExerciseSessionRecord.Builder(meta, at(day, 1), at(day, 1 + 20 + ago.toInt()), ExerciseSessionType.EXERCISE_SESSION_TYPE_WALKING).build()
            val stages = listOf(SleepSessionRecord.StageType.STAGE_TYPE_SLEEPING_LIGHT to 120, SleepSessionRecord.StageType.STAGE_TYPE_SLEEPING_DEEP to 90, SleepSessionRecord.StageType.STAGE_TYPE_AWAKE to 30, SleepSessionRecord.StageType.STAGE_TYPE_SLEEPING_REM to 180)
            var from = -420
            all += SleepSessionRecord.Builder(meta, at(day, -420), at(day, 0)).setStages(stages.map { (type, long) -> SleepSessionRecord.Stage(at(day, from), at(day, from + long), type).also { from += long } }).build()
        }
        all += HeartRateRecord.Builder(meta, at(today, 0), at(today, 5), listOf(61, 75, 89).mapIndexed { i, bpm -> HeartRateRecord.HeartRateSample(bpm.toLong(), at(today, i)) }).build()
        all += WeightRecord.Builder(meta, at(today, 3), Mass.fromGrams(70_500.0)).build()
        context.getSystemService(HealthConnectManager::class.java).insertRecords(all, Runnable::run, object : OutcomeReceiver<InsertRecordsResponse, HealthConnectException> {
            override fun onResult(result: InsertRecordsResponse) { Log.i("Export", "health: ${result.records.size} records") }
            override fun onError(error: HealthConnectException) { Log.e("Export", "health", error) }
        })
    }
}
