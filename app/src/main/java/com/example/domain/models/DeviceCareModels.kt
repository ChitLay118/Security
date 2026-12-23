package com.example.domain.models

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class ThemeMode { DARK, LIGHT, SYSTEM }

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    BURMESE("my");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ScheduledScanFrequency { MANUAL, DAILY, WEEKLY }

enum class SortOrder { LARGEST, SMALLEST, NEWEST, OLDEST, NAME }

enum class FileCategory {
    IMAGE, VIDEO, AUDIO, DOCUMENT, DOWNLOAD, APK, CACHE, TEMP, THUMBNAIL, EMPTY_FOLDER, OTHER
}

enum class ScanStatus {
    IDLE, PREPARING, SCANNING, PAUSED, COMPLETED, CANCELLED, FAILED
}

enum class StageStatus {
    PENDING, RUNNING, COMPLETED, SKIPPED, FAILED
}

enum class ScanStageType {
    DEVICE_INFO,
    STORAGE_OVERVIEW,
    JUNK_SCAN,
    LARGE_FILES,
    DUPLICATE_FILES,
    INSTALLED_APPS,
    BATTERY_STATUS,
    THERMAL_STATUS,
    PRIVACY_ANALYSIS,
    SCAN_SUMMARY
}

@Immutable
data class ScanStageState(
    val type: ScanStageType,
    val status: StageStatus = StageStatus.PENDING,
    val progress: Float = 0f,
    val itemsFound: Int = 0,
    val bytesFound: Long = 0L,
    val summaryNote: String = "",
    val errorMessage: String? = null
)

@Immutable
data class ScannedFileItem(
    val id: String,
    val name: String,
    val uri: Uri?,
    val filePath: String?,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String?,
    val category: FileCategory,
    val displayLocation: String,
    val isSafDocument: Boolean = false,
    val isDirectory: Boolean = false,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val sha256: String? = null,
    val dHash: Long? = null,
    val isSafeToSuggestClean: Boolean = false
)

enum class JunkCategoryType {
    APP_CACHE, TEMP_FILES, EMPTY_FOLDERS, APK_INSTALLERS, THUMBNAILS, DOWNLOADS, SAF_FOLDERS
}

@Immutable
data class JunkCategoryGroup(
    val type: JunkCategoryType,
    val items: List<ScannedFileItem>,
    val totalBytes: Long,
    val isAccessible: Boolean = true,
    val limitationNote: String? = null
)

@Immutable
data class DuplicateGroup(
    val hash: String,
    val fileSizeBytes: Long,
    val files: List<ScannedFileItem>
) {
    val reclaimableBytes: Long get() = if (files.size > 1) fileSizeBytes * (files.size - 1) else 0L
}

@Immutable
data class CleanupResult(
    val deletedCount: Int,
    val deletedBytes: Long,
    val failedCount: Int,
    val skippedCount: Int,
    val failedNames: List<String> = emptyList()
)

@Immutable
data class StorageOverview(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val appsBytes: Long,
    val imagesBytes: Long,
    val videosBytes: Long,
    val audioBytes: Long,
    val documentsBytes: Long,
    val downloadsBytes: Long,
    val apkBytes: Long,
    val otherBytes: Long,
    val isAppStatsAccurate: Boolean
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class RamOverview(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val lowMemoryThresholdBytes: Long,
    val isLowMemory: Boolean
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class BatteryHealthStatus { GOOD, OVERHEAT, DEAD, OVER_VOLTAGE, COLD, UNKNOWN }
enum class ChargingSource { AC, USB, WIRELESS, DOCK, NONE, UNKNOWN }

@Immutable
data class BatteryOverview(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String,
    val chargingSource: ChargingSource,
    val temperatureCelsius: Float,
    val voltageMillivolts: Int,
    val health: BatteryHealthStatus,
    val technology: String,
    val chargeCounterMicroAh: Long? // null if genuinely unavailable/0
)

enum class ThermalLevel { NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY, UNSUPPORTED }

@Immutable
data class ThermalOverview(
    val batteryTempCelsius: Float,
    val osThermalLevel: ThermalLevel,
    val cpuSensorCelsius: Float?, // null if thermal zone unreadable on this device
    val sensorLabel: String?
)

enum class PermissionGroupCategory {
    CAMERA, MICROPHONE, LOCATION, CONTACTS, PHONE, SMS, NOTIFICATIONS, MEDIA_FILES
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val appSizeBytes: Long,
    val cacheSizeBytes: Long,
    val isExactSizeAvailable: Boolean,
    val grantedPermissions: Set<PermissionGroupCategory>,
    val declaredSensitivePermissions: List<String>,
    val lastTimeUsedMs: Long = 0L,
    val totalForegroundTimeMs: Long = 0L
)

@Immutable
data class NetworkOverview(
    val isConnected: Boolean,
    val transportLabel: String,
    val isWifi: Boolean,
    val isCellular: Boolean,
    val isVpnActive: Boolean,
    val isMetered: Boolean,
    val linkDownstreamKbps: Int,
    val linkUpstreamKbps: Int,
    val wifiSsid: String?,
    val wifiRssiDbm: Int?,
    val wifiLinkSpeedMbps: Int?,
    val wifiFrequencyMhz: Int?,
    val localIpAddresses: List<String>,
    val dnsServers: List<String>,
    val wifiDataBytes30d: Long?,
    val mobileDataBytes30d: Long?
)

@Immutable
data class DeviceSpecs(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val board: String,
    val hardware: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val cpuAbis: List<String>,
    val cpuCores: Int,
    val processorName: String?,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val supportedFeatures: List<Pair<String, Boolean>>
)

@Immutable
data class SmartScanSummary(
    val startedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val storageOverview: StorageOverview? = null,
    val ramOverview: RamOverview? = null,
    val batteryOverview: BatteryOverview? = null,
    val thermalOverview: ThermalOverview? = null,
    val junkGroups: List<JunkCategoryGroup> = emptyList(),
    val largeFiles: List<ScannedFileItem> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val installedAppsCount: Int = 0,
    val sensitivePermissionAppsCount: Int = 0,
    val errors: List<String> = emptyList()
) {
    val junkItemsCount: Int get() = junkGroups.sumOf { it.items.size }
    val junkBytes: Long get() = junkGroups.sumOf { it.totalBytes }
    val largeFilesCount: Int get() = largeFiles.size
    val largeFilesBytes: Long get() = largeFiles.sumOf { it.sizeBytes }
    val duplicateCount: Int get() = duplicateGroups.sumOf { (it.files.size - 1).coerceAtLeast(0) }
    val duplicateBytes: Long get() = duplicateGroups.sumOf { it.reclaimableBytes }
    val totalReclaimableBytes: Long get() = junkBytes + duplicateBytes
    val totalItemsDetected: Int get() = junkItemsCount + largeFilesCount + duplicateCount
}
