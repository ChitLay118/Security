package com.example.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.NovanexApplication
import com.example.R
import com.example.core.common.Formatters
import com.example.core.database.ScanHistoryEntity
import com.example.domain.models.ScanStatus
import com.example.domain.models.ScheduledScanFrequency
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object NovanexNotificationHelper {
    const val CHANNEL_ALERTS = "novanex_device_alerts"
    const val CHANNEL_SCANS = "novanex_scan_updates"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val alerts = NotificationChannel(
                CHANNEL_ALERTS,
                "Device Health Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Optional low storage and elevated battery temperature alerts"
            }
            val scans = NotificationChannel(
                CHANNEL_SCANS,
                "Scheduled Scan Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Optional summaries for scheduled lightweight device scans"
            }
            manager.createNotificationChannel(alerts)
            manager.createNotificationChannel(scans)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

object ScheduledScanScheduler {
    private const val WORK_NAME = "novanex_periodic_light_scan"

    fun applySchedule(context: Context, frequency: ScheduledScanFrequency) {
        val wm = WorkManager.getInstance(context)
        when (frequency) {
            ScheduledScanFrequency.MANUAL -> wm.cancelUniqueWork(WORK_NAME)
            ScheduledScanFrequency.DAILY -> {
                val req = PeriodicWorkRequestBuilder<ScheduledScanWorker>(24, TimeUnit.HOURS).build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
            }
            ScheduledScanFrequency.WEEKLY -> {
                val req = PeriodicWorkRequestBuilder<ScheduledScanWorker>(7, TimeUnit.DAYS).build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
            }
        }
    }
}

class ScheduledScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NovanexApplication ?: return Result.success()
        val container = app.container
        val prefs = container.preferencesRepository.preferences.first()
        if (prefs.scheduledScanFrequency == ScheduledScanFrequency.MANUAL) {
            return Result.success()
        }

        val startedAt = System.currentTimeMillis()
        return try {
            val junk = container.repository.scanJunkCategories(
                includeThumbnails = prefs.includeThumbnails,
                includeEmptyFolders = prefs.includeEmptyFolders,
                includeApks = prefs.includeApks
            )
            val (_, used, free) = container.repository.getInternalStorageBytes()
            val total = used + free
            val battery = container.repository.getCurrentBattery()

            val junkCount = junk.sumOf { it.items.size }
            val junkBytes = junk.sumOf { it.totalBytes }
            val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

            container.repository.saveScanHistory(
                ScanHistoryEntity(
                    timestampMs = startedAt,
                    durationMs = duration,
                    categoriesSummary = "Scheduled Lightweight Scan",
                    detectedFilesCount = junkCount,
                    detectedBytes = junkBytes,
                    deletedFilesCount = 0,
                    deletedBytes = 0L,
                    errorsSummary = "",
                    status = ScanStatus.COMPLETED.name
                )
            )

            if (prefs.notificationsEnabled) {
                if (prefs.scanCompleteNotifyEnabled) {
                    NovanexNotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NovanexNotificationHelper.CHANNEL_SCANS,
                        notificationId = 1001,
                        title = "Scheduled Scan Complete",
                        body = "Found $junkCount accessible review items (${Formatters.formatBytes(junkBytes)}). No personal files were modified."
                    )
                }
                if (prefs.storageWarningEnabled && total > 0L && (free.toFloat() / total.toFloat()) < 0.10f) {
                    NovanexNotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NovanexNotificationHelper.CHANNEL_ALERTS,
                        notificationId = 1002,
                        title = "Low Storage Warning",
                        body = "Only ${Formatters.formatBytes(free)} free space remaining on internal storage."
                    )
                }
                if (prefs.tempWarningEnabled && battery.temperatureCelsius >= prefs.tempWarningThresholdC) {
                    NovanexNotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NovanexNotificationHelper.CHANNEL_ALERTS,
                        notificationId = 1003,
                        title = "Battery Temperature Elevated",
                        body = "Battery temperature reached ${battery.temperatureCelsius}°C. Consider letting the device cool."
                    )
                }
            }
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}
