package com.example.data.repositories

import android.net.Uri
import com.example.core.database.AuthorizedFolderDao
import com.example.core.database.AuthorizedFolderEntity
import com.example.core.database.ScanHistoryDao
import com.example.core.database.ScanHistoryEntity
import com.example.core.permissions.PermissionManager
import com.example.core.platform.AppAnalyzerDataSource
import com.example.core.platform.DeviceMonitorDataSource
import com.example.core.platform.NetworkMonitorDataSource
import com.example.core.storage.StorageScannerDataSource
import com.example.domain.models.BatteryOverview
import com.example.domain.models.CleanupResult
import com.example.domain.models.DeviceSpecs
import com.example.domain.models.DuplicateGroup
import com.example.domain.models.InstalledAppInfo
import com.example.domain.models.JunkCategoryGroup
import com.example.domain.models.NetworkOverview
import com.example.domain.models.RamOverview
import com.example.domain.models.ScannedFileItem
import com.example.domain.models.StorageOverview
import com.example.domain.models.ThermalOverview
import kotlinx.coroutines.flow.Flow

class DeviceCareRepository(
    private val deviceMonitor: DeviceMonitorDataSource,
    private val networkMonitor: NetworkMonitorDataSource,
    private val appAnalyzer: AppAnalyzerDataSource,
    private val storageScanner: StorageScannerDataSource,
    private val permissionManager: PermissionManager,
    private val scanHistoryDao: ScanHistoryDao,
    private val authorizedFolderDao: AuthorizedFolderDao
) {
    fun getDeviceDisplayName(): String = deviceMonitor.getDeviceDisplayName()
    fun getInternalStorageBytes(): Triple<Long, Long, Long> = deviceMonitor.getInternalStorageBytes()
    fun getRamOverview(): RamOverview = deviceMonitor.getRamOverview()
    fun observeBattery(): Flow<BatteryOverview> = deviceMonitor.observeBatteryOverview()
    fun getCurrentBattery(): BatteryOverview = deviceMonitor.getCurrentBatteryOverview()
    suspend fun getThermalOverview(): ThermalOverview = deviceMonitor.getThermalOverview()
    suspend fun getDeviceSpecs(): DeviceSpecs = deviceMonitor.getDeviceSpecs()
    suspend fun getNetworkOverview(): NetworkOverview = networkMonitor.getNetworkOverview()

    suspend fun getInstalledApps(): List<InstalledAppInfo> = appAnalyzer.getInstalledApps()
    suspend fun getObservableProcesses(): List<Pair<String, String>> = appAnalyzer.getObservableProcesses()

    fun observeAuthorizedFolders(): Flow<List<AuthorizedFolderEntity>> = authorizedFolderDao.observeFolders()
    suspend fun getAuthorizedFolders(): List<AuthorizedFolderEntity> = authorizedFolderDao.getAllFolders()

    fun observeScanHistory(): Flow<List<ScanHistoryEntity>> = scanHistoryDao.observeHistory()
    suspend fun saveScanHistory(entry: ScanHistoryEntity): Long = scanHistoryDao.insert(entry)
    suspend fun deleteHistoryItem(id: Long) = scanHistoryDao.deleteById(id)
    suspend fun clearAllHistory() = scanHistoryDao.clearAll()

    suspend fun scanMediaImages(): List<ScannedFileItem> = storageScanner.scanMediaImages()
    suspend fun scanMediaVideos(): List<ScannedFileItem> = storageScanner.scanMediaVideos()
    suspend fun scanMediaAudio(): List<ScannedFileItem> = storageScanner.scanMediaAudio()
    suspend fun scanMediaFiles(): List<ScannedFileItem> = storageScanner.scanMediaDownloadsAndFiles()
    suspend fun scanSafFolders(): List<ScannedFileItem> =
        storageScanner.scanSafFolders(authorizedFolderDao.getAllFolders())

    suspend fun scanAllAccessibleItems(): List<ScannedFileItem> {
        val saf = scanSafFolders()
        val images = scanMediaImages()
        val videos = scanMediaVideos()
        val audio = scanMediaAudio()
        val files = scanMediaFiles()
        return (saf + images + videos + audio + files)
            .distinctBy { it.uri?.toString() ?: it.id }
    }

    suspend fun scanJunkCategories(
        includeThumbnails: Boolean,
        includeEmptyFolders: Boolean,
        includeApks: Boolean
    ): List<JunkCategoryGroup> {
        return storageScanner.scanJunkCategories(
            safFolders = authorizedFolderDao.getAllFolders(),
            includeThumbnails = includeThumbnails,
            includeEmptyFolders = includeEmptyFolders,
            includeApks = includeApks
        )
    }

    suspend fun findDuplicates(items: List<ScannedFileItem>): List<DuplicateGroup> =
        storageScanner.findDuplicates(items)

    suspend fun computeImageDHashes(images: List<ScannedFileItem>, maxCount: Int = 250): List<ScannedFileItem> {
        return images.take(maxCount).map { img ->
            val dHash = storageScanner.computePerceptualDHash(img)
            img.copy(dHash = dHash)
        }
    }

    fun findSimilarImages(images: List<ScannedFileItem>): List<List<ScannedFileItem>> =
        storageScanner.findVisuallySimilarImageGroups(images)

    suspend fun getStorageOverview(apps: List<InstalledAppInfo>? = null): StorageOverview {
        val (total, used, free) = getInternalStorageBytes()
        val resolvedApps = apps ?: getInstalledApps()
        val appsBytes = resolvedApps.sumOf { it.appSizeBytes }
        val isAccurate = resolvedApps.any { it.isExactSizeAvailable }
        val accessible = scanAllAccessibleItems()
        return storageScanner.buildStorageOverview(
            totalBytes = total,
            usedBytes = used,
            freeBytes = free,
            appsBytes = appsBytes,
            isAppStatsAccurate = isAccurate,
            allItems = accessible
        )
    }

    suspend fun deleteItems(items: List<ScannedFileItem>): CleanupResult =
        storageScanner.deleteItems(items)

    suspend fun createSafFolder(parentUri: Uri, folderName: String): Boolean =
        storageScanner.createSafFolder(parentUri, folderName)

    suspend fun renameItem(item: ScannedFileItem, newName: String): Boolean =
        storageScanner.renameSafItem(item, newName)

    suspend fun copyOrMoveItem(item: ScannedFileItem, destTreeUri: Uri, move: Boolean): Boolean =
        storageScanner.copyOrMoveToSafFolder(item, destTreeUri, move)
}
