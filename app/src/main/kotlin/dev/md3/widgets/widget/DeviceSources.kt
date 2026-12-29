package dev.md3.widgets.widget

import android.Manifest
import android.app.NotificationManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.telephony.TelephonyManager
import dev.md3.widgets.engine.Ringer
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import dev.md3.widgets.R
import dev.md3.widgets.engine.Action
import dev.md3.widgets.engine.Amount
import dev.md3.widgets.engine.Battery
import dev.md3.widgets.engine.Device
import dev.md3.widgets.engine.Missing
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Resources
import dev.md3.widgets.engine.Switches
import dev.md3.widgets.engine.Sym
import java.io.File
import java.io.IOException

private fun batteryState(context: Context): Intent? =
    context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

private fun Intent.level() = getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)

private fun Intent.plugged() = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0

/** What the user calls this phone. */
private fun phoneName(context: Context): String =
    Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)?.ifBlank { null } ?: Build.MODEL

object BatterySource : Source<Battery>(Need.BATTERY) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Battery? {
        val state = batteryState(context) ?: return null
        val plugged = state.plugged()
        val millis = if (plugged) {
            context.getSystemService(BatteryManager::class.java).computeChargeTimeRemaining().takeIf { it > 0 }
        } else {
            context.getSystemService(PowerManager::class.java).batteryDischargePrediction?.toMillis()
        }
        // In steps of five minutes: nobody needs more, and it saves redrawing.
        return Battery(phoneName(context), state.level(), plugged, millis?.let { (it / 300_000).toInt() * 5 })
    }
}

object ResourceSource : Source<Resources>(Need.RESOURCES) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Resources {
        val state = batteryState(context)
        val memory = ActivityManager.MemoryInfo().also(context.getSystemService(ActivityManager::class.java)::getMemoryInfo)
        val disk = StatFs(Environment.getDataDirectory().path)
        val speeds = speeds()
        return Resources(
            cpu = speeds?.let { (now, top) -> now.toFloat() / top },
            megahertz = speeds?.let { (it.first / 1000).toInt() } ?: 0,
            memory = Amount(memory.totalMem - memory.availMem, memory.totalMem),
            swap = swap(),
            disk = Amount(disk.totalBytes - disk.availableBytes, disk.totalBytes),
            battery = state?.level() ?: 0,
            plugged = state?.plugged() ?: false,
            heat = state?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)?.takeIf { it > 0 }?.div(10f),
        )
    }

    /** Mean current and top speed of the cores, in kHz. Some phones keep even this from apps. */
    private fun speeds(): Pair<Long, Long>? {
        val groups = File("/sys/devices/system/cpu/cpufreq").listFiles { file -> file.name.startsWith("policy") }.orEmpty()
        val read = groups.mapNotNull { group ->
            val now = number(File(group, "scaling_cur_freq")) ?: return@mapNotNull null
            val top = number(File(group, "cpuinfo_max_freq")) ?: return@mapNotNull null
            now to top
        }.filter { it.second > 10_000 } // Emulators make up a few kHz.
        if (read.isEmpty()) return null
        return read.sumOf { it.first } / read.size to read.sumOf { it.second } / read.size
    }

    private fun number(file: File): Long? = try {
        file.readText().trim().toLongOrNull()
    } catch (_: IOException) {
        null
    }

    private fun swap(): Amount? = try {
        val lines = File("/proc/meminfo").readLines().associate { it.substringBefore(':') to it.substringAfter(':').trim().substringBefore(' ') }
        val total = lines["SwapTotal"]?.toLongOrNull() ?: 0
        val free = lines["SwapFree"]?.toLongOrNull() ?: 0
        if (total > 0) Amount((total - free) * 1024, total * 1024) else null
    } catch (_: IOException) {
        null
    }
}

/** What is connected over Bluetooth. */
@SuppressLint("MissingPermission") // Never read before setup() is done.
object BluetoothSource : Source<List<Device>>(Need.BLUETOOTH) {
    private const val PERMISSION = Manifest.permission.BLUETOOTH_CONNECT

    override fun setup(context: Context) =
        if (allowed(context, PERMISSION)) null
        else Setup(Sym.bluetooth, R.string.need_bluetooth, R.string.need_bluetooth_hint, PERMISSION)

    override fun missing(context: Context) = Missing(Sym.bluetooth_disabled, context.getString(R.string.no_bluetooth), Action.OPEN)

    override fun read(context: Context, scopes: List<WidgetStore.Scope>): List<Device>? {
        if (!allowed(context, PERMISSION)) return null
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return null
        return adapter.bondedDevices.orEmpty().filter { ask<Boolean>(it, "isConnected") == true }.map { device ->
            val type = device.bluetoothClass
            val audio = type?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
            val symbol = when (type?.deviceClass) {
                BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER, BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO -> Sym.speaker
                BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> Sym.directions_car
                else -> when (type?.majorDeviceClass) {
                    BluetoothClass.Device.Major.AUDIO_VIDEO -> Sym.headphones
                    BluetoothClass.Device.Major.WEARABLE -> Sym.watch
                    BluetoothClass.Device.Major.PHONE -> Sym.smartphone
                    BluetoothClass.Device.Major.COMPUTER -> Sym.laptop
                    BluetoothClass.Device.Major.PERIPHERAL -> Sym.keyboard
                    else -> Sym.bluetooth
                }
            }
            Device(device.alias ?: device.name ?: device.address, ask<Int>(device, "getBatteryLevel")?.takeIf { it in 0..100 }, symbol, audio)
        }.sortedBy { !it.audio }.takeIf { it.isNotEmpty() }
    }

    /** These two have always been there but are not in the public interface; without them the widgets say "not connected". */
    private inline fun <reified T> ask(device: BluetoothDevice, method: String): T? = try {
        BluetoothDevice::class.java.getMethod(method).invoke(device) as? T
    } catch (_: ReflectiveOperationException) {
        null
    }
}

/** The switches of the quick settings, as far as an app may see them. */
object SwitchSource : Source<Switches>(Need.SWITCHES) {
    override fun read(context: Context, scopes: List<WidgetStore.Scope>): Switches {
        val audio = context.getSystemService(AudioManager::class.java)
        val outputs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        fun has(vararg types: Int) = outputs.firstOrNull { it.type in types }
        val bluetooth = has(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER)
        val wired = has(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET)
        return Switches(
            muted = audio.isStreamMute(AudioManager.STREAM_MUSIC) || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0,
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1),
            micMuted = audio.isMicrophoneMute,
            wifi = context.getSystemService(WifiManager::class.java)?.isWifiEnabled ?: false,
            bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled ?: false,
            output = bluetooth?.productName?.toString()
                ?: context.getString(if (wired != null) R.string.output_wired else R.string.output_speaker),
            outputSymbol = if (bluetooth != null || wired != null) Sym.headphones else Sym.speaker,
            playing = audio.isMusicActive,
            recording = RecordService.running,
            night = Updater.isNight(context),
            torch = Torch.on,
            quiet = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL,
            ringer = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
                AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
                else -> Ringer.RING
            },
            rotation = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1,
            airplane = Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1,
            hotspot = context.registerReceiver(null, IntentFilter(HOTSPOT))?.getIntExtra("wifi_state", 0) == 13,
            location = context.getSystemService(LocationManager::class.java).isLocationEnabled,
            mobileData = mobileData(context),
        )
    }
}

/** Not public, but kept by the system for whoever asks; without it the hotspot button only never lights up. */
private const val HOTSPOT = "android.net.wifi.WIFI_AP_STATE_CHANGED"

@SuppressLint("MissingPermission") // The right to see the network's state, which needs no question, is enough.
private fun mobileData(context: Context) = try {
    context.getSystemService(TelephonyManager::class.java)?.isDataEnabled ?: false
} catch (_: SecurityException) {
    false
} catch (_: UnsupportedOperationException) {
    false // A tablet without a SIM.
}

/** The camera's light. Android tells about it only those who listen. */
object Torch {
    var on = false
        private set
    private var camera: String? = null

    fun start(context: Context) {
        val app = context.applicationContext
        val manager = app.getSystemService(CameraManager::class.java) ?: return
        manager.registerTorchCallback(app.mainExecutor, object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) {
                if (camera == null || enabled) camera = id
                if (id != camera || enabled == on) return
                on = enabled
                Updater.news(app, Need.SWITCHES)
            }
        })
    }

    /** False if the phone has no light, or the camera is using it. */
    fun flip(context: Context): Boolean {
        val manager = context.getSystemService(CameraManager::class.java) ?: return false
        return try {
            val id = camera ?: manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it)[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true } ?: return false
            manager.setTorchMode(id, !on)
            true
        } catch (_: CameraAccessException) {
            false
        }
    }
}

/** What Android tells an app about even while it is not running. */
class NewsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED ->
                Updater.news(context, Need.BATTERY, Need.RESOURCES, Need.STATUS, done = pending::finish)
            else -> Updater.news(context, Need.BLUETOOTH, Need.SWITCHES, done = pending::finish)
        }
    }
}
