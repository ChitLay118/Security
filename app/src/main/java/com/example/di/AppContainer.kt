package com.example.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.core.database.AppDatabase
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.permissions.PermissionManager
import com.example.core.platform.AppAnalyzerDataSource
import com.example.core.platform.DeviceMonitorDataSource
import com.example.core.platform.NetworkMonitorDataSource
import com.example.core.platform.NovanexNotificationHelper
import com.example.core.storage.StorageScannerDataSource
import com.example.data.repositories.DeviceCareRepository
import com.example.feature.scan.SmartScanEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "novanex_clean.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val permissionManager: PermissionManager by lazy {
        PermissionManager(appContext, database.authorizedFolderDao())
    }

    val deviceMonitor: DeviceMonitorDataSource by lazy {
        DeviceMonitorDataSource(appContext)
    }

    val networkMonitor: NetworkMonitorDataSource by lazy {
        NetworkMonitorDataSource(appContext, permissionManager)
    }

    val appAnalyzer: AppAnalyzerDataSource by lazy {
        AppAnalyzerDataSource(appContext, permissionManager)
    }

    val storageScanner: StorageScannerDataSource by lazy {
        StorageScannerDataSource(appContext, permissionManager)
    }

    val repository: DeviceCareRepository by lazy {
        DeviceCareRepository(
            deviceMonitor = deviceMonitor,
            networkMonitor = networkMonitor,
            appAnalyzer = appAnalyzer,
            storageScanner = storageScanner,
            permissionManager = permissionManager,
            scanHistoryDao = database.scanHistoryDao(),
            authorizedFolderDao = database.authorizedFolderDao()
        )
    }

    val smartScanEngine: SmartScanEngine by lazy {
        SmartScanEngine(repository, preferencesRepository)
    }

    init {
        NovanexNotificationHelper.ensureChannels(appContext)
    }
}

class NovanexViewModelFactory(
    private val creator: () -> ViewModel
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
