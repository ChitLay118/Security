package com.example.core.platform

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.domain.models.BatteryHealthStatus
import com.example.domain.models.BatteryOverview
import com.example.domain.models.ChargingSource
import com.example.domain.models.DeviceSpecs
import com.example.domain.models.RamOverview
import com.example.domain.models.ThermalLevel
import com.example.domain.models.ThermalOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File

class DeviceMonitorDataSource(private val context: Context) {

    fun getDeviceDisplayName(): String {
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
    }

    fun getInternalStorageBytes(): Triple<Long, Long, Long> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            Triple(total, used, free)
        }.getOrDefault(Triple(0L, 0L, 0L))
    }

    fun getRamOverview(): RamOverview {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(0L)
        val avail = info.availMem.coerceAtLeast(0L)
        val used = (total - avail).coerceAtLeast(0L)
        return RamOverview(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = used,
            lowMemoryThresholdBytes = info.threshold,
            isLowMemory = info.lowMemory
        )
    }

    fun getCurrentBatteryOverview(): BatteryOverview {
        val stickyIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        return parseBatteryIntent(stickyIntent)
    }

    fun observeBatteryOverview(): Flow<BatteryOverview> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(parseBatteryIntent(intent))
            }
        }
        val initial = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        trySend(parseBatteryIntent(initial))
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun parseBatteryIntent(intent: Intent?): BatteryOverview {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val source = when {
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> ChargingSource.AC
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> ChargingSource.USB
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> ChargingSource.WIRELESS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                plugged and BatteryManager.BATTERY_PLUGGED_DOCK != 0 -> ChargingSource.DOCK
            plugged == 0 -> ChargingSource.NONE
            else -> ChargingSource.UNKNOWN
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val healthInt = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
            else -> BatteryHealthStatus.UNKNOWN
        }

        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Unknown"

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val chargeCounter = bm?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it > 0L && it != Long.MIN_VALUE }

        return BatteryOverview(
            levelPercent = pct,
            isCharging = isCharging,
            statusLabel = statusLabel,
            chargingSource = source,
            temperatureCelsius = tempC,
            voltageMillivolts = voltage,
            health = health,
            technology = tech,
            chargeCounterMicroAh = chargeCounter
        )
    }

    suspend fun getThermalOverview(): ThermalOverview = withContext(Dispatchers.IO) {
        val battery = getCurrentBatteryOverview()
        val osLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalLevel.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalLevel.EMERGENCY
                else -> ThermalLevel.UNSUPPORTED
            }
        } else {
            ThermalLevel.UNSUPPORTED
        }

        val (cpuTemp, cpuLabel) = readAccessibleThermalSensor()
        ThermalOverview(
            batteryTempCelsius = battery.temperatureCelsius,
            osThermalLevel = osLevel,
            cpuSensorCelsius = cpuTemp,
            sensorLabel = cpuLabel
        )
    }

    private fun readAccessibleThermalSensor(): Pair<Float?, String?> {
        val thermalDir = File("/sys/class/thermal")
        if (!thermalDir.exists() || !thermalDir.canRead()) return null to null
        val zones = thermalDir.listFiles { file -> file.name.startsWith("thermal_zone") } ?: return null to null
        for (zone in zones.sortedBy { it.name }) {
            val typeFile = File(zone, "type")
            val tempFile = File(zone, "temp")
            if (!tempFile.canRead()) continue
            val raw = runCatching { tempFile.readText().trim().toFloatOrNull() }.getOrNull() ?: continue
            val celsius = when {
                raw in 15f..95f -> raw
                raw in 15000f..95000f -> raw / 1000f
                raw in 150f..950f -> raw / 10f
                else -> continue
            }
            val label = runCatching { typeFile.readText().trim() }.getOrNull()?.takeIf { it.isNotBlank() } ?: zone.name
            if (label.contains("cpu", ignoreCase = true) ||
                label.contains("soc", ignoreCase = true) ||
                label.contains("tsens", ignoreCase = true) ||
                label.contains("skin", ignoreCase = true)
            ) {
                return celsius to label
            }
        }
        return null to null
    }

    suspend fun getDeviceSpecs(): DeviceSpecs = withContext(Dispatchers.IO) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.getRealMetrics(dm)

        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val refreshRate = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f

        val (widthPx, heightPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            dm.widthPixels to dm.heightPixels
        }

        val cpuName = runCatching {
            File("/proc/cpuinfo").takeIf { it.canRead() }?.readLines()?.firstOrNull {
                it.startsWith("Hardware", ignoreCase = true) || it.startsWith("model name", ignoreCase = true)
            }?.substringAfter(":")?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val pm = context.packageManager
        val features = listOf(
            "Wi-Fi" to pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
            "Wi-Fi Direct" to pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT),
            "Bluetooth LE" to pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE),
            "NFC" to pm.hasSystemFeature(PackageManager.FEATURE_NFC),
            "Fingerprint" to pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
            "Camera" to pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
            "Gyroscope" to pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_GYROSCOPE),
            "Accelerometer" to pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_ACCELEROMETER),
            "Barometer" to pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_BAROMETER),
            "Telephony" to pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            "USB Host" to pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        )

        DeviceSpecs(
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            device = Build.DEVICE,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/A",
            buildId = Build.DISPLAY,
            cpuAbis = Build.SUPPORTED_ABIS.toList(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            processorName = cpuName,
            screenWidthPx = widthPx,
            screenHeightPx = heightPx,
            densityDpi = dm.densityDpi,
            refreshRateHz = refreshRate,
            supportedFeatures = features
        )
    }
}
