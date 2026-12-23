package com.example.core.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.content.FileProvider
import com.example.domain.models.ScannedFileItem
import java.io.File
import java.text.DecimalFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object Formatters {
    private val sizeUnits = arrayOf("B", "KB", "MB", "GB", "TB")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, sizeUnits.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        val pattern = if (digitGroups >= 2) "#,##0.0" else "#,##0"
        return "${DecimalFormat(pattern).format(value)} ${sizeUnits[digitGroups]}"
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0s"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatDate(context: Context, timeMs: Long): String {
        if (timeMs <= 0L) return "—"
        return DateFormat.getMediumDateFormat(context).format(Date(timeMs))
    }

    fun formatDateTime(context: Context, timeMs: Long): String {
        if (timeMs <= 0L) return "—"
        val date = DateFormat.getMediumDateFormat(context).format(Date(timeMs))
        val time = DateFormat.getTimeFormat(context).format(Date(timeMs))
        return "$date • $time"
    }

    fun formatPercent(fraction: Float): String {
        val pct = (fraction * 100f).coerceIn(0f, 100f)
        return String.format(Locale.US, "%.0f%%", pct)
    }
}

object SystemIntents {
    fun openAppInfo(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun uninstallApp(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openUsageAccessSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openNotificationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openBatterySettings(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openSettingsAction(context, Settings.ACTION_SETTINGS)
        }
    }

    fun openStorageSettings(context: Context) {
        openSettingsAction(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
    }

    fun openWifiSettings(context: Context) {
        openSettingsAction(context, Settings.ACTION_WIFI_SETTINGS)
    }

    fun openMobileNetworkSettings(context: Context) {
        openSettingsAction(context, Settings.ACTION_DATA_ROAMING_SETTINGS)
    }

    fun openWirelessSettings(context: Context) {
        openSettingsAction(context, Settings.ACTION_WIRELESS_SETTINGS)
    }

    fun openDisplaySettings(context: Context) {
        openSettingsAction(context, Settings.ACTION_DISPLAY_SETTINGS)
    }

    private fun openSettingsAction(context: Context, action: String) {
        runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openFile(context: Context, item: ScannedFileItem): Boolean {
        val targetUri = resolveContentUri(context, item) ?: return false
        val mime = item.mimeType ?: "*/*"
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, item.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun shareFile(context: Context, item: ScannedFileItem): Boolean {
        val targetUri = resolveContentUri(context, item) ?: return false
        val mime = item.mimeType ?: "*/*"
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, targetUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, item.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    private fun resolveContentUri(context: Context, item: ScannedFileItem): Uri? {
        if (item.uri != null && item.uri.scheme == "content") return item.uri
        val path = item.filePath ?: return item.uri
        val file = File(path)
        if (!file.exists()) return item.uri
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: item.uri
    }
}
