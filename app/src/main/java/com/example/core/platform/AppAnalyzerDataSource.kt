package com.example.core.platform

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.storage.StorageManager
import com.example.core.permissions.PermissionManager
import com.example.domain.models.InstalledAppInfo
import com.example.domain.models.PermissionGroupCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppAnalyzerDataSource(
    private val context: Context,
    private val permissionManager: PermissionManager
) {
    @Suppress("DEPRECATION")
    suspend fun getInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packagesMap = linkedMapOf<String, PackageInfo>()

        val flags = PackageManager.GET_PERMISSIONS
        val directPackages = runCatching { pm.getInstalledPackages(flags) }.getOrDefault(emptyList())
        directPackages.forEach { packagesMap[it.packageName] = it }

        // Ensure queried launcher/view apps are included on API 30+
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
        resolved.forEach { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@forEach
            if (!packagesMap.containsKey(pkg)) {
                runCatching { pm.getPackageInfo(pkg, flags) }.getOrNull()?.let {
                    packagesMap[pkg] = it
                }
            }
        }

        val hasUsage = permissionManager.hasUsageAccess()
        val usageMap = if (hasUsage) queryUsageStatsMap() else emptyMap()
        val storageStatsManager = if (hasUsage && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }

        packagesMap.values.map { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo
            val isSystem = appInfo != null &&
                ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
            val appName = appInfo?.loadLabel(pm)?.toString() ?: pkgInfo.packageName

            var appBytes = appInfo?.sourceDir?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L
            var cacheBytes = 0L
            var exactSize = false

            if (storageStatsManager != null && appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching {
                    val uuid = appInfo.storageUuid ?: StorageManager.UUID_DEFAULT
                    val stats = storageStatsManager.queryStatsForPackage(
                        uuid,
                        pkgInfo.packageName,
                        android.os.Process.myUserHandle()
                    )
                    appBytes = stats.appBytes + stats.dataBytes
                    cacheBytes = stats.cacheBytes
                    exactSize = true
                }
            }

            val grantedCats = mutableSetOf<PermissionGroupCategory>()
            val sensitiveNames = mutableListOf<String>()
            val reqPerms = pkgInfo.requestedPermissions ?: emptyArray()
            val reqFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)

            reqPerms.forEachIndexed { idx, perm ->
                val isGranted = idx < reqFlags.size && (reqFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                if (isGranted) {
                    classifyPermission(perm)?.let { cat ->
                        grantedCats.add(cat)
                        sensitiveNames.add(perm.substringAfterLast('.'))
                    }
                }
            }

            val usage = usageMap[pkgInfo.packageName]
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                pkgInfo.versionCode.toLong()
            }

            InstalledAppInfo(
                packageName = pkgInfo.packageName,
                appName = appName,
                versionName = pkgInfo.versionName ?: "—",
                versionCode = versionCode,
                isSystemApp = isSystem,
                firstInstallTimeMs = pkgInfo.firstInstallTime,
                lastUpdateTimeMs = pkgInfo.lastUpdateTime,
                appSizeBytes = appBytes,
                cacheSizeBytes = cacheBytes,
                isExactSizeAvailable = exactSize,
                grantedPermissions = grantedCats,
                declaredSensitivePermissions = sensitiveNames.distinct(),
                lastTimeUsedMs = usage?.first ?: 0L,
                totalForegroundTimeMs = usage?.second ?: 0L
            )
        }.sortedBy { it.appName.lowercase() }
    }

    private fun queryUsageStatsMap(): Map<String, Pair<Long, Long>> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val endMs = System.currentTimeMillis()
        val startMs = endMs - 7L * 24L * 60L * 60L * 1000L
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
        }.getOrDefault(emptyList()) ?: return emptyList<String>().associateWith { 0L to 0L }

        val map = mutableMapOf<String, Pair<Long, Long>>()
        stats.forEach { stat ->
            val prev = map[stat.packageName]
            val lastUsed = maxOf(prev?.first ?: 0L, stat.lastTimeUsed)
            val totalFg = (prev?.second ?: 0L) + stat.totalTimeInForeground
            map[stat.packageName] = lastUsed to totalFg
        }
        return map
    }

    private fun classifyPermission(perm: String): PermissionGroupCategory? {
        return when (perm) {
            android.Manifest.permission.CAMERA -> PermissionGroupCategory.CAMERA
            android.Manifest.permission.RECORD_AUDIO -> PermissionGroupCategory.MICROPHONE
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION -> PermissionGroupCategory.LOCATION
            android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.WRITE_CONTACTS -> PermissionGroupCategory.CONTACTS
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_CALL_LOG -> PermissionGroupCategory.PHONE
            android.Manifest.permission.READ_SMS,
            android.Manifest.permission.SEND_SMS,
            android.Manifest.permission.RECEIVE_SMS -> PermissionGroupCategory.SMS
            android.Manifest.permission.POST_NOTIFICATIONS -> PermissionGroupCategory.NOTIFICATIONS
            android.Manifest.permission.READ_EXTERNAL_STORAGE,
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_AUDIO -> PermissionGroupCategory.MEDIA_FILES
            else -> null
        }
    }

    suspend fun getObservableProcesses(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val running = am?.runningAppProcesses?.map { proc ->
            proc.processName to "Active (PID ${proc.pid})"
        } ?: emptyList()

        if (permissionManager.hasUsageAccess()) {
            val pm = context.packageManager
            val recent = queryUsageStatsMap()
                .filter { it.value.first > 0L }
                .entries
                .sortedByDescending { it.value.first }
                .take(15)
                .map { entry ->
                    val label = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(entry.key, 0)).toString()
                    }.getOrDefault(entry.key)
                    entry.key to label
                }
            if (recent.isNotEmpty()) return@withContext recent
        }
        running
    }
}
