package dev.md3.widgets.widget

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Roughly where the phone is, from Android itself, so it works without Google's services too. */
object Place {
    const val PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION
    private const val FRESH = 60 * 60 * 1000L

    fun allowed(context: Context) = context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /**
     * A recent fix, or a new one if the app may ask for it now; in the background Android gives
     * none, and the weather keeps the last place. Waits up to 20 seconds, so call it off the main thread.
     */
    @SuppressLint("MissingPermission") // Checked first.
    fun find(context: Context): Location? {
        if (!allowed(context)) return null
        val manager = context.getSystemService(LocationManager::class.java)
        val providers = manager.getProviders(true)
        val last = providers.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < FRESH) return last
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { it in providers } ?: return last
        val found = AtomicReference<Location?>()
        val done = CountDownLatch(1)
        val cancel = CancellationSignal()
        manager.getCurrentLocation(provider, cancel, Runnable::run) { found.set(it); done.countDown() }
        if (!done.await(20, TimeUnit.SECONDS)) cancel.cancel()
        return found.get() ?: last
    }

    /** The name of the town, if this phone can look it up. */
    fun name(context: Context, latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val coder = Geocoder(context, context.resources.configuration.locales[0])
        val first = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val found = AtomicReference<Address?>()
            val done = CountDownLatch(1)
            coder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(all: MutableList<Address>) { found.set(all.firstOrNull()); done.countDown() }

                override fun onError(message: String?) = done.countDown()
            })
            done.await(10, TimeUnit.SECONDS)
            found.get()
        } else try {
            @Suppress("DEPRECATION")
            coder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
        } catch (_: java.io.IOException) {
            null
        }
        return first?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    }
}
