package com.example.feature.scan

import com.example.core.database.ScanHistoryEntity
import com.example.core.datastore.UserPreferencesRepository
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.ScanStageState
import com.example.domain.models.ScanStageType
import com.example.domain.models.ScanStatus
import com.example.domain.models.SmartScanSummary
import com.example.domain.models.StageStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SmartScanUiState(
    val status: ScanStatus = ScanStatus.IDLE,
    val overallProgress: Float = 0f,
    val stages: List<ScanStageState> = defaultStages(),
    val summary: SmartScanSummary? = null,
    val errorMessage: String? = null
)

private fun defaultStages(): List<ScanStageState> = ScanStageType.entries.map {
    ScanStageState(type = it, status = StageStatus.PENDING)
}

class SmartScanEngine(
    private val repository: DeviceCareRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(SmartScanUiState())
    val state: StateFlow<SmartScanUiState> = _state.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    private var activeJob: Job? = null

    fun startScan(onCompleted: ((SmartScanSummary) -> Unit)? = null) {
        if (_state.value.status == ScanStatus.SCANNING || _state.value.status == ScanStatus.PREPARING) {
            return
        }
        _isPaused.value = false
        activeJob?.cancel()
        activeJob = engineScope.launch {
            val startedAt = System.currentTimeMillis()
            _state.value = SmartScanUiState(
                status = ScanStatus.PREPARING,
                overallProgress = 0.02f,
                stages = defaultStages()
            )
            delay(150)

            val prefs = preferencesRepository.preferences.first()
            val errors = mutableListOf<String>()
            var summary = SmartScanSummary(startedAtMs = startedAt)

            _state.update { it.copy(status = ScanStatus.SCANNING) }

            try {
                // Stage 1: Device Information
                runStage(ScanStageType.DEVICE_INFO, 0.10f) {
                    val specs = repository.getDeviceSpecs()
                    StageResult(
                        items = 1,
                        note = "${specs.manufacturer} ${specs.model} • Android ${specs.androidVersion}"
                    )
                }

                // Stage 2: Storage Overview
                var accessibleItems = emptyList<com.example.domain.models.ScannedFileItem>()
                runStage(ScanStageType.STORAGE_OVERVIEW, 0.20f) {
                    accessibleItems = repository.scanAllAccessibleItems()
                    val apps = repository.getInstalledApps()
                    val overview = repository.getStorageOverview(apps)
                    summary = summary.copy(storageOverview = overview, ramOverview = repository.getRamOverview())
                    StageResult(
                        items = accessibleItems.size,
                        bytes = overview.usedBytes,
                        note = "${accessibleItems.size} accessible items indexed"
                    )
                }

                // Stage 3: Accessible Junk Scan
                runStage(ScanStageType.JUNK_SCAN, 0.35f) {
                    val junkGroups = repository.scanJunkCategories(
                        includeThumbnails = prefs.includeThumbnails,
                        includeEmptyFolders = prefs.includeEmptyFolders,
                        includeApks = prefs.includeApks
                    )
                    summary = summary.copy(junkGroups = junkGroups)
                    val totalCount = junkGroups.sumOf { it.items.size }
                    val totalBytes = junkGroups.sumOf { it.totalBytes }
                    StageResult(items = totalCount, bytes = totalBytes)
                }

                // Stage 4: Large Files Scan
                runStage(ScanStageType.LARGE_FILES, 0.48f) {
                    val minBytes = prefs.largeFileThresholdMb * 1024L * 1024L
                    val large = accessibleItems
                        .filter { !it.isDirectory && it.sizeBytes >= minBytes }
                        .sortedByDescending { it.sizeBytes }
                    summary = summary.copy(largeFiles = large)
                    StageResult(items = large.size, bytes = large.sumOf { it.sizeBytes })
                }

                // Stage 5: Duplicate Files Scan
                runStage(ScanStageType.DUPLICATE_FILES, 0.65f) {
                    val duplicates = repository.findDuplicates(accessibleItems)
                    summary = summary.copy(duplicateGroups = duplicates)
                    val dupCount = duplicates.sumOf { (it.files.size - 1).coerceAtLeast(0) }
                    val dupBytes = duplicates.sumOf { it.reclaimableBytes }
                    StageResult(items = dupCount, bytes = dupBytes)
                }

                // Stage 6: Installed Apps Analysis
                var installedApps = emptyList<com.example.domain.models.InstalledAppInfo>()
                runStage(ScanStageType.INSTALLED_APPS, 0.76f) {
                    installedApps = repository.getInstalledApps()
                    summary = summary.copy(installedAppsCount = installedApps.size)
                    StageResult(items = installedApps.size)
                }

                // Stage 7: Battery Status Analysis
                runStage(ScanStageType.BATTERY_STATUS, 0.84f) {
                    val battery = repository.getCurrentBattery()
                    summary = summary.copy(batteryOverview = battery)
                    StageResult(items = 1, note = "${battery.levelPercent}% • ${battery.temperatureCelsius}°C")
                }

                // Stage 8: Thermal Status Analysis
                runStage(ScanStageType.THERMAL_STATUS, 0.90f) {
                    val thermal = repository.getThermalOverview()
                    summary = summary.copy(thermalOverview = thermal)
                    StageResult(items = 1, note = "${thermal.batteryTempCelsius}°C • ${thermal.osThermalLevel.name}")
                }

                // Stage 9: Privacy Permission Analysis
                runStage(ScanStageType.PRIVACY_ANALYSIS, 0.96f) {
                    val sensitiveCount = installedApps.count { it.grantedPermissions.isNotEmpty() }
                    summary = summary.copy(sensitivePermissionAppsCount = sensitiveCount)
                    StageResult(items = sensitiveCount)
                }

                // Stage 10: Scan Summary & Persist History
                val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                summary = summary.copy(durationMs = duration, errors = errors)

                runStage(ScanStageType.SCAN_SUMMARY, 1.0f) {
                    repository.saveScanHistory(
                        ScanHistoryEntity(
                            timestampMs = startedAt,
                            durationMs = duration,
                            categoriesSummary = "Junk, Large Files, Duplicates, Apps, Battery, Thermal, Privacy",
                            detectedFilesCount = summary.totalItemsDetected,
                            detectedBytes = summary.totalReclaimableBytes,
                            deletedFilesCount = 0,
                            deletedBytes = 0L,
                            errorsSummary = errors.joinToString("; "),
                            status = ScanStatus.COMPLETED.name
                        )
                    )
                    StageResult(items = summary.totalItemsDetected, bytes = summary.totalReclaimableBytes)
                }

                _state.update {
                    it.copy(
                        status = ScanStatus.COMPLETED,
                        overallProgress = 1f,
                        summary = summary
                    )
                }
                onCompleted?.invoke(summary)
            } catch (_: CancellationException) {
                _state.update { it.copy(status = ScanStatus.CANCELLED) }
            } catch (t: Throwable) {
                val msg = t.message ?: "Unexpected scan error"
                errors.add(msg)
                _state.update {
                    it.copy(
                        status = ScanStatus.FAILED,
                        errorMessage = msg
                    )
                }
            }
        }
    }

    fun togglePause() {
        val current = _state.value.status
        if (current == ScanStatus.SCANNING) {
            _isPaused.value = true
            _state.update { it.copy(status = ScanStatus.PAUSED) }
        } else if (current == ScanStatus.PAUSED) {
            _isPaused.value = false
            _state.update { it.copy(status = ScanStatus.SCANNING) }
        }
    }

    fun cancelScan() {
        _isPaused.value = false
        activeJob?.cancel()
        _state.update { it.copy(status = ScanStatus.CANCELLED) }
    }

    fun resetToIdle() {
        activeJob?.cancel()
        _isPaused.value = false
        _state.value = SmartScanUiState()
    }

    private suspend fun waitIfPaused() {
        while (_isPaused.value) {
            delay(150)
        }
    }

    private data class StageResult(
        val items: Int = 0,
        val bytes: Long = 0L,
        val note: String = ""
    )

    private suspend fun runStage(
        type: ScanStageType,
        targetOverallProgress: Float,
        block: suspend () -> StageResult
    ) {
        waitIfPaused()
        updateStage(type) {
            it.copy(status = StageStatus.RUNNING, progress = 0.25f)
        }
        try {
            val res = block()
            waitIfPaused()
            updateStage(type) {
                it.copy(
                    status = StageStatus.COMPLETED,
                    progress = 1f,
                    itemsFound = res.items,
                    bytesFound = res.bytes,
                    summaryNote = res.note
                )
            }
            _state.update { it.copy(overallProgress = targetOverallProgress) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            updateStage(type) {
                it.copy(
                    status = StageStatus.FAILED,
                    progress = 1f,
                    errorMessage = t.message
                )
            }
        }
    }

    private fun updateStage(type: ScanStageType, transform: (ScanStageState) -> ScanStageState) {
        _state.update { current ->
            current.copy(
                stages = current.stages.map { stage ->
                    if (stage.type == type) transform(stage) else stage
                }
            )
        }
    }
}
