package dev.md3.widgets.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import dev.md3.widgets.clocks.*
import dev.md3.widgets.engine.WidgetSpec

/** Tells the [Updater] what is placed. A kind of widget only needs an empty subclass. */
abstract class WidgetProvider(private val spec: WidgetSpec) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Updater.placed(context).putAll(ids.associateWith { spec })
        draw(context, ids)
        WeatherJob.plan(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        draw(context, intArrayOf(id))

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach(Updater.placed(context)::remove)
        WidgetStore.delete(context, ids)
        draw(context, IntArray(0))
        WeatherJob.plan(context)
    }

    override fun onRestored(context: Context, oldIds: IntArray, newIds: IntArray) = WidgetStore.move(context, oldIds, newIds)

    private fun draw(context: Context, ids: IntArray) {
        val pending = goAsync()
        Updater.refresh(context, { id, _ -> id in ids }) { pending?.finish() }
    }
}

/** Android names a widget by its class, so every kind needs one of its own. */
class CookieClockProvider : WidgetProvider(CookieClock)
class DialClockProvider : WidgetProvider(DialClock)
class IosAnalogClockProvider : WidgetProvider(IosAnalogClock)
class CaliforniaClockProvider : WidgetProvider(CaliforniaClock)
class BloomClockProvider : WidgetProvider(BloomClock)
class HourShapeClockProvider : WidgetProvider(HourShapeClock)
class CapsuleClockProvider : WidgetProvider(CapsuleClock)
class DomeClockProvider : WidgetProvider(DomeClock)
class TotemClockProvider : WidgetProvider(TotemClock)
class WordClockProvider : WidgetProvider(WordClock)
class WeightClockProvider : WidgetProvider(WeightClock)
class WidthClockProvider : WidgetProvider(WidthClock)
class StackClockProvider : WidgetProvider(StackClock)
class NumeralClockProvider : WidgetProvider(NumeralClock)
class DuoClockProvider : WidgetProvider(DuoClock)
class GridCardClockProvider : WidgetProvider(GridCardClock)
class ExpressiveCardClockProvider : WidgetProvider(ExpressiveCardClock)
class NeuralClockProvider : WidgetProvider(NeuralClock)
class NeuralTallClockProvider : WidgetProvider(NeuralTallClock)
class DigitalClockProvider : WidgetProvider(DigitalClock)
class FlexClockProvider : WidgetProvider(FlexClock)
class HoriClockProvider : WidgetProvider(HoriClock)
class IosClockProvider : WidgetProvider(IosClock)
class IosTileClockProvider : WidgetProvider(IosTileClock)
class NothingClockProvider : WidgetProvider(NothingClock)
class NothingWheelClockProvider : WidgetProvider(NothingWheelClock)
class ConcentricClockProvider : WidgetProvider(ConcentricClock)
class WearOsClockProvider : WidgetProvider(WearOsClock)
class WearOsArcClockProvider : WidgetProvider(WearOsArcClock)
class MonthClockProvider : WidgetProvider(MonthClock)
class TripleRingClockProvider : WidgetProvider(TripleRingClock)
class ScallopDotClockProvider : WidgetProvider(ScallopDotClock)
class ScallopNumberClockProvider : WidgetProvider(ScallopNumberClock)
class CirclePointerClockProvider : WidgetProvider(CirclePointerClock)
class NagasakiClockProvider : WidgetProvider(NagasakiClock)
class NagasakiTextProvider : WidgetProvider(NagasakiText)

object Providers {
    val all: Map<WidgetSpec, Class<out WidgetProvider>> = linkedMapOf(
        CookieClock to CookieClockProvider::class.java,
        DialClock to DialClockProvider::class.java,
        IosAnalogClock to IosAnalogClockProvider::class.java,
        CaliforniaClock to CaliforniaClockProvider::class.java,
        BloomClock to BloomClockProvider::class.java,
        HourShapeClock to HourShapeClockProvider::class.java,
        CapsuleClock to CapsuleClockProvider::class.java,
        DomeClock to DomeClockProvider::class.java,
        TotemClock to TotemClockProvider::class.java,
        WordClock to WordClockProvider::class.java,
        WeightClock to WeightClockProvider::class.java,
        WidthClock to WidthClockProvider::class.java,
        StackClock to StackClockProvider::class.java,
        NumeralClock to NumeralClockProvider::class.java,
        DuoClock to DuoClockProvider::class.java,
        GridCardClock to GridCardClockProvider::class.java,
        ExpressiveCardClock to ExpressiveCardClockProvider::class.java,
        NeuralClock to NeuralClockProvider::class.java,
        NeuralTallClock to NeuralTallClockProvider::class.java,
        DigitalClock to DigitalClockProvider::class.java,
        FlexClock to FlexClockProvider::class.java,
        HoriClock to HoriClockProvider::class.java,
        IosClock to IosClockProvider::class.java,
        IosTileClock to IosTileClockProvider::class.java,
        NothingClock to NothingClockProvider::class.java,
        NothingWheelClock to NothingWheelClockProvider::class.java,
        ConcentricClock to ConcentricClockProvider::class.java,
        WearOsClock to WearOsClockProvider::class.java,
        WearOsArcClock to WearOsArcClockProvider::class.java,
        MonthClock to MonthClockProvider::class.java,
        TripleRingClock to TripleRingClockProvider::class.java,
        ScallopDotClock to ScallopDotClockProvider::class.java,
        ScallopNumberClock to ScallopNumberClockProvider::class.java,
        CirclePointerClock to CirclePointerClockProvider::class.java,
        NagasakiClock to NagasakiClockProvider::class.java,
        NagasakiText to NagasakiTextProvider::class.java,
    )

    /** Asks the launcher to place [spec]. False if this launcher cannot do that. */
    fun requestPin(context: Context, spec: WidgetSpec): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(context, all.getValue(spec)), null, null)
    }
}
