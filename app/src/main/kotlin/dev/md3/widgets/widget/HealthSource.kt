package dev.md3.widgets.widget

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.content.Context
import android.content.Intent
import android.health.connect.AggregateRecordsGroupedByDurationResponse
import android.health.connect.AggregateRecordsGroupedByPeriodResponse
import android.health.connect.AggregateRecordsRequest
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.LocalTimeRangeFilter
import android.health.connect.ReadRecordsRequestUsingFilters
import android.health.connect.ReadRecordsResponse
import android.health.connect.datatypes.ActiveCaloriesBurnedRecord
import android.health.connect.datatypes.AggregationType
import android.health.connect.datatypes.DistanceRecord
import android.health.connect.datatypes.ExerciseSessionRecord
import android.health.connect.datatypes.FloorsClimbedRecord
import android.health.connect.datatypes.HeartRateRecord
import android.health.connect.datatypes.HydrationRecord
import android.health.connect.datatypes.OxygenSaturationRecord
import android.health.connect.datatypes.Record
import android.health.connect.datatypes.RestingHeartRateRecord
import android.health.connect.datatypes.SleepSessionRecord
import android.health.connect.datatypes.SleepSessionRecord.StageType
import android.health.connect.datatypes.StepsRecord
import android.health.connect.datatypes.TotalCaloriesBurnedRecord
import android.health.connect.datatypes.WeightRecord
import android.os.Build
import android.os.OutcomeReceiver
import android.os.ext.SdkExtensions
import android.util.Log
import androidx.annotation.RequiresApi
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Health
import dev.md3.widgets.engine.HealthDay
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Phase
import dev.md3.widgets.engine.Pulse
import dev.md3.widgets.engine.Sleep
import dev.md3.widgets.engine.Stage
import dev.md3.widgets.engine.Sym
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Health Connect, a part of Android since version 14. It is asked on a thread of its own and not
 * every minute, as it only answers so many questions a day; between that the widgets show the last answer.
 */
object HealthSource : Source<Health>(Need.HEALTH) {
    private const val TAG = "Health"
    private const val PREFIX = "android.permission.health.READ_"
    private const val BACKGROUND = PREFIX + "HEALTH_DATA_IN_BACKGROUND"
    private const val STEPS = PREFIX + "STEPS"
    private const val DISTANCE = PREFIX + "DISTANCE"
    private const val ACTIVE = PREFIX + "ACTIVE_CALORIES_BURNED"
    private const val BURNED = PREFIX + "TOTAL_CALORIES_BURNED"
    private const val FLOORS = PREFIX + "FLOORS_CLIMBED"
    private const val EXERCISE = PREFIX + "EXERCISE"
    private const val HYDRATION = PREFIX + "HYDRATION"
    private const val HEART = PREFIX + "HEART_RATE"
    private const val RESTING = PREFIX + "RESTING_HEART_RATE"
    private const val SLEEP = PREFIX + "SLEEP"
    private const val WEIGHT = PREFIX + "WEIGHT"
    private const val OXYGEN = PREFIX + "OXYGEN_SATURATION"
    private val DATA = listOf(STEPS, DISTANCE, ACTIVE, BURNED, FLOORS, EXERCISE, HYDRATION, HEART, RESTING, SLEEP, WEIGHT, OXYGEN)
    val PERMISSIONS = DATA + BACKGROUND

    /** How old an answer may get while the phone is used, and right after it was unlocked. */
    private const val OFTEN = 15 * 60_000L
    private const val SOON = 3 * 60_000L

    private val worker = ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, LinkedBlockingQueue()) { Thread(it, "health") }.apply { allowCoreThreadTimeOut(true) }
    private val direct = Executor(Runnable::run)

    @Volatile private var known: Health? = null
    @Volatile private var time = 0L
    @Volatile private var busy = false

    /** Null before Android 14, and on systems built without it. */
    private fun manager(context: Context) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) context.getSystemService(HealthConnectManager::class.java) else null

    fun exists(context: Context) = manager(context) != null

    fun granted(context: Context) = exists(context) && DATA.any { allowed(context, it) }

    fun counts(context: Context) = exists(context) && allowed(context, STEPS)

    /** The page on which every kind of data has a switch, for all that is asked for in vain. */
    fun page(context: Context) = Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)

    override fun setup(context: Context) =
        if (!exists(context) || granted(context)) null else Setup(Sym.monitor_heart, R.string.need_health, R.string.need_health_hint, permissions = PERMISSIONS)

    override fun missing(context: Context) = Missing(
        Sym.monitor_heart, context.getString(if (exists(context)) R.string.no_health else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) R.string.old_health else R.string.lacks_health), Action.OPEN,
    )

    override fun read(context: Context, scopes: List<WidgetStore.Scope>) = latest(context)?.takeIf { !it.empty }

    /** The last answer; an old one is replaced as soon as there is a new one. */
    fun latest(context: Context): Health? {
        if (!granted(context)) {
            if (known != null || time > 0) forget(context)
            return null
        }
        if (known == null) HealthStore.load(context)?.let { (health, at) -> known = health; time = at }
        sync(context, OFTEN)
        return known?.on(LocalDate.now())
    }

    /** The user looks at the phone, or has just allowed more. */
    fun wake(context: Context, now: Boolean = false) {
        if (granted(context) && Updater.placed(context).values.any { Need.HEALTH in it.needs || Need.STEPS in it.needs }) sync(context, if (now) 0 else SOON)
    }

    private fun forget(context: Context) {
        known = null
        time = 0
        HealthStore.clear(context)
    }

    private fun sync(context: Context, age: Long) {
        val app = context.applicationContext
        val passed = System.currentTimeMillis() - time
        if (busy || passed in 0 until age || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        // Without that permission Android hides from the background what other apps have written.
        if (!allowed(app, BACKGROUND) && !inFront()) return
        val manager = manager(app) ?: return
        busy = true
        worker.execute {
            try {
                val new = Reader(app, manager).all()
                time = System.currentTimeMillis()
                val changed = new != known
                known = new
                HealthStore.save(app, new, time)
                if (changed) Updater.news(app, Need.HEALTH, Need.STEPS)
            } catch (e: Exception) {
                // Whatever Health Connect throws, the last answer is better than none. Not again within the minute.
                Log.w(TAG, "No answer: ${e.javaClass.simpleName}")
                time = System.currentTimeMillis() - OFTEN + 60_000
            } finally {
                busy = false
            }
        }
    }

    private fun inFront() = RunningAppProcessInfo().also(ActivityManager::getMyMemoryState).importance <= RunningAppProcessInfo.IMPORTANCE_FOREGROUND

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @SuppressLint("MissingPermission") // Each question is only asked if its permission is there.
    private class Reader(private val context: Context, private val manager: HealthConnectManager) {
        private val zone = ZoneId.systemDefault()
        private val today = LocalDate.now(zone)
        private val week = span(today.minusDays(6).atStartOfDay(), today.plusDays(1).atStartOfDay())

        private fun span(from: LocalDateTime, to: LocalDateTime) = LocalTimeRangeFilter.Builder().setStartTime(from).setEndTime(to).build()

        private fun time(at: Instant) = LocalDateTime.ofInstant(at, zone)

        private fun <T : Any> ask(question: (OutcomeReceiver<T, HealthConnectException>) -> Unit): T {
            val told = CountDownLatch(1)
            var answer: T? = null
            var trouble: Exception? = null
            question(object : OutcomeReceiver<T, HealthConnectException> {
                override fun onResult(result: T) {
                    answer = result
                    told.countDown()
                }

                override fun onError(error: HealthConnectException) {
                    trouble = error
                    told.countDown()
                }
            })
            told.await(10, TimeUnit.SECONDS)
            return answer ?: throw trouble ?: IllegalStateException("timeout")
        }

        /** [type] on each of the last seven days; what several apps counted at the same time counts once. */
        private fun <T : Any> days(permission: String, type: AggregationType<T>, value: (T) -> Number): List<Int?> {
            val out = arrayOfNulls<Int>(7)
            if (allowed(context, permission)) {
                val request = AggregateRecordsRequest.Builder<T>(week).addAggregationType(type).build()
                ask<List<AggregateRecordsGroupedByPeriodResponse<T>>> { manager.aggregateGroupByPeriod(request, Period.ofDays(1), direct, it) }.forEach { part ->
                    val day = 6 - (today.toEpochDay() - part.startTime.toLocalDate().toEpochDay()).toInt()
                    // All calories are guessed from the body's size even if no app has measured any. The first versions of Android 14 cannot tell.
                    val measured = if (SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 10) part.getDataOrigins(type).isNotEmpty() else permission != BURNED
                    if (day in 0..6 && measured) out[day] = part.get(type)?.let(value)?.toDouble()?.roundToInt()
                }
            }
            return out.asList()
        }

        private fun hours(permission: String, type: AggregationType<Long>): List<Int> {
            val out = IntArray(24)
            if (allowed(context, permission)) {
                val request = AggregateRecordsRequest.Builder<Long>(span(today.atStartOfDay(), today.plusDays(1).atStartOfDay())).addAggregationType(type).build()
                ask<List<AggregateRecordsGroupedByDurationResponse<Long>>> { manager.aggregateGroupByDuration(request, Duration.ofHours(1), direct, it) }.forEach { part ->
                    val start = time(part.startTime)
                    if (start.toLocalDate() == today) out[start.hour] = part.get(type)?.toInt() ?: 0
                }
            }
            return out.asList()
        }

        /** The newest first. */
        private fun <T : Record> records(permission: String, type: Class<T>, days: Long, most: Int): List<T> {
            if (!allowed(context, permission)) return emptyList()
            val request = ReadRecordsRequestUsingFilters.Builder(type)
                .setTimeRangeFilter(span(today.minusDays(days).atStartOfDay(), today.plusDays(1).atStartOfDay())).setAscending(false).setPageSize(most).build()
            return ask<ReadRecordsResponse<T>> { manager.readRecords(request, direct, it) }.records
        }

        fun all(): Health {
            val steps = days(STEPS, StepsRecord.STEPS_COUNT_TOTAL) { it }
            val meters = days(DISTANCE, DistanceRecord.DISTANCE_TOTAL) { it.inMeters }
            // What Android calls calories is a thousandth of what everybody else does.
            val active = days(ACTIVE, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL) { it.inCalories / 1000 }
            val burned = days(BURNED, TotalCaloriesBurnedRecord.ENERGY_TOTAL) { it.inCalories / 1000 }
            val floors = days(FLOORS, FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL) { it }
            val exercise = days(EXERCISE, ExerciseSessionRecord.EXERCISE_DURATION_TOTAL) { it / 60_000 }
            val water = days(HYDRATION, HydrationRecord.VOLUME_TOTAL) { it.inLiters * 1000 }
            val low = days(HEART, HeartRateRecord.BPM_MIN) { it }
            val high = days(HEART, HeartRateRecord.BPM_MAX) { it }
            val resting = days(RESTING, RestingHeartRateRecord.BPM_AVG) { it }
            return Health(
                today,
                List(7) { HealthDay(steps[it], meters[it], active[it], burned[it], floors[it], exercise[it], water[it], low[it], high[it], resting[it]) },
                hours(STEPS, StepsRecord.STEPS_COUNT_TOTAL), hours(HEART, HeartRateRecord.BPM_AVG),
                records(HEART, HeartRateRecord::class.java, 1, 5).flatMap { it.samples }.maxByOrNull { it.time }?.let { Pulse(it.beatsPerMinute.toInt(), time(it.time)) },
                nights(records(SLEEP, SleepSessionRecord::class.java, 7, 100)),
                records(WEIGHT, WeightRecord::class.java, 29, 1).firstOrNull()?.weight?.inGrams?.roundToInt(),
                records(OXYGEN, OxygenSaturationRecord::class.java, 6, 1).firstOrNull()?.percentage?.value?.roundToInt(),
            )
        }

        /** A night belongs to the day it ends on, naps included. */
        private fun nights(records: List<SleepSessionRecord>): List<Sleep?> {
            val all = records.groupBy { time(it.endTime).toLocalDate() }
            return List(7) { i -> all[today.minusDays(6L - i)]?.let(::night) }
        }

        private fun night(records: List<SleepSessionRecord>): Sleep {
            // A watch and an app may both have written the same night; the one that tells more counts.
            val parts = mutableListOf<SleepSessionRecord>()
            for (record in records.sortedWith(compareByDescending<SleepSessionRecord> { it.stages.isNotEmpty() }.thenByDescending { Duration.between(it.startTime, it.endTime) })) {
                if (parts.none { record.startTime < it.endTime && it.startTime < record.endTime }) parts += record
            }
            val main = parts.maxBy { Duration.between(it.startTime, it.endTime) }
            return Sleep(time(main.startTime), time(main.endTime), parts.sumOf(::asleep), phases(main))
        }

        private fun awake(type: Int) =
            type == StageType.STAGE_TYPE_AWAKE || type == StageType.STAGE_TYPE_AWAKE_IN_BED || type == StageType.STAGE_TYPE_AWAKE_OUT_OF_BED

        private fun asleep(record: SleepSessionRecord) =
            (Duration.between(record.startTime, record.endTime) - record.stages.filter { awake(it.type) }.fold(Duration.ZERO) { sum, it -> sum + Duration.between(it.startTime, it.endTime) })
                .toMinutes().toInt().coerceAtLeast(0)

        private fun phases(record: SleepSessionRecord) = record.stages.sortedBy { it.startTime }.mapNotNull { stage ->
            val kind = when {
                awake(stage.type) -> Stage.AWAKE
                stage.type == StageType.STAGE_TYPE_SLEEPING_REM -> Stage.REM
                stage.type == StageType.STAGE_TYPE_SLEEPING_DEEP -> Stage.DEEP
                stage.type == StageType.STAGE_TYPE_SLEEPING_LIGHT || stage.type == StageType.STAGE_TYPE_SLEEPING -> Stage.LIGHT
                else -> return@mapNotNull null
            }
            Phase(kind, time(stage.startTime), time(stage.endTime))
        }
    }
}
