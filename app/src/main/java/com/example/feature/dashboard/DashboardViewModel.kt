package com.example.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.BatteryOverview
import com.example.domain.models.RamOverview
import com.example.domain.models.ThermalOverview
import com.example.feature.scan.SmartScanEngine
import com.example.feature.scan.SmartScanUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardOverviewState(
    val deviceName: String = "",
    val storageTotalBytes: Long = 0L,
    val storageUsedBytes: Long = 0L,
    val storageFreeBytes: Long = 0L,
    val ramOverview: RamOverview = RamOverview(0, 0, 0, 0, false),
    val batteryOverview: BatteryOverview? = null,
    val thermalOverview: ThermalOverview? = null,
    val installedAppsCount: Int? = null,
    val hasActiveAlert: Boolean = false
) {
    val storageFraction: Float
        get() = if (storageTotalBytes > 0L) {
            (storageUsedBytes.toFloat() / storageTotalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val healthScore: Int
        get() {
            var score = 100
            if (storageTotalBytes > 0L) {
                when {
                    storageFraction >= 0.92f -> score -= 18
                    storageFraction >= 0.84f -> score -= 10
                    storageFraction >= 0.75f -> score -= 4
                }
            }
            if (ramOverview.isLowMemory) {
                score -= 14
            } else if (ramOverview.usedFraction >= 0.88f) {
                score -= 7
            }
            val temp = batteryOverview?.temperatureCelsius ?: thermalOverview?.batteryTempCelsius ?: 0f
            if (temp >= 43.0f) score -= 12 else if (temp >= 40.5f) score -= 5
            return score.coerceIn(50, 100)
        }
}

class DashboardViewModel(
    private val repository: DeviceCareRepository,
    private val scanEngine: SmartScanEngine
) : ViewModel() {

    private val _overview = MutableStateFlow(
        DashboardOverviewState(deviceName = repository.getDeviceDisplayName())
    )
    val overview: StateFlow<DashboardOverviewState> = _overview.asStateFlow()
    val scanState: StateFlow<SmartScanUiState> = scanEngine.state

    init {
        refreshMetrics()
        observeBattery()
        startLiveRamPolling()
    }

    fun refreshMetrics() {
        viewModelScope.launch {
            val (storage, ram, thermal) = withContext(Dispatchers.IO) {
                Triple(
                    repository.getInternalStorageBytes(),
                    repository.getRamOverview(),
                    repository.getThermalOverview()
                )
            }
            val (total, used, free) = storage
            val storageAlert = total > 0L && (free.toFloat() / total.toFloat()) < 0.10f
            val tempAlert = thermal.batteryTempCelsius >= 42.0f
            _overview.update {
                it.copy(
                    storageTotalBytes = total,
                    storageUsedBytes = used,
                    storageFreeBytes = free,
                    ramOverview = ram,
                    thermalOverview = thermal,
                    hasActiveAlert = storageAlert || tempAlert
                )
            }
            val appsCount = withContext(Dispatchers.IO) {
                runCatching { repository.getInstalledApps().size }.getOrNull()
            }
            if (appsCount != null) {
                _overview.update { it.copy(installedAppsCount = appsCount) }
            }
        }
    }

    private fun observeBattery() {
        viewModelScope.launch {
            repository.observeBattery().collect { battery ->
                _overview.update { current ->
                    val storageAlert = current.storageTotalBytes > 0L &&
                        (current.storageFreeBytes.toFloat() / current.storageTotalBytes.toFloat()) < 0.10f
                    current.copy(
                        batteryOverview = battery,
                        hasActiveAlert = storageAlert || battery.temperatureCelsius >= 42.0f
                    )
                }
            }
        }
    }

    private fun startLiveRamPolling() {
        viewModelScope.launch {
            while (isActive) {
                delay(4000L)
                val (ram, storage) = withContext(Dispatchers.IO) {
                    repository.getRamOverview() to repository.getInternalStorageBytes()
                }
                val (total, used, free) = storage
                _overview.update { current ->
                    if (current.ramOverview == ram &&
                        current.storageUsedBytes == used &&
                        current.storageTotalBytes == total
                    ) {
                        current
                    } else {
                        current.copy(
                            ramOverview = ram,
                            storageTotalBytes = total,
                            storageUsedBytes = used,
                            storageFreeBytes = free
                        )
                    }
                }
            }
        }
    }

    fun startOrToggleScan() {
        scanEngine.startScan {
            refreshMetrics()
        }
    }

    fun cancelScan() {
        scanEngine.cancelScan()
    }
}
